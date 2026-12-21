package com.cgens67.avidtune.playback

import android.media.AudioDeviceInfo
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.SonicAudioProcessor
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.ForwardingAudioSink
import androidx.media3.exoplayer.audio.SilenceSkippingAudioProcessor
import timber.log.Timber
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Keeps a single persistent 48 kHz stereo PCM_16BIT [AudioTrack] alive across natural
 * end-of-stream track transitions.
 *
 * Why this eliminates audible gaps:
 * On Android (especially when transitioning between streams with different codecs such as
 * Opus 48 kHz and AAC 44.1 kHz, or different decoder configs), ExoPlayer's
 * `MediaCodecAudioRenderer` drains the `AudioTrack` to empty and takes ~150-180 ms to tear
 * down and re-initialize `MediaCodec` while the `AudioTrack` outputs digital zeros.
 *
 * By keeping a ~360 ms buffer inside a single persistent 48 kHz stereo `AudioTrack`,
 * signalling `isEnded() == true` immediately after Track 1's last trimmed sample is queued
 * (whenever a next track is available), and resampling any incoming sample rate/channel count
 * seamlessly to 48 kHz stereo, Track 2's codec initialization completes *while* Track 1 is
 * still playing smoothly out of the hardware buffer—resulting in sample-accurate 0 ms handoff.
 *
 * Falls back transparently to [delegate] (`DefaultAudioSink`) for non-PCM16/multi-channel
 * passthrough formats or if persistent `AudioTrack` initialization fails.
 */
