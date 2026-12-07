package com.cgens67.avidtune.utils

import android.util.Base64
import timber.log.Timber
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.charset.StandardCharsets

data class AudioExportMetadata(
    val title: String,
    val artist: String,
    val album: String? = null,
    val albumArtist: String? = null,
    val year: Int? = null,
    val trackNumber: Int? = null,
    val totalTracks: Int? = null,
    val lyrics: String? = null,
    val artworkBytes: ByteArray? = null,
    val artworkMimeType: String = "image/jpeg",
)

object AudioTagWriter {
    private const val TAG = "AudioTagWriter"

    val DEFAULT_FILENAME_TEMPLATES = listOf(
        "{title} - {artist}",
        "{artist} - {title}",
        "{track}. {title} - {artist}",
        "{track} - {title}",
        "{title}"
    )

    fun formatExportFilename(
        template: String,
        metadata: AudioExportMetadata,
    ): String {
        val trackStr = metadata.trackNumber?.let { String.format(java.util.Locale.US, "%02d", it) }.orEmpty()
        val yearStr = metadata.year?.takeIf { it > 0 }?.toString().orEmpty()
        val albumStr = metadata.album.orEmpty()

        var rendered = template.ifBlank { "{title} - {artist}" }
            .replace("{title}", metadata.title)
            .replace("{artist}", metadata.artist)
            .replace("{album}", albumStr)
            .replace("{track}", trackStr)
            .replace("{year}", yearStr)

        // Clean leftover separators when optional tokens like {track} or {year} are empty
        rendered = rendered
            .replace(Regex("""^\s*[.\-_]+\s*"""), "")
            .replace(Regex("""\s*[.\-_]+\s*$"""), "")
            .replace(Regex("""\s{2,}"""), " ")
            .replace(Regex("""[\\/:*?"<>|]"""), "_")
            .trim()
            .trim('.')

        if (rendered.isBlank()) {
            rendered = metadata.title.replace(Regex("""[\\/:*?"<>|]"""), "_").ifBlank { "AvidTune_Export" }
        }
        return rendered.take(140)
    }

    /**
     * Embeds metadata, cover art, and lyrics into [inputFile] and writes the result to [outputFile].
     * Returns true if container tagging/remuxing succeeded, false if caller should fall back to untagged copy.
     */
    fun writeTags(
        inputFile: File,
        outputFile: File,
        targetExt: String,
        metadata: AudioExportMetadata,
    ): Boolean {
        return try {
            val header = ByteArray(16)
            val readLen = FileInputStream(inputFile).use { it.read(header) }
            if (readLen < 8) return false

            val isMp4 = header.size >= 8 &&
                header[4] == 'f'.code.toByte() &&
                header[5] == 't'.code.toByte() &&
                header[6] == 'y'.code.toByte() &&
                header[7] == 'p'.code.toByte()

            val isOgg = header[0] == 'O'.code.toByte() &&
                header[1] == 'g'.code.toByte() &&
                header[2] == 'g'.code.toByte() &&
                header[3] == 'S'.code.toByte()

            val isWebm = (header[0].toInt() and 0xFF) == 0x1A &&
                (header[1].toInt() and 0xFF) == 0x45 &&
                (header[2].toInt() and 0xFF) == 0xDF &&
                (header[3].toInt() and 0xFF) == 0xA3

            val isId3 = header[0] == 'I'.code.toByte() &&
                header[1] == 'D'.code.toByte() &&
                header[2] == '3'.code.toByte()

            val isMpegSync = (header[0].toInt() and 0xFF) == 0xFF &&
                (header[1].toInt() and 0xE0) == 0xE0

            when {
                isMp4 -> {
                    writeMp4Tags(inputFile, outputFile, metadata)
                }
                isOgg -> {
                    rewriteOggOpusTags(inputFile, outputFile, metadata)
                }
                isWebm -> {
                    remuxWebmOpusToOgg(inputFile, outputFile, metadata)
                }
                isId3 || isMpegSync || targetExt.equals("mp3", ignoreCase = true) -> {
                    writeMp3Tags(inputFile, outputFile, metadata)
                }
                targetExt.equals("m4a", ignoreCase = true) -> {
                    writeMp4Tags(inputFile, outputFile, metadata)
                }
                else -> false
            }
        } catch (t: Throwable) {
            Timber.tag(TAG).w(t, "Failed to embed container tags; falling back to untagged stream")
            false
        }
    }

    // ============================================================================================
    // MP4 / M4A Container Metadata Writer (moov/udta/meta/ilst with stco/co64/tfhd offset fixups)
    // ============================================================================================

    private data class Mp4Box(
        val type: String,
        val offset: Long,
        val size: Long,
        val headerSize: Int,
    )

