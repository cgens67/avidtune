package com.cgens67.avidtune.local

import android.app.RecoverableSecurityException
import android.content.ContentValues
import android.content.Context
import android.content.IntentSender
import android.media.MediaMetadataRetriever
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import coil.imageLoader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.charset.StandardCharsets
import java.util.Base64
import java.util.Locale

data class EditableAudioTags(
    val title: String = "",
    val artist: String = "",
    val album: String = "",
    val albumArtist: String = "",
    val composer: String = "",
    val genre: String = "",
    val year: String = "",
    val trackNumber: String = "",
    val discNumber: String = "",
    val lyrics: String = "",
    val coverArtAction: CoverArtAction = CoverArtAction.Keep,
)

sealed interface CoverArtAction {
    data object Keep : CoverArtAction
    data object Remove : CoverArtAction
    data class Replace(val bytes: ByteArray, val mimeType: String) : CoverArtAction {
        override fun equals(other: Any?): Boolean =
            other is Replace && mimeType == other.mimeType && bytes.contentEquals(other.bytes)

        override fun hashCode(): Int = 31 * bytes.contentHashCode() + mimeType.hashCode()
    }
}

sealed interface TagWriteResult {
    data object Success : TagWriteResult
    data class PermissionRequired(val intentSender: IntentSender) : TagWriteResult
    data class UnsupportedFormat(val formatLabel: String) : TagWriteResult
    data class Failure(val message: String) : TagWriteResult
}

object LocalAudioTagWriter {

    private const val MAX_EDITABLE_FILE_BYTES = 250L * 1024L * 1024L // 250 MB safety cap

    suspend fun loadEmbeddedArtwork(context: Context, uri: Uri): ByteArray? =
        withContext(Dispatchers.IO) {
            val cleanUri = stripArtworkVersion(uri)
            val retriever = MediaMetadataRetriever()
            try {
                val ready = if (cleanUri.scheme.equals("file", ignoreCase = true) && !cleanUri.path.isNullOrBlank()) {
                    runCatching { retriever.setDataSource(cleanUri.path) }.isSuccess
                } else {
                    runCatching { retriever.setDataSource(context, cleanUri) }.isSuccess ||
                        runCatching {
                            context.contentResolver.openAssetFileDescriptor(cleanUri, "r")?.use { afd ->
                                if (afd.declaredLength >= 0L) {
                                    retriever.setDataSource(afd.fileDescriptor, afd.startOffset, afd.declaredLength)
                                } else {
                                    retriever.setDataSource(afd.fileDescriptor)
                                }
                                true
                            } ?: false
                        }.getOrDefault(false)
                }
                if (ready) retriever.embeddedPicture else null
            } catch (e: Exception) {
                Timber.d(e, "Failed reading embedded cover art for $cleanUri")
                null
            } finally {
                runCatching { retriever.release() }
            }
        }

    suspend fun detectFormatLabel(context: Context, uri: Uri): String =
        withContext(Dispatchers.IO) {
            val cleanUri = stripArtworkVersion(uri)
            val header = ByteArray(12)
            val got = runCatching {
                openInputStream(context, cleanUri)?.use { it.read(header) } ?: 0
            }.getOrDefault(0)
            if (got >= 4) {
                when (detectContainer(header, got)) {
                    Container.MP3 -> "MP3"
                    Container.FLAC -> "FLAC"
                    Container.MP4 -> "M4A / MP4"
                    Container.OGG -> "OGG / Opus"
                    Container.UNSUPPORTED -> {
                        val mime = runCatching { context.contentResolver.getType(cleanUri) }.getOrNull().orEmpty()
                        LocalAudioTagReader.inferCodecFromMime(mime) ?: "Audio"
                    }
                }
            } else {
                "Audio"
            }
        }

