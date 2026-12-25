package com.cgens67.avidtune.playback

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.util.UnstableApi
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.sqrt

/**
 * Thread-safe snapshot of real-time PCM audio energy captured from ExoPlayer's audio pipeline.
 * Requires zero runtime permissions (no Visualizer / RECORD_AUDIO).
 */
object LiveWaveformState {
    const val HISTORY_SIZE = 64
    const val TRACK_BUCKETS = 96

    @Volatile
    var currentAmplitude: Float = 0f
        private set

    @Volatile
    var peakAmplitude: Float = 0f
        private set

    @Volatile
    var writeIndex: Int = 0
        private set

    @Volatile
    var lastUpdateNanos: Long = 0L
        private set

    val recentSamples: FloatArray = FloatArray(HISTORY_SIZE)

    private var trackMediaId: String? = null
    private val trackBuckets: FloatArray = FloatArray(TRACK_BUCKETS)
    private val trackFilled: BooleanArray = BooleanArray(TRACK_BUCKETS)

    @Volatile
    var trackVersion: Int = 0
        private set

    internal fun onAudioEnergy(rms: Float, peak: Float) {
        val clampedRms = rms.coerceIn(0f, 1f)
        val clampedPeak = peak.coerceIn(0f, 1f)

        // Fast attack, smooth release for organic musical motion
        val prev = currentAmplitude
        val next = if (clampedRms > prev) {
            prev + (clampedRms - prev) * 0.52f
        } else {
            prev + (clampedRms - prev) * 0.16f
        }
        currentAmplitude = next

        val prevPeak = peakAmplitude
        peakAmplitude = if (clampedPeak > prevPeak) {
            clampedPeak
        } else {
            (prevPeak * 0.88f).coerceAtLeast(next)
        }

        val idx = writeIndex
        recentSamples[idx] = next
        writeIndex = (idx + 1) % HISTORY_SIZE
        lastUpdateNanos = System.nanoTime()
    }

    internal fun resetLiveEnergy() {
        currentAmplitude = 0f
        peakAmplitude = 0f
        lastUpdateNanos = System.nanoTime()
    }

    @Synchronized
    fun ensureTrack(mediaId: String?) {
        if (mediaId == trackMediaId) return
        trackMediaId = mediaId
        trackBuckets.fill(0f)
        trackFilled.fill(false)
        trackVersion++
    }

    @Synchronized
    fun recordBucket(mediaId: String?, progressFraction: Float, amplitude: Float) {
        if (mediaId == null) return
        if (mediaId != trackMediaId) {
            ensureTrack(mediaId)
        }
        val clamped = amplitude.coerceIn(0f, 1f)
        val idx = (progressFraction.coerceIn(0f, 0.9999f) * TRACK_BUCKETS).toInt()
        if (!trackFilled[idx]) {
            trackBuckets[idx] = clamped
            trackFilled[idx] = true
            trackVersion++
        } else {
            // Smoothly refine bucket if real live audio is stronger or newly sampled
            val blended = trackBuckets[idx] * 0.65f + clamped * 0.35f
            trackBuckets[idx] = blended
        }
    }

    @Synchronized
    fun snapshotTrackBuckets(mediaId: String?, outValues: FloatArray, outFilled: BooleanArray) {
        if (mediaId != trackMediaId) {
            outValues.fill(0f)
            outFilled.fill(false)
            return
        }
        val n = minOf(outValues.size, outFilled.size, TRACK_BUCKETS)
        System.arraycopy(trackBuckets, 0, outValues, 0, n)
        System.arraycopy(trackFilled, 0, outFilled, 0, n)
    }

    fun copyRecentSamples(out: FloatArray) {
        val len = minOf(out.size, HISTORY_SIZE)
        val head = writeIndex
        for (i in 0 until len) {
            // Oldest to newest ending right at head - 1
            val src = (head - len + i + HISTORY_SIZE * 2) % HISTORY_SIZE
            out[i] = recentSamples[src]
        }
    }
}

/**
 * Zero-allocation pass-through [AudioProcessor] that computes real RMS and peak energy
 * directly from ExoPlayer's decoded PCM audio buffers without modifying the audio stream.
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

        // Measure energy before copying, without mutating input position
        if (isActiveSource()) {
            analyzeEnergy(inputBuffer, remaining)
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

    private fun analyzeEnergy(buf: ByteBuffer, byteCount: Int) {
        val startPos = buf.position()
        val endPos = startPos + byteCount

        var sumSquares = 0.0
        var maxAbs = 0f
        var count = 0

        if (encoding == C.ENCODING_PCM_16BIT) {
            // Subsample slightly for minimal CPU while keeping full transient accuracy
            val sampleCount = byteCount / 2
            val stride = (sampleCount / 256).coerceAtLeast(1)
            val stepBytes = stride * 2
            var p = startPos
            while (p + 1 < endPos) {
                val sample = buf.getShort(p).toFloat() / 32768f
                val absSample = if (sample < 0f) -sample else sample
                if (absSample > maxAbs) maxAbs = absSample
                sumSquares += (sample * sample).toDouble()
                count++
                p += stepBytes
            }
        } else if (encoding == C.ENCODING_PCM_FLOAT) {
            val sampleCount = byteCount / 4
            val stride = (sampleCount / 256).coerceAtLeast(1)
            val stepBytes = stride * 4
            var p = startPos
            while (p + 3 < endPos) {
                val sample = buf.getFloat(p)
                val absSample = if (sample < 0f) -sample else sample
                if (absSample > maxAbs) maxAbs = absSample
                sumSquares += (sample * sample).toDouble()
                count++
                p += stepBytes
            }
        }

        if (count > 0) {
            val rawRms = sqrt(sumSquares / count).toFloat()
            // Apply gentle perceptual gain curve so quiet verses still move subtly and drops swell nicely
            val perceptualRms = (rawRms * 2.75f).let { sqrt(it.coerceIn(0f, 1f).toDouble()).toFloat() }
            val perceptualPeak = (maxAbs * 1.45f).coerceIn(0f, 1f)
            LiveWaveformState.onAudioEnergy(perceptualRms, perceptualPeak)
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