    private fun writeMp4Tags(
        inputFile: File,
        outputFile: File,
        metadata: AudioExportMetadata,
    ): Boolean {
        val fileLen = inputFile.length()
        val topBoxes = mutableListOf<Mp4Box>()
        RandomAccessFile(inputFile, "r").use { raf ->
            var pos = 0L
            while (pos + 8 <= fileLen) {
                raf.seek(pos)
                val size32 = raf.readInt().toLong() and 0xFFFFFFFFL
                val typeBytes = ByteArray(4)
                raf.readFully(typeBytes)
                val type = String(typeBytes, StandardCharsets.ISO_8859_1)
                var headerSize = 8
                val boxSize = when (size32) {
                    0L -> fileLen - pos
                    1L -> {
                        if (pos + 16 > fileLen) return false
                        headerSize = 16
                        raf.readLong()
                    }
                    else -> size32
                }
                if (boxSize < headerSize || pos + boxSize > fileLen) return false
                topBoxes.add(Mp4Box(type, pos, boxSize, headerSize))
                pos += boxSize
            }
        }

        val moovBox = topBoxes.firstOrNull { it.type == "moov" } ?: return false
        val mdatBox = topBoxes.firstOrNull { it.type == "mdat" }

        val oldMoovBytes = ByteArray(moovBox.size.toInt())
        RandomAccessFile(inputFile, "r").use { raf ->
            raf.seek(moovBox.offset)
            raf.readFully(oldMoovBytes)
        }

        val udtaAtom = buildMp4UdtaAtom(metadata) ?: return false

        // Parse moov children, stripping existing 'udta' and keeping all other tracks/mvex/mvhd atoms
        val moovChildrenOut = ByteArrayOutputStream()
        var childPos = moovBox.headerSize
        while (childPos + 8 <= oldMoovBytes.size) {
            val childSize = readUInt32BE(oldMoovBytes, childPos).toInt()
            if (childSize < 8 || childPos + childSize > oldMoovBytes.size) break
            val childType = String(oldMoovBytes, childPos + 4, 4, StandardCharsets.ISO_8859_1)
            if (childType != "udta") {
                moovChildrenOut.write(oldMoovBytes, childPos, childSize)
            }
            childPos += childSize
        }
        moovChildrenOut.write(udtaAtom)
        val newMoovPayload = moovChildrenOut.toByteArray()
        val newMoov = wrapMp4Box("moov", newMoovPayload)

        val delta = newMoov.size.toLong() - moovBox.size
        val oldMoovEnd = moovBox.offset + moovBox.size

        // Shift stco/co64 chunk offsets inside newMoov if they point past oldMoovEnd
        if (delta != 0L && (mdatBox == null || mdatBox.offset > moovBox.offset)) {
            shiftMp4ChunkOffsetsInMoov(newMoov, 8, newMoov.size, oldMoovEnd, delta)
        }

        // Copy file with patched moov and patch any fragmented moof/traf/tfhd base_data_offset if present
        FileInputStream(inputFile).use { fis ->
            FileOutputStream(outputFile).use { fos ->
                copyRange(fis, fos, 0L, moovBox.offset)
                fos.write(newMoov)
                val remainingOffset = moovBox.offset + moovBox.size
                if (delta == 0L || mdatBox == null || mdatBox.offset < moovBox.offset) {
                    copyRemaining(inputFile, fos, remainingOffset)
                } else {
                    writeRemainingPatchingMoof(inputFile, fos, remainingOffset, fileLen, oldMoovEnd, delta)
                }
            }
        }
        return true
    }

    private fun writeRemainingPatchingMoof(
        inputFile: File,
        fos: FileOutputStream,
        startOffset: Long,
        fileLen: Long,
        oldMoovEnd: Long,
        delta: Long,
    ) {
        RandomAccessFile(inputFile, "r").use { raf ->
            var pos = startOffset
            val buffer = ByteArray(64 * 1024)
            while (pos + 8 <= fileLen) {
                raf.seek(pos)
                val size32 = raf.readInt().toLong() and 0xFFFFFFFFL
                val typeBytes = ByteArray(4)
                raf.readFully(typeBytes)
                val type = String(typeBytes, StandardCharsets.ISO_8859_1)
                val boxSize = if (size32 == 0L) fileLen - pos else size32
                if (boxSize < 8 || pos + boxSize > fileLen) {
                    raf.seek(pos)
                    copyRafToStream(raf, fos, fileLen - pos, buffer)
                    return
                }
                if (type == "moof" && boxSize <= 8 * 1024 * 1024) {
                    val moofBytes = ByteArray(boxSize.toInt())
                    raf.seek(pos)
                    raf.readFully(moofBytes)
                    shiftTfhdBaseOffsetsInMoof(moofBytes, 8, moofBytes.size, oldMoovEnd, delta)
                    fos.write(moofBytes)
                } else {
                    raf.seek(pos)
                    copyRafToStream(raf, fos, boxSize, buffer)
                }
                pos += boxSize
            }
            if (pos < fileLen) {
                raf.seek(pos)
                copyRafToStream(raf, fos, fileLen - pos, buffer)
            }
        }
    }

    private fun shiftTfhdBaseOffsetsInMoof(
        data: ByteArray,
        start: Int,
        end: Int,
        threshold: Long,
        delta: Long,
    ) {
        var pos = start
        while (pos + 8 <= end) {
            val size = readUInt32BE(data, pos).toInt()
            if (size < 8 || pos + size > end) break
            val type = String(data, pos + 4, 4, StandardCharsets.ISO_8859_1)
            when (type) {
                "traf" -> shiftTfhdBaseOffsetsInMoof(data, pos + 8, pos + size, threshold, delta)
                "tfhd" -> {
                    if (pos + 16 <= pos + size) {
                        val tfFlags = ((data[pos + 9].toInt() and 0xFF) shl 16) or
                            ((data[pos + 10].toInt() and 0xFF) shl 8) or
                            (data[pos + 11].toInt() and 0xFF)
                        if ((tfFlags and 0x000001) != 0 && pos + 24 <= pos + size) {
                            val baseOffset = readInt64BE(data, pos + 16)
                            if (baseOffset >= threshold) {
                                writeInt64BE(data, pos + 16, baseOffset + delta)
                            }
                        }
                    }
                }
            }
            pos += size
        }
    }

