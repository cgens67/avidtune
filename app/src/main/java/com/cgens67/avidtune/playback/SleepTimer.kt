package com.cgens67.avidtune.playback

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.time.Duration.Companion.minutes

class SleepTimer(
    private val scope: CoroutineScope,
    var player: Player,
) : Player.Listener {
    private var sleepTimerJob: Job? = null
    private var savedVolume: Float? = null

    var triggerTime by mutableLongStateOf(-1L)
        private set

    var totalDurationMs by mutableLongStateOf(0L)
        private set

    var pauseWhenSongEnd by mutableStateOf(false)
        private set

    var songsRemaining by mutableIntStateOf(0)
        private set

    var fadeOutEnabled by mutableStateOf(true)
        private set

    var isFadingOut by mutableStateOf(false)
        private set

    val isActive: Boolean
        get() = triggerTime != -1L || pauseWhenSongEnd || songsRemaining > 0

    fun setFadeOut(enabled: Boolean) {
        fadeOutEnabled = enabled
        if (!enabled && isFadingOut) {
            restoreVolume()
        }
    }

    fun start(minute: Int) {
        if (minute == -1) {
            pauseAfterSongs(1)
        } else {
            startExact(minute.coerceAtLeast(1).minutes.inWholeMilliseconds)
        }
    }

    fun startExact(durationMs: Long) {
        val safeDuration = durationMs.coerceAtLeast(1000L)
        cancelJobAndRestoreVolume()
        pauseWhenSongEnd = false
        songsRemaining = 0
        totalDurationMs = safeDuration
        triggerTime = System.currentTimeMillis() + safeDuration
        launchTimedJob()
    }

    fun addMinutes(minutes: Int) {
        val deltaMs = minutes.minutes.inWholeMilliseconds
        if (triggerTime != -1L && songsRemaining == 0) {
            val remaining = (triggerTime - System.currentTimeMillis()).coerceAtLeast(0L)
            val newRemaining = (remaining + deltaMs).coerceAtLeast(1000L)
            cancelJobAndRestoreVolume()
            triggerTime = System.currentTimeMillis() + newRemaining
            totalDurationMs = maxOf(totalDurationMs, newRemaining)
            launchTimedJob()
        } else {
            startExact(deltaMs.coerceAtLeast(60_000L))
        }
    }

    fun pauseAfterSongs(count: Int) {
        val safeCount = count.coerceAtLeast(1)
        cancelJobAndRestoreVolume()
        triggerTime = -1L
        totalDurationMs = 0L
        songsRemaining = safeCount
        pauseWhenSongEnd = (safeCount == 1)
    }

    fun addSongs(count: Int) {
        if (songsRemaining > 0) {
            songsRemaining = (songsRemaining + count).coerceAtLeast(1)
            pauseWhenSongEnd = (songsRemaining == 1)
        } else {
            pauseAfterSongs(count.coerceAtLeast(1))
        }
    }

    /**
     * Notify the sleep timer that a song transition has occurred outside of normal
     * player callbacks (e.g. during crossfade player swap). If "end of song" or
     * song-count mode is active, decrements remaining songs and pauses when done.
     */
    fun notifySongTransition() {
        handleSongTransition()
    }

    fun clear() {
        cancelJobAndRestoreVolume()
        pauseWhenSongEnd = false
        songsRemaining = 0
        triggerTime = -1L
        totalDurationMs = 0L
    }

    private fun launchTimedJob() {
        sleepTimerJob = scope.launch {
            try {
                while (true) {
                    val remaining = triggerTime - System.currentTimeMillis()
                    if (remaining <= 0L) break

                    if (fadeOutEnabled && remaining <= FADE_DURATION_MS && player.isPlaying) {
                        val fadeMs = remaining.coerceAtLeast(FADE_STEP_MS)
                        runFadeOut(fadeMs)
                        break
                    } else if (fadeOutEnabled && remaining <= FADE_DURATION_MS) {
                        delay(remaining.coerceAtMost(250L))
                    } else {
                        val waitMs = if (fadeOutEnabled) {
                            (remaining - FADE_DURATION_MS).coerceAtLeast(100L)
                        } else {
                            remaining
                        }
                        delay(waitMs)
                    }
                }
                player.pause()
            } finally {
                withContext(NonCancellable) {
                    restoreVolume()
                    triggerTime = -1L
                    totalDurationMs = 0L
                    pauseWhenSongEnd = false
                    songsRemaining = 0
                    sleepTimerJob = null
                }
            }
        }
    }

    private suspend fun runFadeOut(durationMs: Long) {
        if (savedVolume == null) {
            savedVolume = player.volume.coerceIn(0f, 1f)
        }
        val initialVolume = savedVolume ?: 1f
        if (initialVolume <= 0f) {
            delay(durationMs)
            return
        }
        isFadingOut = true
        val startTime = System.currentTimeMillis()
        val endTime = startTime + durationMs
        while (true) {
            if (!fadeOutEnabled) {
                restoreVolume()
                val remaining = endTime - System.currentTimeMillis()
                if (remaining > 0L) delay(remaining)
                return
            }
            val now = System.currentTimeMillis()
            val remaining = endTime - now
            if (remaining <= 0L) {
                player.volume = 0f
                return
            }
            val fraction = (remaining.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
            // Gentle quadratic ease-out curve for natural perceived loudness fade
            player.volume = initialVolume * (fraction * fraction)
            delay(FADE_STEP_MS.coerceAtMost(remaining))
        }
    }

    private fun cancelJobAndRestoreVolume() {
        sleepTimerJob?.cancel()
        sleepTimerJob = null
        restoreVolume()
    }

    private fun restoreVolume() {
        savedVolume?.let { original ->
            runCatching { player.volume = original }
        }
        savedVolume = null
        isFadingOut = false
    }

    private fun handleSongTransition() {
        if (songsRemaining <= 0 && !pauseWhenSongEnd) return
        if (songsRemaining > 0) {
            songsRemaining -= 1
        } else {
            songsRemaining = 0
        }
        if (songsRemaining <= 0) {
            songsRemaining = 0
            pauseWhenSongEnd = false
            player.pause()
        } else {
            pauseWhenSongEnd = (songsRemaining == 1)
        }
    }

    override fun onMediaItemTransition(
        mediaItem: MediaItem?,
        reason: Int,
    ) {
        if (reason == Player.MEDIA_ITEM_TRANSITION_REASON_PLAYLIST_CHANGED) return
        handleSongTransition()
    }

    override fun onPlaybackStateChanged(
        @Player.State playbackState: Int,
    ) {
        if (playbackState == Player.STATE_ENDED && (pauseWhenSongEnd || songsRemaining > 0)) {
            songsRemaining = 0
            pauseWhenSongEnd = false
            player.pause()
        }
    }

    companion object {
        const val FADE_DURATION_MS = 10_000L
        private const val FADE_STEP_MS = 100L
    }
}