    suspend fun writeTags(
        context: Context,
        uri: Uri,
        tags: EditableAudioTags,
    ): TagWriteResult = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        val cleanUri = stripArtworkVersion(uri)
        try {
            val originalBytes = readAllBytes(appContext, cleanUri)
                ?: return@withContext TagWriteResult.Failure("Unable to read audio file")
            if (originalBytes.size < 16) {
                return@withContext TagWriteResult.Failure("Audio file is empty or corrupted")
            }

            val container = detectContainer(originalBytes, originalBytes.size.coerceAtMost(16))
            val updatedBytes = when (container) {
                Container.MP3 -> writeMp3Id3v23(originalBytes, tags)
                Container.FLAC -> writeFlacTags(originalBytes, tags)
                Container.MP4 -> writeMp4Tags(originalBytes, tags)
                Container.OGG -> writeOggTags(originalBytes, tags)
                Container.UNSUPPORTED -> {
                    val mime = runCatching { appContext.contentResolver.getType(cleanUri) }.getOrNull().orEmpty()
                    val label = LocalAudioTagReader.inferCodecFromMime(mime) ?: "Unknown"
                    return@withContext TagWriteResult.UnsupportedFormat(label)
                }
            }

            // Write back via direct file or Scoped Storage ContentResolver.
            val writeOutcome = writeAllBytes(appContext, cleanUri, updatedBytes)
            if (writeOutcome !is TagWriteResult.Success) {
                return@withContext writeOutcome
            }

            // Update MediaStore row metadata where supported & trigger rescan.
            updateMediaStoreAndRescan(appContext, cleanUri, tags)

            // Evict Coil memory/disk cache & extracted color palette cache so updated cover art shows immediately.
            evictArtworkCaches(appContext, cleanUri)

            TagWriteResult.Success
        } catch (e: SecurityException) {
            val sender = extractPermissionSender(appContext, cleanUri, e)
            if (sender != null) {
                TagWriteResult.PermissionRequired(sender)
            } else {
                TagWriteResult.Failure(e.message ?: "Write permission denied")
            }
        } catch (e: Exception) {
            Timber.e(e, "Failed writing audio tags for $cleanUri")
            TagWriteResult.Failure(e.message ?: "Failed writing metadata tags")
        }
    }

    private enum class Container {
        MP3, FLAC, MP4, OGG, UNSUPPORTED
    }

    private fun detectContainer(buf: ByteArray, len: Int): Container {
        if (len >= 3 && buf[0] == 'I'.code.toByte() && buf[1] == 'D'.code.toByte() && buf[2] == '3'.code.toByte()) {
            return Container.MP3
        }
        if (len >= 2 && (buf[0].toInt() and 0xFF) == 0xFF && (buf[1].toInt() and 0xE0) == 0xE0) {
            // Raw MP3 frame sync without existing ID3v2 header
            return Container.MP3
        }
        if (len >= 4 && buf[0] == 'f'.code.toByte() && buf[1] == 'L'.code.toByte() && buf[2] == 'a'.code.toByte() && buf[3] == 'C'.code.toByte()) {
            return Container.FLAC
        }
        if (len >= 8 && buf[4] == 'f'.code.toByte() && buf[5] == 't'.code.toByte() && buf[6] == 'y'.code.toByte() && buf[7] == 'p'.code.toByte()) {
            return Container.MP4
        }
        if (len >= 4 && buf[0] == 'O'.code.toByte() && buf[1] == 'g'.code.toByte() && buf[2] == 'g'.code.toByte() && buf[3] == 'S'.code.toByte()) {
            return Container.OGG
        }
        return Container.UNSUPPORTED
    }

    // -------------------------------------------------------------------------
    // MP3 / ID3v2.3 Writer (preserves unknown frames + audio frames verbatim)
    // -------------------------------------------------------------------------

    private val MANAGED_ID3_FRAMES = setOf(
        "TIT2", "TPE1", "TALB", "TPE2", "TCOM", "TCON", "TYER", "TDRC",
        "TRCK", "TPOS", "USLT", "ULT",
    )

    private fun writeMp3Id3v23(data: ByteArray, tags: EditableAudioTags): ByteArray {
        val preservedFrames = ByteArrayOutputStream()
        var existingApic: ByteArray? = null
        var audioOffset = 0

        if (data.size >= 10 &&
            data[0] == 'I'.code.toByte() && data[1] == 'D'.code.toByte() && data[2] == '3'.code.toByte()
        ) {
            val major = data[3].toInt() and 0xFF
            val flags = data[5].toInt() and 0xFF
            val tagSize = decodeSynchsafe(data, 6)
            val tagEnd = (10 + tagSize).coerceAtMost(data.size)
            audioOffset = tagEnd

            if (major in 3..4 && (flags and 0x80) == 0) {
                var pos = 10
                if ((flags and 0x40) != 0 && pos + 4 <= tagEnd) {
                    val extSize = if (major == 4) decodeSynchsafe(data, pos) else 4 + decodeUInt32BE(data, pos)
                    if (extSize in 4..(tagEnd - pos)) pos += extSize
                }
                while (pos + 10 <= tagEnd) {
                    if (data[pos] == 0.toByte()) break
                    val frameId = String(data, pos, 4, StandardCharsets.ISO_8859_1)
                    val frameSize = if (major == 4) decodeSynchsafe(data, pos + 4) else decodeUInt32BE(data, pos + 4)
                    val frameFlags = data.copyOfRange(pos + 8, pos + 10)
                    pos += 10
                    if (frameSize <= 0 || pos + frameSize > tagEnd) break
                    val payload = data.copyOfRange(pos, pos + frameSize)
                    pos += frameSize

                    if (frameId == "APIC") {
                        if (tags.coverArtAction is CoverArtAction.Keep && existingApic == null) {
                            existingApic = buildId3Frame("APIC", payload, frameFlags)
                        }
                        continue
                    }
                    if (frameId in MANAGED_ID3_FRAMES) continue
                    // Preserve unknown frames (TXXX, COMM, WXXX, etc.) cleanly.
                    if (frameId.all { it in 'A'..'Z' || it in '0'..'9' }) {
                        // Drop TXXX ALBUMARTIST/COMPOSER duplicates so edited values win.
                        if (frameId == "TXXX") {
                            val rawText = runCatching {
                                String(payload, 1, (payload.size - 1).coerceAtLeast(0), StandardCharsets.ISO_8859_1)
                            }.getOrDefault("").uppercase(Locale.US)
                            if (rawText.startsWith("ALBUMARTIST") || rawText.startsWith("ALBUM ARTIST")) continue
                        }
                        preservedFrames.write(buildId3Frame(frameId, payload, frameFlags))
                    }
                }
            }
        }

        val body = ByteArrayOutputStream()
        fun addText(id: String, value: String) {
            val trimmed = value.trim()
            if (trimmed.isNotEmpty()) {
                body.write(buildId3TextFrame(id, trimmed))
            }
        }
        addText("TIT2", tags.title)
        addText("TPE1", tags.artist)
        addText("TALB", tags.album)
        addText("TPE2", tags.albumArtist)
        addText("TCOM", tags.composer)
        addText("TCON", tags.genre)
        addText("TYER", tags.year.take(4))
        addText("TRCK", tags.trackNumber)
        addText("TPOS", tags.discNumber)
        if (tags.lyrics.isNotBlank()) {
            body.write(buildId3UsltFrame(tags.lyrics.trim()))
        }
        when (val art = tags.coverArtAction) {
            CoverArtAction.Keep -> existingApic?.let { body.write(it) }
            CoverArtAction.Remove -> Unit
            is CoverArtAction.Replace -> body.write(buildId3ApicFrame(art.bytes, art.mimeType))
        }
        body.write(preservedFrames.toByteArray())

        // Add small padding so future edits stay fast.
        val bodyBytes = body.toByteArray()
        val paddingSize = 1024
        val totalTagSize = bodyBytes.size + paddingSize

        val out = ByteArrayOutputStream(10 + totalTagSize + (data.size - audioOffset))
        out.write(byteArrayOf('I'.code.toByte(), 'D'.code.toByte(), '3'.code.toByte(), 3, 0, 0))
        out.write(encodeSynchsafe(totalTagSize))
        out.write(bodyBytes)
        out.write(ByteArray(paddingSize))
        out.write(data, audioOffset, data.size - audioOffset)
        return out.toByteArray()
    }

    private fun buildId3Frame(id: String, payload: ByteArray, flags: ByteArray = byteArrayOf(0, 0)): ByteArray {
        val out = ByteArrayOutputStream(10 + payload.size)
        out.write(id.toByteArray(StandardCharsets.ISO_8859_1), 0, 4)
        out.write(encodeUInt32BE(payload.size))
        out.write(flags, 0, 2)
        out.write(payload)
        return out.toByteArray()
    }

    private fun buildId3TextFrame(id: String, text: String): ByteArray {
        val encoded = text.toByteArray(StandardCharsets.UTF_16)
        val payload = ByteArray(1 + encoded.size)
        payload[0] = 0x01 // UTF-16 with BOM (best compatibility in ID3v2.3)
        System.arraycopy(encoded, 0, payload, 1, encoded.size)
        return buildId3Frame(id, payload)
    }

    private fun buildId3UsltFrame(lyrics: String): ByteArray {
        val bomDesc = byteArrayOf(0xFF.toByte(), 0xFE.toByte(), 0x00, 0x00) // empty desc in UTF-16LE
        val encoded = lyrics.toByteArray(StandardCharsets.UTF_16)
        val out = ByteArrayOutputStream(4 + bomDesc.size + encoded.size)
        out.write(0x01) // UTF-16
        out.write("eng".toByteArray(StandardCharsets.ISO_8859_1))
        out.write(bomDesc)
        out.write(encoded)
        return buildId3Frame("USLT", out.toByteArray())
    }

    private fun buildId3ApicFrame(imageBytes: ByteArray, mimeType: String): ByteArray {
        val safeMime = mimeType.ifBlank { "image/jpeg" }.toByteArray(StandardCharsets.ISO_8859_1)
        val out = ByteArrayOutputStream(safeMime.size + imageBytes.size + 4)
        out.write(0x00) // ISO-8859-1 for MIME + empty description
        out.write(safeMime)
        out.write(0x00) // MIME terminator
        out.write(0x03) // Picture type: Front cover
        out.write(0x00) // Empty description terminator
        out.write(imageBytes)
        return buildId3Frame("APIC", out.toByteArray())
    }

    // -------------------------------------------------------------------------
    // FLAC Writer (rebuilds VORBIS_COMMENT + PICTURE while keeping audio frames)
    // -------------------------------------------------------------------------

    private val MANAGED_VORBIS_KEYS = setOf(
        "TITLE", "ARTIST", "ALBUM", "ALBUMARTIST", "ALBUM_ARTIST", "ALBUM ARTIST",
        "COMPOSER", "GENRE", "DATE", "YEAR", "TRACKNUMBER", "DISCNUMBER",
        "LYRICS", "UNSYNCEDLYRICS", "UNSYNCED_LYRICS", "SYNCEDLYRICS", "SYNCED_LYRICS", "LRC",
    )

    private fun writeFlacTags(data: ByteArray, tags: EditableAudioTags): ByteArray {
        if (data.size < 8) return data
        var pos = 4
        var isLast = false
        val preservedBlocks = mutableListOf<Pair<Int, ByteArray>>()
        var existingComments = mutableListOf<String>()
        var existingPicture: ByteArray? = null

        while (!isLast && pos + 4 <= data.size) {
            val first = data[pos].toInt() and 0xFF
            isLast = (first and 0x80) != 0
            val blockType = first and 0x7F
            val blockSize = ((data[pos + 1].toInt() and 0xFF) shl 16) or
                ((data[pos + 2].toInt() and 0xFF) shl 8) or
                (data[pos + 3].toInt() and 0xFF)
            pos += 4
            if (pos + blockSize > data.size) break
            val blockData = data.copyOfRange(pos, pos + blockSize)
            pos += blockSize

            when (blockType) {
                4 -> existingComments = extractVorbisComments(blockData)
                6 -> if (tags.coverArtAction is CoverArtAction.Keep && existingPicture == null) {
                    existingPicture = blockData
                }
                1 -> Unit // drop old PADDING, we'll add clean padding block
                else -> preservedBlocks += blockType to blockData
            }
        }
        val audioOffset = pos

        val newCommentBlock = buildVorbisCommentBlock(existingComments, tags, includePictureBase64 = false)
        val outputBlocks = mutableListOf<Pair<Int, ByteArray>>()
        outputBlocks.addAll(preservedBlocks)
        outputBlocks += 4 to newCommentBlock
        when (val art = tags.coverArtAction) {
            CoverArtAction.Keep -> existingPicture?.let { outputBlocks += 6 to it }
            CoverArtAction.Remove -> Unit
            is CoverArtAction.Replace -> outputBlocks += 6 to buildFlacPictureBlock(art.bytes, art.mimeType)
        }
        outputBlocks += 1 to ByteArray(1024) // PADDING block

        val out = ByteArrayOutputStream(data.size + 4096)
        out.write(byteArrayOf('f'.code.toByte(), 'L'.code.toByte(), 'a'.code.toByte(), 'C'.code.toByte()))
        outputBlocks.forEachIndexed { idx, (type, payload) ->
            val lastFlag = if (idx == outputBlocks.lastIndex) 0x80 else 0x00
            out.write(lastFlag or (type and 0x7F))
            out.write((payload.size shr 16) and 0xFF)
            out.write((payload.size shr 8) and 0xFF)
            out.write(payload.size and 0xFF)
            out.write(payload)
        }
        out.write(data, audioOffset, data.size - audioOffset)
        return out.toByteArray()
    }

    private fun extractVorbisComments(block: ByteArray): MutableList<String> {
        var pos = 0
        fun readIntLE(): Int {
            if (pos + 4 > block.size) return -1
            val v = (block[pos].toInt() and 0xFF) or
                ((block[pos + 1].toInt() and 0xFF) shl 8) or
                ((block[pos + 2].toInt() and 0xFF) shl 16) or
                ((block[pos + 3].toInt() and 0xFF) shl 24)
            pos += 4
            return v
        }
        val vendorLen = readIntLE()
        if (vendorLen < 0 || pos + vendorLen > block.size) return mutableListOf()
        pos += vendorLen
        val count = readIntLE().coerceIn(0, 2000)
        val out = mutableListOf<String>()
        repeat(count) {
            val len = readIntLE()
            if (len <= 0 || pos + len > block.size) return@repeat
            out += String(block, pos, len, StandardCharsets.UTF_8)
            pos += len
        }
        return out
    }

    private fun buildVorbisCommentBlock(
        existingComments: List<String>,
        tags: EditableAudioTags,
        includePictureBase64: Boolean,
    ): ByteArray {
        val entries = mutableListOf<String>()
        for (raw in existingComments) {
            val key = raw.substringBefore('=').trim().uppercase(Locale.US)
            if (key in MANAGED_VORBIS_KEYS) continue
            if (key == "METADATA_BLOCK_PICTURE" && tags.coverArtAction !is CoverArtAction.Keep) continue
            entries += raw
        }
        fun add(key: String, value: String) {
            val v = value.trim()
            if (v.isNotEmpty()) entries += "$key=$v"
        }
        add("TITLE", tags.title)
        add("ARTIST", tags.artist)
        add("ALBUM", tags.album)
        add("ALBUMARTIST", tags.albumArtist)
        add("COMPOSER", tags.composer)
        add("GENRE", tags.genre)
        add("DATE", tags.year.take(4))
        add("TRACKNUMBER", tags.trackNumber)
        add("DISCNUMBER", tags.discNumber)
        if (tags.lyrics.isNotBlank()) add("LYRICS", tags.lyrics.trim())
        if (includePictureBase64 && tags.coverArtAction is CoverArtAction.Replace) {
            val picBlock = buildFlacPictureBlock(tags.coverArtAction.bytes, tags.coverArtAction.mimeType)
            val b64 = Base64.getEncoder().encodeToString(picBlock)
            entries += "METADATA_BLOCK_PICTURE=$b64"
        }

        val vendor = "AvidTune".toByteArray(StandardCharsets.UTF_8)
        val out = ByteArrayOutputStream()
        writeIntLE(out, vendor.size)
        out.write(vendor)
        writeIntLE(out, entries.size)
        for (e in entries) {
            val b = e.toByteArray(StandardCharsets.UTF_8)
            writeIntLE(out, b.size)
            out.write(b)
        }
        return out.toByteArray()
    }

    private fun buildFlacPictureBlock(imageBytes: ByteArray, mimeType: String): ByteArray {
        val mime = mimeType.ifBlank { "image/jpeg" }.toByteArray(StandardCharsets.US_ASCII)
        val out = ByteArrayOutputStream(32 + mime.size + imageBytes.size)
        out.write(encodeUInt32BE(3)) // Front cover
        out.write(encodeUInt32BE(mime.size))
        out.write(mime)
        out.write(encodeUInt32BE(0)) // Description length
        out.write(encodeUInt32BE(0)) // Width
        out.write(encodeUInt32BE(0)) // Height
        out.write(encodeUInt32BE(0)) // Color depth
        out.write(encodeUInt32BE(0)) // Colors used
        out.write(encodeUInt32BE(imageBytes.size))
        out.write(imageBytes)
        return out.toByteArray()
    }

    // -------------------------------------------------------------------------
    // M4A / MP4 Writer (updates moov/udta/meta/ilst + shifts stco/co64 offsets)
    // -------------------------------------------------------------------------

    private data class Mp4Atom(val type: String, val start: Int, val headerSize: Int, val size: Int)

    private fun writeMp4Tags(data: ByteArray, tags: EditableAudioTags): ByteArray {
        val topAtoms = parseMp4Atoms(data, 0, data.size)
        val moovAtom = topAtoms.firstOrNull { it.type == "moov" } ?: return data
        val mdatAtom = topAtoms.firstOrNull { it.type == "mdat" }
        val moovBeforeMdat = mdatAtom != null && moovAtom.start < mdatAtom.start

        val moovPayload = data.copyOfRange(moovAtom.start + moovAtom.headerSize, moovAtom.start + moovAtom.size)
        val moovChildren = parseMp4Atoms(moovPayload, 0, moovPayload.size)
        val existingUdta = moovChildren.firstOrNull { it.type == "udta" }
        var existingCovr: ByteArray? = null

        val keptIlstAtoms = ByteArrayOutputStream()
        val keptMetaChildren = ByteArrayOutputStream()
        val keptUdtaChildren = ByteArrayOutputStream()

        if (existingUdta != null) {
            val udtaPayload = moovPayload.copyOfRange(existingUdta.start + existingUdta.headerSize, existingUdta.start + existingUdta.size)
            val udtaChildren = parseMp4Atoms(udtaPayload, 0, udtaPayload.size)
            for (c in udtaChildren) {
                if (c.type == "meta" && c.size > c.headerSize + 4) {
                    val metaPayload = udtaPayload.copyOfRange(c.start + c.headerSize + 4, c.start + c.size)
                    val metaChildren = parseMp4Atoms(metaPayload, 0, metaPayload.size)
                    for (mc in metaChildren) {
                        if (mc.type == "ilst") {
                            val ilstPayload = metaPayload.copyOfRange(mc.start + mc.headerSize, mc.start + mc.size)
                            var p = 0
                            while (p + 8 <= ilstPayload.size) {
                                val sz = decodeUInt32BE(ilstPayload, p)
                                if (sz < 8 || p + sz > ilstPayload.size) break
                                val rawAtom = ilstPayload.copyOfRange(p, p + sz)
                                val t = ilstPayload.copyOfRange(p + 4, p + 8)
                                p += sz
                                if (isAtom(t, 'c'.code, 'o', 'v', 'r')) {
                                    if (tags.coverArtAction is CoverArtAction.Keep && existingCovr == null) {
                                        existingCovr = rawAtom
                                    }
                                    continue
                                }
                                if (isManagedMp4Atom(t)) continue
                                keptIlstAtoms.write(rawAtom)
                            }
                        } else if (mc.type != "hdlr") {
                            keptMetaChildren.write(metaPayload, mc.start, mc.size)
                        }
                    }
                } else {
                    keptUdtaChildren.write(udtaPayload, c.start, c.size)
                }
            }
        }

        val ilstBody = ByteArrayOutputStream()
        fun addTextAtom(b0: Int, c1: Char, c2: Char, c3: Char, value: String) {
            val v = value.trim()
            if (v.isNotEmpty()) {
                ilstBody.write(buildMp4TextAtom(b0, c1, c2, c3, v))
            }
        }
        addTextAtom(0xA9, 'n', 'a', 'm', tags.title)
        addTextAtom(0xA9, 'A', 'R', 'T', tags.artist)
        addTextAtom(0xA9, 'a', 'l', 'b', tags.album)
        addTextAtom('a'.code, 'A', 'R', 'T', tags.albumArtist)
        addTextAtom(0xA9, 'w', 'r', 't', tags.composer)
        addTextAtom(0xA9, 'g', 'e', 'n', tags.genre)
        addTextAtom(0xA9, 'd', 'a', 'y', tags.year.take(4))
        addTextAtom(0xA9, 'l', 'y', 'r', tags.lyrics)
        parseTrackPair(tags.trackNumber)?.let { (num, total) ->
            ilstBody.write(buildMp4PairAtom("trkn", num, total))
        }
        parseTrackPair(tags.discNumber)?.let { (num, total) ->
            ilstBody.write(buildMp4PairAtom("disk", num, total))
        }
        when (val art = tags.coverArtAction) {
            CoverArtAction.Keep -> existingCovr?.let { ilstBody.write(it) }
            CoverArtAction.Remove -> Unit
            is CoverArtAction.Replace -> ilstBody.write(buildMp4CovrAtom(art.bytes, art.mimeType))
        }
        ilstBody.write(keptIlstAtoms.toByteArray())

        val hdlrAtom = buildMp4Box("hdlr", byteArrayOf(
            0, 0, 0, 0, // version/flags
            0, 0, 0, 0, // pre_defined
            'm'.code.toByte(), 'd'.code.toByte(), 'i'.code.toByte(), 'r'.code.toByte(),
            'a'.code.toByte(), 'p'.code.toByte(), 'p'.code.toByte(), 'l'.code.toByte(),
            0, 0, 0, 0, 0, 0, 0, 0, 0, // reserved + empty name
        ))
        val metaContent = ByteArrayOutputStream()
        metaContent.write(byteArrayOf(0, 0, 0, 0)) // version/flags
        metaContent.write(hdlrAtom)
        metaContent.write(keptMetaChildren.toByteArray())
        metaContent.write(buildMp4Box("ilst", ilstBody.toByteArray()))
        val metaAtom = buildMp4Box("meta", metaContent.toByteArray())

        val udtaContent = ByteArrayOutputStream()
        udtaContent.write(keptUdtaChildren.toByteArray())
        udtaContent.write(metaAtom)
        val newUdtaAtom = buildMp4Box("udta", udtaContent.toByteArray())

        val newMoovContent = ByteArrayOutputStream()
        for (c in moovChildren) {
            if (c.type != "udta") {
                newMoovContent.write(moovPayload, c.start, c.size)
            }
        }
        newMoovContent.write(newUdtaAtom)
        var newMoovBytes = buildMp4Box("moov", newMoovContent.toByteArray())

        // If moov precedes mdat, shift every stco / co64 chunk offset inside moov by the size delta!
        if (moovBeforeMdat) {
            val delta = newMoovBytes.size - moovAtom.size
            if (delta != 0) {
                newMoovBytes = newMoovBytes.copyOf()
                patchMp4ChunkOffsets(newMoovBytes, 8, newMoovBytes.size, delta.toLong())
            }
        }

        val out = ByteArrayOutputStream(data.size + (newMoovBytes.size - moovAtom.size).coerceAtLeast(0))
        out.write(data, 0, moovAtom.start)
        out.write(newMoovBytes)
        out.write(data, moovAtom.start + moovAtom.size, data.size - (moovAtom.start + moovAtom.size))
        return out.toByteArray()
    }

    private fun parseMp4Atoms(buf: ByteArray, start: Int, end: Int): List<Mp4Atom> {
        val result = mutableListOf<Mp4Atom>()
        var pos = start
        while (pos + 8 <= end) {
            val size32 = decodeUInt32BE(buf, pos).toLong() and 0xFFFFFFFFL
            val type = String(buf, pos + 4, 4, StandardCharsets.ISO_8859_1)
            val headerSize: Int
            val totalSize: Long
            if (size32 == 1L && pos + 16 <= end) {
                headerSize = 16
                totalSize = ByteBuffer.wrap(buf, pos + 8, 8).order(ByteOrder.BIG_ENDIAN).long
            } else if (size32 == 0L) {
                headerSize = 8
                totalSize = (end - pos).toLong()
            } else {
                headerSize = 8
                totalSize = size32
            }
            if (totalSize < headerSize || pos + totalSize > end) break
            result += Mp4Atom(type, pos, headerSize, totalSize.toInt())
            pos += totalSize.toInt()
        }
        return result
    }

    private fun patchMp4ChunkOffsets(buf: ByteArray, start: Int, end: Int, delta: Long) {
        val containers = setOf("moov", "trak", "mdia", "minf", "stbl", "edts", "dinf")
        var pos = start
        while (pos + 8 <= end) {
            val size = decodeUInt32BE(buf, pos)
            if (size < 8 || pos + size > end) break
            val type = String(buf, pos + 4, 4, StandardCharsets.ISO_8859_1)
            val payloadStart = pos + 8
            val payloadEnd = pos + size
            when (type) {
                "stco" -> if (payloadStart + 8 <= payloadEnd) {
                    val count = decodeUInt32BE(buf, payloadStart + 4)
                    var ep = payloadStart + 8
                    repeat(count) {
                        if (ep + 4 <= payloadEnd) {
                            val oldVal = decodeUInt32BE(buf, ep).toLong() and 0xFFFFFFFFL
                            val newVal = (oldVal + delta).coerceIn(0L, 0xFFFFFFFFL)
                            writeUInt32BE(buf, ep, newVal.toInt())
                        }
                        ep += 4
                    }
                }
                "co64" -> if (payloadStart + 8 <= payloadEnd) {
                    val count = decodeUInt32BE(buf, payloadStart + 4)
                    val bb = ByteBuffer.wrap(buf).order(ByteOrder.BIG_ENDIAN)
                    var ep = payloadStart + 8
                    repeat(count) {
                        if (ep + 8 <= payloadEnd) {
                            val oldVal = bb.getLong(ep)
                            bb.putLong(ep, (oldVal + delta).coerceAtLeast(0L))
                        }
                        ep += 8
                    }
                }
                in containers -> patchMp4ChunkOffsets(buf, payloadStart, payloadEnd, delta)
            }
            pos += size
        }
    }

    private fun isManagedMp4Atom(t: ByteArray): Boolean =
        isAtom(t, 0xA9, 'n', 'a', 'm') ||
            isAtom(t, 0xA9, 'A', 'R', 'T') ||
            isAtom(t, 0xA9, 'a', 'l', 'b') ||
            isAtom(t, 'a'.code, 'A', 'R', 'T') ||
            isAtom(t, 0xA9, 'w', 'r', 't') ||
            isAtom(t, 0xA9, 'g', 'e', 'n') ||
            isAtom(t, 0xA9, 'd', 'a', 'y') ||
            isAtom(t, 0xA9, 'l', 'y', 'r') ||
            isAtom(t, 't'.code, 'r', 'k', 'n') ||
            isAtom(t, 'd'.code, 'i', 's', 'k')

    private fun isAtom(b: ByteArray, b0: Int, c1: Char, c2: Char, c3: Char): Boolean =
        b.size == 4 &&
            (b[0].toInt() and 0xFF) == b0 &&
            b[1].toInt().toChar() == c1 &&
            b[2].toInt().toChar() == c2 &&
            b[3].toInt().toChar() == c3

    private fun buildMp4Box(type: String, payload: ByteArray): ByteArray =
        buildMp4BoxBytes(type.toByteArray(StandardCharsets.ISO_8859_1), payload)

    private fun buildMp4BoxBytes(typeBytes: ByteArray, payload: ByteArray): ByteArray {
        val out = ByteArrayOutputStream(8 + payload.size)
        out.write(encodeUInt32BE(8 + payload.size))
        out.write(typeBytes, 0, 4)
        out.write(payload)
        return out.toByteArray()
    }

    private fun buildMp4TextAtom(b0: Int, c1: Char, c2: Char, c3: Char, value: String): ByteArray {
        val utf8 = value.toByteArray(StandardCharsets.UTF_8)
        val dataPayload = ByteArrayOutputStream(8 + utf8.size)
        dataPayload.write(encodeUInt32BE(1)) // UTF-8
        dataPayload.write(encodeUInt32BE(0)) // locale
        dataPayload.write(utf8)
        val dataBox = buildMp4Box("data", dataPayload.toByteArray())
        return buildMp4BoxBytes(byteArrayOf(b0.toByte(), c1.code.toByte(), c2.code.toByte(), c3.code.toByte()), dataBox)
    }

    private fun buildMp4PairAtom(type: String, num: Int, total: Int): ByteArray {
        val value = byteArrayOf(
            0, 0,
            ((num shr 8) and 0xFF).toByte(), (num and 0xFF).toByte(),
            ((total shr 8) and 0xFF).toByte(), (total and 0xFF).toByte(),
            0, 0,
        )
        val dataPayload = ByteArrayOutputStream(16)
        dataPayload.write(encodeUInt32BE(0)) // implicit binary
        dataPayload.write(encodeUInt32BE(0))
        dataPayload.write(value)
        return buildMp4Box(type, buildMp4Box("data", dataPayload.toByteArray()))
    }

    private fun buildMp4CovrAtom(bytes: ByteArray, mimeType: String): ByteArray {
        val typeIndicator = if (mimeType.contains("png", ignoreCase = true)) 14 else 13 // PNG=14, JPEG=13
        val dataPayload = ByteArrayOutputStream(8 + bytes.size)
        dataPayload.write(encodeUInt32BE(typeIndicator))
        dataPayload.write(encodeUInt32BE(0))
        dataPayload.write(bytes)
        return buildMp4Box("covr", buildMp4Box("data", dataPayload.toByteArray()))
    }

    private fun parseTrackPair(raw: String): Pair<Int, Int>? {
        val cleaned = raw.trim()
        if (cleaned.isEmpty()) return null
        val parts = cleaned.split('/')
        val num = parts[0].trim().toIntOrNull()?.takeIf { it > 0 } ?: return null
        val total = parts.getOrNull(1)?.trim()?.toIntOrNull()?.coerceAtLeast(0) ?: 0
        return num to total
    }

    // -------------------------------------------------------------------------
    // OGG (Vorbis / Opus) Writer (updates comment packet + CRC-32 page checksums)
    // -------------------------------------------------------------------------

    private fun writeOggTags(data: ByteArray, tags: EditableAudioTags): ByteArray {
        // Parse Ogg page 0 (BOS header) and page(s) containing the comment packet (packet index 1).
        val page0 = readOggPage(data, 0) ?: return data
        val page1 = readOggPage(data, page0.nextOffset) ?: return data

        // Gather all pages belonging to the comment header packet (continues while last segment == 255).
        var commentEndPage = page1
        val commentPacketBuf = ByteArrayOutputStream()
        commentPacketBuf.write(data, commentEndPage.bodyStart, commentEndPage.bodyLength)
        while (commentEndPage.lastSegment == 255 && commentEndPage.nextOffset < data.size) {
            val next = readOggPage(data, commentEndPage.nextOffset) ?: break
            commentPacketBuf.write(data, next.bodyStart, next.bodyLength)
            commentEndPage = next
        }

        val packet = commentPacketBuf.toByteArray()
        val opusSig = "OpusTags".toByteArray(StandardCharsets.US_ASCII)
        val vorbisSig = byteArrayOf(0x03, 'v'.code.toByte(), 'o'.code.toByte(), 'r'.code.toByte(), 'b'.code.toByte(), 'i'.code.toByte(), 's'.code.toByte())

        val headerSig: ByteArray
        val existingBlockStart: Int
        when {
            packet.size >= opusSig.size && packet.copyOfRange(0, opusSig.size).contentEquals(opusSig) -> {
                headerSig = opusSig
                existingBlockStart = opusSig.size
            }
            packet.size >= vorbisSig.size && packet.copyOfRange(0, vorbisSig.size).contentEquals(vorbisSig) -> {
                headerSig = vorbisSig
                existingBlockStart = vorbisSig.size
            }
            else -> return data
        }

        val existingComments = extractVorbisComments(packet.copyOfRange(existingBlockStart, packet.size))
        val newBlock = buildVorbisCommentBlock(existingComments, tags, includePictureBase64 = true)
        val newPacketOut = ByteArrayOutputStream(headerSig.size + newBlock.size + 1)
        newPacketOut.write(headerSig)
        newPacketOut.write(newBlock)
        if (headerSig.contentEquals(vorbisSig)) {
            newPacketOut.write(0x01) // Vorbis framing bit
        }
        val newPacketBytes = newPacketOut.toByteArray()

        // Serialize new comment packet across one or more Ogg pages with proper lacing & CRC-32.
        val out = ByteArrayOutputStream(data.size + newPacketBytes.size)
        out.write(data, 0, page0.nextOffset)

        var seq = page1.pageSequence
        var pktPos = 0
        var isContinued = false
        val maxPageBody = 255 * 255
        while (pktPos < newPacketBytes.size || !isContinued) {
            val remaining = newPacketBytes.size - pktPos
            val chunkLen = remaining.coerceAtMost(maxPageBody)
            val segList = mutableListOf<Int>()
            var remSeg = chunkLen
            while (remSeg >= 255) {
                segList += 255
                remSeg -= 255
            }
            segList += remSeg
            val headerType = if (isContinued) 0x01 else 0x00
            val pageBytes = buildOggPage(
                headerType = headerType,
                granulePos = 0L,
                serial = page1.serial,
                sequence = seq++,
                segments = segList.toIntArray(),
                body = newPacketBytes.copyOfRange(pktPos, pktPos + chunkLen),
            )
            out.write(pageBytes)
            pktPos += chunkLen
            isContinued = pktPos < newPacketBytes.size
            if (pktPos >= newPacketBytes.size) break
        }

        // Append remaining Ogg pages verbatim, updating sequence numbers + CRC if shifted.
        val pageShift = seq - (commentEndPage.pageSequence + 1)
        if (pageShift == 0) {
            out.write(data, commentEndPage.nextOffset, data.size - commentEndPage.nextOffset)
        } else {
            var pOff = commentEndPage.nextOffset
            while (pOff < data.size) {
                val pg = readOggPage(data, pOff) ?: run {
                    out.write(data, pOff, data.size - pOff)
                    break
                }
                val copied = data.copyOfRange(pOff, pg.nextOffset)
                writeIntLEAt(copied, 18, pg.pageSequence + pageShift)
                writeIntLEAt(copied, 22, 0)
                writeIntLEAt(copied, 22, computeOggCrc32(copied))
                out.write(copied)
                pOff = pg.nextOffset
            }
        }
        return out.toByteArray()
    }

    private data class OggPage(
        val start: Int,
        val bodyStart: Int,
        val bodyLength: Int,
        val nextOffset: Int,
        val serial: Int,
        val pageSequence: Int,
        val lastSegment: Int,
    )

    private fun readOggPage(data: ByteArray, offset: Int): OggPage? {
        if (offset + 27 > data.size) return null
        if (data[offset] != 'O'.code.toByte() ||
            data[offset + 1] != 'g'.code.toByte() ||
            data[offset + 2] != 'g'.code.toByte() ||
            data[offset + 3] != 'S'.code.toByte()
        ) return null
        val serial = readIntLEAt(data, offset + 14)
        val seq = readIntLEAt(data, offset + 18)
        val segCount = data[offset + 26].toInt() and 0xFF
        if (offset + 27 + segCount > data.size) return null
        var bodyLen = 0
        var lastSeg = 0
        for (i in 0 until segCount) {
            val s = data[offset + 27 + i].toInt() and 0xFF
            bodyLen += s
            lastSeg = s
        }
        val bodyStart = offset + 27 + segCount
        val next = bodyStart + bodyLen
        if (next > data.size) return null
        return OggPage(offset, bodyStart, bodyLen, next, serial, seq, lastSeg)
    }

    private fun buildOggPage(
        headerType: Int,
        granulePos: Long,
        serial: Int,
        sequence: Int,
        segments: IntArray,
        body: ByteArray,
    ): ByteArray {
        val page = ByteArray(27 + segments.size + body.size)
        page[0] = 'O'.code.toByte()
        page[1] = 'g'.code.toByte()
        page[2] = 'g'.code.toByte()
        page[3] = 'S'.code.toByte()
        page[4] = 0 // version
        page[5] = headerType.toByte()
        for (i in 0 until 8) {
            page[6 + i] = ((granulePos shr (i * 8)) and 0xFFL).toByte()
        }
        writeIntLEAt(page, 14, serial)
        writeIntLEAt(page, 18, sequence)
        writeIntLEAt(page, 22, 0) // CRC placeholder
        page[26] = segments.size.toByte()
        for (i in segments.indices) {
            page[27 + i] = segments[i].toByte()
        }
        System.arraycopy(body, 0, page, 27 + segments.size, body.size)
        writeIntLEAt(page, 22, computeOggCrc32(page))
        return page
    }

    private val OGG_CRC_TABLE: IntArray by lazy {
        IntArray(256) { i ->
            var r = i shl 24
            repeat(8) {
                r = if ((r and 0x80000000.toInt()) != 0) (r shl 1) xor 0x04C11DB7 else r shl 1
            }
            r
        }
    }

    private fun computeOggCrc32(bytes: ByteArray): Int {
        var crc = 0
        for (b in bytes) {
            val idx = ((crc ushr 24) xor (b.toInt() and 0xFF)) and 0xFF
            crc = (crc shl 8) xor OGG_CRC_TABLE[idx]
        }
        return crc
    }

    // -------------------------------------------------------------------------
    // Storage I/O & Scoped Storage Permissions
    // -------------------------------------------------------------------------

    private fun openInputStream(context: Context, uri: Uri) =
        if (uri.scheme.equals("file", ignoreCase = true) && !uri.path.isNullOrBlank()) {
            FileInputStream(uri.path!!)
        } else {
            context.contentResolver.openInputStream(uri)
        }

    private fun readAllBytes(context: Context, uri: Uri): ByteArray? {
        val stream = openInputStream(context, uri) ?: return null
        return stream.use { input ->
            val out = ByteArrayOutputStream()
            val buf = ByteArray(16 * 1024)
            var total = 0L
            while (true) {
                val n = input.read(buf)
                if (n <= 0) break
                total += n
                if (total > MAX_EDITABLE_FILE_BYTES) {
                    throw IllegalStateException("File is too large to edit safely (>250 MB)")
                }
                out.write(buf, 0, n)
            }
            out.toByteArray()
        }
    }

    private fun writeAllBytes(context: Context, uri: Uri, bytes: ByteArray): TagWriteResult {
        if (uri.scheme.equals("file", ignoreCase = true) && !uri.path.isNullOrBlank()) {
            val target = File(uri.path!!)
            val temp = File(target.parentFile, "${target.name}.avidtune_tmp")
            FileOutputStream(temp).use { fos ->
                fos.write(bytes)
                fos.fd.sync()
            }
            if (!temp.renameTo(target)) {
                FileOutputStream(target, false).use { it.write(bytes) }
                temp.delete()
            }
            return TagWriteResult.Success
        }

        val pfd = context.contentResolver.openFileDescriptor(uri, "rwt")
            ?: context.contentResolver.openFileDescriptor(uri, "w")
            ?: return TagWriteResult.Failure("Unable to open file for writing")
        pfd.use { descriptor ->
            FileOutputStream(descriptor.fileDescriptor).use { fos ->
                fos.channel.truncate(0)
                fos.write(bytes)
                fos.flush()
                runCatching { fos.fd.sync() }
            }
        }
        return TagWriteResult.Success
    }

    private fun extractPermissionSender(
        context: Context,
        uri: Uri,
        error: SecurityException,
    ): IntentSender? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
            (uri.authority == MediaStore.AUTHORITY || uri.authority == "media")
        ) {
            return runCatching {
                MediaStore.createWriteRequest(context.contentResolver, listOf(uri)).intentSender
            }.getOrNull()
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && error is RecoverableSecurityException) {
            return error.userAction.actionIntent.intentSender
        }
        return null
    }

    private fun updateMediaStoreAndRescan(context: Context, uri: Uri, tags: EditableAudioTags) {
        if (uri.authority == MediaStore.AUTHORITY || uri.authority == "media") {
            runCatching {
                val values = ContentValues().apply {
                    if (tags.title.isNotBlank()) put(MediaStore.Audio.Media.TITLE, tags.title.trim())
                    if (tags.artist.isNotBlank()) put(MediaStore.Audio.Media.ARTIST, tags.artist.trim())
                    if (tags.album.isNotBlank()) put(MediaStore.Audio.Media.ALBUM, tags.album.trim())
                    tags.year.take(4).toIntOrNull()?.takeIf { it > 0 }?.let {
                        put(MediaStore.Audio.Media.YEAR, it)
                    }
                    tags.trackNumber.substringBefore('/').trim().toIntOrNull()?.takeIf { it > 0 }?.let {
                        val discPrefix = tags.discNumber.substringBefore('/').trim().toIntOrNull()?.takeIf { d -> d > 0 }?.times(1000) ?: 0
                        put(MediaStore.Audio.Media.TRACK, discPrefix + it)
                    }
                }
                if (values.size() > 0) {
                    context.contentResolver.update(uri, values, null, null)
                }
            }
            runCatching {
                context.contentResolver.query(uri, arrayOf(MediaStore.Audio.Media.DATA), null, null, null)?.use { c ->
                    if (c.moveToFirst()) {
                        val path = c.getString(0)
                        if (!path.isNullOrBlank()) {
                            MediaScannerConnection.scanFile(context, arrayOf(path), null, null)
                        }
                    }
                }
            }
        } else if (uri.scheme.equals("file", ignoreCase = true) && !uri.path.isNullOrBlank()) {
            MediaScannerConnection.scanFile(context, arrayOf(uri.path!!), null, null)
        }
    }

    @OptIn(coil.annotation.ExperimentalCoilApi::class)
    private fun evictArtworkCaches(context: Context, uri: Uri) {
        runCatching {
            com.cgens67.avidtune.ui.theme.PlayerColorExtractor.clear()
            val loader = context.imageLoader
            val keyStr = uri.toString()
            loader.memoryCache?.clear()
            loader.diskCache?.remove(keyStr)
            if (uri.authority == "media" && uri.path?.contains("/audio/") == true) {
                val albumId = runCatching {
                    context.contentResolver.query(
                        uri,
                        arrayOf(MediaStore.Audio.Media.ALBUM_ID),
                        null,
                        null,
                        null,
                    )?.use { c ->
                        if (c.moveToFirst()) c.getLong(0) else -1L
                    }
                }.getOrNull() ?: -1L
                if (albumId > 0L) {
                    loader.diskCache?.remove("content://media/external/audio/albumart/$albumId")
                }
            }
        }
    }

    // -------------------------------------------------------------------------
    // Byte Utilities
    // -------------------------------------------------------------------------

    private fun decodeSynchsafe(bytes: ByteArray, offset: Int): Int =
        ((bytes[offset].toInt() and 0x7F) shl 21) or
            ((bytes[offset + 1].toInt() and 0x7F) shl 14) or
            ((bytes[offset + 2].toInt() and 0x7F) shl 7) or
            (bytes[offset + 3].toInt() and 0x7F)

    private fun encodeSynchsafe(value: Int): ByteArray = byteArrayOf(
        ((value shr 21) and 0x7F).toByte(),
        ((value shr 14) and 0x7F).toByte(),
        ((value shr 7) and 0x7F).toByte(),
        (value and 0x7F).toByte(),
    )

    private fun decodeUInt32BE(bytes: ByteArray, offset: Int): Int =
        ((bytes[offset].toInt() and 0xFF) shl 24) or
            ((bytes[offset + 1].toInt() and 0xFF) shl 16) or
            ((bytes[offset + 2].toInt() and 0xFF) shl 8) or
            (bytes[offset + 3].toInt() and 0xFF)

    private fun encodeUInt32BE(value: Int): ByteArray = byteArrayOf(
        ((value shr 24) and 0xFF).toByte(),
        ((value shr 16) and 0xFF).toByte(),
        ((value shr 8) and 0xFF).toByte(),
        (value and 0xFF).toByte(),
    )

    private fun writeUInt32BE(bytes: ByteArray, offset: Int, value: Int) {
        bytes[offset] = ((value shr 24) and 0xFF).toByte()
        bytes[offset + 1] = ((value shr 16) and 0xFF).toByte()
        bytes[offset + 2] = ((value shr 8) and 0xFF).toByte()
        bytes[offset + 3] = (value and 0xFF).toByte()
    }

    private fun writeIntLE(out: ByteArrayOutputStream, v: Int) {
        out.write(v and 0xFF)
        out.write((v shr 8) and 0xFF)
        out.write((v shr 16) and 0xFF)
        out.write((v shr 24) and 0xFF)
    }

    private fun writeIntLEAt(buf: ByteArray, off: Int, v: Int) {
        buf[off] = (v and 0xFF).toByte()
        buf[off + 1] = ((v shr 8) and 0xFF).toByte()
        buf[off + 2] = ((v shr 16) and 0xFF).toByte()
        buf[off + 3] = ((v shr 24) and 0xFF).toByte()
    }

    private fun readIntLEAt(buf: ByteArray, off: Int): Int =
        (buf[off].toInt() and 0xFF) or
            ((buf[off + 1].toInt() and 0xFF) shl 8) or
            ((buf[off + 2].toInt() and 0xFF) shl 16) or
            ((buf[off + 3].toInt() and 0xFF) shl 24)
}