    private fun shiftMp4ChunkOffsetsInMoov(
        data: ByteArray,
        start: Int,
        end: Int,
        threshold: Long,
        delta: Long,
    ) {
        var pos = start
        while (pos + 8 <= end) {
            val size = readUInt32BE(data, pos).toInt()
            if (size < 8 || pos + size > end) break
            val type = String(data, pos + 4, 4, StandardCharsets.ISO_8859_1)
            when (type) {
                "trak", "mdia", "minf", "stbl" -> {
                    shiftMp4ChunkOffsetsInMoov(data, pos + 8, pos + size, threshold, delta)
                }
                "stco" -> {
                    if (pos + 16 <= pos + size) {
                        val entryCount = readUInt32BE(data, pos + 12).toInt()
                        var entryPos = pos + 16
                        var idx = 0
                        while (idx < entryCount && entryPos + 4 <= pos + size) {
                            val offset = readUInt32BE(data, entryPos)
                            if (offset >= threshold) {
                                writeUInt32BE(data, entryPos, offset + delta)
                            }
                            entryPos += 4
                            idx++
                        }
                    }
                }
                "co64" -> {
                    if (pos + 16 <= pos + size) {
                        val entryCount = readUInt32BE(data, pos + 12).toInt()
                        var entryPos = pos + 16
                        var idx = 0
                        while (idx < entryCount && entryPos + 8 <= pos + size) {
                            val offset = readInt64BE(data, entryPos)
                            if (offset >= threshold) {
                                writeInt64BE(data, entryPos, offset + delta)
                            }
                            entryPos += 8
                            idx++
                        }
                    }
                }
            }
            pos += size
        }
    }

    private fun buildMp4UdtaAtom(metadata: AudioExportMetadata): ByteArray? {
        val ilstChildren = ByteArrayOutputStream()
        var hasAny = false

        fun writeTextItem(atomName: String, value: String?) {
            val trimmed = value?.trim()?.takeIf { it.isNotEmpty() } ?: return
            ilstChildren.write(buildMp4IlstDataItem(atomName, 1, trimmed.toByteArray(StandardCharsets.UTF_8)))
            hasAny = true
        }

        writeTextItem("\u00A9nam", metadata.title)
        writeTextItem("\u00A9ART", metadata.artist)
        writeTextItem("\u00A9alb", metadata.album)
        writeTextItem("aART", metadata.albumArtist ?: metadata.artist)
        metadata.year?.takeIf { it > 0 }?.let { writeTextItem("\u00A9day", it.toString()) }
        writeTextItem("\u00A9lyr", metadata.lyrics)
        writeTextItem("\u00A9too", "AvidTune")

        metadata.trackNumber?.takeIf { it > 0 }?.let { track ->
            val trknPayload = ByteArray(8)
            trknPayload[2] = ((track shr 8) and 0xFF).toByte()
            trknPayload[3] = (track and 0xFF).toByte()
            val total = metadata.totalTracks ?: 0
            trknPayload[4] = ((total shr 8) and 0xFF).toByte()
            trknPayload[5] = (total and 0xFF).toByte()
            ilstChildren.write(buildMp4IlstDataItem("trkn", 0, trknPayload))
            hasAny = true
        }

        metadata.artworkBytes?.takeIf { it.isNotEmpty() }?.let { art ->
            val dataType = if (metadata.artworkMimeType.contains("png", ignoreCase = true)) 14 else 13
            ilstChildren.write(buildMp4IlstDataItem("covr", dataType, art))
            hasAny = true
        }

        if (!hasAny) return null

        val hdlrPayload = ByteArrayOutputStream().apply {
            write(ByteArray(4)) // version + flags
            write(ByteArray(4)) // pre_defined
            write("mdir".toByteArray(StandardCharsets.ISO_8859_1))
            write("appl".toByteArray(StandardCharsets.ISO_8859_1))
            write(ByteArray(8)) // reserved
            write(0) // null-terminated name
        }.toByteArray()
        val hdlrBox = wrapMp4Box("hdlr", hdlrPayload)
        val ilstBox = wrapMp4Box("ilst", ilstChildren.toByteArray())

        val metaPayload = ByteArrayOutputStream().apply {
            write(ByteArray(4)) // fullbox version + flags
            write(hdlrBox)
            write(ilstBox)
        }.toByteArray()
        val metaBox = wrapMp4Box("meta", metaPayload)
        return wrapMp4Box("udta", metaBox)
    }

    private fun buildMp4IlstDataItem(atomType: String, typeIndicator: Int, data: ByteArray): ByteArray {
        val dataPayload = ByteBuffer.allocate(8 + data.size)
            .order(ByteOrder.BIG_ENDIAN)
            .putInt(typeIndicator)
            .putInt(0)
            .put(data)
            .array()
        val dataBox = wrapMp4Box("data", dataPayload)
        return wrapMp4BoxRawType(atomType.toByteArray(StandardCharsets.ISO_8859_1), dataBox)
    }

    private fun wrapMp4Box(type: String, payload: ByteArray): ByteArray =
        wrapMp4BoxRawType(type.toByteArray(StandardCharsets.ISO_8859_1), payload)

    private fun wrapMp4BoxRawType(typeBytes: ByteArray, payload: ByteArray): ByteArray {
        return ByteBuffer.allocate(8 + payload.size)
            .order(ByteOrder.BIG_ENDIAN)
            .putInt(8 + payload.size)
            .put(typeBytes, 0, 4)
            .put(payload)
            .array()
    }

    // ============================================================================================
    // WebM/Matroska Opus -> Native Ogg Opus Lossless Remuxer + Ogg/Opus Tag Rewriter
    // ============================================================================================

    private data class WebmTrackInfo(
        val trackNumber: Int,
        val codecPrivate: ByteArray?,
        val codecDelayNs: Long,
        val samplingFrequency: Double,
    )

