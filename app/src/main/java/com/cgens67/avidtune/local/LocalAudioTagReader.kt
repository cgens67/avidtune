package com.cgens67.avidtune.local

import android.content.Context
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import timber.log.Timber
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.charset.Charset
import java.nio.charset.StandardCharsets
import java.util.Locale

data class EmbeddedAudioTags(
    val title: String? = null,
    val artist: String? = null,
    val album: String? = null,
    val albumArtist: String? = null,
    val composer: String? = null,
    val genre: String? = null,
    val year: String? = null,
    val trackNumber: String? = null,
    val discNumber: String? = null,
    val lyrics: String? = null,
)

data class LocalMediaTechnicalDetails(
    val uriString: String,
    val fileName: String? = null,
    val sizeBytes: Long? = null,
    val mimeType: String? = null,
    val title: String? = null,
    val artist: String? = null,
    val album: String? = null,
    val albumArtist: String? = null,
    val composer: String? = null,
    val genre: String? = null,
    val year: String? = null,
    val trackNumber: String? = null,
    val discNumber: String? = null,
    val embeddedLyrics: String? = null,
    val audioCodec: String? = null,
    val videoCodec: String? = null,
    val bitrateBps: Int? = null,
    val sampleRateHz: Int? = null,
    val channelCount: Int? = null,
    val videoWidth: Int? = null,
    val videoHeight: Int? = null,
    val frameRate: Int? = null,
    val durationMs: Long? = null,
)

object LocalAudioTagReader {

    private const val MAX_TAG_HEADER_BYTES = 4 * 1024 * 1024 // 4 MB cap per header section

    fun extractEmbeddedLyrics(context: Context, uri: Uri): String? =
        runCatching { extractEmbeddedTags(context, uri).lyrics?.trim()?.takeIf { it.isNotEmpty() } }
            .getOrNull()

