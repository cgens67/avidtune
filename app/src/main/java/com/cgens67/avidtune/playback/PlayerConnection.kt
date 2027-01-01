package com.cgens67.avidtune.playback

import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.widget.Toast
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.Player.COMMAND_SEEK_IN_CURRENT_MEDIA_ITEM
import androidx.media3.common.Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM
import androidx.media3.common.Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM
import androidx.media3.common.Player.REPEAT_MODE_OFF
import androidx.media3.common.Player.STATE_READY
import androidx.media3.common.Timeline
import androidx.media3.exoplayer.ExoPlayer
import com.cgens67.avidtune.MusicWidget
import com.cgens67.avidtune.MusicWidget.Companion.ACTION_STATE_CHANGED
import com.cgens67.avidtune.MusicWidget.Companion.ACTION_UPDATE_PROGRESS
import com.cgens67.avidtune.R
import com.cgens67.avidtune.constants.AudioFadingKey
import com.cgens67.avidtune.constants.SeekIncrementKey
import com.cgens67.avidtune.db.MusicDatabase
import com.cgens67.avidtune.extensions.currentMetadata
import com.cgens67.avidtune.extensions.getCurrentQueueIndex
import com.cgens67.avidtune.extensions.getQueueWindows
import com.cgens67.avidtune.extensions.metadata
import com.cgens67.avidtune.extensions.toMediaItem
import com.cgens67.avidtune.playback.MusicService.MusicBinder
import com.cgens67.avidtune.playback.queues.Queue
import com.cgens67.avidtune.together.TogetherDisplayNameKey
import com.cgens67.avidtune.together.TogetherRole
import com.cgens67.avidtune.together.TogetherSessionState
import com.cgens67.avidtune.together.TogetherTrack
import com.cgens67.avidtune.ui.player.MusicVideoEngine
import com.cgens67.avidtune.utils.dataStore
import com.cgens67.avidtune.utils.get
import com.cgens67.avidtune.utils.reportException
import com.cgens67.innertube.YouTube
import com.cgens67.innertube.models.SongItem
import com.cgens67.innertube.models.WatchEndpoint.WatchEndpointMusicSupportedConfigs.WatchEndpointMusicConfig.Companion.MUSIC_VIDEO_TYPE_ATV
import com.cgens67.innertube.models.WatchEndpoint.WatchEndpointMusicSupportedConfigs.WatchEndpointMusicConfig.Companion.MUSIC_VIDEO_TYPE_OMV
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.util.concurrent.atomic.AtomicBoolean