    private fun remuxWebmOpusToOgg(
        inputFile: File,
        outputFile: File,
        metadata: AudioExportMetadata,
    ): Boolean {
        val bytes = inputFile.readBytes()
        var pos = 0

        var timecodeScale = 1_000_000L
        var opusTrack: WebmTrackInfo? = null
        val audioPackets = mutableListOf<Pair<Long, ByteArray>>() // timestampMs -> opusPacket

        fun readVintId(): Pair<Long, Int>? {
            if (pos >= bytes.size) return null
            val first = bytes[pos].toInt() and 0xFF
            if (first == 0) return null
            var len = 1
            var mask = 0x80
            while (len <= 4 && (first and mask) == 0) {
                mask = mask shr 1
                len++
            }
            if (len > 4 || pos + len > bytes.size) return null
            var value = 0L
            for (i in 0 until len) {
                value = (value shl 8) or (bytes[pos + i].toLong() and 0xFF)
            }
            pos += len
            return value to len
        }

        fun readVintSize(): Long? {
            if (pos >= bytes.size) return null
            val first = bytes[pos].toInt() and 0xFF
            if (first == 0) return null
            var len = 1
            var mask = 0x80
            while (len <= 8 && (first and mask) == 0) {
                mask = mask shr 1
                len++
            }
            if (len > 8 || pos + len > bytes.size) return null
            var value = (first and (mask - 1)).toLong()
            var allOnes = (first and (mask - 1)) == (mask - 1)
            for (i in 1 until len) {
                val b = bytes[pos + i].toInt() and 0xFF
                if (b != 0xFF) allOnes = false
                value = (value shl 8) or b.toLong()
            }
            pos += len
            return if (allOnes) -1L else value
        }

        fun readUnsignedInt(len: Int): Long {
            var v = 0L
            for (i in 0 until len) {
                v = (v shl 8) or (bytes[pos + i].toLong() and 0xFF)
            }
            return v
        }

        fun parseTrackEntry(endPos: Int) {
            var num = -1
            var codecId = ""
            var codecPriv: ByteArray? = null
            var codecDelay = 0L
            var sampleRate = 48000.0
            while (pos < endPos) {
                val idPair = readVintId() ?: break
                val size = readVintSize() ?: break
                val dataEnd = if (size < 0) endPos else (pos + size.toInt()).coerceAtMost(endPos)
                when (idPair.first) {
                    0xD7L -> num = readUnsignedInt(dataEnd - pos).toInt()
                    0x86L -> codecId = String(bytes, pos, dataEnd - pos, StandardCharsets.US_ASCII)
                    0x63A2L -> codecPriv = bytes.copyOfRange(pos, dataEnd)
                    0x56AAL -> codecDelay = readUnsignedInt(dataEnd - pos)
                    0xE1L -> {
                        // Audio sub-element
                        while (pos < dataEnd) {
                            val aId = readVintId() ?: break
                            val aSize = readVintSize() ?: break
                            val aEnd = if (aSize < 0) dataEnd else (pos + aSize.toInt()).coerceAtMost(dataEnd)
                            if (aId.first == 0xB5L && aEnd - pos == 4) {
                                sampleRate = java.lang.Float.intBitsToFloat(readUnsignedInt(4).toInt()).toDouble()
                            } else if (aId.first == 0xB5L && aEnd - pos == 8) {
                                sampleRate = java.lang.Double.longBitsToDouble(readUnsignedInt(8))
                            }
                            pos = aEnd
                        }
                    }
                }
                pos = dataEnd
            }
            if (codecId.contains("OPUS", ignoreCase = true) && num > 0) {
                opusTrack = WebmTrackInfo(num, codecPriv, codecDelay, sampleRate)
            }
        }

        fun parseCluster(endPos: Int) {
            var clusterTs = 0L
            val targetTrack = opusTrack?.trackNumber ?: 1
            while (pos < endPos) {
                val idPair = readVintId() ?: break
                val size = readVintSize() ?: break
                val dataEnd = if (size < 0) endPos else (pos + size.toInt()).coerceAtMost(endPos)
                when (idPair.first) {
                    0xE7L -> clusterTs = readUnsignedInt(dataEnd - pos)
                    0xA3L -> { // SimpleBlock
                        if (pos < dataEnd) {
                            val start = pos
                            val trackInfo = readVintSize()
                            if (trackInfo != null && trackInfo.toInt() == targetTrack && pos + 3 <= dataEnd) {
                                val relTs = ((bytes[pos].toInt() shl 8) or (bytes[pos + 1].toInt() and 0xFF)).toShort().toLong()
                                val flags = bytes[pos + 2].toInt() and 0xFF
                                pos += 3
                                val lacing = (flags ushr 1) and 0x03
                                val absTs = clusterTs + relTs
                                when (lacing) {
                                    0 -> audioPackets.add(absTs to bytes.copyOfRange(pos, dataEnd))
                                    else -> {
                                        // Basic fallback: extract single-frame or laced packets conservatively
                                        val frameCount = (bytes[pos++].toInt() and 0xFF) + 1
                                        if (lacing == 2 && pos < dataEnd) {
                                            val frameSize = (dataEnd - pos) / frameCount
                                            for (f in 0 until frameCount) {
                                                val s = pos + f * frameSize
                                                if (s + frameSize <= dataEnd) {
                                                    audioPackets.add(absTs to bytes.copyOfRange(s, s + frameSize))
                                                }
                                            }
                                        } else {
                                            audioPackets.add(absTs to bytes.copyOfRange(start + (pos - start), dataEnd))
                                        }
                                    }
                                }
                            }
                        }
                    }
                    0xA0L -> { // BlockGroup
                        while (pos < dataEnd) {
                            val bId = readVintId() ?: break
                            val bSize = readVintSize() ?: break
                            val bEnd = if (bSize < 0) dataEnd else (pos + bSize.toInt()).coerceAtMost(dataEnd)
                            if (bId.first == 0xA1L && pos < bEnd) {
                                val trackInfo = readVintSize()
                                if (trackInfo != null && trackInfo.toInt() == targetTrack && pos + 3 <= bEnd) {
                                    val relTs = ((bytes[pos].toInt() shl 8) or (bytes[pos + 1].toInt() and 0xFF)).toShort().toLong()
                                    val flags = bytes[pos + 2].toInt() and 0xFF
                                    pos += 3
                                    if (((flags ushr 1) and 0x03) == 0) {
                                        audioPackets.add((clusterTs + relTs) to bytes.copyOfRange(pos, bEnd))
                                    }
                                }
                            }
                            pos = bEnd
                        }
                    }
                }
                pos = dataEnd
            }
        }

        while (pos < bytes.size) {
            val idPair = readVintId() ?: break
            val size = readVintSize() ?: break
            val dataEnd = if (size < 0) bytes.size else (pos + size.toInt()).coerceAtMost(bytes.size)
            when (idPair.first) {
                0x1A45DFA3L -> pos = dataEnd // EBML Header
                0x18538067L -> {
                    // Segment container - descend without advancing pos past Segment
                    continue
                }
                0x1549A966L -> {
                    // Info
                    while (pos < dataEnd) {
                        val iId = readVintId() ?: break
                        val iSize = readVintSize() ?: break
                        val iEnd = if (iSize < 0) dataEnd else (pos + iSize.toInt()).coerceAtMost(dataEnd)
                        if (iId.first == 0x2AD7B1L) {
                            timecodeScale = readUnsignedInt(iEnd - pos).coerceAtLeast(1L)
                        }
                        pos = iEnd
                    }
                }
                0x1654AE6BL -> {
                    // Tracks
                    while (pos < dataEnd) {
                        val tId = readVintId() ?: break
                        val tSize = readVintSize() ?: break
                        val tEnd = if (tSize < 0) dataEnd else (pos + tSize.toInt()).coerceAtMost(dataEnd)
                        if (tId.first == 0xAEL) parseTrackEntry(tEnd)
                        pos = tEnd
                    }
                }
                0x1F43B675L -> parseCluster(dataEnd)
                else -> pos = dataEnd
            }
        }

        val track = opusTrack ?: return false
        if (audioPackets.isEmpty()) return false

        val preSkipSamples = ((track.codecDelayNs * 48_000L) / 1_000_000_000L).toInt().coerceIn(0, 65535)
        val opusHead = track.codecPrivate?.takeIf { it.size >= 19 && String(it, 0, 8, StandardCharsets.US_ASCII) == "OpusHead" }
            ?: ByteBuffer.allocate(19).order(ByteOrder.LITTLE_ENDIAN).apply {
                put("OpusHead".toByteArray(StandardCharsets.US_ASCII))
                put(1.toByte()) // version
                put(2.toByte()) // channels
                putShort(preSkipSamples.toShort())
                putInt(track.samplingFrequency.toInt())
                putShort(0.toShort()) // output gain
                put(0.toByte()) // channel mapping family
            }.array()

        val opusTags = buildOpusTagsPacket(metadata)
        val serial = 0x41564944 // 'AVID'

        FileOutputStream(outputFile).use { fos ->
            var seq = 0
            // Page 0: OpusHead (BOS)
            writeOggPacketPages(fos, opusHead, serial, seq, granulePos = 0L, headerType = 0x02).also { seq = it }
            // Page 1..N: OpusTags (headers)
            writeOggPacketPages(fos, opusTags, serial, seq, granulePos = 0L, headerType = 0x00).also { seq = it }

            var runningGranule = preSkipSamples.toLong()
            val frameBuffer = ByteArrayOutputStream()
            val lacingValues = mutableListOf<Int>()
            var lastTsGranule = runningGranule

            fun flushAudioPage(isEos: Boolean) {
                if (lacingValues.isEmpty()) return
                val payload = frameBuffer.toByteArray()
                val headerType = if (isEos) 0x04 else 0x00
                fos.write(buildOggPage(payload, lacingValues, serial, seq++, lastTsGranule, headerType))
                frameBuffer.reset()
                lacingValues.clear()
            }

            audioPackets.forEachIndexed { idx, (tsRaw, packet) ->
                val tsNs = tsRaw * timecodeScale
                val packetSamples = estimateOpusPacketSamples(packet)
                val tsGranule = ((tsNs * 48_000L) / 1_000_000_000L) + preSkipSamples + packetSamples
                runningGranule = maxOf(runningGranule + packetSamples, tsGranule)
                lastTsGranule = runningGranule

                var rem = packet.size
                while (rem >= 255) {
                    lacingValues.add(255)
                    rem -= 255
                }
                lacingValues.add(rem)
                frameBuffer.write(packet)

                val isLast = idx == audioPackets.lastIndex
                if (lacingValues.size >= 40 || frameBuffer.size() >= 16384 || isLast) {
                    flushAudioPage(isEos = isLast)
                }
            }
        }
        return true
    }

