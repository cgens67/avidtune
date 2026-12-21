package com.cgens67.avidtune.playback

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import java.nio.ByteBuffer
import kotlin.math.abs

/**
 * Removes dead-silence encoder padding and container gaps strictly at track boundaries
 * (leading start and trailing end of each track) without touching mid-song silences.
 *
 * YouTube Music streams (fragmented MP4/AAC and WebM/Opus) frequently omit or misalign
 * gapless metadata (`iTunSMPB` / `elst` / end-padding), leaving ~80-180ms of near-digital
 * silence between back-to-back album tracks.
 *
 * Contract:
 * - Preserves 100% of mid-song silences sample-for-sample (held bytes are flushed in order
 *   the moment audio resumes or if silence exceeds [MAX_TRAILING_TRIM_MS]).
 * - Discards held trailing silence only when [onQueueEndOfStream] arrives.
 * - Drops leading dead silence only right after track start / EOS transition.
 * - Reports exact [getSkippedFrames] so `DefaultAudioSink` keeps playback position accurate.
 */
@UnstableApi
internal class GaplessBoundaryTrimAudioProcessor : BaseAudioProcessor() {

    private var frameSize: Int = 0
    private var maxLeadingFrames: Long = 0L
    private var maxTrailingBytes: Int = 0
    private var fadeInFramesTotal: Int = 0

    private var trailingHeldBytes: ByteArray = ByteArray(0)
    private var heldByteCount: Int = 0

    private var awaitingTrackStart: Boolean = true
    private var trimLeadingOnNextFlush: Boolean = true
    private var leadingTrimmedFrames: Long = 0L
    private var fadeInFramesRemaining: Int = 0
    private var skippedFrames: Long = 0L

    fun getSkippedFrames(): Long = skippedFrames

    fun armLeadingTrim() {
        trimLeadingOnNextFlush = true
        awaitingTrackStart = true
        leadingTrimmedFrames = 0L
        fadeInFramesRemaining = 0
    }

    override fun onConfigure(
        inputAudioFormat: AudioProcessor.AudioFormat,
    ): AudioProcessor.AudioFormat {
        if (inputAudioFormat.encoding != C.ENCODING_PCM_16BIT ||
            inputAudioFormat.channelCount <= 0 ||
            inputAudioFormat.sampleRate <= 0
        ) {
            return AudioProcessor.AudioFormat.NOT_SET
        }
        frameSize = inputAudioFormat.channelCount * 2
        maxLeadingFrames = (inputAudioFormat.sampleRate * MAX_LEADING_TRIM_MS) / 1000L
        val maxTrailingFrames = ((inputAudioFormat.sampleRate * MAX_TRAILING_TRIM_MS) / 1000L).toInt()
        maxTrailingBytes = maxTrailingFrames * frameSize
        fadeInFramesTotal = ((inputAudioFormat.sampleRate * FADE_IN_DURATION_US) / 1_000_000L)
            .toInt()
            .coerceIn(8, 48)
        if (trailingHeldBytes.size != maxTrailingBytes) {
            trailingHeldBytes = ByteArray(maxTrailingBytes)
        }
        heldByteCount = 0
        trimLeadingOnNextFlush = true
        awaitingTrackStart = true
        leadingTrimmedFrames = 0L
        fadeInFramesRemaining = 0
        skippedFrames = 0L
        return inputAudioFormat
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val originalLimit = inputBuffer.limit()
        var pos = inputBuffer.position()
        val rawRemaining = originalLimit - pos
        if (rawRemaining <= 0 || frameSize <= 0) return

        val alignedEnd = pos + (rawRemaining - (rawRemaining % frameSize))
        if (alignedEnd <= pos) {
            inputBuffer.position(originalLimit)
            return
        }

        // Phase 1: Drop leading dead silence strictly at the beginning of a track.
        if (awaitingTrackStart) {
            while (pos < alignedEnd && leadingTrimmedFrames < maxLeadingFrames) {
                if (isSilentFrame(inputBuffer, pos)) {
                    pos += frameSize
                    leadingTrimmedFrames++
                    skippedFrames++
                } else {
                    awaitingTrackStart = false
                    if (leadingTrimmedFrames > 0L) {
                        fadeInFramesRemaining = fadeInFramesTotal
                    }
                    break
                }
            }
            if (leadingTrimmedFrames >= maxLeadingFrames) {
                awaitingTrackStart = false
            }
            if (pos >= alignedEnd) {
                inputBuffer.position(originalLimit)
                return
            }
        }

        // Phase 2: Find the last non-silent frame in [pos, alignedEnd).
        var lastLoudEnd = -1
        var scan = alignedEnd - frameSize
        while (scan >= pos) {
            if (!isSilentFrame(inputBuffer, scan)) {
                lastLoudEnd = scan + frameSize
                break
            }
            scan -= frameSize
        }

        if (lastLoudEnd == -1) {
            // Entire incoming slice is silent: buffer it in trailingHeldBytes and flush
            // overflow only if silence exceeds MAX_TRAILING_TRIM_MS (mid-song break).
            val sliceLen = alignedEnd - pos
            val totalLen = heldByteCount + sliceLen
            if (totalLen <= maxTrailingBytes) {
                inputBuffer.position(pos)
                inputBuffer.get(trailingHeldBytes, heldByteCount, sliceLen)
                heldByteCount = totalLen
            } else {
                val overflow = totalLen - maxTrailingBytes
                val out = replaceOutputBuffer(overflow)
                val fromHeld = minOf(overflow, heldByteCount)
                if (fromHeld > 0) {
                    out.put(trailingHeldBytes, 0, fromHeld)
                    val remainingHeld = heldByteCount - fromHeld
                    if (remainingHeld > 0) {
                        System.arraycopy(trailingHeldBytes, fromHeld, trailingHeldBytes, 0, remainingHeld)
                    }
                    heldByteCount = remainingHeld
                }
                val fromInput = overflow - fromHeld
                if (fromInput > 0) {
                    copySliceToBuffer(inputBuffer, pos, pos + fromInput, out)
                    pos += fromInput
                }
                out.flip()

                val keepFromInput = alignedEnd - pos
                if (keepFromInput > 0) {
                    val safeKeep = minOf(keepFromInput, maxTrailingBytes - heldByteCount)
                    val skipIn = keepFromInput - safeKeep
                    if (skipIn > 0) {
                        // Overflow was already sized so this branch shouldn't occur, kept for safety.
                        pos += skipIn
                    }
                    inputBuffer.position(pos)
                    inputBuffer.get(trailingHeldBytes, heldByteCount, safeKeep)
                    heldByteCount += safeKeep
                }
            }
            inputBuffer.position(originalLimit)
            return
        }

        // There is real audio in [pos, lastLoudEnd): flush any held silence + audio right away.
        val audioLen = lastLoudEnd - pos
        val trailingSilentLen = alignedEnd - lastLoudEnd
        val trailingOverflow = (trailingSilentLen - maxTrailingBytes).coerceAtLeast(0)
        val outLen = heldByteCount + audioLen + trailingOverflow
        val out = replaceOutputBuffer(outLen)

        if (heldByteCount > 0) {
            out.put(trailingHeldBytes, 0, heldByteCount)
            heldByteCount = 0
        }

        if (fadeInFramesRemaining > 0) {
            copySliceWithFadeIn(inputBuffer, pos, lastLoudEnd, out)
        } else {
            copySliceToBuffer(inputBuffer, pos, lastLoudEnd, out)
        }

        if (trailingOverflow > 0) {
            copySliceToBuffer(inputBuffer, lastLoudEnd, lastLoudEnd + trailingOverflow, out)
        }
        out.flip()

        // Hold back only the trailing silent tail (<= MAX_TRAILING_TRIM_MS).
        val keepStart = lastLoudEnd + trailingOverflow
        val keepLen = alignedEnd - keepStart
        if (keepLen > 0) {
            inputBuffer.position(keepStart)
            inputBuffer.get(trailingHeldBytes, 0, keepLen)
            heldByteCount = keepLen
        }

        inputBuffer.position(originalLimit)
    }