@OptIn(ExperimentalCoroutinesApi::class)
class PlayerConnection(
    private val context: Context,
    binder: MusicBinder,
    val database: MusicDatabase,
    private val scope: CoroutineScope,
) : Player.Listener {

    companion object {
        private const val TAG = "PlayerConnection"
        private const val PROGRESS_UPDATE_INTERVAL = 1000L
        private const val WIDGET_PROGRESS_INTERVAL = 3000L
        private const val WIDGET_UPDATE_DEBOUNCE = 100L

        @Volatile
        var instance: PlayerConnection? = null
            private set
    }

    val service = binder.service
    val player: ExoPlayer
        get() = service.player
    val activePlayer: Player
        get() = service.activePlayerFlow.value
    val isCasting: StateFlow<Boolean> = service.multiDeviceController.isCasting
    val castDeviceName: StateFlow<String?> = service.multiDeviceController.castDeviceName

    private var observedPlayer: Player = service.activePlayerFlow.value

    val sponsorBlockEnabled: StateFlow<Boolean> = service.sponsorBlockEnabled.asStateFlow()
    val currentSkipSegments: StateFlow<List<Pair<Long, Long>>> = service.currentSkipSegments.asStateFlow()
    val abLoopEnabled: StateFlow<Boolean> = service.abLoopEnabled.asStateFlow()
    val abLoopState: StateFlow<AbLoopState> = service.abLoopState.asStateFlow()
    val currentPlaybackClient: StateFlow<String?> = service.currentPlaybackClient.asStateFlow()

    fun setAbLoopStart(positionMs: Long? = null) = service.setAbLoopStart(positionMs)
    fun setAbLoopEnd(positionMs: Long? = null) = service.setAbLoopEnd(positionMs)
    fun clearAbLoop() = service.clearAbLoop()

    private val _isLivePlayback = MutableStateFlow(false)
    val isLivePlayback: StateFlow<Boolean> = _isLivePlayback.asStateFlow()

    private val _isLiveDvrSeekable = MutableStateFlow(false)
    val isLiveDvrSeekable: StateFlow<Boolean> = _isLiveDvrSeekable.asStateFlow()

    private val _playbackState = MutableStateFlow(observedPlayer.playbackState)
    val playbackState: StateFlow<Int> = _playbackState.asStateFlow()

    private val _playWhenReady = MutableStateFlow(observedPlayer.playWhenReady)
    val playWhenReady: StateFlow<Boolean> = _playWhenReady.asStateFlow()

    val isPlaying = combine(playbackState, playWhenReady, service.isCrossfadingFlow) { playbackState, playWhenReady, isCrossfading ->
        if (isCrossfading) {
            playWhenReady
        } else {
            playWhenReady && (playbackState == STATE_READY || playbackState == Player.STATE_BUFFERING)
        }
    }.stateIn(
        scope,
        SharingStarted.Lazily,
        observedPlayer.playWhenReady && observedPlayer.playbackState == STATE_READY
    )

    private val _isConnected = MutableStateFlow(true)
    val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

    private val _connectionState = MutableStateFlow(ConnectionState.CONNECTED)
    val connectionState: StateFlow<ConnectionState> = _connectionState.asStateFlow()

    private val _mediaMetadata = MutableStateFlow(player.currentMetadata)
    val mediaMetadata: StateFlow<com.cgens67.avidtune.models.MediaMetadata?> =
        _mediaMetadata.asStateFlow()

    fun getNextMediaMetadata(playerInstance: Player = activePlayer): com.cgens67.avidtune.models.MediaMetadata? {
        return try {
            val nextIndex = playerInstance.nextMediaItemIndex
            if (nextIndex != androidx.media3.common.C.INDEX_UNSET && nextIndex < playerInstance.mediaItemCount) {
                playerInstance.getMediaItemAt(nextIndex).metadata
            } else null
        } catch (_: Exception) {
            null
        }
    }

    private val _nextMediaMetadata = MutableStateFlow<com.cgens67.avidtune.models.MediaMetadata?>(getNextMediaMetadata())
    val nextMediaMetadata: StateFlow<com.cgens67.avidtune.models.MediaMetadata?> =
        _nextMediaMetadata.asStateFlow()

    val isCrossfading: StateFlow<Boolean> = service.isCrossfadingFlow
    val crossfadeOutgoingItem = service.crossfadeOutgoingItem
    val crossfadeIncomingItem = service.crossfadeIncomingItem
    val crossfadeProgress: StateFlow<Float> = service.crossfadeProgressFlow

    val currentSong = mediaMetadata.flatMapLatest { metadata ->
        database.song(metadata?.id)
    }

    val currentLyrics = mediaMetadata.flatMapLatest { mediaMetadata ->
        database.lyrics(mediaMetadata?.id)
    }

    val currentFormat = mediaMetadata.flatMapLatest { mediaMetadata ->
        database.format(mediaMetadata?.id)
    }

    private val _queueTitle = MutableStateFlow<String?>(service.queueTitle)
    val queueTitle: StateFlow<String?> = _queueTitle.asStateFlow()

    private val _queueWindows = MutableStateFlow<List<Timeline.Window>>(emptyList())
    val queueWindows: StateFlow<List<Timeline.Window>> = _queueWindows.asStateFlow()

    private val _currentMediaItemIndex = MutableStateFlow(-1)
    val currentMediaItemIndex: StateFlow<Int> = _currentMediaItemIndex.asStateFlow()

    private val _currentWindowIndex = MutableStateFlow(-1)
    val currentWindowIndex: StateFlow<Int> = _currentWindowIndex.asStateFlow()

    private val _shuffleModeEnabled = MutableStateFlow(false)
    val shuffleModeEnabled: StateFlow<Boolean> = _shuffleModeEnabled.asStateFlow()

    private val _repeatMode = MutableStateFlow(REPEAT_MODE_OFF)
    val repeatMode: StateFlow<Int> = _repeatMode.asStateFlow()

    private val _canSkipPrevious = MutableStateFlow(true)
    val canSkipPrevious: StateFlow<Boolean> = _canSkipPrevious.asStateFlow()

    private val _canSkipNext = MutableStateFlow(true)
    val canSkipNext: StateFlow<Boolean> = _canSkipNext.asStateFlow()

    private val _currentPosition = MutableStateFlow(0L)
    val currentPosition: StateFlow<Long> = _currentPosition.asStateFlow()

    private val _duration = MutableStateFlow(0L)
    val duration: StateFlow<Long> = _duration.asStateFlow()

    private val _bufferedPosition = MutableStateFlow(0L)
    val bufferedPosition: StateFlow<Long> = _bufferedPosition.asStateFlow()

    private val _volume = MutableStateFlow(1.0f)
    val volume: StateFlow<Float> = _volume.asStateFlow()

    private val _isMuted = MutableStateFlow(false)
    val isMuted: StateFlow<Boolean> = _isMuted.asStateFlow()

    private val _isLiked = MutableStateFlow(false)
    val isLiked: StateFlow<Boolean> = _isLiked.asStateFlow()

    private val _error = MutableStateFlow<PlaybackException?>(null)
    val error: StateFlow<PlaybackException?> = _error.asStateFlow()

    private val updateScope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private val progressUpdateHandler = Handler(Looper.getMainLooper())
    private var progressUpdateRunnable: Runnable? = null
    private val isUpdatingProgress = AtomicBoolean(false)
    private val widgetUpdateHandler = Handler(Looper.getMainLooper())
    private var pendingWidgetUpdate: Runnable? = null

    private var lastPlaybackState: Int = observedPlayer.playbackState
    private var lastPlayWhenReady: Boolean = observedPlayer.playWhenReady
    private var lastMediaItemIndex: Int = observedPlayer.currentMediaItemIndex
    private var lastPosition: Long = 0L
    private var lastWidgetProgressBroadcastTime: Long = 0L

    var seekIncrementMs: Long = 5000L
        private set

    private var audioFadingEnabled = false
    private var fadeJob: Job? = null

    private val widgetEventsListener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            handlePlayerEvents(player, events)
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            Log.d(TAG, "Playback state changed to: $playbackState")
            updateConnectionState(playbackState)
        }
    }

    val isGuestPlaybackRestricted: Boolean
        get() {
            val state = service.togetherSessionState.value
            return if (state is TogetherSessionState.Joined && state.role is TogetherRole.Guest) {
                !state.roomState.settings.allowGuestsToControlPlayback
            } else {
                false
            }
        }

    init {
        Log.d(TAG, "Initializing PlayerConnection")

        observedPlayer.addListener(this)
        observedPlayer.addListener(widgetEventsListener)
        MusicVideoEngine.attach(player)
        initializeStates(observedPlayer)
        startProgressUpdates()

        scope.launch {
            service.activePlayerFlow.collect { targetPlayer ->
                reattachObservedPlayer(targetPlayer)
            }
        }

        scope.launch {
            service.playerFlow.collect { newPlayer ->
                if (newPlayer != null && !service.multiDeviceController.isCasting.value) {
                    reattachObservedPlayer(newPlayer)
                }
            }
        }

        scope.launch {
            service.isMuted.collect { muted ->
                if (!service.multiDeviceController.isCasting.value) {
                    _isMuted.value = muted
                }
            }
        }

        scope.launch {
            context.dataStore.data.map { it[SeekIncrementKey] ?: 5 }.collect {
                seekIncrementMs = it * 1000L
            }
        }

        scope.launch {
            context.dataStore.data.map { it[AudioFadingKey] ?: false }.collect {
                audioFadingEnabled = it
            }
        }

        scope.launch {
            service.queueTitleFlow.collect { title ->
                _queueTitle.value = title
            }
        }

        scope.launch {
            service.togetherSessionState.collect { state ->
                if (state is TogetherSessionState.Hosting || state is TogetherSessionState.Joined) {
                    service.queueTitle = context.getString(R.string.music_together)
                    _queueTitle.value = service.queueTitle
                }
            }
        }

        scope.launch {
            service.isCurrentMediaLive.collect {
                updateLiveStates(activePlayer)
            }
        }

        scope.launch {
            service.currentMediaMetadata.collect { meta ->
                if (activePlayer === player && meta != null) {
                    val current = _mediaMetadata.value
                    if (current == null || (current.id == meta.id && current != meta)) {
                        _mediaMetadata.value = meta
                    }
                }
            }
        }

        instance = this

        Log.d(TAG, "PlayerConnection initialized successfully")
    }

    private fun reattachObservedPlayer(targetPlayer: Player) {
        if (targetPlayer !== observedPlayer) {
            runCatching {
                observedPlayer.removeListener(this@PlayerConnection)
                observedPlayer.removeListener(widgetEventsListener)
            }
            observedPlayer = targetPlayer
            observedPlayer.addListener(this@PlayerConnection)
            observedPlayer.addListener(widgetEventsListener)
            if (targetPlayer === player) {
                MusicVideoEngine.attach(player)
            }
            initializeStates(observedPlayer)
            updateConnectionState(observedPlayer.playbackState)
            syncProgressUpdatesWithPlayer(observedPlayer)
            scheduleWidgetUpdate()
        }
    }

    private fun updateLiveStates(target: Player = activePlayer) {
        val mediaId = target.currentMediaItem?.mediaId
        val timeline = target.currentTimeline
        val idx = target.currentMediaItemIndex
        val window = if (!timeline.isEmpty && idx in 0 until timeline.windowCount) {
            timeline.getWindow(idx, Timeline.Window())
        } else null
        val isLive = window?.isLive == true || service.isCurrentMediaLive.value || service.isMediaLive(mediaId)
        _isLivePlayback.value = isLive
        _isLiveDvrSeekable.value = false
    }

    private fun initializeStates(target: Player = activePlayer) {
        try {
            _playbackState.value = target.playbackState
            _playWhenReady.value = target.playWhenReady
            _mediaMetadata.value = target.currentMetadata
            target.currentMetadata?.let { meta ->
                if (meta.isVideo) {
                    MusicVideoEngine.rememberVideoId(meta.id, true)
                }
            }

            val togetherState = service.togetherSessionState.value
            if (togetherState is TogetherSessionState.Hosting || togetherState is TogetherSessionState.Joined) {
                service.queueTitle = context.getString(R.string.music_together)
            }
            _queueTitle.value = service.queueTitle

            _queueWindows.value = target.getQueueWindows()
            _currentWindowIndex.value = target.getCurrentQueueIndex()
            _currentMediaItemIndex.value = target.currentMediaItemIndex
            _shuffleModeEnabled.value = target.shuffleModeEnabled
            _repeatMode.value = target.repeatMode
            _currentPosition.value = target.currentPosition.coerceAtLeast(0L)
            _duration.value = target.duration
            _bufferedPosition.value = target.bufferedPosition.coerceAtLeast(0L)
            _volume.value = target.volume

            CoroutineScope(Dispatchers.IO).launch {
                updateLikeStatusForCurrentSong()
            }

            updateCanSkipPreviousAndNext(target)
            updateLiveStates(target)
            Log.d(TAG, "States initialized")
        } catch (e: Exception) {
            Log.e(TAG, "Error initializing states", e)
            reportException(e)
        }
    }

    fun switchVersion(wantVideo: Boolean, onNotFound: () -> Unit = {}) {
        if (isGuestPlaybackRestricted) {
            Toast.makeText(
                context,
                context.getString(R.string.together_playback_controlled_by_host),
                Toast.LENGTH_SHORT
            ).show()
            return
        }
        val currentMeta = _mediaMetadata.value ?: player.currentMetadata ?: return
        val originalId = currentMeta.id
        scope.launch {
            val counterpart = withContext(Dispatchers.IO) {
                YouTube.versionCounterpart(originalId, wantAudio = !wantVideo).getOrNull()
            }
            val targetItem: SongItem?
            val mapTime: ((Long) -> Long)?
            if (counterpart != null && counterpart.song.id != originalId) {
                targetItem = counterpart.song
                mapTime = counterpart.timeMap?.let { tm -> { pos: Long -> tm.map(pos) } }
            } else {
                val artistNames = currentMeta.artists.joinToString(" ") { it.name }
                val query = "${currentMeta.title} $artistNames".trim()
                val filter = if (wantVideo) {
                    YouTube.SearchFilter.FILTER_VIDEO
                } else {
                    YouTube.SearchFilter.FILTER_SONG
                }
                val candidates = withContext(Dispatchers.IO) {
                    YouTube.search(query, filter).getOrNull()?.items
                        ?.filterIsInstance<SongItem>()
                        .orEmpty()
                }
                val cleanTitle = currentMeta.title.substringBefore("(").substringBefore("[").trim()
                val picked = candidates.firstOrNull { s ->
                    s.id != originalId &&
                        (s.title.contains(cleanTitle, ignoreCase = true) ||
                            cleanTitle.contains(s.title.substringBefore("(").substringBefore("[").trim(), ignoreCase = true))
                } ?: candidates.firstOrNull { it.id != originalId }
                targetItem = picked?.copy(
                    musicVideoType = if (wantVideo) {
                        picked.musicVideoType ?: MUSIC_VIDEO_TYPE_OMV
                    } else {
                        MUSIC_VIDEO_TYPE_ATV
                    }
                )
                mapTime = null
            }

            if (targetItem == null) {
                withContext(Dispatchers.Main) { onNotFound() }
                return@launch
            }

            withContext(Dispatchers.Main) {
                if (player.currentMediaItem?.mediaId != originalId) return@withContext
                val index = player.currentMediaItemIndex
                if (index < 0 || index >= player.mediaItemCount) return@withContext
                val targetPos = (mapTime?.invoke(player.currentPosition) ?: player.currentPosition)
                    .coerceAtLeast(0L)
                val wasPlaying = player.playWhenReady
                val newMediaItem = targetItem.toMediaItem()
                MusicVideoEngine.rememberVideoId(targetItem.id, wantVideo)
                if (wantVideo) {
                    MusicVideoEngine.setAudioOnlyForTrack(targetItem.id, false)
                }
                player.replaceMediaItem(index, newMediaItem)
                player.seekTo(index, targetPos)
                player.playWhenReady = wasPlaying
                _mediaMetadata.value = newMediaItem.metadata
            }
        }
    }

    fun refreshLikeStatus() {
        updateScope.launch(Dispatchers.IO) {
            updateLikeStatusForCurrentSong()
        }
    }

    fun refreshLocalMediaMetadata(item: com.cgens67.avidtune.local.LocalMediaItem) {
        service.refreshLocalMediaMetadata(item)
        val cleanTargetUriString = com.cgens67.avidtune.local.stripArtworkVersion(item.uriString)
        val currentMeta = _mediaMetadata.value
        if (currentMeta != null && (currentMeta.id == item.playbackMediaId || currentMeta.id == cleanTargetUriString)) {
            _mediaMetadata.value = com.cgens67.avidtune.local.LocalMediaManager.toMediaMetadata(item)
                .copy(id = currentMeta.id)
        }
        _queueWindows.value = activePlayer.getQueueWindows()
    }

    fun refetchAudio(mediaId: String? = null) {
        if (isGuestPlaybackRestricted) {
            Toast.makeText(
                context,
                context.getString(R.string.together_playback_controlled_by_host),
                Toast.LENGTH_SHORT
            ).show()
            return
        }
        service.refetchAudio(mediaId ?: activePlayer.currentMediaItem?.mediaId)
    }

    private fun handlePlayerEvents(player: Player, events: Player.Events) {
        var shouldUpdateWidget = false

        if (events.containsAny(
                Player.EVENT_PLAYBACK_STATE_CHANGED,
                Player.EVENT_PLAY_WHEN_READY_CHANGED
            )
        ) {
            shouldUpdateWidget = true
        }

        if (events.contains(Player.EVENT_MEDIA_ITEM_TRANSITION)) {
            shouldUpdateWidget = true
        }

        if (events.contains(Player.EVENT_POSITION_DISCONTINUITY) ||
            events.contains(Player.EVENT_TIMELINE_CHANGED)
        ) {
            shouldUpdateWidget = true
        }

        if (shouldUpdateWidget) {
            scheduleWidgetUpdate()
        }
    }

    private fun updateConnectionState(playbackState: Int) {
        val newConnectionState = when (playbackState) {
            Player.STATE_IDLE -> ConnectionState.IDLE
            Player.STATE_BUFFERING -> ConnectionState.BUFFERING
            Player.STATE_READY -> ConnectionState.CONNECTED
            Player.STATE_ENDED -> ConnectionState.ENDED
            else -> ConnectionState.ERROR
        }

        _connectionState.value = newConnectionState
        _isConnected.value = newConnectionState == ConnectionState.CONNECTED ||
            newConnectionState == ConnectionState.BUFFERING
    }

    private fun syncProgressUpdatesWithPlayer(target: Player = activePlayer) {
        val shouldPoll = target.playWhenReady &&
            (target.playbackState == STATE_READY || target.playbackState == Player.STATE_BUFFERING)
        if (shouldPoll) {
            if (progressUpdateRunnable == null) {
                startProgressUpdates()
            }
        } else {
            stopProgressUpdates()
            updateProgressStates(broadcastToWidget = false)
        }
    }

    private fun startProgressUpdates() {
        stopProgressUpdates()

        progressUpdateRunnable = object : Runnable {
            override fun run() {
                if (isUpdatingProgress.compareAndSet(false, true)) {
                    try {
                        updateProgressStates(broadcastToWidget = true)
                        val target = activePlayer
                        if (target.playWhenReady &&
                            (target.playbackState == STATE_READY || target.playbackState == Player.STATE_BUFFERING)
                        ) {
                            progressUpdateHandler.postDelayed(this, PROGRESS_UPDATE_INTERVAL)
                        } else {
                            progressUpdateRunnable = null
                        }
                    } finally {
                        isUpdatingProgress.set(false)
                    }
                }
            }
        }

        progressUpdateRunnable?.let {
            progressUpdateHandler.post(it)
        }
    }

    private fun stopProgressUpdates() {
        progressUpdateRunnable?.let { runnable ->
            progressUpdateHandler.removeCallbacks(runnable)
            progressUpdateRunnable = null
        }
    }

    private fun updateProgressStates(broadcastToWidget: Boolean = true) {
        try {
            val target = activePlayer
            val currentPos = target.currentPosition.coerceAtLeast(0L)
            val totalDuration = target.duration
            val buffered = target.bufferedPosition.coerceAtLeast(0L)

            if (kotlin.math.abs(currentPos - lastPosition) > 500L ||
                _duration.value != totalDuration
            ) {
                _currentPosition.value = currentPos
                _duration.value = totalDuration
                _bufferedPosition.value = buffered
                if (_isLivePlayback.value) {
                    updateLiveStates(target)
                }

                lastPosition = currentPos

                if (broadcastToWidget) {
                    val now = android.os.SystemClock.elapsedRealtime()
                    if (now - lastWidgetProgressBroadcastTime >= WIDGET_PROGRESS_INTERVAL) {
                        lastWidgetProgressBroadcastTime = now
                        sendProgressUpdateBroadcast()
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error updating progress states", e)
        }
    }

    private fun scheduleWidgetUpdate() {
        if (!MusicWidget.hasActiveWidgets(context)) return
        pendingWidgetUpdate?.let { widgetUpdateHandler.removeCallbacks(it) }

        pendingWidgetUpdate = Runnable {
            sendStateChangedBroadcast()
        }

        widgetUpdateHandler.postDelayed(pendingWidgetUpdate!!, WIDGET_UPDATE_DEBOUNCE)
    }

    fun playQueue(queue: Queue) {
        if (isGuestPlaybackRestricted) {
            handleGuestAttemptedQueue(queue)
            return
        }
        service.playQueue(queue)
    }

    private fun handleGuestAttemptedQueue(queue: Queue) {
        val state = service.togetherSessionState.value as? TogetherSessionState.Joined ?: return
        if (state.roomState.settings.allowGuestsToAddTracks) {
            scope.launch(Dispatchers.IO) {
                val initial = queue.getInitialStatus()
                val targetItem = initial.items.getOrNull(initial.mediaItemIndex) ?: initial.items.firstOrNull()
                val meta = targetItem?.metadata
                if (meta != null) {
                    val track = TogetherTrack(
                        id = meta.id,
                        title = meta.title,
                        artists = meta.artists.map { it.name },
                        durationSec = meta.duration,
                        thumbnailUrl = meta.thumbnailUrl
                    )
                    service.togetherManager.requestTrack(
                        track = track,
                        requesterId = state.selfParticipantId,
                        requesterName = service.dataStore.get(TogetherDisplayNameKey, context.getString(R.string.together_role_guest))
                    )
                    withContext(Dispatchers.Main) {
                        Toast.makeText(
                            context,
                            context.getString(R.string.together_submitted_as_request, meta.title),
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                } else {
                    withContext(Dispatchers.Main) {
                        Toast.makeText(
                            context,
                            context.getString(R.string.together_playback_controlled_by_host),
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }
        } else {
            Toast.makeText(
                context,
                context.getString(R.string.together_playback_controlled_by_host),
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    fun playNext(item: MediaItem) = playNext(listOf(item))

    fun playNext(items: List<MediaItem>) {
        if (isGuestPlaybackRestricted) {
            Toast.makeText(context, context.getString(R.string.together_playback_controlled_by_host), Toast.LENGTH_SHORT).show()
            return
        }
        try {
            Log.d(TAG, "Adding ${items.size} items to play next")
            service.playNext(items)
        } catch (e: Exception) {
            Log.e(TAG, "Error adding items to play next", e)
            reportException(e)
        }
    }

    fun addToQueue(item: MediaItem) = addToQueue(listOf(item))

    fun addToQueue(items: List<MediaItem>) {
        if (isGuestPlaybackRestricted) {
            Toast.makeText(context, context.getString(R.string.together_playback_controlled_by_host), Toast.LENGTH_SHORT).show()
            return
        }
        try {
            Log.d(TAG, "Adding ${items.size} items to queue")
            service.addToQueue(items)
        } catch (e: Exception) {
            Log.e(TAG, "Error adding items to queue", e)
            reportException(e)
        }
    }

    fun toggleLike() {
        try {
            Timber.tag(TAG).d("Toggling like for current track. Current state: ${_isLiked.value}")
            service.toggleLike()
            _isLiked.value = !_isLiked.value
            scheduleWidgetUpdate()
            Log.d(TAG, "Like toggled to: ${_isLiked.value}")
        } catch (e: Exception) {
            Log.e(TAG, "Error toggling like", e)
            reportException(e)
        }
    }

    fun isCurrentSongLiked(): Boolean {
        return _isLiked.value
    }

    fun seekToNext() {
        if (isGuestPlaybackRestricted) {
            Toast.makeText(context, context.getString(R.string.together_playback_controlled_by_host), Toast.LENGTH_SHORT).show()
            return
        }
        try {
            val target = activePlayer
            Log.d(TAG, "Seeking to next track")
            if (target === player) {
                if (!service.manualSkipToNextWithCrossfade()) {
                    service.cancelCrossfadeIfActive()
                    service.seekToNextWithFade()
                }
            } else if (target.hasNextMediaItem()) {
                target.seekToNext()
                target.prepare()
                target.playWhenReady = true
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error seeking to next", e)
            reportException(e)
        }
    }

    fun seekToPrevious() {
        if (isGuestPlaybackRestricted) {
            Toast.makeText(context, context.getString(R.string.together_playback_controlled_by_host), Toast.LENGTH_SHORT).show()
            return
        }
        try {
            val target = activePlayer
            Log.d(TAG, "Seeking to previous track")
            if (target === player) {
                if (target.currentPosition > 3000 || !target.hasPreviousMediaItem()) {
                    service.cancelCrossfadeIfActive()
                    target.seekTo(0)
                    if (target.playbackState == Player.STATE_IDLE || target.playbackState == Player.STATE_ENDED) {
                        target.prepare()
                    }
                    target.playWhenReady = true
                    updateCanSkipPreviousAndNext(target)
                } else if (!service.manualSkipToPreviousWithCrossfade()) {
                    service.cancelCrossfadeIfActive()
                    service.seekToPreviousWithFade()
                }
            } else if (target.hasPreviousMediaItem() || target.currentPosition > 3000) {
                target.seekToPrevious()
                target.prepare()
                target.playWhenReady = true
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error seeking to previous", e)
            reportException(e)
        }
    }

    fun seekToQueueItem(index: Int) {
        if (isGuestPlaybackRestricted) {
            Toast.makeText(context, context.getString(R.string.together_playback_controlled_by_host), Toast.LENGTH_SHORT).show()
            return
        }
        try {
            val target = activePlayer
            if (target === player) {
                if (!service.manualSeekToIndexWithCrossfade(index)) {
                    service.cancelCrossfadeIfActive()
                    player.seekToDefaultPosition(index)
                    player.playWhenReady = true
                }
            } else {
                target.seekToDefaultPosition(index)
                target.playWhenReady = true
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error seeking to queue item $index", e)
            reportException(e)
        }
    }

    fun fastForward() {
        if (isGuestPlaybackRestricted) return
        if (_isLivePlayback.value && !_isLiveDvrSeekable.value) return
        try {
            val target = activePlayer
            val maxPos = target.duration.takeIf { it > 0L } ?: Long.MAX_VALUE
            target.seekTo((target.currentPosition + seekIncrementMs).coerceAtMost(maxPos))
        } catch (e: Exception) {
            reportException(e)
        }
    }

    fun rewind() {
        if (isGuestPlaybackRestricted) return
        if (_isLivePlayback.value && !_isLiveDvrSeekable.value) return
        try {
            val target = activePlayer
            target.seekTo((target.currentPosition - seekIncrementMs).coerceAtLeast(0L))
        } catch (e: Exception) {
            reportException(e)
        }
    }

    fun seekToLiveEdge() {
        if (isGuestPlaybackRestricted) {
            Toast.makeText(
                context,
                context.getString(R.string.together_playback_controlled_by_host),
                Toast.LENGTH_SHORT
            ).show()
            return
        }
        try {
            val target = activePlayer
            target.seekToDefaultPosition()
            updateProgressStates(broadcastToWidget = true)
        } catch (e: Exception) {
            Log.e(TAG, "Error seeking to live edge", e)
            reportException(e)
        }
    }

    fun togglePlayPause() {
        if (isGuestPlaybackRestricted) {
            Toast.makeText(context, context.getString(R.string.together_playback_controlled_by_host), Toast.LENGTH_SHORT).show()
            return
        }
        try {
            val target = activePlayer
            val newPlayWhenReady = !target.playWhenReady
            Log.d(TAG, "Toggling play/pause to: $newPlayWhenReady")

            if (target === player) {
                service.togglePlayPauseWithFade()
            } else {
                if (newPlayWhenReady && target.playbackState == Player.STATE_IDLE) {
                    target.prepare()
                }
                target.playWhenReady = newPlayWhenReady
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error toggling play/pause", e)
            reportException(e)
        }
    }

    fun toggleShuffle() {
        if (isGuestPlaybackRestricted) {
            Toast.makeText(context, context.getString(R.string.together_playback_controlled_by_host), Toast.LENGTH_SHORT).show()
            return
        }
        try {
            val target = activePlayer
            val newShuffleMode = !target.shuffleModeEnabled
            Log.d(TAG, "Toggling shuffle to: $newShuffleMode")
            target.shuffleModeEnabled = newShuffleMode
        } catch (e: Exception) {
            Log.e(TAG, "Error toggling shuffle", e)
            reportException(e)
        }
    }

    fun toggleReplayMode() {
        if (isGuestPlaybackRestricted) {
            Toast.makeText(context, context.getString(R.string.together_playback_controlled_by_host), Toast.LENGTH_SHORT).show()
            return
        }
        try {
            val target = activePlayer
            val newRepeatMode = if (target.repeatMode == Player.REPEAT_MODE_ONE) {
                REPEAT_MODE_OFF
            } else {
                Player.REPEAT_MODE_ONE
            }
            Log.d(TAG, "Toggling repeat mode to: $newRepeatMode")
            target.repeatMode = newRepeatMode
        } catch (e: Exception) {
            Log.e(TAG, "Error toggling repeat mode", e)
            reportException(e)
        }
    }

    fun seekTo(positionMs: Long) {
        if (isGuestPlaybackRestricted) return
        if (_isLivePlayback.value && !_isLiveDvrSeekable.value) return
        try {
            val target = activePlayer
            val maxDur = target.duration.takeIf { it > 0L } ?: Long.MAX_VALUE
            Log.d(TAG, "Seeking to position: ${positionMs}ms")
            target.seekTo(positionMs.coerceIn(0L, maxDur))
        } catch (e: Exception) {
            Log.e(TAG, "Error seeking to position", e)
            reportException(e)
        }
    }

    fun setVolume(volume: Float) {
        try {
            service.cancelVolumeFade()
            val target = activePlayer
            val clampedVolume = volume.coerceIn(0.0f, 1.0f)
            Log.d(TAG, "Setting volume to: $clampedVolume")
            service.playerVolume.value = clampedVolume
            if (clampedVolume > 0f && _isMuted.value) {
                service.setMuted(false)
                _isMuted.value = false
            }
            if (target === player) {
                service.applyPrimaryVolume()
                service.applySecondaryVolume()
            } else {
                target.volume = clampedVolume
            }
            _volume.value = clampedVolume
        } catch (e: Exception) {
            Log.e(TAG, "Error setting volume", e)
            reportException(e)
        }
    }

    fun toggleMute() {
        try {
            service.cancelVolumeFade()
            val target = activePlayer
            if (target === player) {
                service.toggleMute()
                val muted = service.isMuted.value
                _isMuted.value = muted
                Log.d(TAG, "Toggling mute to: $muted")
            } else {
                val newMuteState = !_isMuted.value
                Log.d(TAG, "Toggling mute to: $newMuteState")
                if (newMuteState) {
                    target.volume = 0.0f
                } else {
                    val restored = service.playerVolume.value.takeIf { it > 0f } ?: _volume.value.takeIf { it > 0f } ?: 1.0f
                    target.volume = restored
                }
                _isMuted.value = newMuteState
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error toggling mute", e)
            reportException(e)
        }
    }

    override fun onPlaybackStateChanged(state: Int) {
        if (isCrossfading.value && state == Player.STATE_ENDED) {
            return
        }
        Log.d(TAG, "Playback state changed: $lastPlaybackState -> $state")
        _playbackState.value = state
        _error.value = activePlayer.playerError
        syncProgressUpdatesWithPlayer()

        if (lastPlaybackState != state) {
            lastPlaybackState = state
            scheduleWidgetUpdate()
        }
    }

    override fun onPlayWhenReadyChanged(newPlayWhenReady: Boolean, reason: Int) {
        if (isCrossfading.value && reason != Player.PLAY_WHEN_READY_CHANGE_REASON_USER_REQUEST) {
            return
        }
        Log.d(
            TAG,
            "PlayWhenReady changed: $lastPlayWhenReady -> $newPlayWhenReady (reason: $reason)"
        )
        _playWhenReady.value = newPlayWhenReady
        syncProgressUpdatesWithPlayer()

        if (lastPlayWhenReady != newPlayWhenReady) {
            lastPlayWhenReady = newPlayWhenReady
            scheduleWidgetUpdate()
        }
    }

    override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
        Timber.tag(TAG).d("Media item transition: ${mediaItem?.mediaId} (reason: $reason)")
        val target = activePlayer
        _mediaMetadata.value = mediaItem?.metadata
        mediaItem?.metadata?.let { meta ->
            if (meta.isVideo) {
                MusicVideoEngine.rememberVideoId(meta.id, true)
            }
        }
        _currentMediaItemIndex.value = target.currentMediaItemIndex
        _currentWindowIndex.value = target.getCurrentQueueIndex()

        // Force progress state refresh immediately so track changes (including while screen is off)
        // never remain stuck on stale position/duration values.
        lastPosition = -1L
        val currentPos = target.currentPosition.coerceAtLeast(0L)
        val totalDuration = target.duration
        _currentPosition.value = currentPos
        _duration.value = totalDuration
        _bufferedPosition.value = target.bufferedPosition.coerceAtLeast(0L)
        lastPosition = currentPos
        syncProgressUpdatesWithPlayer(target)

        CoroutineScope(Dispatchers.IO).launch {
            updateLikeStatusForCurrentSong()
        }

        if (lastMediaItemIndex != target.currentMediaItemIndex) {
            lastMediaItemIndex = target.currentMediaItemIndex
            updateCanSkipPreviousAndNext(target)
            scheduleWidgetUpdate()
        }
        updateLiveStates(target)
    }

    private suspend fun updateLikeStatusForCurrentSong() {
        try {
            val currentSongId = withContext(Dispatchers.Main) {
                activePlayer.currentMediaItem?.mediaId
            }
            if (currentSongId != null) {
                val songWithInfo = database.song(currentSongId).first()
                _isLiked.value = songWithInfo?.song?.liked ?: false
            } else {
                _isLiked.value = false
            }
        } catch (e: Exception) {
            _isLiked.value = false
        }
    }

    override fun onTimelineChanged(timeline: Timeline, reason: Int) {
        val target = activePlayer
        _queueWindows.value = target.getQueueWindows()
        target.currentMetadata?.let { meta ->
            if (_mediaMetadata.value != meta) {
                _mediaMetadata.value = meta
            }
        }
        val togetherState = service.togetherSessionState.value
        if (togetherState is TogetherSessionState.Hosting || togetherState is TogetherSessionState.Joined) {
            service.queueTitle = context.getString(R.string.music_together)
        }
        _queueTitle.value = service.queueTitle
        _currentMediaItemIndex.value = target.currentMediaItemIndex
        _currentWindowIndex.value = target.getCurrentQueueIndex()
        updateCanSkipPreviousAndNext(target)
        updateLiveStates(target)
    }

    override fun onShuffleModeEnabledChanged(enabled: Boolean) {
        val target = activePlayer
        _shuffleModeEnabled.value = enabled
        _queueWindows.value = target.getQueueWindows()
        _currentWindowIndex.value = target.getCurrentQueueIndex()
        updateCanSkipPreviousAndNext(target)
        scheduleWidgetUpdate()
    }

    override fun onRepeatModeChanged(mode: Int) {
        _repeatMode.value = mode
        updateCanSkipPreviousAndNext(activePlayer)
        scheduleWidgetUpdate()
    }

    override fun onPlayerErrorChanged(playbackError: PlaybackException?) {
        if (playbackError != null) {
            reportException(playbackError)
        }
        _error.value = playbackError
        updateConnectionState(Player.STATE_IDLE)
    }

    override fun onVolumeChanged(volume: Float) {
        if (service.isFadingVolume() || service.isCrossfadingFlow.value) return
        _volume.value = volume
        _isMuted.value = volume == 0.0f
    }

    private fun updateCanSkipPreviousAndNext(target: Player = activePlayer) {
        _nextMediaMetadata.value = getNextMediaMetadata(target)
        try {
            if (!target.currentTimeline.isEmpty) {
                val window = target.currentTimeline.getWindow(
                    target.currentMediaItemIndex,
                    Timeline.Window()
                )

                val canPrevious = target.isCommandAvailable(COMMAND_SEEK_IN_CURRENT_MEDIA_ITEM) ||
                    !window.isLive ||
                    target.isCommandAvailable(COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM) ||
                    target.currentPosition > 3000

                val canNext = (window.isLive && window.isDynamic) ||
                    target.isCommandAvailable(COMMAND_SEEK_TO_NEXT_MEDIA_ITEM)

                _canSkipPrevious.value = canPrevious
                _canSkipNext.value = canNext
            } else {
                _canSkipPrevious.value = false
                _canSkipNext.value = false
            }
        } catch (e: Exception) {
            _canSkipPrevious.value = false
            _canSkipNext.value = false
        }
    }

    private fun sendStateChangedBroadcast() {
        if (!MusicWidget.hasActiveWidgets(context)) return
        try {
            val intent = Intent(context, MusicWidget::class.java).apply {
                action = ACTION_STATE_CHANGED
            }
            context.sendBroadcast(intent)
        } catch (e: Exception) {
            Log.e(TAG, "Error sending state changed broadcast", e)
        }
    }

    private fun sendProgressUpdateBroadcast() {
        if (!MusicWidget.hasActiveWidgets(context)) return
        try {
            val intent = Intent(context, MusicWidget::class.java).apply {
                action = ACTION_UPDATE_PROGRESS
            }
            context.sendBroadcast(intent)
        } catch (e: Exception) {
            Log.e(TAG, "Error sending progress update broadcast", e)
        }
    }

    fun dispose() {
        stopProgressUpdates()
        pendingWidgetUpdate?.let { widgetUpdateHandler.removeCallbacks(it) }

        try {
            observedPlayer.removeListener(this)
            observedPlayer.removeListener(widgetEventsListener)
        } catch (e: Exception) {
            Log.e(TAG, "Error removing player listener", e)
        }
        MusicVideoEngine.attach(null)

        instance = null
    }

    enum class ConnectionState {
        IDLE,
        CONNECTING,
        CONNECTED,
        BUFFERING,
        ENDED,
        ERROR
    }
}