    private fun rewriteOggOpusTags(
        inputFile: File,
        outputFile: File,
        metadata: AudioExportMetadata,
    ): Boolean {
        val raw = inputFile.readBytes()
        val pages = parseOggPages(raw)
        if (pages.size < 2) return false

        val firstPage = pages[0]
        if (!String(firstPage.body, 0, minOf(8, firstPage.body.size), StandardCharsets.US_ASCII).startsWith("OpusHead")) {
            return false
        }

        val serial = firstPage.serial
        val newTags = buildOpusTagsPacket(metadata)

        // Find index where audio packets begin (after OpusTags page(s), i.e., first page whose packet does not continue from page 1 or after granulePos == 0 headers)
        var audioStartPageIndex = 1
        while (audioStartPageIndex < pages.size) {
            val page = pages[audioStartPageIndex]
            val bodyStr = if (page.body.size >= 8) String(page.body, 0, 8, StandardCharsets.US_ASCII) else ""
            if (audioStartPageIndex == 1 && bodyStr == "OpusTags") {
                audioStartPageIndex++
                // Skip any continued header pages
                while (audioStartPageIndex < pages.size && pages[audioStartPageIndex].granulePos == 0L && (pages[audioStartPageIndex].headerType and 0x01) != 0) {
                    audioStartPageIndex++
                }
                break
            }
            if (page.granulePos > 0L) break
            audioStartPageIndex++
        }

        FileOutputStream(outputFile).use { fos ->
            var seq = 0
            // Re-emit OpusHead page
            val headPage = buildOggPageFromSegments(firstPage.body, firstPage.segments, serial, seq++, firstPage.granulePos, firstPage.headerType)
            fos.write(headPage)

            // Emit new OpusTags packet pages
            seq = writeOggPacketPages(fos, newTags, serial, seq, granulePos = 0L, headerType = 0x00)

            // Re-emit remaining audio pages with updated sequence numbers & recalculated CRC
            for (i in audioStartPageIndex until pages.size) {
                val p = pages[i]
                fos.write(buildOggPageFromSegments(p.body, p.segments, p.serial, seq++, p.granulePos, p.headerType))
            }
        }
        return true
    }