    fun extractEmbeddedTags(context: Context, uri: Uri): EmbeddedAudioTags {
        var tags = EmbeddedAudioTags()
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            tags = tags.copy(
                title = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)?.cleanTag(),
                artist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)?.cleanTag(),
                album = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)?.cleanTag(),
                albumArtist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUMARTIST)?.cleanTag(),
                composer = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_COMPOSER)?.cleanTag(),
                genre = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_GENRE)?.cleanTag(),
                year = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_YEAR)?.cleanTag()
                    ?: retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DATE)?.cleanTag()?.take(4),
                trackNumber = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_CD_TRACK_NUMBER)?.cleanTag(),
                discNumber = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DISC_NUMBER)?.cleanTag(),
            )
        } catch (e: Exception) {
            Timber.d(e, "MediaMetadataRetriever failed extracting tags for $uri")
        } finally {
            runCatching { retriever.release() }
        }

        val containerTags = runCatching { parseContainerTags(context, uri) }.getOrNull()
        return if (containerTags != null) {
            EmbeddedAudioTags(
                title = tags.title ?: containerTags.title,
                artist = tags.artist ?: containerTags.artist,
                album = tags.album ?: containerTags.album,
                albumArtist = containerTags.albumArtist ?: tags.albumArtist,
                composer = containerTags.composer ?: tags.composer,
                genre = containerTags.genre ?: tags.genre,
                year = containerTags.year ?: tags.year,
                trackNumber = containerTags.trackNumber ?: tags.trackNumber,
                discNumber = containerTags.discNumber ?: tags.discNumber,
                lyrics = containerTags.lyrics,
            )
        } else {
            tags
        }
    }

    fun inspectLocalMedia(context: Context, uri: Uri): LocalMediaTechnicalDetails {
        var fileName: String? = null
        var sizeBytes: Long? = null
        runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
                null,
                null,
                null,
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIdx >= 0) fileName = cursor.getString(nameIdx)?.cleanTag()
                    if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
                        sizeBytes = cursor.getLong(sizeIdx).takeIf { it > 0L }
                    }
                }
            }
        }

        val resolverMime = runCatching { context.contentResolver.getType(uri) }.getOrNull()?.cleanTag()
        var retrieverMime: String? = null
        var bitrateBps: Int? = null
        var sampleRateHz: Int? = null
        var videoWidth: Int? = null
        var videoHeight: Int? = null
        var durationMs: Long? = null

        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            retrieverMime = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_MIMETYPE)?.cleanTag()
            bitrateBps = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE)?.toIntOrNull()?.takeIf { it > 0 }
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                sampleRateHz = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_SAMPLERATE)?.toIntOrNull()?.takeIf { it > 0 }
            }
            videoWidth = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull()?.takeIf { it > 0 }
            videoHeight = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull()?.takeIf { it > 0 }
            durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()?.takeIf { it > 0L }
        } catch (e: Exception) {
            Timber.d(e, "MediaMetadataRetriever inspect failed for $uri")
        } finally {
            runCatching { retriever.release() }
        }

        var audioCodec: String? = null
        var videoCodec: String? = null
        var channelCount: Int? = null
        var frameRate: Int? = null

        val extractor = MediaExtractor()
        try {
            extractor.setDataSource(context, uri, null)
            for (i in 0 until extractor.trackCount) {
                val format = extractor.getTrackFormat(i)
                val mime = format.getString(MediaFormat.KEY_MIME).orEmpty()
                if (mime.startsWith("audio/") && audioCodec == null) {
                    audioCodec = formatCodecLabel(mime)
                    if (sampleRateHz == null && format.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                        sampleRateHz = format.getInteger(MediaFormat.KEY_SAMPLE_RATE).takeIf { it > 0 }
                    }
                    if (format.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                        channelCount = format.getInteger(MediaFormat.KEY_CHANNEL_COUNT).takeIf { it > 0 }
                    }
                    if (bitrateBps == null && format.containsKey(MediaFormat.KEY_BIT_RATE)) {
                        bitrateBps = format.getInteger(MediaFormat.KEY_BIT_RATE).takeIf { it > 0 }
                    }
                    if (durationMs == null && format.containsKey(MediaFormat.KEY_DURATION)) {
                        durationMs = (format.getLong(MediaFormat.KEY_DURATION) / 1000L).takeIf { it > 0L }
                    }
                } else if (mime.startsWith("video/") && videoCodec == null) {
                    videoCodec = formatCodecLabel(mime)
                    if (videoWidth == null && format.containsKey(MediaFormat.KEY_WIDTH)) {
                        videoWidth = format.getInteger(MediaFormat.KEY_WIDTH).takeIf { it > 0 }
                    }
                    if (videoHeight == null && format.containsKey(MediaFormat.KEY_HEIGHT)) {
                        videoHeight = format.getInteger(MediaFormat.KEY_HEIGHT).takeIf { it > 0 }
                    }
                    if (format.containsKey(MediaFormat.KEY_FRAME_RATE)) {
                        frameRate = runCatching { format.getInteger(MediaFormat.KEY_FRAME_RATE) }
                            .getOrElse { runCatching { format.getFloat(MediaFormat.KEY_FRAME_RATE).toInt() }.getOrDefault(0) }
                            .takeIf { it > 0 }
                    }
                }
            }
        } catch (e: Exception) {
            Timber.d(e, "MediaExtractor inspect failed for $uri")
        } finally {
            runCatching { extractor.release() }
        }

        val embedded = extractEmbeddedTags(context, uri)
        return LocalMediaTechnicalDetails(
            uriString = uri.toString(),
            fileName = fileName,
            sizeBytes = sizeBytes,
            mimeType = resolverMime ?: retrieverMime,
            title = embedded.title,
            artist = embedded.artist,
            album = embedded.album,
            albumArtist = embedded.albumArtist,
            composer = embedded.composer,
            genre = embedded.genre,
            year = embedded.year,
            trackNumber = embedded.trackNumber,
            discNumber = embedded.discNumber,
            embeddedLyrics = embedded.lyrics,
            audioCodec = audioCodec,
            videoCodec = videoCodec,
            bitrateBps = bitrateBps,
            sampleRateHz = sampleRateHz,
            channelCount = channelCount,
            videoWidth = videoWidth,
            videoHeight = videoHeight,
            frameRate = frameRate,
            durationMs = durationMs,
        )
    }

    private fun formatCodecLabel(mime: String): String =
        when (mime.lowercase(Locale.US)) {
            "audio/mpeg" -> "MP3"
            "audio/mp4a-latm" -> "AAC"
            "audio/flac" -> "FLAC"
            "audio/opus" -> "Opus"
            "audio/vorbis" -> "Vorbis"
            "audio/raw" -> "PCM / WAV"
            "audio/alac" -> "ALAC"
            "video/avc" -> "H.264 / AVC"
            "video/hevc" -> "H.265 / HEVC"
            "video/x-vnd.on2.vp9" -> "VP9"
            "video/av01" -> "AV1"
            else -> mime.substringAfter('/').uppercase(Locale.US)
        }

    private fun parseContainerTags(context: Context, uri: Uri): EmbeddedAudioTags? {
        return context.contentResolver.openInputStream(uri)?.use { stream ->
            val magic = ByteArray(12)
            val n = readFullyUpTo(stream, magic, 0, magic.size)
            if (n < 4) return@use null
            when {
                magic[0] == 'I'.code.toByte() && magic[1] == 'D'.code.toByte() && magic[2] == '3'.code.toByte() ->
                    parseId3v2(magic, n, stream)
                magic[0] == 'f'.code.toByte() && magic[1] == 'L'.code.toByte() && magic[2] == 'a'.code.toByte() && magic[3] == 'C'.code.toByte() ->
                    parseFlac(magic, n, stream)
                magic[0] == 'O'.code.toByte() && magic[1] == 'g'.code.toByte() && magic[2] == 'g'.code.toByte() && magic[3] == 'S'.code.toByte() ->
                    parseOgg(magic, n, stream)
                n >= 8 && magic[4] == 'f'.code.toByte() && magic[5] == 't'.code.toByte() && magic[6] == 'y'.code.toByte() && magic[7] == 'p'.code.toByte() ->
                    parseMp4(magic, n, stream)
                else -> null
            }
        }
    }

    private fun parseId3v2(magic: ByteArray, magicLen: Int, stream: InputStream): EmbeddedAudioTags? {
        if (magicLen < 10) return null
        val major = magic[3].toInt() and 0xFF
        if (major !in 2..4) return null
        val flags = magic[5].toInt() and 0xFF
        val globalUnsync = (flags and 0x80) != 0
        val hasExtHeader = (flags and 0x40) != 0
        val tagSize = decodeSynchsafe(magic, 6).coerceAtMost(MAX_TAG_HEADER_BYTES)
        if (tagSize <= 0) return null

        val rawTag = ByteArray(tagSize)
        val alreadyRead = (magicLen - 10).coerceAtLeast(0).coerceAtMost(tagSize)
        if (alreadyRead > 0) {
            System.arraycopy(magic, 10, rawTag, 0, alreadyRead)
        }
        val readMore = readFullyUpTo(stream, rawTag, alreadyRead, tagSize - alreadyRead)
        val totalLen = alreadyRead + readMore
        if (totalLen <= 0) return null

        val tagBytes = if (globalUnsync && major < 4) unsyncDecode(rawTag, totalLen) else rawTag.copyOf(totalLen)
        var pos = 0

        if (hasExtHeader && tagBytes.size >= 4) {
            val extSize = if (major == 4) {
                decodeSynchsafe(tagBytes, 0)
            } else {
                4 + decodeUInt32BE(tagBytes, 0)
            }
            if (extSize in 4..tagBytes.size) {
                pos += extSize
            }
        }

        val map = mutableMapOf<String, String>()
        var unsyncedLyrics: String? = null
        var syncedLyrics: String? = null

        val headerSize = if (major == 2) 6 else 10
        while (pos + headerSize <= tagBytes.size) {
            if (tagBytes[pos] == 0.toByte()) break
            val frameId: String
            val frameSize: Int
            var frameFlags = 0
            if (major == 2) {
                frameId = String(tagBytes, pos, 3, StandardCharsets.ISO_8859_1)
                frameSize = ((tagBytes[pos + 3].toInt() and 0xFF) shl 16) or
                    ((tagBytes[pos + 4].toInt() and 0xFF) shl 8) or
                    (tagBytes[pos + 5].toInt() and 0xFF)
                pos += 6
            } else {
                frameId = String(tagBytes, pos, 4, StandardCharsets.ISO_8859_1)
                frameSize = if (major == 4) decodeSynchsafe(tagBytes, pos + 4) else decodeUInt32BE(tagBytes, pos + 4)
                frameFlags = ((tagBytes[pos + 8].toInt() and 0xFF) shl 8) or (tagBytes[pos + 9].toInt() and 0xFF)
                pos += 10
            }
            if (frameSize <= 0 || pos + frameSize > tagBytes.size) break

            var payload = tagBytes.copyOfRange(pos, pos + frameSize)
            pos += frameSize

            if (major == 4 && (frameFlags and 0x0002) != 0) {
                payload = unsyncDecode(payload, payload.size)
            }
            if (major == 4 && (frameFlags and 0x0001) != 0 && payload.size >= 4) {
                payload = payload.copyOfRange(4, payload.size)
            }

            when (frameId) {
                "USLT", "ULT" -> {
                    decodeId3Uslt(payload)?.let { text ->
                        if (unsyncedLyrics.isNullOrBlank()) unsyncedLyrics = text
                    }
                }
                "SYLT" -> {
                    decodeId3Sylt(payload)?.let { lrc ->
                        if (syncedLyrics.isNullOrBlank()) syncedLyrics = lrc
                    }
                }
                "TXXX" -> {
                    decodeId3Txxx(payload)?.let { (desc, value) ->
                        val upper = desc.trim().uppercase(Locale.US)
                        when (upper) {
                            "SYNCEDLYRICS", "SYNCED_LYRICS", "LRC" ->
                                if (syncedLyrics.isNullOrBlank()) syncedLyrics = value
                            "LYRICS", "UNSYNCEDLYRICS", "UNSYNCED_LYRICS" ->
                                if (unsyncedLyrics.isNullOrBlank()) unsyncedLyrics = value
                            "ALBUMARTIST", "ALBUM ARTIST" -> map.putIfAbsent("ALBUMARTIST", value)
                            "COMPOSER" -> map.putIfAbsent("COMPOSER", value)
                        }
                    }
                }
                "TPE2" -> decodeId3Text(payload)?.let { map.putIfAbsent("ALBUMARTIST", it) }
                "TCOM" -> decodeId3Text(payload)?.let { map.putIfAbsent("COMPOSER", it) }
                "TCON" -> decodeId3Text(payload)?.let { map.putIfAbsent("GENRE", it) }
                "TRCK" -> decodeId3Text(payload)?.let { map.putIfAbsent("TRACK", it) }
                "TPOS" -> decodeId3Text(payload)?.let { map.putIfAbsent("DISC", it) }
                "TYER", "TDRC" -> decodeId3Text(payload)?.take(4)?.let { map.putIfAbsent("YEAR", it) }
                "TIT2" -> decodeId3Text(payload)?.let { map.putIfAbsent("TITLE", it) }
                "TPE1" -> decodeId3Text(payload)?.let { map.putIfAbsent("ARTIST", it) }
                "TALB" -> decodeId3Text(payload)?.let { map.putIfAbsent("ALBUM", it) }
            }
        }

        val bestLyrics = syncedLyrics?.takeIf { it.isNotBlank() } ?: unsyncedLyrics?.takeIf { it.isNotBlank() }
        return EmbeddedAudioTags(
            title = map["TITLE"]?.cleanTag(),
            artist = map["ARTIST"]?.cleanTag(),
            album = map["ALBUM"]?.cleanTag(),
            albumArtist = map["ALBUMARTIST"]?.cleanTag(),
            composer = map["COMPOSER"]?.cleanTag(),
            genre = map["GENRE"]?.cleanTag(),
            year = map["YEAR"]?.cleanTag(),
            trackNumber = map["TRACK"]?.cleanTag(),
            discNumber = map["DISC"]?.cleanTag(),
            lyrics = bestLyrics,
        )
    }

    private fun parseFlac(magic: ByteArray, magicLen: Int, stream: InputStream): EmbeddedAudioTags? {
        val header = ByteArray(4)
        var carryOffset = 4
        var isLast = false
        while (!isLast) {
            val read = readNextFromCarryOrStream(magic, magicLen, carryOffset, header, 4, stream)
            carryOffset = (carryOffset + read).coerceAtMost(magicLen)
            if (read < 4) break

            val first = header[0].toInt() and 0xFF
            isLast = (first and 0x80) != 0
            val blockType = first and 0x7F
            val blockSize = ((header[1].toInt() and 0xFF) shl 16) or
                ((header[2].toInt() and 0xFF) shl 8) or
                (header[3].toInt() and 0xFF)
            if (blockSize < 0 || blockSize > MAX_TAG_HEADER_BYTES) break

            if (blockType == 4) { // VORBIS_COMMENT
                val blockData = ByteArray(blockSize)
                val got = readNextFromCarryOrStream(magic, magicLen, carryOffset, blockData, blockSize, stream)
                return parseVorbisCommentBlock(blockData, got)
            } else {
                val skipped = skipFromCarryOrStream(magic, magicLen, carryOffset, blockSize.toLong(), stream)
                carryOffset = (carryOffset + skipped.toInt()).coerceAtMost(magicLen)
            }
        }
        return null
    }

    private fun parseOgg(magic: ByteArray, magicLen: Int, stream: InputStream): EmbeddedAudioTags? {
        val buffer = ByteArray(512 * 1024)
        System.arraycopy(magic, 0, buffer, 0, magicLen.coerceAtMost(buffer.size))
        val extra = readFullyUpTo(stream, buffer, magicLen, buffer.size - magicLen)
        val total = magicLen + extra

        // Look for OpusTags or \x03vorbis
        val opusSig = "OpusTags".toByteArray(StandardCharsets.US_ASCII)
        val vorbisSig = byteArrayOf(0x03, 'v'.code.toByte(), 'o'.code.toByte(), 'r'.code.toByte(), 'b'.code.toByte(), 'i'.code.toByte(), 's'.code.toByte())
        val opusIdx = indexOfBytes(buffer, total, opusSig)
        if (opusIdx >= 0) {
            val start = opusIdx + opusSig.size
            if (start < total) {
                return parseVorbisCommentBlock(buffer.copyOfRange(start, total), total - start)
            }
        }
        val vorbisIdx = indexOfBytes(buffer, total, vorbisSig)
        if (vorbisIdx >= 0) {
            val start = vorbisIdx + vorbisSig.size
            if (start < total) {
                return parseVorbisCommentBlock(buffer.copyOfRange(start, total), total - start)
            }
        }
        return null
    }

    private fun parseVorbisCommentBlock(data: ByteArray, len: Int): EmbeddedAudioTags {
        var pos = 0
        fun readIntLE(): Int {
            if (pos + 4 > len) return -1
            val v = (data[pos].toInt() and 0xFF) or
                ((data[pos + 1].toInt() and 0xFF) shl 8) or
                ((data[pos + 2].toInt() and 0xFF) shl 16) or
                ((data[pos + 3].toInt() and 0xFF) shl 24)
            pos += 4
            return v
        }

        val vendorLen = readIntLE()
        if (vendorLen < 0 || pos + vendorLen > len) return EmbeddedAudioTags()
        pos += vendorLen

        val count = readIntLE().coerceIn(0, 2000)
        val map = mutableMapOf<String, String>()
        var syncedLyrics: String? = null
        var unsyncedLyrics: String? = null

        repeat(count) {
            val entryLen = readIntLE()
            if (entryLen <= 0 || pos + entryLen > len) return@repeat
            val entry = String(data, pos, entryLen, StandardCharsets.UTF_8)
            pos += entryLen
            val eqIdx = entry.indexOf('=')
            if (eqIdx > 0) {
                val key = entry.substring(0, eqIdx).trim().uppercase(Locale.US)
                val value = entry.substring(eqIdx + 1).trim()
                if (value.isNotEmpty()) {
                    when (key) {
                        "SYNCEDLYRICS", "SYNCED_LYRICS", "LRC" ->
                            if (syncedLyrics == null) syncedLyrics = value
                        "LYRICS", "UNSYNCEDLYRICS", "UNSYNCED_LYRICS" ->
                            if (unsyncedLyrics == null) unsyncedLyrics = value
                        else -> map.putIfAbsent(key, value)
                    }
                }
            }
        }

        val bestLyrics = syncedLyrics ?: unsyncedLyrics
        return EmbeddedAudioTags(
            title = map["TITLE"]?.cleanTag(),
            artist = map["ARTIST"]?.cleanTag(),
            album = map["ALBUM"]?.cleanTag(),
            albumArtist = (map["ALBUMARTIST"] ?: map["ALBUM_ARTIST"] ?: map["ALBUM ARTIST"])?.cleanTag(),
            composer = map["COMPOSER"]?.cleanTag(),
            genre = map["GENRE"]?.cleanTag(),
            year = (map["DATE"] ?: map["YEAR"])?.take(4)?.cleanTag(),
            trackNumber = map["TRACKNUMBER"]?.cleanTag(),
            discNumber = map["DISCNUMBER"]?.cleanTag(),
            lyrics = bestLyrics,
        )
    }

    private fun parseMp4(magic: ByteArray, magicLen: Int, stream: InputStream): EmbeddedAudioTags? {
        // Read prefix + look for moov atom (streaming past mdat if needed, up to reasonable cap)
        val moovBytes = findMp4AtomPayload(magic, magicLen, stream, "moov") ?: return null
        val udtaBytes = findSubAtom(moovBytes, 0, moovBytes.size, "udta") ?: return null
        val metaBytes = findSubAtom(udtaBytes, 0, udtaBytes.size, "meta") ?: return null
        if (metaBytes.size <= 4) return null
        val ilstBytes = findSubAtom(metaBytes, 4, metaBytes.size, "ilst") ?: return null

        var lyrics: String? = null
        var albumArtist: String? = null
        var composer: String? = null
        var genre: String? = null
        var year: String? = null
        var trackNumber: String? = null
        var discNumber: String? = null
        var title: String? = null
        var artist: String? = null
        var album: String? = null

        var pos = 0
        while (pos + 8 <= ilstBytes.size) {
            val atomSize = decodeUInt32BE(ilstBytes, pos)
            if (atomSize < 8 || pos + atomSize > ilstBytes.size) break
            val atomTypeBytes = ilstBytes.copyOfRange(pos + 4, pos + 8)
            val dataPayload = findSubAtom(ilstBytes, pos + 8, pos + atomSize, "data")
            pos += atomSize
            if (dataPayload == null || dataPayload.size <= 8) continue
            val dataType = decodeUInt32BE(dataPayload, 0)
            val valueBytes = dataPayload.copyOfRange(8, dataPayload.size)

            when {
                matchesAtom(atomTypeBytes, 0xA9, 'l', 'y', 'r') -> {
                    if (dataType == 1) lyrics = String(valueBytes, StandardCharsets.UTF_8).cleanTag()
                }
                matchesAtom(atomTypeBytes, 'a'.code, 'A', 'R', 'T') -> {
                    if (dataType == 1) albumArtist = String(valueBytes, StandardCharsets.UTF_8).cleanTag()
                }
                matchesAtom(atomTypeBytes, 0xA9, 'w', 'r', 't') -> {
                    if (dataType == 1) composer = String(valueBytes, StandardCharsets.UTF_8).cleanTag()
                }
                matchesAtom(atomTypeBytes, 0xA9, 'g', 'e', 'n') -> {
                    if (dataType == 1) genre = String(valueBytes, StandardCharsets.UTF_8).cleanTag()
                }
                matchesAtom(atomTypeBytes, 0xA9, 'd', 'a', 'y') -> {
                    if (dataType == 1) year = String(valueBytes, StandardCharsets.UTF_8).take(4).cleanTag()
                }
                matchesAtom(atomTypeBytes, 0xA9, 'n', 'a', 'm') -> {
                    if (dataType == 1) title = String(valueBytes, StandardCharsets.UTF_8).cleanTag()
                }
                matchesAtom(atomTypeBytes, 0xA9, 'A', 'R', 'T') -> {
                    if (dataType == 1) artist = String(valueBytes, StandardCharsets.UTF_8).cleanTag()
                }
                matchesAtom(atomTypeBytes, 0xA9, 'a', 'l', 'b') -> {
                    if (dataType == 1) album = String(valueBytes, StandardCharsets.UTF_8).cleanTag()
                }
                matchesAtom(atomTypeBytes, 't'.code, 'r', 'k', 'n') && valueBytes.size >= 6 -> {
                    val track = ((valueBytes[2].toInt() and 0xFF) shl 8) or (valueBytes[3].toInt() and 0xFF)
                    val total = ((valueBytes[4].toInt() and 0xFF) shl 8) or (valueBytes[5].toInt() and 0xFF)
                    if (track > 0) trackNumber = if (total > 0) "$track/$total" else track.toString()
                }
                matchesAtom(atomTypeBytes, 'd'.code, 'i', 's', 'k') && valueBytes.size >= 6 -> {
                    val disc = ((valueBytes[2].toInt() and 0xFF) shl 8) or (valueBytes[3].toInt() and 0xFF)
                    val total = ((valueBytes[4].toInt() and 0xFF) shl 8) or (valueBytes[5].toInt() and 0xFF)
                    if (disc > 0) discNumber = if (total > 0) "$disc/$total" else disc.toString()
                }
            }
        }

        return EmbeddedAudioTags(
            title = title,
            artist = artist,
            album = album,
            albumArtist = albumArtist,
            composer = composer,
            genre = genre,
            year = year,
            trackNumber = trackNumber,
            discNumber = discNumber,
            lyrics = lyrics,
        )
    }

    private fun findMp4AtomPayload(
        magic: ByteArray,
        magicLen: Int,
        stream: InputStream,
        targetName: String,
    ): ByteArray? {
        var carryOffset = 0
        val header = ByteArray(8)
        var guardIterations = 0
        while (guardIterations++ < 64) {
            val read = readNextFromCarryOrStream(magic, magicLen, carryOffset, header, 8, stream)
            carryOffset = (carryOffset + read).coerceAtMost(magicLen)
            if (read < 8) return null

            val size32 = decodeUInt32BE(header, 0).toLong() and 0xFFFFFFFFL
            val name = String(header, 4, 4, StandardCharsets.ISO_8859_1)
            var headerBytes = 8L
            val fullSize: Long = if (size32 == 1L) {
                val ext = ByteArray(8)
                val extRead = readNextFromCarryOrStream(magic, magicLen, carryOffset, ext, 8, stream)
                carryOffset = (carryOffset + extRead).coerceAtMost(magicLen)
                if (extRead < 8) return null
                headerBytes = 16L
                ByteBuffer.wrap(ext).order(ByteOrder.BIG_ENDIAN).long
            } else {
                size32
            }

            if (fullSize < headerBytes) return null
            val payloadSize = fullSize - headerBytes
            if (name == targetName) {
                if (payloadSize > MAX_TAG_HEADER_BYTES * 2L) return null
                val out = ByteArray(payloadSize.toInt())
                val got = readNextFromCarryOrStream(magic, magicLen, carryOffset, out, out.size, stream)
                return if (got > 0) out.copyOf(got) else null
            }
            val skipped = skipFromCarryOrStream(magic, magicLen, carryOffset, payloadSize, stream)
            carryOffset = (carryOffset + skipped.toInt()).coerceAtMost(magicLen)
            if (skipped < payloadSize) return null
        }
        return null
    }

    private fun findSubAtom(buf: ByteArray, start: Int, end: Int, target: String): ByteArray? {
        var pos = start
        while (pos + 8 <= end) {
            val size = decodeUInt32BE(buf, pos)
            if (size < 8 || pos + size > end) break
            val name = String(buf, pos + 4, 4, StandardCharsets.ISO_8859_1)
            if (name == target) {
                return buf.copyOfRange(pos + 8, pos + size)
            }
            pos += size
        }
        return null
    }

    private fun matchesAtom(bytes: ByteArray, b0: Int, c1: Char, c2: Char, c3: Char): Boolean =
        bytes.size == 4 &&
            (bytes[0].toInt() and 0xFF) == b0 &&
            bytes[1].toInt().toChar() == c1 &&
            bytes[2].toInt().toChar() == c2 &&
            bytes[3].toInt().toChar() == c3

    private fun decodeId3Text(payload: ByteArray): String? {
        if (payload.isEmpty()) return null
        val enc = payload[0].toInt() and 0xFF
        val charset = charsetForEncoding(enc) ?: return null
        return String(payload, 1, payload.size - 1, charset)
            .replace("\u0000", ", ")
            .cleanTag()
    }

    private fun decodeId3Txxx(payload: ByteArray): Pair<String, String>? {
        if (payload.size < 2) return null
        val enc = payload[0].toInt() and 0xFF
        val charset = charsetForEncoding(enc) ?: return null
        val doubleNul = enc == 1 || enc == 2
        val split = findNullTerminator(payload, 1, doubleNul)
        if (split < 0) return null
        val desc = String(payload, 1, split - 1, charset).trim()
        val valStart = split + if (doubleNul) 2 else 1
        if (valStart >= payload.size) return null
        val value = String(payload, valStart, payload.size - valStart, charset).trim('\u0000', ' ')
        return desc to value
    }

    private fun decodeId3Uslt(payload: ByteArray): String? {
        if (payload.size < 5) return null
        val enc = payload[0].toInt() and 0xFF
        val charset = charsetForEncoding(enc) ?: return null
        val doubleNul = enc == 1 || enc == 2
        val textStart = if (payload.size >= 4) {
            val split = findNullTerminator(payload, 4, doubleNul)
            if (split >= 0) split + if (doubleNul) 2 else 1 else 4
        } else {
            return null
        }
        if (textStart >= payload.size) return null
        return String(payload, textStart, payload.size - textStart, charset)
            .trim('\u0000')
            .takeIf { it.isNotBlank() }
    }

    private fun decodeId3Sylt(payload: ByteArray): String? {
        if (payload.size < 7) return null
        val enc = payload[0].toInt() and 0xFF
        val charset = charsetForEncoding(enc) ?: return null
        val doubleNul = enc == 1 || enc == 2
        val timestampFormat = payload[4].toInt() and 0xFF
        val descEnd = findNullTerminator(payload, 6, doubleNul)
        if (descEnd < 0) return null
        var pos = descEnd + if (doubleNul) 2 else 1
        val entries = mutableListOf<Pair<Long, String>>()
        while (pos < payload.size) {
            val textEnd = findNullTerminator(payload, pos, doubleNul)
            if (textEnd < 0) break
            val lineText = String(payload, pos, textEnd - pos, charset)
                .replace("\r", "")
                .replace("\n", " ")
                .trim()
            pos = textEnd + if (doubleNul) 2 else 1
            if (pos + 4 > payload.size) break
            val ts = decodeUInt32BE(payload, pos).toLong() and 0xFFFFFFFFL
            pos += 4
            if (timestampFormat == 2) {
                entries += ts to lineText
            }
        }
        if (entries.isEmpty()) return null
        return entries.sortedBy { it.first }.joinToString("\n") { (ms, text) ->
            val min = ms / 60000L
            val sec = (ms % 60000L) / 1000L
            val cs = (ms % 1000L) / 10L
            String.format(Locale.US, "[%02d:%02d.%02d]%s", min, sec, cs, text)
        }
    }

    private fun charsetForEncoding(enc: Int): Charset? =
        when (enc) {
            0 -> StandardCharsets.ISO_8859_1
            1 -> StandardCharsets.UTF_16
            2 -> StandardCharsets.UTF_16BE
            3 -> StandardCharsets.UTF_8
            else -> null
        }

    private fun findNullTerminator(bytes: ByteArray, start: Int, doubleByte: Boolean): Int {
        if (!doubleByte) {
            for (i in start until bytes.size) {
                if (bytes[i] == 0.toByte()) return i
            }
            return -1
        }
        var i = start
        while (i + 1 < bytes.size) {
            if (bytes[i] == 0.toByte() && bytes[i + 1] == 0.toByte()) return i
            i += 2
        }
        return -1
    }

    private fun decodeSynchsafe(bytes: ByteArray, offset: Int): Int =
        ((bytes[offset].toInt() and 0x7F) shl 21) or
            ((bytes[offset + 1].toInt() and 0x7F) shl 14) or
            ((bytes[offset + 2].toInt() and 0x7F) shl 7) or
            (bytes[offset + 3].toInt() and 0x7F)

    private fun decodeUInt32BE(bytes: ByteArray, offset: Int): Int =
        ((bytes[offset].toInt() and 0xFF) shl 24) or
            ((bytes[offset + 1].toInt() and 0xFF) shl 16) or
            ((bytes[offset + 2].toInt() and 0xFF) shl 8) or
            (bytes[offset + 3].toInt() and 0xFF)

    private fun unsyncDecode(input: ByteArray, length: Int): ByteArray {
        val out = ByteArrayOutputStream(length)
        var i = 0
        while (i < length) {
            val b = input[i]
            out.write(b.toInt() and 0xFF)
            if (b == 0xFF.toByte() && i + 1 < length && input[i + 1] == 0x00.toByte()) {
                i += 2
            } else {
                i++
            }
        }
        return out.toByteArray()
    }

    private fun indexOfBytes(haystack: ByteArray, len: Int, needle: ByteArray): Int {
        outer@ for (i in 0..(len - needle.size)) {
            for (j in needle.indices) {
                if (haystack[i + j] != needle[j]) continue@outer
            }
            return i
        }
        return -1
    }

    private fun readFullyUpTo(stream: InputStream, dest: ByteArray, offset: Int, len: Int): Int {
        var total = 0
        while (total < len) {
            val r = stream.read(dest, offset + total, len - total)
            if (r <= 0) break
            total += r
        }
        return total
    }

    private fun readNextFromCarryOrStream(
        carry: ByteArray,
        carryLen: Int,
        carryOffset: Int,
        dest: ByteArray,
        len: Int,
        stream: InputStream,
    ): Int {
        var copied = 0
        if (carryOffset < carryLen) {
            val fromCarry = (carryLen - carryOffset).coerceAtMost(len)
            System.arraycopy(carry, carryOffset, dest, 0, fromCarry)
            copied += fromCarry
        }
        if (copied < len) {
            copied += readFullyUpTo(stream, dest, copied, len - copied)
        }
        return copied
    }

    private fun skipFromCarryOrStream(
        carry: ByteArray,
        carryLen: Int,
        carryOffset: Int,
        bytesToSkip: Long,
        stream: InputStream,
    ): Long {
        var remaining = bytesToSkip
        var skippedTotal = 0L
        if (carryOffset < carryLen) {
            val fromCarry = (carryLen - carryOffset).toLong().coerceAtMost(remaining)
            remaining -= fromCarry
            skippedTotal += fromCarry
        }
        while (remaining > 0L) {
            val s = stream.skip(remaining)
            if (s > 0L) {
                remaining -= s
                skippedTotal += s
            } else {
                if (stream.read() == -1) break
                remaining--
                skippedTotal++
            }
        }
        return skippedTotal
    }

    private fun String.cleanTag(): String? =
        trim().trim('\u0000').takeIf { it.isNotEmpty() && it != "<unknown>" }
}
