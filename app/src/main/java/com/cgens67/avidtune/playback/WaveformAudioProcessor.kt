package com.cgens67.avidtune.playback

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.util.UnstableApi
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.sqrt

/**
 * Thread-safe snapshot of real-time PCM audio energy and downsampled waveform trace
 * captured directly from ExoPlayer's decoded audio pipeline (no RECORD_AUDIO permission).
 */
object LiveWaveformState {
    const val HISTORY_SIZE = 128
    const val LIVE_WAVE_SAMPLES = 96
    const val TRACK_BUCKETS = 160

    @Volatile
    var currentAmplitude: Float = 0f
        private set

    @Volatile
    var peakAmplitude: Float = 0f
        private set

    @Volatile
    var zeroCrossingRate: Float = 0f
        private set

    @Volatile
    var writeIndex: Int = 0
        private set

    @Volatile
    var lastUpdateNanos: Long = 0L
        private set

    private val recentRms: FloatArray = FloatArray(HISTORY_SIZE)
    private val recentPeak: FloatArray = FloatArray(HISTORY_SIZE)
    private val liveWaveTrace: FloatArray = FloatArray(LIVE_WAVE_SAMPLES)

    private var trackMediaId: String? = null
    private val trackPeak: FloatArray = FloatArray(TRACK_BUCKETS)
    private val trackRms: FloatArray = FloatArray(TRACK_BUCKETS)
    private val trackZcr: FloatArray = FloatArray(TRACK_BUCKETS)
    private val trackFilled: BooleanArray = BooleanArray(TRACK_BUCKETS)

    @Volatile
    var trackVersion: Int = 0
        private set

    internal fun onAudioFrame(
        rms: Float,
        peak: Float,
        zcr: Float,
        waveSamples: FloatArray,
    ) {
        // Wide dynamic range: silence stays truly flat, drops & kicks pop dramatically
        val gatedRms = if (rms < 0.012f) 0f else rms
        val gatedPeak = if (peak < 0.02f) 0f else peak
        val clampedRms = gatedRms.coerceIn(0f, 1f)
        val clampedPeak = gatedPeak.coerceIn(0f, 1f)
        val clampedZcr = zcr.coerceIn(0f, 1f)

        // Very snappy attack for drum/vocal transients, clean decay without smearing into mush
        val prev = currentAmplitude
        val next = if (clampedRms > prev) {
            prev + (clampedRms - prev) * 0.72f
        } else {
            prev + (clampedRms - prev) * 0.28f
        }
        currentAmplitude = if (next < 0.008f) 0f else next

        val prevPeak = peakAmplitude
        peakAmplitude = if (clampedPeak > prevPeak) {
            clampedPeak
        } else {
            (prevPeak * 0.80f).coerceAtLeast(next)
        }

        val prevZcr = zeroCrossingRate
        zeroCrossingRate = prevZcr + (clampedZcr - prevZcr) * 0.35f

        val idx = writeIndex
        recentRms[idx] = next
        recentPeak[idx] = clampedPeak
        writeIndex = (idx + 1) % HISTORY_SIZE

        // Store the actual signed waveform snapshot (fast low-lag blend to prevent jitter)
        val n = minOf(waveSamples.size, LIVE_WAVE_SAMPLES)
        for (i in 0 until n) {
            liveWaveTrace[i] = liveWaveTrace[i] * 0.22f + waveSamples[i] * 0.78f
        }

        lastUpdateNanos = System.nanoTime()
    }

    internal fun resetLiveEnergy() {
        currentAmplitude = 0f
        peakAmplitude = 0f
        zeroCrossingRate = 0f
        liveWaveTrace.fill(0f)
        lastUpdateNanos = System.nanoTime()
    }

    @Synchronized
    fun ensureTrack(mediaId: String?) {
        if (mediaId == trackMediaId) return
        trackMediaId = mediaId
        trackPeak.fill(0f)
        trackRms.fill(0f)
        trackZcr.fill(0f)
        trackFilled.fill(false)
        trackVersion++
    }