    private fun estimateOpusPacketSamples(packet: ByteArray): Long {
        if (packet.isEmpty()) return 960L // 20ms default @ 48kHz
        val toc = packet[0].toInt() and 0xFF
        val config = (toc ushr 3) and 0x1F
        val code = toc and 0x03
        val frameDurationUs = when {
            config < 12 -> when (config and 0x03) {
                0 -> 10_000L
                1 -> 20_000L
                2 -> 40_000L
                else -> 60_000L
            }
            config < 16 -> if ((config and 0x01) == 0) 10_000L else 20_000L
            else -> when (config and 0x03) {
                0 -> 2_500L
                1 -> 5_000L
                2 -> 10_000L
                else -> 20_000L
            }
        }
        val frameCount = when (code) {
            0 -> 1
            1, 2 -> 2
            else -> if (packet.size >= 2) (packet[1].toInt() and 0x3F).coerceAtLeast(1) else 1
        }
        return ((frameDurationUs * frameCount) * 48L) / 1_000L
    }

    private fun buildOpusTagsPacket(metadata: AudioExportMetadata): ByteArray {
        val comments = mutableListOf<String>()
        fun addTag(key: String, value: String?) {
            val cleaned = value?.trim()?.takeIf { it.isNotEmpty() } ?: return
            comments.add("$key=$cleaned")
        }

        addTag("TITLE", metadata.title)
        addTag("ARTIST", metadata.artist)
        addTag("ALBUM", metadata.album)
        addTag("ALBUMARTIST", metadata.albumArtist ?: metadata.artist)
        metadata.year?.takeIf { it > 0 }?.let { addTag("DATE", it.toString()) }
        metadata.trackNumber?.takeIf { it > 0 }?.let { addTag("TRACKNUMBER", it.toString()) }
        metadata.lyrics?.takeIf { it.isNotBlank() }?.let { addTag("LYRICS", it) }

        metadata.artworkBytes?.takeIf { it.isNotEmpty() }?.let { art ->
            val mimeBytes = metadata.artworkMimeType.toByteArray(StandardCharsets.US_ASCII)
            val picBlock = ByteBuffer.allocate(32 + mimeBytes.size + art.size)
                .order(ByteOrder.BIG_ENDIAN)
                .putInt(3) // Picture type: Cover (front)
                .putInt(mimeBytes.size)
                .put(mimeBytes)
                .putInt(0) // description length
                .putInt(0) // width
                .putInt(0) // height
                .putInt(0) // color depth
                .putInt(0) // indexed colors
                .putInt(art.size)
                .put(art)
                .array()
            val encodedPic = Base64.encodeToString(picBlock, Base64.NO_WRAP)
            comments.add("METADATA_BLOCK_PICTURE=$encodedPic")
        }

        val vendor = "AvidTune".toByteArray(StandardCharsets.UTF_8)
        val out = ByteArrayOutputStream()
        out.write("OpusTags".toByteArray(StandardCharsets.US_ASCII))
        writeInt32LE(out, vendor.size)
        out.write(vendor)
        writeInt32LE(out, comments.size)
        for (c in comments) {
            val cBytes = c.toByteArray(StandardCharsets.UTF_8)
            writeInt32LE(out, cBytes.size)
            out.write(cBytes)
        }
        return out.toByteArray()
    }

    private fun writeOggPacketPages(
        fos: FileOutputStream,
        packet: ByteArray,
        serial: Int,
        startSeq: Int,
        granulePos: Long,
        headerType: Int,
    ): Int {
        val segments = mutableListOf<Int>()
        var rem = packet.size
        while (rem >= 255) {
            segments.add(255)
            rem -= 255
        }
        segments.add(rem)

        var seq = startSeq
        var segIdx = 0
        var byteOffset = 0
        var isContinuation = false

        while (segIdx < segments.size) {
            val pageSegs = mutableListOf<Int>()
            var chunkLen = 0
            while (segIdx < segments.size && pageSegs.size < 255) {
                val segLen = segments[segIdx++]
                pageSegs.add(segLen)
                chunkLen += segLen
            }
            val finishedPacket = segIdx >= segments.size
            val pageGranule = if (finishedPacket) granulePos else -1L
            val pageType = headerType or (if (isContinuation) 0x01 else 0x00)
            val slice = packet.copyOfRange(byteOffset, byteOffset + chunkLen)
            fos.write(buildOggPage(slice, pageSegs, serial, seq++, pageGranule, pageType))
            byteOffset += chunkLen
            isContinuation = true
        }
        return seq
    }

    private data class OggPage(
        val headerType: Int,
        val granulePos: Long,
        val serial: Int,
        val segments: List<Int>,
        val body: ByteArray,
    )

