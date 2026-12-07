package com.cgens67.avidtune.utils

import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.SonicAudioProcessor
import androidx.media3.common.util.UnstableApi
import de.sciss.jump3r.mp3.BitStream
import de.sciss.jump3r.mp3.GainAnalysis
import de.sciss.jump3r.mp3.GetAudio
import de.sciss.jump3r.mp3.ID3Tag
import de.sciss.jump3r.mp3.Lame
import de.sciss.jump3r.mp3.LameGlobalFlags
import de.sciss.jump3r.mp3.MPEGMode
import de.sciss.jump3r.mp3.Parse
import de.sciss.jump3r.mp3.Presets
import de.sciss.jump3r.mp3.Quantize
import de.sciss.jump3r.mp3.QuantizePVT
import de.sciss.jump3r.mp3.Reservoir
import de.sciss.jump3r.mp3.Takehiro
import de.sciss.jump3r.mp3.VBRTag
import de.sciss.jump3r.mp3.VbrMode
import de.sciss.jump3r.mp3.Version
import de.sciss.jump3r.mpg.Common
import de.sciss.jump3r.mpg.Interface
import de.sciss.jump3r.mpg.MPGLib
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs

object AudioEffectsExportProcessor {
    private const val POLL_TIMEOUT_US = 0L
    private const val DEFAULT_AAC_BITRATE = 192_000
    private const val DEFAULT_MP3_BITRATE_KBPS = 192
    private const val PROGRESS_UPDATE_INTERVAL_MS = 120L

    private val VALID_MP3_BITRATES = intArrayOf(32, 40, 48, 56, 64, 80, 96, 112, 128, 160, 192, 224, 256, 320)

    fun hasEffects(tempo: Float, pitch: Float): Boolean =
        abs(tempo - 1.0f) > 0.01f || abs(pitch - 1.0f) > 0.01f