    @Synchronized
    fun recordBucket(
        mediaId: String?,
        progressFraction: Float,
        rms: Float,
        peak: Float,
        zcr: Float,
    ) {
        if (mediaId == null) return
        if (mediaId != trackMediaId) {
            ensureTrack(mediaId)
        }
        val idx = (progressFraction.coerceIn(0f, 0.9999f) * TRACK_BUCKETS).toInt()
        val cRms = rms.coerceIn(0f, 1f)
        val cPeak = peak.coerceIn(0f, 1f)
        val cZcr = zcr.coerceIn(0f, 1f)

        if (!trackFilled[idx]) {
            trackRms[idx] = cRms
            trackPeak[idx] = cPeak
            trackZcr[idx] = cZcr
            trackFilled[idx] = true
            trackVersion++
        } else {
            // Preserve real transient peaks inside each bucket while keeping average energy accurate
            trackPeak[idx] = maxOf(trackPeak[idx] * 0.96f, cPeak)
            trackRms[idx] = trackRms[idx] * 0.6f + cRms * 0.4f
            trackZcr[idx] = trackZcr[idx] * 0.7f + cZcr * 0.3f
        }
    }

    @Synchronized
    fun snapshotTrackBuckets(
        mediaId: String?,
        outPeak: FloatArray,
        outRms: FloatArray,
        outZcr: FloatArray,
        outFilled: BooleanArray,
    ) {
        if (mediaId != trackMediaId) {
            outPeak.fill(0f)
            outRms.fill(0f)
            outZcr.fill(0f)
            outFilled.fill(false)
            return
        }
        val n = minOf(outPeak.size, outRms.size, outZcr.size, outFilled.size, TRACK_BUCKETS)
        System.arraycopy(trackPeak, 0, outPeak, 0, n)
        System.arraycopy(trackRms, 0, outRms, 0, n)
        System.arraycopy(trackZcr, 0, outZcr, 0, n)
        System.arraycopy(trackFilled, 0, outFilled, 0, n)
    }

    fun copyLiveWaveTrace(out: FloatArray) {
        val len = minOf(out.size, LIVE_WAVE_SAMPLES)
        System.arraycopy(liveWaveTrace, 0, out, 0, len)
    }

    fun copyRecentEnvelopes(outRms: FloatArray, outPeak: FloatArray) {
        val len = minOf(outRms.size, outPeak.size, HISTORY_SIZE)
        val head = writeIndex
        for (i in 0 until len) {
            val src = (head - len + i + HISTORY_SIZE * 2) % HISTORY_SIZE
            outRms[i] = recentRms[src]
            outPeak[i] = recentPeak[src]
        }
    }
}

/**
 * Zero-allocation pass-through [AudioProcessor] that captures real RMS, peak transient,
 * zero-crossing density, and downsampled signed PCM waveform samples directly from
 * ExoPlayer's decoded audio buffers without modifying audio playback.
 */