    private fun parseOggPages(raw: ByteArray): List<OggPage> {
        val pages = mutableListOf<OggPage>()
        var pos = 0
        while (pos + 27 <= raw.size) {
            if (raw[pos] != 'O'.code.toByte() || raw[pos + 1] != 'g'.code.toByte() ||
                raw[pos + 2] != 'g'.code.toByte() || raw[pos + 3] != 'S'.code.toByte()
            ) break
            val headerType = raw[pos + 5].toInt() and 0xFF
            val granulePos = ByteBuffer.wrap(raw, pos + 6, 8).order(ByteOrder.LITTLE_ENDIAN).long
            val serial = ByteBuffer.wrap(raw, pos + 14, 4).order(ByteOrder.LITTLE_ENDIAN).int
            val numSegs = raw[pos + 26].toInt() and 0xFF
            if (pos + 27 + numSegs > raw.size) break
            val segs = ArrayList<Int>(numSegs)
            var bodyLen = 0
            for (i in 0 until numSegs) {
                val s = raw[pos + 27 + i].toInt() and 0xFF
                segs.add(s)
                bodyLen += s
            }
            val bodyStart = pos + 27 + numSegs
            if (bodyStart + bodyLen > raw.size) break
            pages.add(OggPage(headerType, granulePos, serial, segs, raw.copyOfRange(bodyStart, bodyStart + bodyLen)))
            pos = bodyStart + bodyLen
        }
        return pages
    }

    private fun buildOggPageFromSegments(
        body: ByteArray,
        segments: List<Int>,
        serial: Int,
        seq: Int,
        granulePos: Long,
        headerType: Int,
    ): ByteArray = buildOggPage(body, segments, serial, seq, granulePos, headerType)

    private fun buildOggPage(
        body: ByteArray,
        segments: List<Int>,
        serial: Int,
        seq: Int,
        granulePos: Long,
        headerType: Int,
    ): ByteArray {
        val headerSize = 27 + segments.size
        val page = ByteArray(headerSize + body.size)
        val bb = ByteBuffer.wrap(page).order(ByteOrder.LITTLE_ENDIAN)
        bb.put("OggS".toByteArray(StandardCharsets.US_ASCII))
        bb.put(0.toByte()) // stream_structure_version
        bb.put(headerType.toByte())
        bb.putLong(granulePos)
        bb.putInt(serial)
        bb.putInt(seq)
        bb.putInt(0) // CRC placeholder
        bb.put(segments.size.toByte())
        for (s in segments) {
            bb.put(s.toByte())
        }
        System.arraycopy(body, 0, page, headerSize, body.size)

        val crc = oggCrc32(page)
        page[22] = (crc and 0xFF).toByte()
        page[23] = ((crc ushr 8) and 0xFF).toByte()
        page[24] = ((crc ushr 16) and 0xFF).toByte()
        page[25] = ((crc ushr 24) and 0xFF).toByte()
        return page
    }

    private val OGG_CRC_TABLE = IntArray(256).apply {
        val poly = 0x04C11DB7
        for (i in 0 until 256) {
            var r = i shl 24
            for (j in 0 until 8) {
                r = if ((r and 0x80000000.toInt()) != 0) (r shl 1) xor poly else r shl 1
            }
            this[i] = r
        }
    }

    private fun oggCrc32(data: ByteArray): Int {
        var crc = 0
        for (b in data) {
            val idx = ((crc ushr 24) xor (b.toInt() and 0xFF)) and 0xFF
            crc = (crc shl 8) xor OGG_CRC_TABLE[idx]
        }
        return crc
    }

    // ============================================================================================
    // MP3 ID3v2.3 Metadata Writer (TIT2, TPE1, TALB, TPE2, TYER, TRCK, USLT, APIC)
    // ============================================================================================

    private fun writeMp3Tags(
        inputFile: File,
        outputFile: File,
        metadata: AudioExportMetadata,
    ): Boolean {
        val framesOut = ByteArrayOutputStream()
        fun addText(id: String, value: String?) {
            val cleaned = value?.trim()?.takeIf { it.isNotEmpty() } ?: return
            framesOut.write(buildId3TextFrame(id, cleaned))
        }

        addText("TIT2", metadata.title)
        addText("TPE1", metadata.artist)
        addText("TALB", metadata.album)
        addText("TPE2", metadata.albumArtist ?: metadata.artist)
        metadata.year?.takeIf { it > 0 }?.let { addText("TYER", it.toString()) }
        metadata.trackNumber?.takeIf { it > 0 }?.let { track ->
            val trackValue = if (metadata.totalTracks != null && metadata.totalTracks > 0) {
                "$track/${metadata.totalTracks}"
            } else {
                track.toString()
            }
            addText("TRCK", trackValue)
        }
        addText("TSSE", "AvidTune")
        metadata.lyrics?.trim()?.takeIf { it.isNotEmpty() }?.let { lyrics ->
            framesOut.write(buildId3UsltFrame(lyrics))
        }
        metadata.artworkBytes?.takeIf { it.isNotEmpty() }?.let { art ->
            framesOut.write(buildId3ApicFrame(art, metadata.artworkMimeType))
        }

        val framesBytes = framesOut.toByteArray()
        val id3Header = ByteArray(10)
        id3Header[0] = 'I'.code.toByte()
        id3Header[1] = 'D'.code.toByte()
        id3Header[2] = '3'.code.toByte()
        id3Header[3] = 3.toByte() // ID3v2.3
        id3Header[4] = 0.toByte()
        id3Header[5] = 0.toByte()
        val syncSafeSize = framesBytes.size
        id3Header[6] = ((syncSafeSize ushr 21) and 0x7F).toByte()
        id3Header[7] = ((syncSafeSize ushr 14) and 0x7F).toByte()
        id3Header[8] = ((syncSafeSize ushr 7) and 0x7F).toByte()
        id3Header[9] = (syncSafeSize and 0x7F).toByte()

        val audioStartOffset = detectId3v2EndOffset(inputFile)

        FileOutputStream(outputFile).use { fos ->
            fos.write(id3Header)
            fos.write(framesBytes)
            copyRemaining(inputFile, fos, audioStartOffset)
            fos.flush()
        }
        return true
    }

