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
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs

object AudioEffectsExportProcessor {
    private const val TIMEOUT_US = 10_000L
    private const val DEFAULT_AAC_BITRATE = 192_000

    fun hasEffects(tempo: Float, pitch: Float): Boolean =
        abs(tempo - 1.0f) > 0.01f || abs(pitch - 1.0f) > 0.01f

    @OptIn(UnstableApi::class)
    suspend fun processToM4a(
        inputFile: File,
        outputFile: File,
        tempo: Float,
        pitch: Float,
        awaitIfPaused: suspend () -> Unit = {},
    ) {
        val safeTempo = tempo.coerceIn(0.25f, 3.0f)
        val safePitch = pitch.coerceIn(0.25f, 3.0f)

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
            var audioTrackIndex = -1
            var inputFormat: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val fmt = extractor.getTrackFormat(i)
                val mime = fmt.getString(MediaFormat.KEY_MIME)
                if (mime != null && mime.startsWith("audio/")) {
                    audioTrackIndex = i
                    inputFormat = fmt
                    break
                }
            }
            require(audioTrackIndex >= 0 && inputFormat != null) {
                "No audio track found in exported source"
            }

            extractor.selectTrack(audioTrackIndex)
            val inputMime = inputFormat.getString(MediaFormat.KEY_MIME)!!
            var sampleRate = inputFormat.getIntegerOrDefault(MediaFormat.KEY_SAMPLE_RATE, 44100)
            var channelCount = inputFormat.getIntegerOrDefault(MediaFormat.KEY_CHANNEL_COUNT, 2).coerceIn(1, 2)

            decoder = MediaCodec.createDecoderByType(inputMime)
            decoder.configure(inputFormat, null, null, 0)
            decoder.start()

            var sonicConfigured = false
            var totalOutputPcmBytes = 0L

            fun ensureSonicAndEncoder(rate: Int, channels: Int) {
                if (sonicConfigured && encoder != null && rate == sampleRate && channels == channelCount) {
                    return
                }
                sampleRate = rate
                channelCount = channels.coerceIn(1, 2)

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
                        setInteger(MediaFormat.KEY_BIT_RATE, DEFAULT_AAC_BITRATE)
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

            fun drainEncoder(endOfStream: Boolean) {
                val enc = encoder ?: return
                val mx = muxer ?: return

                if (endOfStream) {
                    val idx = enc.dequeueInputBuffer(TIMEOUT_US)
                    if (idx >= 0) {
                        val ptsUs = computePcmPtsUs(totalOutputPcmBytes, sampleRate, channelCount)
                        enc.queueInputBuffer(idx, 0, 0, ptsUs, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                    }
                }

                while (true) {
                    val outIndex = enc.dequeueOutputBuffer(encoderBufferInfo, TIMEOUT_US)
                    when {
                        outIndex == MediaCodec.INFO_TRY_AGAIN_LATER -> {
                            if (!endOfStream) break
                        }
                        outIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            if (!muxerStarted) {
                                muxerTrackIndex = mx.addTrack(enc.outputFormat)
                                mx.start()
                                muxerStarted = true
                            }
                        }
                        outIndex >= 0 -> {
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
                            if (isEos) break
                        }
                    }
                }
            }

            fun feedPcmToEncoder(pcmBuffer: ByteBuffer) {
                val enc = encoder ?: return
                while (pcmBuffer.hasRemaining()) {
                    val inputIndex = enc.dequeueInputBuffer(TIMEOUT_US)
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
                        drainEncoder(false)
                    }
                }
                drainEncoder(false)
            }

            fun drainSonic() {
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

                if (!extractorEos) {
                    val inIndex = decoder.dequeueInputBuffer(TIMEOUT_US)
                    if (inIndex >= 0) {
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
                }

                val outIndex = decoder.dequeueOutputBuffer(decoderBufferInfo, TIMEOUT_US)
                when {
                    outIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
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
                            val pcmChunk = ByteBuffer.allocateDirect(decoderBufferInfo.size)
                                .order(ByteOrder.nativeOrder())
                            pcmChunk.put(decodedBuffer)
                            pcmChunk.flip()

                            sonic.queueInput(pcmChunk)
                            drainSonic()
                        }

                        val isEos = (decoderBufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0
                        decoder.releaseOutputBuffer(outIndex, false)
                        if (isEos) {
                            decoderEos = true
                        }
                    }
                }
            }

            if (sonicConfigured) {
                sonic.queueEndOfStream()
                drainSonic()
                drainEncoder(endOfStream = true)
            }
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

    private fun computePcmPtsUs(pcmBytes: Long, sampleRate: Int, channelCount: Int): Long {
        val bytesPerSecond = sampleRate.toLong().coerceAtLeast(1L) * channelCount.toLong().coerceAtLeast(1L) * 2L
        return (pcmBytes * 1_000_000L) / bytesPerSecond
    }

    private fun MediaFormat.getIntegerOrDefault(key: String, default: Int): Int {
        return if (containsKey(key)) getInteger(key) else default
    }
}