@UnstableApi
class WaveformAudioProcessor(
    private val isActiveSource: () -> Boolean,
) : AudioProcessor {

    private var encoding: Int = C.ENCODING_INVALID
    private var channelCount: Int = 0
    private var active: Boolean = false
    private var inputEnded: Boolean = false

    private var copyBuffer: ByteBuffer = AudioProcessor.EMPTY_BUFFER
    private var outputBuffer: ByteBuffer = AudioProcessor.EMPTY_BUFFER
    private val traceScratch: FloatArray = FloatArray(LiveWaveformState.LIVE_WAVE_SAMPLES)

    override fun configure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        val supported = inputAudioFormat.encoding == C.ENCODING_PCM_16BIT ||
            inputAudioFormat.encoding == C.ENCODING_PCM_FLOAT
        if (!supported || inputAudioFormat.channelCount <= 0) {
            active = false
            encoding = C.ENCODING_INVALID
            channelCount = 0
            return AudioProcessor.AudioFormat.NOT_SET
        }
        encoding = inputAudioFormat.encoding
        channelCount = inputAudioFormat.channelCount
        active = true
        return inputAudioFormat
    }

    override fun isActive(): Boolean = active

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining == 0) return

        // Measure energy & real PCM trace before copying, without mutating input position
        if (isActiveSource()) {
            analyzeFrame(inputBuffer, remaining)
        }

        if (copyBuffer.capacity() < remaining) {
            copyBuffer = ByteBuffer.allocateDirect(remaining).order(ByteOrder.nativeOrder())
        } else {
            copyBuffer.clear()
        }
        copyBuffer.put(inputBuffer)
        copyBuffer.flip()
        outputBuffer = copyBuffer
    }

    private fun analyzeFrame(buf: ByteBuffer, byteCount: Int) {
        val startPos = buf.position()
        val ch = channelCount.coerceAtLeast(1)
        val bytesPerSample = if (encoding == C.ENCODING_PCM_FLOAT) 4 else 2
        val frameBytes = ch * bytesPerSample
        val totalFrames = byteCount / frameBytes
        if (totalFrames <= 0) return

        // Downsample into LIVE_WAVE_SAMPLES bins preserving peak polarity inside each bin
        val bins = LiveWaveformState.LIVE_WAVE_SAMPLES
        traceScratch.fill(0f)

        var sumSquares = 0.0
        var maxAbs = 0f
        var zeroCrossings = 0
        var prevSample = 0f
        var sampledCount = 0

        val stride = (totalFrames / 384).coerceAtLeast(1)
        var frameIdx = 0
        while (frameIdx < totalFrames) {
            val baseOffset = startPos + frameIdx * frameBytes
            // Average channels to mono so stereo pans never drop out
            var mono = 0f
            if (encoding == C.ENCODING_PCM_16BIT) {
                for (c in 0 until ch) {
                    mono += buf.getShort(baseOffset + c * 2).toFloat() / 32768f
                }
            } else {
                for (c in 0 until ch) {
                    mono += buf.getFloat(baseOffset + c * 4)
                }
            }
            mono /= ch.toFloat()

            val absVal = abs(mono)
            if (absVal > maxAbs) maxAbs = absVal
            sumSquares += (mono * mono).toDouble()

            if (sampledCount > 0 && ((prevSample >= 0f && mono < 0f) || (prevSample < 0f && mono >= 0f))) {
                zeroCrossings++
            }
            prevSample = mono
            sampledCount++

            // Preserve the strongest positive or negative excursion in each waveform bin
            val binIdx = ((frameIdx.toLong() * bins) / totalFrames).toInt().coerceIn(0, bins - 1)
            if (absVal > abs(traceScratch[binIdx])) {
                traceScratch[binIdx] = (mono * 1.35f).coerceIn(-1f, 1f)
            }

            frameIdx += stride
        }

        if (sampledCount > 0) {
            val rawRms = sqrt(sumSquares / sampledCount).toFloat()
            // Preserve genuine dynamic range (no sqrt compression):
            // quiet intros stay low (~0.05-0.18), loud choruses & drops surge up to 1.0
            val dynamicRms = (rawRms * 2.1f).coerceIn(0f, 1f).pow(1.18f)
            val dynamicPeak = (maxAbs * 1.25f).coerceIn(0f, 1f).pow(1.08f)
            val zcr = (zeroCrossings.toFloat() / sampledCount.toFloat() * 2.4f).coerceIn(0f, 1f)

            LiveWaveformState.onAudioFrame(
                rms = dynamicRms,
                peak = dynamicPeak,
                zcr = zcr,
                waveSamples = traceScratch,
            )
        }
    }

    override fun queueEndOfStream() {
        inputEnded = true
    }

    override fun getOutput(): ByteBuffer {
        val result = outputBuffer
        outputBuffer = AudioProcessor.EMPTY_BUFFER
        return result
    }

    override fun isEnded(): Boolean = inputEnded && outputBuffer === AudioProcessor.EMPTY_BUFFER

    override fun flush() {
        outputBuffer = AudioProcessor.EMPTY_BUFFER
        inputEnded = false
        if (isActiveSource()) {
            LiveWaveformState.resetLiveEnergy()
        }
    }

    override fun reset() {
        flush()
        copyBuffer = AudioProcessor.EMPTY_BUFFER
        active = false
        encoding = C.ENCODING_INVALID
        channelCount = 0
    }
}