    private fun detectId3v2EndOffset(file: File): Long {
        if (file.length() < 10L) return 0L
        val head = ByteArray(10)
        FileInputStream(file).use { fis ->
            val n = fis.read(head)
            if (n < 10) return 0L
        }
        if (head[0] != 'I'.code.toByte() || head[1] != 'D'.code.toByte() || head[2] != '3'.code.toByte()) {
            return 0L
        }
        val flags = head[5].toInt() and 0xFF
        val size = ((head[6].toInt() and 0x7F) shl 21) or
            ((head[7].toInt() and 0x7F) shl 14) or
            ((head[8].toInt() and 0x7F) shl 7) or
            (head[9].toInt() and 0x7F)
        val footerSize = if ((flags and 0x10) != 0) 10L else 0L
        val total = 10L + size.toLong() + footerSize
        return if (total in 10L..file.length()) total else 0L
    }

    private fun buildId3TextFrame(frameId: String, text: String): ByteArray {
        val textBytes = text.toByteArray(StandardCharsets.UTF_16LE)
        val payload = ByteArrayOutputStream(3 + textBytes.size)
        payload.write(0x01) // UTF-16 with BOM
        payload.write(0xFF)
        payload.write(0xFE)
        payload.write(textBytes)
        return wrapId3v23Frame(frameId, payload.toByteArray())
    }

    private fun buildId3UsltFrame(lyrics: String): ByteArray {
        val lyricsBytes = lyrics.toByteArray(StandardCharsets.UTF_16LE)
        val payload = ByteArrayOutputStream(8 + lyricsBytes.size)
        payload.write(0x01) // UTF-16 with BOM
        payload.write("und".toByteArray(StandardCharsets.US_ASCII))
        payload.write(0x00) // Empty content descriptor (UTF-16 null terminator)
        payload.write(0x00)
        payload.write(0xFF) // Text BOM
        payload.write(0xFE)
        payload.write(lyricsBytes)
        return wrapId3v23Frame("USLT", payload.toByteArray())
    }

    private fun buildId3ApicFrame(artwork: ByteArray, mimeType: String): ByteArray {
        val cleanMime = mimeType.ifBlank { "image/jpeg" }.toByteArray(StandardCharsets.ISO_8859_1)
        val payload = ByteArrayOutputStream(cleanMime.size + 4 + artwork.size)
        payload.write(0x00) // ISO-8859-1 for MIME & description
        payload.write(cleanMime)
        payload.write(0x00) // MIME null terminator
        payload.write(0x03) // Picture type: Front cover
        payload.write(0x00) // Empty description null terminator
        payload.write(artwork)
        return wrapId3v23Frame("APIC", payload.toByteArray())
    }

    private fun wrapId3v23Frame(frameId: String, payload: ByteArray): ByteArray {
        val out = ByteArray(10 + payload.size)
        val idBytes = frameId.toByteArray(StandardCharsets.US_ASCII)
        System.arraycopy(idBytes, 0, out, 0, 4)
        writeUInt32BE(out, 4, payload.size.toLong())
        out[8] = 0
        out[9] = 0
        System.arraycopy(payload, 0, out, 10, payload.size)
        return out
    }

    // ============================================================================================
    // Binary Helpers
    // ============================================================================================

    private fun writeInt32LE(out: ByteArrayOutputStream, value: Int) {
        out.write(value and 0xFF)
        out.write((value ushr 8) and 0xFF)
        out.write((value ushr 16) and 0xFF)
        out.write((value ushr 24) and 0xFF)
    }

    private fun readUInt32BE(buf: ByteArray, offset: Int): Long {
        return ((buf[offset].toLong() and 0xFFL) shl 24) or
            ((buf[offset + 1].toLong() and 0xFFL) shl 16) or
            ((buf[offset + 2].toLong() and 0xFFL) shl 8) or
            (buf[offset + 3].toLong() and 0xFFL)
    }

    private fun writeUInt32BE(buf: ByteArray, offset: Int, value: Long) {
        buf[offset] = ((value ushr 24) and 0xFFL).toByte()
        buf[offset + 1] = ((value ushr 16) and 0xFFL).toByte()
        buf[offset + 2] = ((value ushr 8) and 0xFFL).toByte()
        buf[offset + 3] = (value and 0xFFL).toByte()
    }

    private fun readInt64BE(buf: ByteArray, offset: Int): Long {
        var v = 0L
        for (i in 0 until 8) {
            v = (v shl 8) or (buf[offset + i].toLong() and 0xFFL)
        }
        return v
    }

    private fun writeInt64BE(buf: ByteArray, offset: Int, value: Long) {
        for (i in 0 until 8) {
            buf[offset + i] = ((value ushr ((7 - i) * 8)) and 0xFFL).toByte()
        }
    }

    private fun copyRange(fis: FileInputStream, fos: FileOutputStream, start: Long, length: Long) {
        val buf = ByteArray(64 * 1024)
        var remaining = length
        while (remaining > 0) {
            val toRead = minOf(remaining, buf.size.toLong()).toInt()
            val n = fis.read(buf, 0, toRead)
            if (n <= 0) break
            fos.write(buf, 0, n)
            remaining -= n
        }
    }

    private fun copyRemaining(inputFile: File, fos: FileOutputStream, offset: Long) {
        RandomAccessFile(inputFile, "r").use { raf ->
            raf.seek(offset)
            val buf = ByteArray(64 * 1024)
            copyRafToStream(raf, fos, inputFile.length() - offset, buf)
        }
    }

    private fun copyRafToStream(raf: RandomAccessFile, fos: FileOutputStream, length: Long, buf: ByteArray) {
        var remaining = length
        while (remaining > 0) {
            val toRead = minOf(remaining, buf.size.toLong()).toInt()
            val n = raf.read(buf, 0, toRead)
            if (n <= 0) break
            fos.write(buf, 0, n)
            remaining -= n
        }
    }
}