    @OptIn(UnstableApi::class)
    suspend fun processToM4a(
        inputFile: File,
        outputFile: File,
        tempo: Float,
        pitch: Float,
        targetBitrateBps: Int = DEFAULT_AAC_BITRATE,
        onProgress: (Float) -> Unit = {},
        awaitIfPaused: suspend () -> Unit = {},
    ) {
        val safeTempo = tempo.coerceIn(0.25f, 3.0f)
        val safePitch = pitch.coerceIn(0.25f, 3.0f)
        val safeBitrate = targetBitrateBps.coerceIn(48_000, 320_000)

        val extractor = MediaExtractor()
        var decoder: MediaCodec? = null
        var encoder: MediaCodec? = null
        var muxer: MediaMuxer? = null
        var muxerStarted = false
        var muxerTrackIndex = -1

        val sonic = SonicAudioProcessor().apply {
            setSpeed(safeTempo)
            setPitch(safePitch)
        }

        try {
            extractor.setDataSource(inputFile.absolutePath)
            val (audioTrackIndex, inputFormat) = findAudioTrack(extractor)
            extractor.selectTrack(audioTrackIndex)

            val inputMime = inputFormat.getString(MediaFormat.KEY_MIME)!!
            val totalDurationUs = inputFormat.getLongOrDefault(MediaFormat.KEY_DURATION, 0L)
            var sampleRate = inputFormat.getIntegerOrDefault(MediaFormat.KEY_SAMPLE_RATE, 44100)
            var channelCount = inputFormat.getIntegerOrDefault(MediaFormat.KEY_CHANNEL_COUNT, 2).coerceIn(1, 2)

            decoder = MediaCodec.createDecoderByType(inputMime)
            decoder.configure(inputFormat, null, null, 0)
            decoder.start()

            var sonicConfigured = false
            var totalOutputPcmBytes = 0L
            var encoderEosQueued = false
            var encoderEosSeen = false
            var lastProgressEmitMs = 0L
            var reusablePcmBuffer = ByteBuffer.allocateDirect(65536).order(ByteOrder.nativeOrder())

            fun ensureSonicAndEncoder(rate: Int, channels: Int) {
                val clampedChannels = channels.coerceIn(1, 2)
                if (sonicConfigured && encoder != null && rate == sampleRate && clampedChannels == channelCount) {
                    return
                }
                sampleRate = rate
                channelCount = clampedChannels

                sonic.configure(
                    AudioProcessor.AudioFormat(sampleRate, channelCount, C.ENCODING_PCM_16BIT)
                )
                sonic.flush()
                sonicConfigured = true

                if (encoder == null) {
                    val encodeFormat = MediaFormat.createAudioFormat(
                        MediaFormat.MIMETYPE_AUDIO_AAC,
                        sampleRate,
                        channelCount
                    ).apply {
                        setInteger(
                            MediaFormat.KEY_AAC_PROFILE,
                            MediaCodecInfo.CodecProfileLevel.AACObjectLC
                        )
                        setInteger(MediaFormat.KEY_BIT_RATE, safeBitrate)
                        setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 65536)
                    }
                    encoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC).apply {
                        configure(encodeFormat, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
                        start()
                    }
                    if (outputFile.exists()) {
                        outputFile.delete()
                    }
                    muxer = MediaMuxer(
                        outputFile.absolutePath,
                        MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4
                    )
                }
            }

            val encoderBufferInfo = MediaCodec.BufferInfo()
            val decoderBufferInfo = MediaCodec.BufferInfo()

            fun drainEncoderOnce(): Boolean {
                val enc = encoder ?: return false
                val mx = muxer ?: return false
                var madeProgress = false

                while (!encoderEosSeen) {
                    val outIndex = enc.dequeueOutputBuffer(encoderBufferInfo, POLL_TIMEOUT_US)
                    when {
                        outIndex == MediaCodec.INFO_TRY_AGAIN_LATER -> break
                        outIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            madeProgress = true
                            if (!muxerStarted) {
                                muxerTrackIndex = mx.addTrack(enc.outputFormat)
                                mx.start()
                                muxerStarted = true
                            }
                        }
                        outIndex >= 0 -> {
                            madeProgress = true
                            val encodedData = enc.getOutputBuffer(outIndex)
                            if ((encoderBufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0) {
                                encoderBufferInfo.size = 0
                            }
                            if (encoderBufferInfo.size > 0 && muxerStarted && muxerTrackIndex >= 0 && encodedData != null) {
                                encodedData.position(encoderBufferInfo.offset)
                                encodedData.limit(encoderBufferInfo.offset + encoderBufferInfo.size)
                                mx.writeSampleData(muxerTrackIndex, encodedData, encoderBufferInfo)
                            }
                            val isEos = (encoderBufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0
                            enc.releaseOutputBuffer(outIndex, false)
                            if (isEos) {
                                encoderEosSeen = true
                                break
                            }
                        }
                    }
                }
                return madeProgress
            }

            suspend fun feedPcmToEncoder(pcmBuffer: ByteBuffer) {
                val enc = encoder ?: return
                while (pcmBuffer.hasRemaining()) {
                    currentCoroutineContext().ensureActive()
                    awaitIfPaused()
                    val inputIndex = enc.dequeueInputBuffer(POLL_TIMEOUT_US)
                    if (inputIndex >= 0) {
                        val encInput = enc.getInputBuffer(inputIndex) ?: break
                        encInput.clear()
                        val toCopy = minOf(pcmBuffer.remaining(), encInput.remaining())
                        val oldLimit = pcmBuffer.limit()
                        pcmBuffer.limit(pcmBuffer.position() + toCopy)
                        encInput.put(pcmBuffer)
                        pcmBuffer.limit(oldLimit)

                        val ptsUs = computePcmPtsUs(totalOutputPcmBytes, sampleRate, channelCount)
                        totalOutputPcmBytes += toCopy.toLong()
                        enc.queueInputBuffer(inputIndex, 0, toCopy, ptsUs, 0)
                    } else {
                        if (!drainEncoderOnce()) {
                            delay(1)
                        }
                    }
                }
                drainEncoderOnce()
            }

            suspend fun drainSonic() {
                while (true) {
                    val processed = sonic.output
                    if (!processed.hasRemaining()) break
                    feedPcmToEncoder(processed)
                }
            }

            var extractorEos = false
            var decoderEos = false

            while (!decoderEos) {
                currentCoroutineContext().ensureActive()
                awaitIfPaused()
                var didWork = false

                while (!extractorEos) {
                    val inIndex = decoder.dequeueInputBuffer(POLL_TIMEOUT_US)
                    if (inIndex < 0) break
                    didWork = true
                    val inBuffer = decoder.getInputBuffer(inIndex)!!
                    val sampleSize = extractor.readSampleData(inBuffer, 0)
                    if (sampleSize < 0) {
                        decoder.queueInputBuffer(inIndex, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                        extractorEos = true
                    } else {
                        val sampleTimeUs = extractor.sampleTime.coerceAtLeast(0L)
                        decoder.queueInputBuffer(inIndex, 0, sampleSize, sampleTimeUs, 0)
                        extractor.advance()
                    }
                }

                while (!decoderEos) {
                    val outIndex = decoder.dequeueOutputBuffer(decoderBufferInfo, POLL_TIMEOUT_US)
                    when {
                        outIndex == MediaCodec.INFO_TRY_AGAIN_LATER -> break
                        outIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            didWork = true
                            val newFmt = decoder.outputFormat
                            val newRate = newFmt.getIntegerOrDefault(MediaFormat.KEY_SAMPLE_RATE, sampleRate)
                            val newCh = newFmt.getIntegerOrDefault(MediaFormat.KEY_CHANNEL_COUNT, channelCount)
                            if (!sonicConfigured) {
                                sampleRate = newRate
                                channelCount = newCh.coerceIn(1, 2)
                            } else if (newRate != sampleRate || newCh.coerceIn(1, 2) != channelCount) {
                                ensureSonicAndEncoder(newRate, newCh)
                            }
                        }
                        outIndex >= 0 -> {
                            didWork = true
                            val decodedBuffer = decoder.getOutputBuffer(outIndex)
                            if (decodedBuffer != null && decoderBufferInfo.size > 0) {
                                if (!sonicConfigured) {
                                    val fmt = decoder.outputFormat
                                    val detectedRate = fmt.getIntegerOrDefault(MediaFormat.KEY_SAMPLE_RATE, sampleRate)
                                    val detectedCh = fmt.getIntegerOrDefault(MediaFormat.KEY_CHANNEL_COUNT, channelCount)
                                    ensureSonicAndEncoder(detectedRate, detectedCh)
                                }
                                decodedBuffer.position(decoderBufferInfo.offset)
                                decodedBuffer.limit(decoderBufferInfo.offset + decoderBufferInfo.size)

                                if (reusablePcmBuffer.capacity() < decoderBufferInfo.size) {
                                    reusablePcmBuffer = ByteBuffer
                                        .allocateDirect(decoderBufferInfo.size)
                                        .order(ByteOrder.nativeOrder())
                                }
                                reusablePcmBuffer.clear()
                                reusablePcmBuffer.put(decodedBuffer)
                                reusablePcmBuffer.flip()

                                sonic.queueInput(reusablePcmBuffer)
                                drainSonic()
                            }

                            if (totalDurationUs > 0L) {
                                val now = System.currentTimeMillis()
                                if (now - lastProgressEmitMs >= PROGRESS_UPDATE_INTERVAL_MS) {
                                    val frac = (decoderBufferInfo.presentationTimeUs.toFloat() / totalDurationUs.toFloat())
                                        .coerceIn(0f, 0.96f)
                                    onProgress(frac)
                                    lastProgressEmitMs = now
                                }
                            }

                            val isEos = (decoderBufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0
                            decoder.releaseOutputBuffer(outIndex, false)
                            if (isEos) {
                                decoderEos = true
                            }
                        }
                    }
                }

                if (!didWork && !decoderEos) {
                    delay(1)
                }
            }

            if (sonicConfigured) {
                sonic.queueEndOfStream()
                drainSonic()

                val enc = encoder
                if (enc != null) {
                    var stallIterations = 0
                    while (!encoderEosSeen && stallIterations < 2000) {
                        currentCoroutineContext().ensureActive()
                        awaitIfPaused()
                        var didFlushWork = false
                        if (!encoderEosQueued) {
                            val idx = enc.dequeueInputBuffer(POLL_TIMEOUT_US)
                            if (idx >= 0) {
                                val ptsUs = computePcmPtsUs(totalOutputPcmBytes, sampleRate, channelCount)
                                enc.queueInputBuffer(idx, 0, 0, ptsUs, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                encoderEosQueued = true
                                didFlushWork = true
                            }
                        }
                        if (drainEncoderOnce()) {
                            didFlushWork = true
                        }
                        if (!didFlushWork) {
                            stallIterations++
                            delay(2)
                        } else {
                            stallIterations = 0
                        }
                    }
                }
            }
            onProgress(1f)
        } finally {
            runCatching { sonic.reset() }
            runCatching { extractor.release() }
            runCatching {
                decoder?.stop()
                decoder?.release()
            }
            runCatching {
                encoder?.stop()
                encoder?.release()
            }
            runCatching {
                if (muxerStarted) {
                    muxer?.stop()
                }
                muxer?.release()
            }
        }
    }

    @OptIn(UnstableApi::class)
    suspend fun processToMp3(
        inputFile: File,
        outputFile: File,
        tempo: Float = 1.0f,
        pitch: Float = 1.0f,
        targetBitrateKbps: Int = DEFAULT_MP3_BITRATE_KBPS,
        onProgress: (Float) -> Unit = {},
        awaitIfPaused: suspend () -> Unit = {},
    ) {
        val safeTempo = tempo.coerceIn(0.25f, 3.0f)
        val safePitch = pitch.coerceIn(0.25f, 3.0f)
        val applyEffects = hasEffects(safeTempo, safePitch)
        val safeBitrateKbps = snapMp3Bitrate(targetBitrateKbps)

        val extractor = MediaExtractor()
        var decoder: MediaCodec? = null
        var lame: Lame? = null
        var gfp: LameGlobalFlags? = null
        var fos: BufferedOutputStream? = null

        val sonic = if (applyEffects) {
            SonicAudioProcessor().apply {
                setSpeed(safeTempo)
                setPitch(safePitch)
            }
        } else null

        try {
            extractor.setDataSource(inputFile.absolutePath)
            val (audioTrackIndex, inputFormat) = findAudioTrack(extractor)
            extractor.selectTrack(audioTrackIndex)

            val inputMime = inputFormat.getString(MediaFormat.KEY_MIME)!!
            val totalDurationUs = inputFormat.getLongOrDefault(MediaFormat.KEY_DURATION, 0L)
            var sampleRate = inputFormat.getIntegerOrDefault(MediaFormat.KEY_SAMPLE_RATE, 44100)
            var channelCount = inputFormat.getIntegerOrDefault(MediaFormat.KEY_CHANNEL_COUNT, 2).coerceIn(1, 2)

            decoder = MediaCodec.createDecoderByType(inputMime)
            decoder.configure(inputFormat, null, null, 0)
            decoder.start()

            var sonicConfigured = false
            var lameInitialized = false
            var lastProgressEmitMs = 0L
            var reusablePcmBuffer = ByteBuffer.allocateDirect(65536).order(ByteOrder.nativeOrder())

            var leftSamples = IntArray(4096)
            var rightSamples = IntArray(4096)
            var mp3OutBuf = ByteArray(16384)
            var leftOverByte: Byte? = null

            fun ensurePipeline(rate: Int, channels: Int) {
                val clampedCh = channels.coerceIn(1, 2)
                if (lameInitialized) return
                sampleRate = rate
                channelCount = clampedCh

                if (sonic != null && !sonicConfigured) {
                    sonic.configure(
                        AudioProcessor.AudioFormat(sampleRate, channelCount, C.ENCODING_PCM_16BIT)
                    )
                    sonic.flush()
                    sonicConfigured = true
                }

                val instance = createInitializedLame()
                val flags = instance.lame_init()
                    ?: throw IllegalStateException("Failed to initialize MP3 encoder")
                flags.num_channels = channelCount
                flags.in_samplerate = sampleRate
                flags.out_samplerate = selectValidMp3SampleRate(sampleRate)
                flags.brate = safeBitrateKbps
                flags.mode = if (channelCount == 1) MPEGMode.MONO else MPEGMode.JOINT_STEREO
                flags.quality = 2
                flags.VBR = VbrMode.vbr_off
                flags.bWriteVbrTag = false
                flags.write_id3tag_automatic = false

                val rc = instance.lame_init_params(flags)
                if (rc < 0) {
                    runCatching { instance.lame_close(flags) }
                    throw IllegalStateException("MP3 encoder init_params failed ($rc)")
                }

                lame = instance
                gfp = flags
                lameInitialized = true

                if (outputFile.exists()) {
                    outputFile.delete()
                }
                fos = BufferedOutputStream(FileOutputStream(outputFile), 64 * 1024)
            }

            fun encodePcmBufferToMp3(pcm: ByteBuffer) {
                val encLame = lame ?: return
                val encGfp = gfp ?: return
                val out = fos ?: return

                if (!pcm.hasRemaining()) return
                pcm.order(ByteOrder.LITTLE_ENDIAN)

                val byteCount = pcm.remaining() + (if (leftOverByte != null) 1 else 0)
                val bytesPerFrame = 2 * channelCount
                val frameCount = byteCount / bytesPerFrame
                if (frameCount <= 0) {
                    if (pcm.hasRemaining() && leftOverByte == null) {
                        leftOverByte = pcm.get()
                    }
                    return
                }

                if (leftSamples.size < frameCount) {
                    leftSamples = IntArray(frameCount)
                    rightSamples = IntArray(frameCount)
                }

                fun nextSampleScaled(): Int {
                    val b0 = leftOverByte?.also { leftOverByte = null } ?: pcm.get()
                    val b1 = pcm.get()
                    val sample16 = ((b1.toInt() shl 8) or (b0.toInt() and 0xFF)).toShort()
                    return sample16.toInt() shl 16
                }

                for (i in 0 until frameCount) {
                    val left = nextSampleScaled()
                    leftSamples[i] = left
                    rightSamples[i] = if (channelCount > 1) nextSampleScaled() else left
                }
                if (pcm.hasRemaining()) {
                    leftOverByte = pcm.get()
                }

                val neededMp3Size = (frameCount * 5) / 4 + 7200
                if (mp3OutBuf.size < neededMp3Size) {
                    mp3OutBuf = ByteArray(neededMp3Size)
                }

                val encodedBytes = encLame.lame_encode_buffer_int(
                    encGfp,
                    leftSamples,
                    rightSamples,
                    frameCount,
                    mp3OutBuf,
                    0,
                    mp3OutBuf.size
                )
                if (encodedBytes < 0) {
                    throw IllegalStateException("MP3 encoding failed with code $encodedBytes")
                }
                if (encodedBytes > 0) {
                    out.write(mp3OutBuf, 0, encodedBytes)
                }
            }

            fun drainSonicToMp3() {
                val proc = sonic ?: return
                while (true) {
                    val outPcm = proc.output
                    if (!outPcm.hasRemaining()) break
                    encodePcmBufferToMp3(outPcm)
                }
            }

            val decoderBufferInfo = MediaCodec.BufferInfo()
            var extractorEos = false
            var decoderEos = false

            while (!decoderEos) {
                currentCoroutineContext().ensureActive()
                awaitIfPaused()
                var didWork = false

                while (!extractorEos) {
                    val inIndex = decoder.dequeueInputBuffer(POLL_TIMEOUT_US)
                    if (inIndex < 0) break
                    didWork = true
                    val inBuffer = decoder.getInputBuffer(inIndex)!!
                    val sampleSize = extractor.readSampleData(inBuffer, 0)
                    if (sampleSize < 0) {
                        decoder.queueInputBuffer(inIndex, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                        extractorEos = true
                    } else {
                        val sampleTimeUs = extractor.sampleTime.coerceAtLeast(0L)
                        decoder.queueInputBuffer(inIndex, 0, sampleSize, sampleTimeUs, 0)
                        extractor.advance()
                    }
                }

                while (!decoderEos) {
                    val outIndex = decoder.dequeueOutputBuffer(decoderBufferInfo, POLL_TIMEOUT_US)
                    when {
                        outIndex == MediaCodec.INFO_TRY_AGAIN_LATER -> break
                        outIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            didWork = true
                            val newFmt = decoder.outputFormat
                            val newRate = newFmt.getIntegerOrDefault(MediaFormat.KEY_SAMPLE_RATE, sampleRate)
                            val newCh = newFmt.getIntegerOrDefault(MediaFormat.KEY_CHANNEL_COUNT, channelCount)
                            if (!lameInitialized) {
                                sampleRate = newRate
                                channelCount = newCh.coerceIn(1, 2)
                            }
                        }
                        outIndex >= 0 -> {
                            didWork = true
                            val decodedBuffer = decoder.getOutputBuffer(outIndex)
                            if (decodedBuffer != null && decoderBufferInfo.size > 0) {
                                if (!lameInitialized) {
                                    val fmt = decoder.outputFormat
                                    val detectedRate = fmt.getIntegerOrDefault(MediaFormat.KEY_SAMPLE_RATE, sampleRate)
                                    val detectedCh = fmt.getIntegerOrDefault(MediaFormat.KEY_CHANNEL_COUNT, channelCount)
                                    ensurePipeline(detectedRate, detectedCh)
                                }

                                decodedBuffer.position(decoderBufferInfo.offset)
                                decodedBuffer.limit(decoderBufferInfo.offset + decoderBufferInfo.size)

                                if (sonic != null) {
                                    if (reusablePcmBuffer.capacity() < decoderBufferInfo.size) {
                                        reusablePcmBuffer = ByteBuffer
                                            .allocateDirect(decoderBufferInfo.size)
                                            .order(ByteOrder.nativeOrder())
                                    }
                                    reusablePcmBuffer.clear()
                                    reusablePcmBuffer.put(decodedBuffer)
                                    reusablePcmBuffer.flip()
                                    sonic.queueInput(reusablePcmBuffer)
                                    drainSonicToMp3()
                                } else {
                                    encodePcmBufferToMp3(decodedBuffer)
                                }
                            }

                            if (totalDurationUs > 0L) {
                                val now = System.currentTimeMillis()
                                if (now - lastProgressEmitMs >= PROGRESS_UPDATE_INTERVAL_MS) {
                                    val frac = (decoderBufferInfo.presentationTimeUs.toFloat() / totalDurationUs.toFloat())
                                        .coerceIn(0f, 0.96f)
                                    onProgress(frac)
                                    lastProgressEmitMs = now
                                }
                            }

                            val isEos = (decoderBufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0
                            decoder.releaseOutputBuffer(outIndex, false)
                            if (isEos) {
                                decoderEos = true
                            }
                        }
                    }
                }

                if (!didWork && !decoderEos) {
                    delay(1)
                }
            }

            if (sonic != null && sonicConfigured) {
                sonic.queueEndOfStream()
                drainSonicToMp3()
            }

            val encLame = lame
            val encGfp = gfp
            val out = fos
            if (encLame != null && encGfp != null && out != null) {
                val flushed = encLame.lame_encode_flush(encGfp, mp3OutBuf, 0, mp3OutBuf.size)
                if (flushed > 0) {
                    out.write(mp3OutBuf, 0, flushed)
                }
                out.flush()
            }
            onProgress(1f)
        } finally {
            runCatching { sonic?.reset() }
            runCatching { fos?.close() }
            val encLame = lame
            val encGfp = gfp
            if (encLame != null && encGfp != null) {
                runCatching { encLame.lame_close(encGfp) }
            }
            runCatching { extractor.release() }
            runCatching {
                decoder?.stop()
                decoder?.release()
            }
        }
    }

    private fun createInitializedLame(): Lame {
        val lame = Lame()
        val ga = GainAnalysis()
        val bs = BitStream()
        val p = Presets()
        val qupvt = QuantizePVT()
        val qu = Quantize()
        val vbr = VBRTag()
        val ver = Version()
        val id3 = ID3Tag()
        val rv = Reservoir()
        val tak = Takehiro()
        val parse = Parse()
        val mpg = MPGLib()
        val intf = Interface()
        val common = Common()
        val gaud = GetAudio()

        lame.setModules(ga, bs, p, qupvt, qu, vbr, ver, id3, mpg)
        bs.setModules(ga, mpg, ver, vbr)
        id3.setModules(bs, ver)
        p.setModules(lame)
        qu.setModules(bs, rv, qupvt, tak)
        qupvt.setModules(tak, rv, lame.enc.psy)
        rv.setModules(bs)
        tak.setModules(qupvt)
        vbr.setModules(lame, bs, ver)
        gaud.setModules(parse, mpg)
        parse.setModules(ver, id3, p)
        mpg.setModules(intf, common)
        intf.setModules(vbr, common)
        return lame
    }

    private fun snapMp3Bitrate(requestedKbps: Int): Int {
        val target = requestedKbps.coerceIn(32, 320)
        return VALID_MP3_BITRATES.minByOrNull { abs(it - target) } ?: DEFAULT_MP3_BITRATE_KBPS
    }

    private fun selectValidMp3SampleRate(inputSampleRate: Int): Int {
        val supported = intArrayOf(8000, 11025, 12000, 16000, 22050, 24000, 32000, 44100, 48000)
        if (inputSampleRate in supported) return inputSampleRate
        return supported.minByOrNull { abs(it - inputSampleRate) } ?: 44100
    }

    private fun findAudioTrack(extractor: MediaExtractor): Pair<Int, MediaFormat> {
        for (i in 0 until extractor.trackCount) {
            val fmt = extractor.getTrackFormat(i)
            val mime = fmt.getString(MediaFormat.KEY_MIME)
            if (mime != null && mime.startsWith("audio/")) {
                return i to fmt
            }
        }
        throw IllegalArgumentException("No audio track found in exported source")
    }

    private fun computePcmPtsUs(pcmBytes: Long, sampleRate: Int, channelCount: Int): Long {
        val bytesPerSecond = sampleRate.toLong().coerceAtLeast(1L) * channelCount.toLong().coerceAtLeast(1L) * 2L
        return (pcmBytes * 1_000_000L) / bytesPerSecond
    }

    private fun MediaFormat.getIntegerOrDefault(key: String, default: Int): Int {
        return if (containsKey(key)) getInteger(key) else default
    }

    private fun MediaFormat.getLongOrDefault(key: String, default: Long): Long {
        return if (containsKey(key)) getLong(key) else default
    }
}