@UnstableApi
internal class GaplessPcmAudioSink(
    private val delegate: AudioSink,
    private val gaplessTrimProcessor: GaplessBoundaryTrimAudioProcessor,
    private val equalizerProcessor: CustomEqualizerAudioProcessor,
    private val silenceSkippingProcessor: SilenceSkippingAudioProcessor,
    private val sonicProcessor: SonicAudioProcessor,
    private val canAdvanceGaplessly: () -> Boolean,
) : ForwardingAudioSink(delegate) {

    private var listener: AudioSink.Listener? = null
    private var usePersistentMode: Boolean = false
    private var fallbackActive: Boolean = false

    private var audioTrack: AudioTrack? = null
    private var audioAttributes: AudioAttributes = AudioAttributes.DEFAULT
    private var audioSessionId: Int = C.AUDIO_SESSION_ID_UNSET
    private var preferredDevice: AudioDeviceInfo? = null
    private var playbackParameters: PlaybackParameters = PlaybackParameters.DEFAULT
    private var skipSilenceEnabled: Boolean = false
    private var volume: Float = 1.0f
    private var isPlayingState: Boolean = false

    private var inputSampleRate: Int = OUTPUT_SAMPLE_RATE
    private var inputChannelCount: Int = OUTPUT_CHANNELS
    private var inputFrameSize: Int = OUTPUT_CHANNELS * 2
    private var processors: Array<AudioProcessor> = arrayOf(
        gaplessTrimProcessor,
        equalizerProcessor,
        silenceSkippingProcessor,
        sonicProcessor,
    )
    private var activeProcessors: List<AudioProcessor> = emptyList()
    private var pendingProcessorOutputs: Array<ByteBuffer> = emptyArray()

    // Track/position accounting in 48 kHz stereo output frames.
    private var totalWrittenFrames: Long = 0L
    private var currentTrackStartFrame: Long = 0L
    private var awaitingFirstFrameOfNewTrack: Boolean = true
    private var playedFrames: Long = 0L
    private var lastRawPlaybackHead: Long = 0L
    private var currentInputTrackStartUs: Long = C.TIME_UNSET

    // EOS / seamless handoff state.
    private var eosQueued: Boolean = false
    private var drainingProcessorsAtEos: Boolean = false
    private var eosReportedEnded: Boolean = false
    private var seamlessNextTrackArmed: Boolean = false
    private var lastHandledPresentationUs: Long = C.TIME_UNSET

    @Volatile
    private var pendingHardFlush: Boolean = false

    // Residual PCM byte queue waiting to be accepted by AudioTrack.write (non-blocking).
    private var pendingOutBytes: ByteArray = ByteArray(0)
    private var pendingOutOffset: Int = 0
    private var pendingOutLength: Int = 0

    // Resampler state (fractional linear interpolation -> 48 kHz stereo).
    private var resamplePos: Double = 0.0
    private var prevLeft: Int = 0
    private var prevRight: Int = 0
    private var hasPrevSample: Boolean = false
    private var resampleOutBuf: ByteArray = ByteArray(0)

    /**
     * Requests an immediate hard flush of the persistent AudioTrack (e.g. on user seek,
     * manual skip, or queue replacement).
     */
    fun forceHardFlush() {
        pendingHardFlush = true
        seamlessNextTrackArmed = false
    }

    override fun setListener(listener: AudioSink.Listener) {
        this.listener = listener
        delegate.setListener(listener)
    }

    override fun supportsFormat(format: Format): Boolean =
        if (isSupportedPcm16(format)) true else delegate.supportsFormat(format)

    override fun getFormatSupport(format: Format): Int =
        if (isSupportedPcm16(format)) {
            AudioSink.SINK_FORMAT_SUPPORTED_DIRECTLY
        } else {
            delegate.getFormatSupport(format)
        }

    override fun configure(
        inputFormat: Format,
        specifiedBufferSize: Int,
        outputChannels: IntArray?,
    ) {
        val wantPersistent = isSupportedPcm16(inputFormat) && outputChannels == null && !fallbackActive
        if (!wantPersistent) {
            releasePersistentTrack()
            usePersistentMode = false
            delegate.configure(inputFormat, specifiedBufferSize, outputChannels)
            return
        }

        val sr = inputFormat.sampleRate
        val ch = inputFormat.channelCount
        val seamless = usePersistentMode && audioTrack != null && seamlessNextTrackArmed && !pendingHardFlush

        if (!ensurePersistentTrack()) {
            releasePersistentTrack()
            usePersistentMode = false
            fallbackActive = true
            delegate.configure(inputFormat, specifiedBufferSize, outputChannels)
            return
        }

        usePersistentMode = true
        inputSampleRate = sr
        inputChannelCount = ch
        inputFrameSize = ch * 2

        val configuredFormat = AudioProcessor.AudioFormat(sr, ch, C.ENCODING_PCM_16BIT)
        configureProcessorChain(configuredFormat, resetResampler = !seamless)

        if (seamless) {
            // Keep the persistent AudioTrack running uninterrupted with Track 1's remaining buffer!
            // Arm leading silence trim for Track 2 and mark that its first written frame starts
            // immediately after Track 1's final frame.
            gaplessTrimProcessor.armLeadingTrim()
            awaitingFirstFrameOfNewTrack = true
            eosQueued = false
            drainingProcessorsAtEos = false
            eosReportedEnded = false
            currentInputTrackStartUs = C.TIME_UNSET
            if (isPlayingState) {
                runCatching { audioTrack?.play() }
            }
        } else {
            hardFlushPersistentState()
            currentInputTrackStartUs = C.TIME_UNSET
            awaitingFirstFrameOfNewTrack = true
            gaplessTrimProcessor.armLeadingTrim()
        }
    }

    override fun handleBuffer(
        buffer: ByteBuffer,
        presentationTimeUs: Long,
        encodedAccessUnitCount: Int,
    ): Boolean {
        if (!usePersistentMode) {
            return delegate.handleBuffer(buffer, presentationTimeUs, encodedAccessUnitCount)
        }

        val track = audioTrack ?: run {
            usePersistentMode = false
            return false
        }

        // First drain any pending bytes that didn't fit in the AudioTrack ring buffer last call.
        if (!drainPendingBytesToTrack(track)) {
            return false
        }
        if (!drainPendingProcessorOutputs(track)) {
            return false
        }

        if (awaitingFirstFrameOfNewTrack) {
            currentTrackStartFrame = totalWrittenFrames
            currentInputTrackStartUs = presentationTimeUs
            awaitingFirstFrameOfNewTrack = false
            seamlessNextTrackArmed = false
            pendingHardFlush = false
        }
        lastHandledPresentationUs = presentationTimeUs

        if (eosQueued) {
            // Defensive: new audio arrived after EOS without configure()
            eosQueued = false
            drainingProcessorsAtEos = false
            eosReportedEnded = false
            gaplessTrimProcessor.armLeadingTrim()
        }

        // Run through the AudioProcessor chain (trim -> EQ -> skip silence -> sonic).
        if (!processAndQueueToTrack(buffer, track)) {
            // If we didn't consume input fully because output buffer backed up, caller will retry.
            return false
        }

        if (isPlayingState && track.playState != AudioTrack.PLAYSTATE_PLAYING) {
            runCatching { track.play() }
        }
        updatePlayedFrames(track)
        return true
    }

    override fun playToEndOfStream() {
        if (!usePersistentMode) {
            delegate.playToEndOfStream()
            return
        }
        val track = audioTrack ?: return
        if (!eosQueued) {
            eosQueued = true
            drainingProcessorsAtEos = true
            // Signal EOS through the chain starting from processor 0.
            if (activeProcessors.isNotEmpty()) {
                activeProcessors[0].queueEndOfStream()
            }
        }
        if (drainingProcessorsAtEos) {
            if (!drainPendingBytesToTrack(track)) return
            if (!drainProcessorChainAtEos(track)) return
            drainingProcessorsAtEos = false
        }
        if (!drainPendingBytesToTrack(track)) return

        if (canAdvanceGaplessly()) {
            // Keep the AudioTrack alive & playing out Track 1's buffered tail while reporting
            // ended immediately so MediaCodecAudioRenderer starts decoding Track 2 ahead of time.
            seamlessNextTrackArmed = true
            eosReportedEnded = true
            if (isPlayingState && track.playState != AudioTrack.PLAYSTATE_PLAYING) {
                runCatching { track.play() }
            }
        } else {
            // Last track in queue: let the final notes play out completely.
            seamlessNextTrackArmed = false
            updatePlayedFrames(track)
            if (playedFrames >= totalWrittenFrames) {
                eosReportedEnded = true
            }
        }
    }

    override fun isEnded(): Boolean {
        if (!usePersistentMode) {
            return delegate.isEnded()
        }
        if (eosReportedEnded) return true
        val track = audioTrack ?: return true
        if (eosQueued && !drainingProcessorsAtEos && pendingOutLength == 0) {
            if (canAdvanceGaplessly()) {
                seamlessNextTrackArmed = true
                eosReportedEnded = true
                return true
            }
            updatePlayedFrames(track)
            if (playedFrames >= totalWrittenFrames) {
                eosReportedEnded = true
                return true
            }
        }
        return false
    }

    override fun hasPendingData(): Boolean {
        if (!usePersistentMode) {
            return delegate.hasPendingData()
        }
        val track = audioTrack ?: return false
        updatePlayedFrames(track)
        if (pendingOutLength > 0 || drainingProcessorsAtEos) return true
        return playedFrames < totalWrittenFrames
    }

    override fun getCurrentPositionUs(sourceEnded: Boolean): Long {
        if (!usePersistentMode) {
            return delegate.getCurrentPositionUs(sourceEnded)
        }
        val track = audioTrack ?: return AudioSink.CURRENT_POSITION_NOT_SET
        updatePlayedFrames(track)
        val framesIntoTrack = (playedFrames - currentTrackStartFrame).coerceAtLeast(0L)
        val playedUs = (framesIntoTrack * 1_000_000L) / OUTPUT_SAMPLE_RATE.toLong()
        val speed = playbackParameters.speed.coerceAtLeast(0.1f)
        val mediaUs = (playedUs * speed).toLong()
        val baseUs = if (currentInputTrackStartUs != C.TIME_UNSET) currentInputTrackStartUs else 0L
        return baseUs + mediaUs
    }

    override fun handleDiscontinuity() {
        if (!usePersistentMode) {
            delegate.handleDiscontinuity()
            return
        }
        listener?.onPositionDiscontinuity()
    }

    override fun play() {
        isPlayingState = true
        if (!usePersistentMode) {
            delegate.play()
            return
        }
        audioTrack?.let { track ->
            runCatching {
                if (track.state == AudioTrack.STATE_INITIALIZED) {
                    track.play()
                }
            }
        }
    }

    override fun pause() {
        isPlayingState = false
        if (!usePersistentMode) {
            delegate.pause()
            return
        }
        audioTrack?.let { track ->
            runCatching {
                if (track.state == AudioTrack.STATE_INITIALIZED && track.playState == AudioTrack.PLAYSTATE_PLAYING) {
                    track.pause()
                }
            }
        }
    }

    override fun flush() {
        if (!usePersistentMode) {
            delegate.flush()
            return
        }
        if (seamlessNextTrackArmed && !pendingHardFlush) {
            // Natural EOS handoff: preserve the running AudioTrack buffer so Track 1's tail plays
            // while Track 2 initializes and appends sample-accurately.
            flushProcessorsOnly()
            eosQueued = false
            drainingProcessorsAtEos = false
            eosReportedEnded = false
            return
        }
        hardFlushPersistentState()
    }

    override fun reset() {
        seamlessNextTrackArmed = false
        pendingHardFlush = false
        if (!usePersistentMode) {
            delegate.reset()
            return
        }
        hardFlushPersistentState()
        releasePersistentTrack()
        resetProcessors()
        usePersistentMode = false
    }

    override fun release() {
        releasePersistentTrack()
        resetProcessors()
        super.release()
    }

    override fun setPlaybackParameters(playbackParameters: PlaybackParameters) {
        this.playbackParameters = playbackParameters
        sonicProcessor.setSpeed(playbackParameters.speed)
        sonicProcessor.setPitch(playbackParameters.pitch)
        delegate.setPlaybackParameters(playbackParameters)
    }

    override fun getPlaybackParameters(): PlaybackParameters =
        if (usePersistentMode) playbackParameters else delegate.playbackParameters

    override fun setSkipSilenceEnabled(skipSilenceEnabled: Boolean) {
        this.skipSilenceEnabled = skipSilenceEnabled
        silenceSkippingProcessor.setEnabled(skipSilenceEnabled)
        delegate.setSkipSilenceEnabled(skipSilenceEnabled)
    }

    override fun getSkipSilenceEnabled(): Boolean =
        if (usePersistentMode) skipSilenceEnabled else delegate.skipSilenceEnabled

    override fun setAudioAttributes(audioAttributes: AudioAttributes) {
        if (this.audioAttributes == audioAttributes) return
        this.audioAttributes = audioAttributes
        delegate.setAudioAttributes(audioAttributes)
        if (usePersistentMode && audioTrack != null) {
            // Recreate track only if attributes changed fundamentally.
            releasePersistentTrack()
            ensurePersistentTrack()
            if (isPlayingState) runCatching { audioTrack?.play() }
        }
    }

    override fun getAudioAttributes(): AudioAttributes = audioAttributes

    override fun setAudioSessionId(audioSessionId: Int) {
        if (this.audioSessionId == audioSessionId) return
        this.audioSessionId = audioSessionId
        delegate.setAudioSessionId(audioSessionId)
        if (usePersistentMode && audioTrack != null) {
            releasePersistentTrack()
            ensurePersistentTrack()
            if (isPlayingState) runCatching { audioTrack?.play() }
        }
    }

    override fun setVolume(volume: Float) {
        this.volume = volume.coerceIn(0f, 1f)
        delegate.setVolume(this.volume)
        audioTrack?.let { track ->
            if (track.state == AudioTrack.STATE_INITIALIZED) {
                runCatching { track.setVolume(this.volume) }
            }
        }
    }

    override fun setPreferredDevice(audioDeviceInfo: AudioDeviceInfo?) {
        this.preferredDevice = audioDeviceInfo
        delegate.setPreferredDevice(audioDeviceInfo)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            audioTrack?.let { track ->
                if (track.state == AudioTrack.STATE_INITIALIZED) {
                    runCatching { track.setPreferredDevice(audioDeviceInfo) }
                }
            }
        }
    }

    private fun isSupportedPcm16(format: Format): Boolean =
        format.sampleMimeType == MimeTypes.AUDIO_RAW &&
            format.pcmEncoding == C.ENCODING_PCM_16BIT &&
            format.channelCount in 1..2 &&
            format.sampleRate in 8_000..192_000

    private fun ensurePersistentTrack(): Boolean {
        val existing = audioTrack
        if (existing != null && existing.state == AudioTrack.STATE_INITIALIZED) {
            return true
        }
        releasePersistentTrack()
        return runCatching {
            val minBufferBytes = AudioTrack.getMinBufferSize(
                OUTPUT_SAMPLE_RATE,
                AudioFormat.CHANNEL_OUT_STEREO,
                AudioFormat.ENCODING_PCM_16BIT,
            ).coerceAtLeast(OUTPUT_FRAME_SIZE * 512)
            val targetBufferBytes = ((OUTPUT_SAMPLE_RATE * OUTPUT_FRAME_SIZE * BUFFER_DURATION_MS) / 1000)
                .let { it - (it % OUTPUT_FRAME_SIZE) }
            val bufferSize = maxOf(minBufferBytes * 2, targetBufferBytes)

            val frameworkAttrs = android.media.AudioAttributes.Builder()
                .setUsage(audioAttributes.usage)
                .setContentType(audioAttributes.contentType)
                .build()
            val format = AudioFormat.Builder()
                .setSampleRate(OUTPUT_SAMPLE_RATE)
                .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .build()
            val builder = AudioTrack.Builder()
                .setAudioAttributes(frameworkAttrs)
                .setAudioFormat(format)
                .setBufferSizeInBytes(bufferSize)
                .setTransferMode(AudioTrack.MODE_STREAM)
            if (audioSessionId != C.AUDIO_SESSION_ID_UNSET && audioSessionId > 0) {
                builder.setSessionId(audioSessionId)
            }
            val track = builder.build()
            if (track.state != AudioTrack.STATE_INITIALIZED) {
                track.release()
                return@runCatching false
            }
            track.setVolume(volume)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && preferredDevice != null) {
                runCatching { track.setPreferredDevice(preferredDevice) }
            }
            audioTrack = track
            totalWrittenFrames = 0L
            currentTrackStartFrame = 0L
            playedFrames = 0L
            lastRawPlaybackHead = 0L
            true
        }.getOrElse { e ->
            Timber.tag(TAG).w(e, "Failed creating persistent gapless AudioTrack; falling back to DefaultAudioSink")
            false
        }
    }

    private fun releasePersistentTrack() {
        audioTrack?.let { track ->
            runCatching {
                if (track.state == AudioTrack.STATE_INITIALIZED) {
                    track.pause()
                    track.flush()
                }
            }
            runCatching { track.release() }
        }
        audioTrack = null
        totalWrittenFrames = 0L
        currentTrackStartFrame = 0L
        playedFrames = 0L
        lastRawPlaybackHead = 0L
        pendingOutOffset = 0
        pendingOutLength = 0
    }

    private fun configureProcessorChain(
        inputFormat: AudioProcessor.AudioFormat,
        resetResampler: Boolean,
    ) {
        var fmt = inputFormat
        val active = mutableListOf<AudioProcessor>()
        for (p in processors) {
            try {
                // Ensure Sonic resamples cleanly only if user speeds/pitches; our linear resampler
                // handles 44.1 kHz <-> 48 kHz with zero Sonic latency/artifacts.
                if (p === sonicProcessor) {
                    p.setOutputSampleRateHz(SonicAudioProcessor.SAMPLE_RATE_NO_CHANGE)
                    p.setSpeed(playbackParameters.speed)
                    p.setPitch(playbackParameters.pitch)
                } else if (p === silenceSkippingProcessor) {
                    p.setEnabled(skipSilenceEnabled)
                }
                val outFmt = p.configure(fmt)
                p.flush()
                if (p.isActive) {
                    active += p
                    fmt = outFmt
                }
            } catch (e: AudioProcessor.UnhandledAudioFormatException) {
                Timber.tag(TAG).w(e, "Skipping processor ${p::class.java.simpleName} for format $fmt")
            }
        }
        activeProcessors = active
        pendingProcessorOutputs = Array(active.size) { AudioProcessor.EMPTY_BUFFER }
        if (resetResampler) {
            resamplePos = 0.0
            hasPrevSample = false
        }
    }

    private fun flushProcessorsOnly() {
        for (p in activeProcessors) {
            p.flush()
        }
        pendingProcessorOutputs = Array(activeProcessors.size) { AudioProcessor.EMPTY_BUFFER }
    }

    private fun resetProcessors() {
        for (p in processors) {
            runCatching { p.reset() }
        }
        activeProcessors = emptyList()
        pendingProcessorOutputs = emptyArray()
    }

    private fun hardFlushPersistentState() {
        flushProcessorsOnly()
        audioTrack?.let { track ->
            runCatching {
                if (track.state == AudioTrack.STATE_INITIALIZED) {
                    track.pause()
                    track.flush()
                    if (isPlayingState) {
                        track.play()
                    }
                }
            }
        }
        pendingOutOffset = 0
        pendingOutLength = 0
        totalWrittenFrames = 0L
        currentTrackStartFrame = 0L
        playedFrames = 0L
        lastRawPlaybackHead = 0L
        resamplePos = 0.0
        hasPrevSample = false
        eosQueued = false
        drainingProcessorsAtEos = false
        eosReportedEnded = false
        seamlessNextTrackArmed = false
        pendingHardFlush = false
        awaitingFirstFrameOfNewTrack = true
    }

    private fun drainPendingProcessorOutputs(track: AudioTrack): Boolean {
        if (activeProcessors.isEmpty()) return true
        for (i in activeProcessors.indices) {
            var out = pendingProcessorOutputs[i]
            if (!out.hasRemaining()) continue
            if (i < activeProcessors.lastIndex) {
                activeProcessors[i + 1].queueInput(out)
                if (!out.hasRemaining()) {
                    pendingProcessorOutputs[i] = AudioProcessor.EMPTY_BUFFER
                } else {
                    return false
                }
            } else {
                val ok = queuePcmToTrack(out, inputSampleRate, inputChannelCount, track)
                if (!out.hasRemaining()) {
                    pendingProcessorOutputs[i] = AudioProcessor.EMPTY_BUFFER
                }
                if (!ok) return false
            }
        }
        return true
    }

    private fun processAndQueueToTrack(input: ByteBuffer, track: AudioTrack): Boolean {
        if (activeProcessors.isEmpty()) {
            return queuePcmToTrack(input, inputSampleRate, inputChannelCount, track)
        }
        // Feed input into processor 0 and propagate through the chain.
        if (input.hasRemaining()) {
            activeProcessors[0].queueInput(input)
        }
        for (i in activeProcessors.indices) {
            var out = pendingProcessorOutputs[i]
            if (!out.hasRemaining()) {
                out = activeProcessors[i].output
                pendingProcessorOutputs[i] = out
            }
            if (!out.hasRemaining()) continue
            if (i < activeProcessors.lastIndex) {
                activeProcessors[i + 1].queueInput(out)
                if (!out.hasRemaining()) {
                    pendingProcessorOutputs[i] = AudioProcessor.EMPTY_BUFFER
                }
            } else {
                val ok = queuePcmToTrack(out, inputSampleRate, inputChannelCount, track)
                if (!out.hasRemaining()) {
                    pendingProcessorOutputs[i] = AudioProcessor.EMPTY_BUFFER
                }
                if (!ok) return false
            }
        }
        return !input.hasRemaining()
    }

    private fun drainProcessorChainAtEos(track: AudioTrack): Boolean {
        if (activeProcessors.isEmpty()) return true
        var guard = 0
        while (guard++ < 64) {
            var madeProgress = false
            for (i in activeProcessors.indices) {
                var out = pendingProcessorOutputs[i]
                if (!out.hasRemaining()) {
                    out = activeProcessors[i].output
                    pendingProcessorOutputs[i] = out
                }
                if (out.hasRemaining()) {
                    madeProgress = true
                    if (i < activeProcessors.lastIndex) {
                        activeProcessors[i + 1].queueInput(out)
                        if (!out.hasRemaining()) {
                            pendingProcessorOutputs[i] = AudioProcessor.EMPTY_BUFFER
                        }
                    } else {
                        val ok = queuePcmToTrack(out, inputSampleRate, inputChannelCount, track)
                        if (!out.hasRemaining()) {
                            pendingProcessorOutputs[i] = AudioProcessor.EMPTY_BUFFER
                        }
                        if (!ok) return false
                    }
                } else if (activeProcessors[i].isEnded && i < activeProcessors.lastIndex) {
                    activeProcessors[i + 1].queueEndOfStream()
                }
            }
            if (activeProcessors.last().isEnded && pendingProcessorOutputs.last().hasRemaining().not()) {
                return true
            }
            if (!madeProgress) {
                // Ensure EOS reached the final processor.
                if (activeProcessors.all { it.isEnded }) return true
                return false
            }
        }
        return true
    }

    private fun queuePcmToTrack(
        buffer: ByteBuffer,
        srcRate: Int,
        srcChannels: Int,
        track: AudioTrack,
    ): Boolean {
        val remaining = buffer.remaining()
        if (remaining <= 0) return true
        val frameSize = srcChannels * 2
        val frameCount = remaining / frameSize
        if (frameCount <= 0) {
            buffer.position(buffer.limit())
            return true
        }

        val pcmBytes: ByteArray
        val pcmLen: Int
        if (srcRate == OUTPUT_SAMPLE_RATE && srcChannels == OUTPUT_CHANNELS) {
            pcmLen = frameCount * frameSize
            if (resampleOutBuf.size < pcmLen) {
                resampleOutBuf = ByteArray(pcmLen)
            }
            val prevOrder = buffer.order()
            buffer.order(ByteOrder.LITTLE_ENDIAN)
            buffer.get(resampleOutBuf, 0, pcmLen)
            buffer.order(prevOrder)
            pcmBytes = resampleOutBuf
        } else {
            val resampled = resampleTo48kStereo(buffer, frameCount, srcRate, srcChannels)
            pcmBytes = resampled.first
            pcmLen = resampled.second
        }

        if (pcmLen <= 0) return true

        val written = track.write(pcmBytes, 0, pcmLen, AudioTrack.WRITE_NON_BLOCKING)
        if (written < 0) {
            Timber.tag(TAG).w("AudioTrack.write returned error $written")
            return true
        }
        totalWrittenFrames += (written / OUTPUT_FRAME_SIZE).toLong()
        if (written < pcmLen) {
            // Save unwritten tail for next handleBuffer retry.
            val leftover = pcmLen - written
            if (pendingOutBytes.size < leftover) {
                pendingOutBytes = ByteArray(leftover)
            }
            System.arraycopy(pcmBytes, written, pendingOutBytes, 0, leftover)
            pendingOutOffset = 0
            pendingOutLength = leftover
            return false
        }
        return true
    }

    private fun drainPendingBytesToTrack(track: AudioTrack): Boolean {
        if (pendingOutLength <= 0) return true
        val written = track.write(pendingOutBytes, pendingOutOffset, pendingOutLength, AudioTrack.WRITE_NON_BLOCKING)
        if (written < 0) {
            pendingOutOffset = 0
            pendingOutLength = 0
            return true
        }
        totalWrittenFrames += (written / OUTPUT_FRAME_SIZE).toLong()
        pendingOutOffset += written
        pendingOutLength -= written
        if (pendingOutLength <= 0) {
            pendingOutOffset = 0
            pendingOutLength = 0
            return true
        }
        return false
    }

    private fun resampleTo48kStereo(
        src: ByteBuffer,
        frameCount: Int,
        srcRate: Int,
        srcChannels: Int,
    ): Pair<ByteArray, Int> {
        val prevOrder = src.order()
        src.order(ByteOrder.LITTLE_ENDIAN)
        val step = srcRate.toDouble() / OUTPUT_SAMPLE_RATE.toDouble()
        val startPos = src.position()

        fun readSample(frameIdx: Int, ch: Int): Int {
            val offset = startPos + (frameIdx * srcChannels + ch) * 2
            return src.getShort(offset).toInt()
        }

        val maxOutFrames = ((frameCount + 2) / step).toInt() + 4
        val neededBytes = maxOutFrames * OUTPUT_FRAME_SIZE
        if (resampleOutBuf.size < neededBytes) {
            resampleOutBuf = ByteArray(neededBytes)
        }

        var outIdx = 0
        var pos = resamplePos
        while (pos < frameCount.toDouble() - 1.0) {
            val idx0 = pos.toInt()
            val frac = pos - idx0
            val l0: Int
            val r0: Int
            val l1: Int
            val r1: Int
            if (idx0 < 0 && hasPrevSample) {
                l0 = prevLeft
                r0 = prevRight
                l1 = readSample(0, 0)
                r1 = if (srcChannels > 1) readSample(0, 1) else l1
            } else {
                val safe0 = idx0.coerceIn(0, frameCount - 1)
                val safe1 = (safe0 + 1).coerceIn(0, frameCount - 1)
                l0 = readSample(safe0, 0)
                r0 = if (srcChannels > 1) readSample(safe0, 1) else l0
                l1 = readSample(safe1, 0)
                r1 = if (srcChannels > 1) readSample(safe1, 1) else l1
            }
            val l = (l0 + (l1 - l0) * frac).roundToInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            val r = (r0 + (r1 - r0) * frac).roundToInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            resampleOutBuf[outIdx++] = (l and 0xFF).toByte()
            resampleOutBuf[outIdx++] = ((l shr 8) and 0xFF).toByte()
            resampleOutBuf[outIdx++] = (r and 0xFF).toByte()
            resampleOutBuf[outIdx++] = ((r shr 8) and 0xFF).toByte()
            pos += step
        }

        // Preserve final frame for seamless interpolation into the next buffer.
        prevLeft = readSample(frameCount - 1, 0)
        prevRight = if (srcChannels > 1) readSample(frameCount - 1, 1) else prevLeft
        hasPrevSample = true
        resamplePos = (pos - frameCount.toDouble()).coerceAtLeast(-1.0)
        src.position(startPos + frameCount * srcChannels * 2)
        src.order(prevOrder)
        return resampleOutBuf to outIdx
    }

    private fun updatePlayedFrames(track: AudioTrack) {
        if (track.state != AudioTrack.STATE_INITIALIZED) return
        val rawHead = track.playbackHeadPosition.toLong() and 0xFFFFFFFFL
        if (rawHead < lastRawPlaybackHead) {
            // Either AudioTrack wrapped around 32-bit unsigned counter or was flushed.
            val diff = lastRawPlaybackHead - rawHead
            if (diff > 0x80000000L) {
                playedFrames += (rawHead + (0x100000000L - lastRawPlaybackHead))
            }
        } else {
            playedFrames += (rawHead - lastRawPlaybackHead)
        }
        lastRawPlaybackHead = rawHead
    }

    companion object {
        private const val TAG = "GaplessPcmAudioSink"
        private const val OUTPUT_SAMPLE_RATE = 48_000
        private const val OUTPUT_CHANNELS = 2
        private const val OUTPUT_FRAME_SIZE = OUTPUT_CHANNELS * 2 // 4 bytes per stereo 16-bit frame
        // ~360 ms absorbs the ~166 ms MediaCodec release/re-init gap with generous safety headroom.
        private const val BUFFER_DURATION_MS = 360
    }
}