    override fun onQueueEndOfStream() {
        // Any bytes still held in trailingHeldBytes are strictly trailing dead silence at EOF.
        if (heldByteCount > 0 && frameSize > 0) {
            skippedFrames += (heldByteCount / frameSize).toLong()
            heldByteCount = 0
        }
        trimLeadingOnNextFlush = true
        awaitingTrackStart = true
        leadingTrimmedFrames = 0L
        fadeInFramesRemaining = 0
    }

    override fun onFlush() {
        heldByteCount = 0
        awaitingTrackStart = trimLeadingOnNextFlush
        trimLeadingOnNextFlush = false
        leadingTrimmedFrames = 0L
        fadeInFramesRemaining = 0
        skippedFrames = 0L
    }

    override fun onReset() {
        heldByteCount = 0
        trailingHeldBytes = ByteArray(0)
        frameSize = 0
        maxLeadingFrames = 0L
        maxTrailingBytes = 0
        fadeInFramesTotal = 0
        awaitingTrackStart = true
        trimLeadingOnNextFlush = true
        leadingTrimmedFrames = 0L
        fadeInFramesRemaining = 0
        skippedFrames = 0L
    }

    private fun isSilentFrame(buffer: ByteBuffer, offset: Int): Boolean {
        val end = offset + frameSize
        var i = offset
        while (i < end) {
            val sample = buffer.getShort(i).toInt()
            if (abs(sample) > SILENCE_THRESHOLD_PCM) {
                return false
            }
            i += 2
        }
        return true
    }

    private fun copySliceToBuffer(src: ByteBuffer, start: Int, end: Int, dst: ByteBuffer) {
        val prevLimit = src.limit()
        src.position(start)
        src.limit(end)
        dst.put(src)
        src.limit(prevLimit)
    }

    private fun copySliceWithFadeIn(src: ByteBuffer, start: Int, end: Int, dst: ByteBuffer) {
        val channels = frameSize / 2
        var offset = start
        while (offset < end) {
            if (fadeInFramesRemaining > 0) {
                val gain = (fadeInFramesTotal - fadeInFramesRemaining + 1).toFloat() /
                    (fadeInFramesTotal + 1).toFloat()
                for (c in 0 until channels) {
                    val sample = src.getShort(offset + c * 2).toInt()
                    dst.putShort((sample * gain).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort())
                }
                fadeInFramesRemaining--
            } else {
                copySliceToBuffer(src, offset, end, dst)
                return
            }
            offset += frameSize
        }
    }

    companion object {
        // ~ -49.3 dBFS: strips encoder zero-padding and trailing silence bursts while
        // preserving audible reverb tails, quiet intros/outros, and room tone.
        private const val SILENCE_THRESHOLD_PCM = 112

        // Cap trimming strictly to short boundary padding windows.
        private const val MAX_LEADING_TRIM_MS = 450L
        private const val MAX_TRAILING_TRIM_MS = 450L

        // Micro fade-in (0.75ms) only when leading samples were trimmed, preventing clicks.
        private const val FADE_IN_DURATION_US = 750L
    }
}
