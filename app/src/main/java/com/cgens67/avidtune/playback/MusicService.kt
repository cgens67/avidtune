@file:Suppress("DEPRECATION")
package com.cgens67.avidtune.playback

import android.app.ActivityManager
import android.app.ForegroundServiceStartNotAllowedException
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.database.SQLException
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.audiofx.AudioEffect
import android.media.audiofx.LoudnessEnhancer
import android.net.ConnectivityManager
import android.net.Uri
import android.os.Binder
import android.os.Build
import android.os.SystemClock
import android.util.Log
import androidx.annotation.RequiresApi
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.getSystemService
import androidx.core.net.toUri
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.Player.EVENT_POSITION_DISCONTINUITY
import androidx.media3.common.Player.EVENT_TIMELINE_CHANGED
import androidx.media3.common.Player.REPEAT_MODE_ALL
import androidx.media3.common.Player.REPEAT_MODE_OFF
import androidx.media3.common.Player.REPEAT_MODE_ONE
import androidx.media3.common.Player.STATE_IDLE
import androidx.media3.common.Timeline
import androidx.media3.common.Tracks
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.SonicAudioProcessor
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.HttpDataSource
import androidx.media3.datasource.ResolvingDataSource
import androidx.media3.datasource.TransferListener
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.CacheWriter
import androidx.media3.datasource.cache.ContentMetadata
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.analytics.AnalyticsListener
import androidx.media3.exoplayer.analytics.PlaybackStats
import androidx.media3.exoplayer.analytics.PlaybackStatsListener
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.exoplayer.audio.SilenceSkippingAudioProcessor
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.source.ShuffleOrder.DefaultShuffleOrder
import androidx.media3.exoplayer.upstream.DefaultLoadErrorHandlingPolicy
import androidx.media3.extractor.DefaultExtractorsFactory
import androidx.media3.session.CommandButton
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaController
import androidx.media3.session.MediaLibraryService
import androidx.media3.session.MediaLibraryService.MediaLibrarySession
import androidx.media3.session.MediaNotification
import androidx.media3.session.MediaSession
import androidx.media3.session.SessionToken
import coil.imageLoader
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.google.common.collect.ImmutableList
import com.cgens67.avidtune.MainActivity
import com.cgens67.avidtune.MusicWidget
import com.cgens67.avidtune.R
import com.cgens67.avidtune.constants.AudioFadingKey
import com.cgens67.avidtune.constants.AudioNormalizationKey
import com.cgens67.avidtune.constants.AudioOffload
import com.cgens67.avidtune.constants.AudioQualityKey
import com.cgens67.avidtune.constants.CrossfadeCurve
import com.cgens67.avidtune.constants.CrossfadeCurveKey
import com.cgens67.avidtune.constants.CrossfadeCustomCurve
import com.cgens67.avidtune.constants.CrossfadeCustomCurveKey
import com.cgens67.avidtune.constants.CrossfadeDurationKey
import com.cgens67.avidtune.constants.CrossfadeEnabledKey
import com.cgens67.avidtune.constants.CrossfadeGaplessKey
import com.cgens67.avidtune.constants.CrossfadeManualSkipKey
import com.cgens67.avidtune.constants.AutoLoadMoreKey
import com.cgens67.avidtune.constants.AutoResumeOnCarConnectKey
import com.cgens67.avidtune.constants.AutoSkipNextOnErrorKey
import com.cgens67.avidtune.constants.CacheOnlyOnWifiKey
import com.cgens67.avidtune.constants.CoverResolution
import com.cgens67.avidtune.constants.CoverResolutionKey
import com.cgens67.avidtune.constants.DisableLoadMoreWhenRepeatAllKey
import com.cgens67.avidtune.constants.DiscordTokenKey
import com.cgens67.avidtune.constants.DiscordUseDetailsKey
import com.cgens67.avidtune.constants.EnableDiscordRPCKey
import com.cgens67.avidtune.constants.HideExplicitKey
import com.cgens67.avidtune.constants.HistoryDuration
import com.cgens67.avidtune.constants.MaxSongCacheSizeKey
import com.cgens67.avidtune.constants.MediaSessionConstants.CommandToggleLike
import com.cgens67.avidtune.constants.MediaSessionConstants.CommandToggleRepeatMode
import com.cgens67.avidtune.constants.MediaSessionConstants.CommandToggleShuffle
import com.cgens67.avidtune.constants.PauseListenHistoryKey
import com.cgens67.avidtune.constants.PersistentQueueKey
import com.cgens67.avidtune.constants.PlayerVolumeKey
import com.cgens67.avidtune.constants.RepeatModeKey
import com.cgens67.avidtune.constants.SeekIncrementKey
import com.cgens67.avidtune.constants.ShowLyricsKey
import com.cgens67.avidtune.constants.ShowWatchQuickActionsKey
import com.cgens67.avidtune.constants.SimilarContent
import com.cgens67.avidtune.constants.AbLoopEnabledKey
import com.cgens67.avidtune.constants.SkipSilenceKey
import com.cgens67.avidtune.constants.SponsorBlockCategoriesKey
import com.cgens67.avidtune.constants.SponsorBlockEnabledKey
import com.cgens67.avidtune.models.SponsorBlock
import com.cgens67.avidtune.models.SponsorBlockCategory
import com.cgens67.avidtune.constants.EnableLastFMScrobblingKey
import com.cgens67.avidtune.constants.EnableListenBrainzScrobblingKey
import com.cgens67.avidtune.constants.LastFMUseNowPlaying
import com.cgens67.avidtune.constants.LastFMUseSendLikes
import com.cgens67.avidtune.constants.LastFmApiKeyKey
import com.cgens67.avidtune.constants.LastFmEndpointKey
import com.cgens67.avidtune.constants.LastFmSecretKey
import com.cgens67.avidtune.constants.LastFmSessionKey
import com.cgens67.avidtune.constants.ListenBrainzApiUrlKey
import com.cgens67.avidtune.constants.ListenBrainzTokenKey
import com.cgens67.avidtune.constants.ListenBrainzUseNowPlayingKey
import com.cgens67.avidtune.constants.ListenBrainzUseSendLikesKey
import com.cgens67.avidtune.constants.ScrobbleDelayPercentKey
import com.cgens67.avidtune.constants.ScrobbleDelaySecondsKey
import com.cgens67.avidtune.constants.ScrobbleMinSongDurationKey
import com.cgens67.avidtune.constants.StopMusicOnTaskClearKey
import com.cgens67.avidtune.lastfm.LastFM
import com.cgens67.avidtune.lastfm.models.PendingScrobble
import com.cgens67.avidtune.listenbrainz.ListenBrainz
import com.cgens67.avidtune.db.MusicDatabase
import com.cgens67.avidtune.db.entities.Event
import com.cgens67.avidtune.db.entities.FormatEntity
import com.cgens67.avidtune.db.entities.LyricsEntity
import com.cgens67.avidtune.db.entities.RelatedSongMap
import com.cgens67.avidtune.di.DownloadCache
import com.cgens67.avidtune.di.PlayerCache
import com.cgens67.avidtune.extensions.SilentHandler
import com.cgens67.avidtune.extensions.collect
import com.cgens67.avidtune.extensions.collectLatest
import com.cgens67.avidtune.extensions.currentMetadata
import com.cgens67.avidtune.extensions.findNextMediaItemById
import com.cgens67.avidtune.extensions.mediaItems
import com.cgens67.avidtune.extensions.metadata
import com.cgens67.avidtune.extensions.setOffloadEnabled
import com.cgens67.avidtune.extensions.toEnum
import com.cgens67.avidtune.extensions.toMediaItem
import com.cgens67.avidtune.extensions.toQueue
import com.cgens67.avidtune.lyrics.LyricsHelper
import com.cgens67.avidtune.models.PersistPlayerState
import com.cgens67.avidtune.models.PersistQueue
import com.cgens67.avidtune.models.toMediaMetadata
import com.cgens67.avidtune.playback.queues.EmptyQueue
import com.cgens67.avidtune.playback.queues.Queue
import com.cgens67.avidtune.playback.queues.YouTubeQueue
import com.cgens67.avidtune.ui.player.MusicVideoEngine
import com.cgens67.avidtune.playback.queues.filterExplicit
import com.cgens67.avidtune.together.TogetherManager
import com.cgens67.avidtune.together.TogetherRoomSettings
import com.cgens67.avidtune.together.TogetherSessionState
import androidx.media3.exoplayer.offline.Download
import androidx.media3.exoplayer.offline.DownloadRequest
import androidx.media3.exoplayer.offline.DownloadService
import com.cgens67.avidtune.ui.utils.resize
import com.cgens67.avidtune.utils.CoilBitmapLoader
import com.cgens67.avidtune.utils.DiscordRPC
import com.cgens67.avidtune.utils.NetworkConnectivityObserver
import com.cgens67.avidtune.utils.SaavnDiagnostics
import com.cgens67.avidtune.utils.YTPlayerUtils
import com.cgens67.avidtune.utils.dataStore
import com.cgens67.avidtune.utils.enumPreference
import com.cgens67.avidtune.utils.get
import com.cgens67.avidtune.utils.reportException
import com.cgens67.innertube.YouTube
import com.cgens67.innertube.models.SongItem
import com.cgens67.innertube.models.WatchEndpoint
import com.cgens67.jiosaavn.SaavnRepository
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.cancel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import kotlinx.coroutines.plus
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import timber.log.Timber
import java.io.ObjectInputStream
import java.io.ObjectOutputStream
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.time.LocalDateTime
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import kotlin.time.Duration.Companion.seconds

data class AbLoopState(
    val mediaId: String? = null,
    val startMs: Long? = null,
    val endMs: Long? = null,
) {
    val isActive: Boolean get() = startMs != null && endMs != null && endMs > startMs
    val hasAnyPoint: Boolean get() = startMs != null || endMs != null
}

@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
@AndroidEntryPoint
class MusicService : MediaLibraryService(), Player.Listener, PlaybackStatsListener.Callback {

    @Inject
    lateinit var database: MusicDatabase

    @Inject
    lateinit var lyricsHelper: LyricsHelper

    @Inject
    lateinit var mediaLibrarySessionCallback: MediaLibrarySessionCallback

    @Inject
    lateinit var equalizerService: EqualizerService

    private val playerEqualizerProcessors = HashMap<Player, CustomEqualizerAudioProcessor>()

    private lateinit var audioManager: AudioManager
    private var audioFocusRequest: AudioFocusRequest? = null
    private var lastAudioFocusState = AudioManager.AUDIOFOCUS_NONE
    private var wasPlayingBeforeAudioFocusLoss = false
    private var hasAudioFocus = false
    private var scope = CoroutineScope(Dispatchers.Main) + Job()
    private val binder = MusicBinder()

    val togetherManager by lazy { TogetherManager(scope, player, this) }
    val togetherSessionState get() = togetherManager.sessionState

    fun updateTogetherSettings(settings: TogetherRoomSettings) = togetherManager.updateSettings(settings)
    fun kickTogetherParticipant(pid: String) = togetherManager.kickParticipant(pid)
    fun banTogetherParticipant(pid: String) = togetherManager.banParticipant(pid)
    fun approveTogetherParticipant(pid: String, approved: Boolean) = togetherManager.approveParticipant(pid, approved)
    fun startTogetherHost(port: Int, displayName: String, settings: TogetherRoomSettings, avatar: String? = null) = togetherManager.startTogetherHost(port, displayName, settings, avatar)
    fun joinTogether(joinLink: String, displayName: String, avatar: String? = null) = togetherManager.joinTogether(joinLink, displayName, avatar)
    fun leaveTogether() = togetherManager.leaveTogether()

    private lateinit var connectivityManager: ConnectivityManager
    lateinit var connectivityObserver: NetworkConnectivityObserver
    val waitingForNetworkConnection = MutableStateFlow(false)
    private val isNetworkConnected = MutableStateFlow(false)

    private val audioQuality by enumPreference(
        this,
        AudioQualityKey,
        com.cgens67.avidtune.constants.AudioQuality.AUTO
    )
    private val coverResolution by enumPreference(
        this,
        CoverResolutionKey,
        CoverResolution.RES_1080
    )

    private var currentQueue: Queue = EmptyQueue
    val queueTitleFlow = MutableStateFlow<String?>(null)
    var queueTitle: String?
        get() = queueTitleFlow.value
        set(value) {
            queueTitleFlow.value = value
        }
    val currentMediaMetadata = MutableStateFlow<com.cgens67.avidtune.models.MediaMetadata?>(null)
    val currentPlaybackClient = MutableStateFlow<String?>(null)
    val isCurrentMediaLive = MutableStateFlow(false)

    private val liveMediaIds = java.util.concurrent.ConcurrentHashMap.newKeySet<String>()

    fun isMediaLive(mediaId: String?): Boolean = mediaId != null && mediaId in liveMediaIds

    @Volatile
    private var activeMediaId: String? = null
    @Volatile
    private var currentPlayerMediaId: String? = null
    @Volatile
    private var resolvingMediaId: String? = null
    private var nextTrackPrewarmJob: Job? = null
    private var activeTrackCacheJob: Job? = null
    @Volatile
    private var activeCachingMediaId: String? = null
    private lateinit var playerCacheDataSourceFactory: CacheDataSource.Factory
    @Volatile
    private var upstreamHttpDataSourceFactory: DataSource.Factory? = null

    private val currentSong = currentMediaMetadata
        .flatMapLatest { mediaMetadata ->
            database.song(mediaMetadata?.id)
        }.stateIn(scope, SharingStarted.Lazily, null)

    val isCurrentSongLiked: Boolean
        get() = currentSong.value?.song?.liked == true

    private val currentFormat = currentMediaMetadata.flatMapLatest { mediaMetadata ->
        database.format(mediaMetadata?.id)
    }

    val playerVolume = MutableStateFlow(dataStore.get(PlayerVolumeKey, 1f).coerceIn(0f, 1f))
    val isMuted = MutableStateFlow(false)
    val sponsorBlockEnabled = MutableStateFlow(true)
    val sponsorBlockCategories = MutableStateFlow(SponsorBlock.DEFAULT_ENABLED_CATEGORIES)
    val currentSkipSegments = MutableStateFlow<List<Pair<Long, Long>>>(emptyList())
    private val currentSkipSegmentsVideoId = MutableStateFlow<String?>(null)
    @Volatile
    private var currentSkipSegmentCategories: Map<Pair<Long, Long>, String> = emptyMap()
    @Volatile
    private var lastSkippedSponsorSegment: Pair<Long, Long>? = null

    private fun clearCurrentSkipSegments() {
        currentSkipSegmentsVideoId.value = null
        currentSkipSegmentCategories = emptyMap()
        lastSkippedSponsorSegment = null
        if (currentSkipSegments.value.isNotEmpty()) {
            currentSkipSegments.value = emptyList()
        }
    }

    val abLoopEnabled = MutableStateFlow(true)
    val abLoopState = MutableStateFlow(AbLoopState())
    lateinit var sleepTimer: SleepTimer

    @Inject
    @PlayerCache
    lateinit var playerCache: SimpleCache

    @Inject
    @DownloadCache
    lateinit var downloadCache: SimpleCache

    lateinit var player: ExoPlayer
        private set
    private var secondaryPlayer: ExoPlayer? = null
    private var fadingPlayer: ExoPlayer? = null
    private var isCrossfading = false
    val isCrossfadingFlow = MutableStateFlow(false)
    val crossfadeOutgoingItem = MutableStateFlow<com.cgens67.avidtune.models.MediaMetadata?>(null)
    val crossfadeIncomingItem = MutableStateFlow<com.cgens67.avidtune.models.MediaMetadata?>(null)
    val crossfadeProgressFlow = MutableStateFlow(0f)
    private var crossfadeJob: Job? = null
    private var crossfadeTriggerJob: Job? = null
    private var playQueueJob: Job? = null
    private var cachedSeekIncrementMs: Long = 5000L

    private var crossfadeEnabled = false
    private var crossfadeDuration = 6000f
    private var crossfadeGapless = true
    private var crossfadeManualSkipEnabled = false
    private var crossfadeCurve = CrossfadeCurve.EASE_OUT_QUAD
    private var crossfadeCustomCurve = CrossfadeCustomCurve.DEFAULT

    private data class CrossfadeSettings(
        val enabled: Boolean,
        val durationSeconds: Float,
        val gapless: Boolean,
        val manualSkip: Boolean,
        val curve: CrossfadeCurve,
        val customCurve: CrossfadeCustomCurve,
    )

    private enum class CrossfadeTrigger {
        AUTO,
        MANUAL_NEXT,
        MANUAL_PREVIOUS,
    }

    private val _playerFlow = MutableStateFlow<ExoPlayer?>(null)
    val playerFlow = _playerFlow.asStateFlow()

    lateinit var multiDeviceController: MultiDeviceController
    val activePlayerFlow get() = multiDeviceController.activePlayerFlow
    private lateinit var mediaSession: MediaLibrarySession
    private var selfControllerFuture: ListenableFuture<MediaController>? = null
    private var isAudioEffectSessionOpened = false
    private var loudnessEnhancer: LoudnessEnhancer? = null
    private var loudnessEnhancerSessionId = C.AUDIO_SESSION_ID_UNSET
    private var secondaryLoudnessEnhancer: LoudnessEnhancer? = null
    private var secondaryLoudnessEnhancerSessionId = C.AUDIO_SESSION_ID_UNSET
    private var fadingLoudnessEnhancer: LoudnessEnhancer? = null
    private val trackLoudnessCache = ConcurrentHashMap<String, Float>()
    @Volatile
    private var audioNormalizationEnabled = true
    private var audioFocusDuckFactor = 1f
    private var primaryNormalizationFactor = 1f
    private var secondaryNormalizationFactor = 1f
    private var primaryCrossfadeFactor = 1f
    private var secondaryCrossfadeFactor = 0f
    private var primaryNormalizationJob: Job? = null
    private var secondaryNormalizationJob: Job? = null
    private var discordRpc: DiscordRPC? = null
    private var lastPlaybackSpeed = 1.0f
    private var discordUpdateJob: Job? = null
    private val isPlayerPlayingFlow = MutableStateFlow(false)
    private var saveQueueJob: Job? = null
    private var lastSavedQueueIds: List<String>? = null
    private var lastSavedQueueTitle: String? = null
    private var lastSavedAutomixIds: List<String>? = null
    private var currentWakeMode: Int = C.WAKE_MODE_LOCAL
    val automixItems = MutableStateFlow<List<MediaItem>>(emptyList())
    private var consecutivePlaybackErr = 0
    @Volatile
    private var audioFadingEnabled = false
    private var fadeJob: Job? = null
    @Volatile
    private var isFadingVolume = false
    @Volatile
    private var forceSaveQueueSnapshot = false

    private val secondaryPlayerListener = object : Player.Listener {
        override fun onAudioSessionIdChanged(audioSessionId: Int) {
            secondaryPlayer?.let { setupSecondaryLoudnessEnhancer(it) }
        }

        override fun onPlayerError(error: PlaybackException) {
            Timber.tag(TAG).e(error, "Secondary player error")
            crossfadeJob?.cancel()
            crossfadeJob = null
            secondaryNormalizationJob?.cancel()
            secondaryNormalizationJob = null
            secondaryPlayer?.stop()
            secondaryPlayer?.clearMediaItems()
            secondaryPlayer?.let { releaseExoPlayer(it) }
            releaseSecondaryLoudnessEnhancer()
            secondaryPlayer = null
            secondaryNormalizationFactor = 1f
            secondaryCrossfadeFactor = 0f
            primaryCrossfadeFactor = 1f
            isCrossfading = false
            isCrossfadingFlow.value = false
            crossfadeOutgoingItem.value = null
            crossfadeIncomingItem.value = null
            crossfadeProgressFlow.value = 0f
            applyPrimaryVolume()
        }
    }

    fun toggleMute() {
        isMuted.value = !isMuted.value
        applyPrimaryVolume()
        applySecondaryVolume()
    }

    fun setMuted(muted: Boolean) {
        isMuted.value = muted
        applyPrimaryVolume()
        applySecondaryVolume()
    }

    private fun masterVolume(): Float =
        if (isMuted.value) 0f else playerVolume.value.coerceIn(0f, 1f)

    fun applyPrimaryVolume() {
        if (!::player.isInitialized) return
        val target = (masterVolume() * audioFocusDuckFactor * primaryNormalizationFactor * primaryCrossfadeFactor)
            .coerceIn(0f, 1f)
        try {
            player.volume = target
        } catch (_: Exception) {}
    }

    fun applySecondaryVolume() {
        val sec = secondaryPlayer ?: return
        val target = (masterVolume() * audioFocusDuckFactor * secondaryNormalizationFactor * secondaryCrossfadeFactor)
            .coerceIn(0f, 1f)
        try {
            sec.volume = target
        } catch (_: Exception) {}
    }

    private fun createExoPlayer(): ExoPlayer {
        val eqProcessor = CustomEqualizerAudioProcessor()
        equalizerService.add(eqProcessor)
        val silenceProcessor = SilenceSkippingAudioProcessor(2_000_000, 20_000, 256)
        val sonicProcessor = SonicAudioProcessor()
        val playerRef = java.util.concurrent.atomic.AtomicReference<ExoPlayer?>(null)
        val waveformProcessor = WaveformAudioProcessor(
            isActiveSource = {
                val owner = playerRef.get()
                owner != null && this@MusicService.isPlayerInitializedAndMatches(owner)
            },
        )

        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                30_000,
                120_000,
                500,
                1_000,
            )
            .setPrioritizeTimeOverSizeThresholds(true)
            .setBackBuffer(30_000, false)
            .build()

        val exo = ExoPlayer.Builder(this)
            .setMediaSourceFactory(createMediaSourceFactory())
            .setRenderersFactory(createRenderersFactory(eqProcessor, silenceProcessor, sonicProcessor, waveformProcessor))
            .setLoadControl(loadControl)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(currentWakeMode)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                    .build(),
                false,
            )
            .setSeekBackIncrementMs(cachedSeekIncrementMs)
            .setSeekForwardIncrementMs(cachedSeekIncrementMs)
            .build()

        playerRef.set(exo)
        playerEqualizerProcessors[exo] = eqProcessor

        exo.apply {
            pauseAtEndOfMediaItems = false
            volume = masterVolume()
            val offload = dataStore.get(AudioOffload, false)
            val crossfade = dataStore.get(CrossfadeEnabledKey, false)
            setOffloadEnabled(if (crossfade) false else offload)
            skipSilenceEnabled = dataStore.get(SkipSilenceKey, false)
            addAnalyticsListener(PlaybackStatsListener(false, this@MusicService))
        }
        return exo
    }

    private fun isPlayerInitializedAndMatches(candidate: ExoPlayer): Boolean =
        ::player.isInitialized && player === candidate

    private fun releaseExoPlayer(exo: ExoPlayer) {
        playerEqualizerProcessors.remove(exo)?.let(equalizerService::remove)
        try {
            exo.release()
        } catch (_: Exception) {}
    }

    @RequiresApi(Build.VERSION_CODES.O)
    override fun onCreate() {
        super.onCreate()
        instance = this
        val seekIncrementMs = dataStore.get(SeekIncrementKey, 5) * 1000L
        cachedSeekIncrementMs = seekIncrementMs

        val baseNotificationProvider = DefaultMediaNotificationProvider(
            this,
            { NOTIFICATION_ID },
            CHANNEL_ID,
            R.string.music_player
        ).apply {
            setSmallIcon(R.drawable.avidtune_monochrome)
        }
        setMediaNotificationProvider(
            object : MediaNotification.Provider {
                override fun createNotification(
                    mediaSession: MediaSession,
                    customLayout: ImmutableList<CommandButton>,
                    actionFactory: MediaNotification.ActionFactory,
                    onNotificationChangedCallback: MediaNotification.Provider.Callback,
                ): MediaNotification {
                    val safeCallback = MediaNotification.Provider.Callback { updatedNotification ->
                        if (isProcessForegroundOrFgs()) {
                            onNotificationChangedCallback.onNotificationChanged(updatedNotification)
                        } else if (player.playWhenReady && player.mediaItemCount > 0) {
                            runCatching {
                                NotificationManagerCompat.from(this@MusicService)
                                    .notify(updatedNotification.notificationId, updatedNotification.notification)
                            }
                        }
                    }
                    return baseNotificationProvider.createNotification(
                        mediaSession,
                        customLayout,
                        actionFactory,
                        safeCallback,
                    )
                }

                override fun handleCustomCommand(
                    session: MediaSession,
                    action: String,
                    extras: android.os.Bundle,
                ): Boolean = baseNotificationProvider.handleCustomCommand(session, action, extras)
            }
        )

        player = createExoPlayer().apply {
            addListener(this@MusicService)
            sleepTimer = SleepTimer(scope, this)
            addListener(sleepTimer)
        }
        _playerFlow.value = player

        audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        setupAudioFocusRequest()

        mediaLibrarySessionCallback.apply {
            service = this@MusicService
            toggleLike = ::toggleLike
            toggleLibrary = ::toggleLibrary
            getQueueItems = {
                if (::multiDeviceController.isInitialized) {
                    multiDeviceController.activePlayerFlow.value.mediaItems
                } else {
                    player.mediaItems
                }
            }
            getPersistentQueue = ::loadPersistentResumptionQueue
            isAutoResumeEnabled = { dataStore.get(AutoResumeOnCarConnectKey, true) }
            showWatchQuickActions = { dataStore.get(ShowWatchQuickActionsKey, true) }
        }

        mediaSession = MediaLibrarySession.Builder(this, player, mediaLibrarySessionCallback)
            .setSessionActivity(
                PendingIntent.getActivity(
                    this,
                    0,
                    Intent(this, MainActivity::class.java),
                    PendingIntent.FLAG_IMMUTABLE,
                )
            )
            .setBitmapLoader(CoilBitmapLoader(this, scope))
            .build()

        multiDeviceController = MultiDeviceController(
            context = this,
            scope = scope,
            exoPlayer = player,
            mediaSession = mediaSession,
            audioManager = audioManager,
            connectedExternalControllers = mediaLibrarySessionCallback.connectedExternalControllers,
            resolveStreamUrl = ::resolveCastStreamUrl,
            onCastStateChanged = {
                val activeMetadata = multiDeviceController.activePlayerFlow.value.currentMetadata
                currentMediaMetadata.value = activeMetadata
                syncActivePlaybackClient(activeMetadata?.id)
                updateNotification()
                MusicWidget.updateAllWidgets(this@MusicService)
            },
        )

        player.repeatMode = dataStore.get(RepeatModeKey, REPEAT_MODE_OFF)

        val sessionToken = SessionToken(this, ComponentName(this, MusicService::class.java))
        val controllerFuture = MediaController.Builder(this, sessionToken).buildAsync()
        selfControllerFuture = controllerFuture
        controllerFuture.addListener(
            { runCatching { controllerFuture.get() } },
            MoreExecutors.directExecutor()
        )

        connectivityManager = getSystemService()!!
        connectivityObserver = NetworkConnectivityObserver(this)

        scope.launch {
            connectivityObserver.networkStatus.collect { isConnected ->
                isNetworkConnected.value = isConnected
                if (isConnected && waitingForNetworkConnection.value) {
                    waitingForNetworkConnection.value = false
                    if (player.currentMediaItem != null && player.playWhenReady && isProcessForegroundOrFgs()) {
                        runCatching {
                            player.prepare()
                            player.play()
                        }.onFailure {
                            Log.w(TAG, "Unable to auto-resume playback after network reconnect", it)
                        }
                    } else if (!isProcessForegroundOrFgs()) {
                        player.playWhenReady = false
                    }
                }
            }
        }

        scope.launch {
            togetherSessionState.collect { state ->
                if (state is TogetherSessionState.Hosting || state is TogetherSessionState.Joined) {
                    queueTitle = getString(R.string.music_together)
                }
            }
        }

        playerVolume.collectLatest(scope) {
            if (!isFadingVolume) {
                applyPrimaryVolume()
                applySecondaryVolume()
            }
        }

        dataStore.data
            .map { it[AudioFadingKey] ?: false }
            .distinctUntilChanged()
            .collectLatest(scope) {
                audioFadingEnabled = it
            }

        playerVolume.debounce(1000).collect(scope) { volume ->
            dataStore.edit { settings ->
                settings[PlayerVolumeKey] = volume
            }
        }

        currentSong
            .distinctUntilChangedBy { song ->
                song?.let {
                    "${it.song.id}|${it.song.title}|${it.song.liked}|${it.song.thumbnailUrl}|${it.artists.joinToString { a -> a.name }}"
                }
            }
            .collect(scope) {
                MusicWidget.updateAllWidgets(this@MusicService)
            }

        currentSong.debounce(1000).collect(scope) { song ->
            updateNotification()
            if (song != null && player.playWhenReady && player.playbackState == Player.STATE_READY) {
                discordRpc?.updateSong(song, player.currentPosition, player.playbackParameters.speed, dataStore.get(DiscordUseDetailsKey, false))
                val artistName = song.artists.joinToString(", ") { it.name }.trim()
                val trackTitle = song.song.title.trim()
                val albumTitle = song.album?.title
                val durationSec = song.song.duration.takeIf { it > 0 }
                if (artistName.isNotEmpty() && trackTitle.isNotEmpty()) {
                    if (dataStore.get(EnableLastFMScrobblingKey, false) &&
                        dataStore.get(LastFMUseNowPlaying, true) &&
                        LastFM.isSignedIn()
                    ) {
                        scope.launch(Dispatchers.IO) {
                            LastFM.updateNowPlaying(
                                artist = artistName,
                                track = trackTitle,
                                album = albumTitle,
                                duration = durationSec,
                            ).onFailure {
                                Timber.tag(TAG).w(it, "Last.fm updateNowPlaying failed")
                            }
                        }
                    }
                    if (dataStore.get(EnableListenBrainzScrobblingKey, false) &&
                        dataStore.get(ListenBrainzUseNowPlayingKey, false) &&
                        ListenBrainz.isSignedIn()
                    ) {
                        scope.launch(Dispatchers.IO) {
                            ListenBrainz.updateNowPlaying(
                                artist = artistName,
                                track = trackTitle,
                                album = albumTitle,
                                duration = durationSec,
                            ).onFailure {
                                Timber.tag(TAG).w(it, "ListenBrainz updateNowPlaying failed")
                            }
                        }
                    }
                }
            } else {
                discordRpc?.closeRPC()
            }
        }

        combine(
            currentMediaMetadata.distinctUntilChangedBy { it?.id },
            dataStore.data.map { it[ShowLyricsKey] ?: false }.distinctUntilChanged(),
        ) { mediaMetadata, showLyrics ->
            mediaMetadata to showLyrics
        }.collectLatest(scope) { (mediaMetadata, showLyrics) ->
            if (showLyrics && mediaMetadata != null && database.lyrics(mediaMetadata.id).first() == null) {
                val lyricsResult = lyricsHelper.getLyrics(mediaMetadata)
                val textToSave = if (lyricsResult.lyrics.isNotBlank() && lyricsResult.lyrics != LyricsEntity.LYRICS_NOT_FOUND) {
                    "[provider:${lyricsResult.providerName}]\n${lyricsResult.lyrics}"
                } else {
                    lyricsResult.lyrics
                }
                database.query {
                    upsert(
                        LyricsEntity(
                            id = mediaMetadata.id,
                            lyrics = textToSave,
                        )
                    )
                }
            }
        }

        dataStore.data
            .map { it[SkipSilenceKey] ?: false }
            .distinctUntilChanged()
            .collectLatest(scope) { skipSilence ->
                player.skipSilenceEnabled = skipSilence
                secondaryPlayer?.skipSilenceEnabled = skipSilence
            }

        combine(
            dataStore.data.map { it[AudioOffload] ?: false },
            dataStore.data.map { it[CrossfadeEnabledKey] ?: false },
            togetherSessionState,
        ) { offloadPref, cfEnabled, sessionState ->
            val togetherCfEnabled = when (sessionState) {
                is TogetherSessionState.Hosting -> (sessionState.roomState?.settings ?: sessionState.settings).crossfadeEnabled
                is TogetherSessionState.Joined -> sessionState.roomState.settings.crossfadeEnabled
                else -> cfEnabled
            }
            // Force disable offload if effective crossfade is enabled to prevent volume ramp issues
            if (togetherCfEnabled) false else offloadPref
        }.distinctUntilChanged().collectLatest(scope) { useOffload ->
            player.setOffloadEnabled(useOffload)
            secondaryPlayer?.setOffloadEnabled(useOffload)
        }

        combine(
            dataStore.data.map { prefs ->
                CrossfadeSettings(
                    enabled = prefs[CrossfadeEnabledKey] ?: false,
                    durationSeconds = (prefs[CrossfadeDurationKey] ?: 6f).coerceIn(0.5f, 12f),
                    gapless = prefs[CrossfadeGaplessKey] ?: true,
                    manualSkip = prefs[CrossfadeManualSkipKey] ?: false,
                    curve = prefs[CrossfadeCurveKey].toEnum(CrossfadeCurve.EASE_OUT_QUAD),
                    customCurve = CrossfadeCustomCurve.decode(prefs[CrossfadeCustomCurveKey]),
                )
            },
            togetherSessionState,
        ) { settings, sessionState ->
            val roomSettings = when (sessionState) {
                is TogetherSessionState.Hosting -> sessionState.roomState?.settings ?: sessionState.settings
                is TogetherSessionState.Joined -> sessionState.roomState.settings
                else -> null
            }
            if (roomSettings != null) {
                CrossfadeSettings(
                    enabled = roomSettings.crossfadeEnabled,
                    durationSeconds = roomSettings.crossfadeDurationSeconds.coerceIn(0.5f, 12f),
                    gapless = roomSettings.crossfadeGapless,
                    manualSkip = false,
                    curve = roomSettings.crossfadeCurve.toEnum(CrossfadeCurve.EASE_OUT_QUAD),
                    customCurve = CrossfadeCustomCurve.decode(roomSettings.crossfadeCustomCurveEncoded.ifBlank { null }),
                )
            } else {
                settings
            }
        }.distinctUntilChanged().collect(scope) { settings ->
            val needsReschedule = crossfadeEnabled != settings.enabled ||
                crossfadeDuration != settings.durationSeconds * 1000f ||
                crossfadeGapless != settings.gapless
            crossfadeEnabled = settings.enabled
            crossfadeDuration = settings.durationSeconds * 1000f
            crossfadeGapless = settings.gapless
            crossfadeManualSkipEnabled = settings.manualSkip
            crossfadeCurve = settings.curve
            crossfadeCustomCurve = settings.customCurve
            if (!settings.enabled) {
                crossfadeTriggerJob?.cancel()
                crossfadeTriggerJob = null
                cancelCrossfadeIfActive()
            } else if (needsReschedule) {
                scheduleCrossfade()
            }
        }

        dataStore.data
            .map { it[SponsorBlockEnabledKey] ?: true }
            .distinctUntilChanged()
            .collectLatest(scope) {
                sponsorBlockEnabled.value = it
            }

        dataStore.data
            .map { SponsorBlock.parseEnabledCategories(it[SponsorBlockCategoriesKey]) }
            .distinctUntilChanged()
            .collectLatest(scope) {
                sponsorBlockCategories.value = it
            }

        var cachedSponsorVideoId: String? = null
        var cachedSponsorRequestedCategories: Set<String> = emptySet()
        var cachedSponsorRawSegments: List<com.cgens67.avidtune.models.SponsorSegment> = emptyList()

        fun applyFilteredSponsorSegments(videoId: String, enabledCategories: Set<String>) {
            val nextCategories = LinkedHashMap<Pair<Long, Long>, String>()
            val filtered = cachedSponsorRawSegments.filter {
                it.actionType == "skip" && it.category in enabledCategories && it.segment.size >= 2
            }.map {
                val range = (it.segment[0] * 1000).toLong() to (it.segment[1] * 1000).toLong()
                nextCategories[range] = it.category
                range
            }
            currentSkipSegmentCategories = nextCategories
            currentSkipSegmentsVideoId.value = videoId
            currentSkipSegments.value = filtered
        }

        combine(
            currentMediaMetadata.distinctUntilChanged { old, new ->
                old?.id == new?.id && old?.isVideo == new?.isVideo
            },
            sponsorBlockEnabled,
            sponsorBlockCategories,
        ) { metadata, enabled, categories ->
            Triple(metadata, enabled, categories)
        }.collectLatest(scope) { (metadata, enabled, categories) ->
            if (metadata == null || !enabled || !metadata.isVideo || isMediaLive(metadata.id) || categories.isEmpty()) {
                clearCurrentSkipSegments()
                if (metadata?.id != cachedSponsorVideoId) {
                    cachedSponsorVideoId = metadata?.id
                    cachedSponsorRequestedCategories = emptySet()
                    cachedSponsorRawSegments = emptyList()
                }
                return@collectLatest
            }

            if (metadata.id != cachedSponsorVideoId) {
                clearCurrentSkipSegments()
                cachedSponsorVideoId = metadata.id
                cachedSponsorRequestedCategories = emptySet()
                cachedSponsorRawSegments = emptyList()
            }

            if (!cachedSponsorRequestedCategories.containsAll(categories)) {
                val fetched = withContext(Dispatchers.IO) {
                    SponsorBlock.getSkipSegments(metadata.id, categories)
                }
                currentCoroutineContext().ensureActive()
                if (currentMediaMetadata.value?.id != metadata.id || !sponsorBlockEnabled.value) {
                    return@collectLatest
                }
                if (fetched != null) {
                    cachedSponsorVideoId = metadata.id
                    cachedSponsorRequestedCategories = categories
                    cachedSponsorRawSegments = fetched
                } else {
                    cachedSponsorVideoId = metadata.id
                    cachedSponsorRequestedCategories = emptySet()
                    cachedSponsorRawSegments = emptyList()
                    clearCurrentSkipSegments()
                    return@collectLatest
                }
            }
            applyFilteredSponsorSegments(metadata.id, categories)
        }

        combine(
            sponsorBlockEnabled,
            isPlayerPlayingFlow,
            currentSkipSegments,
            currentSkipSegmentsVideoId,
        ) { enabled, playing, segments, segmentsVideoId ->
            Pair(Pair(enabled, playing), Pair(segments, segmentsVideoId))
        }.collectLatest(scope) { (flags, segmentData) ->
            val (enabled, playing) = flags
            val (segments, segmentsVideoId) = segmentData
            if (!enabled || !playing || segments.isEmpty() || segmentsVideoId == null) return@collectLatest
            while (currentCoroutineContext().isActive) {
                val playingId = player.currentMediaItem?.mediaId
                if (playingId != segmentsVideoId) {
                    return@collectLatest
                }
                val currentPos = player.currentPosition
                val segmentToSkip = segments.find { (start, end) ->
                    currentPos in start..(end - 100)
                }
                if (segmentToSkip != null && segmentToSkip != lastSkippedSponsorSegment) {
                    player.seekTo(segmentToSkip.second)
                    lastSkippedSponsorSegment = segmentToSkip
                    val category = currentSkipSegmentCategories[segmentToSkip]?.let { SponsorBlockCategory.fromApiKey(it) }
                    val message = if (category != null) {
                        getString(R.string.skipped_sponsor_category, getString(category.labelRes))
                    } else {
                        getString(R.string.skipped_sponsor)
                    }
                    android.widget.Toast.makeText(this@MusicService, message, android.widget.Toast.LENGTH_SHORT).show()
                }
                val skippedSegment = lastSkippedSponsorSegment
                if (skippedSegment != null && currentPos !in (skippedSegment.first - 2000)..(skippedSegment.second + 2000)) {
                    lastSkippedSponsorSegment = null
                }
                val nextStart = segments.filter { it.first > currentPos }.minOfOrNull { it.first }
                val waitMs = when {
                    segmentToSkip != null -> 500L
                    nextStart != null -> (nextStart - currentPos).coerceIn(250L, 500L)
                    else -> 500L
                }
                delay(waitMs)
            }
        }

        dataStore.data
            .map { it[AbLoopEnabledKey] ?: true }
            .distinctUntilChanged()
            .collectLatest(scope) { enabled ->
                abLoopEnabled.value = enabled
                if (!enabled) {
                    clearAbLoop()
                }
            }

        combine(
            abLoopEnabled,
            isPlayerPlayingFlow,
            abLoopState,
            activePlayerFlow,
        ) { enabled, playing, loop, activePlayer ->
            listOf(enabled, playing, loop, activePlayer)
        }.collectLatest(scope) { tuple ->
            val enabled = tuple[0] as Boolean
            val playing = tuple[1] as Boolean
            val loop = tuple[2] as AbLoopState
            val activePlayer = tuple[3] as Player
            if (!enabled || !playing || !loop.isActive) return@collectLatest
            val startMs = loop.startMs ?: return@collectLatest
            val endMs = loop.endMs ?: return@collectLatest
            while (currentCoroutineContext().isActive) {
                val activeId = activePlayer.currentMediaItem?.mediaId
                if (loop.mediaId != null && activeId != null && activeId != loop.mediaId) {
                    clearAbLoop()
                    return@collectLatest
                }
                val dur = activePlayer.duration
                val effectiveEnd = if (dur != C.TIME_UNSET && dur > 0L) endMs.coerceAtMost(dur) else endMs
                val effectiveStart = startMs.coerceIn(0L, (effectiveEnd - 1L).coerceAtLeast(0L))
                val currentPos = activePlayer.currentPosition
                if (currentPos >= effectiveEnd) {
                    activePlayer.seekTo(effectiveStart)
                    delay(120L)
                } else {
                    val remaining = (effectiveEnd - currentPos).coerceAtLeast(16L)
                    delay(remaining.coerceIn(16L, 120L))
                }
            }
        }

        combine(
            currentFormat,
            dataStore.data.map { it[AudioNormalizationKey] ?: true }.distinctUntilChanged(),
        ) { format, normalizeAudio ->
            format to normalizeAudio
        }.collectLatest(scope) { (format, normalizeAudio) ->
            audioNormalizationEnabled = normalizeAudio
            if (format?.loudnessDb != null) {
                trackLoudnessCache[format.id] = format.loudnessDb.toFloat()
            }
            setupLoudnessEnhancer()
            secondaryPlayer?.let { setupSecondaryLoudnessEnhancer(it) }
        }

        dataStore.data
            .map { prefs ->
                listOf(
                    prefs[LastFmEndpointKey] ?: LastFM.DEFAULT_API_ENDPOINT,
                    prefs[LastFmApiKeyKey].orEmpty(),
                    prefs[LastFmSecretKey].orEmpty(),
                    prefs[LastFmSessionKey].orEmpty(),
                )
            }
            .distinctUntilChanged()
            .collect(scope) { (endpoint, apiKey, secret, sessionKey) ->
                LastFM.configure(
                    endpoint = endpoint,
                    apiKey = apiKey,
                    secret = secret,
                    sessionKey = sessionKey.takeIf { it.isNotBlank() },
                )
            }

        dataStore.data
            .map { prefs ->
                prefs[ListenBrainzTokenKey].orEmpty() to prefs[ListenBrainzApiUrlKey].orEmpty()
            }
            .distinctUntilChanged()
            .collect(scope) { (lbToken, lbApiUrl) ->
                ListenBrainz.token = lbToken.takeIf { it.isNotBlank() }
                ListenBrainz.apiUrl = lbApiUrl
                if (!lbToken.isBlank()) {
                    scope.launch(Dispatchers.IO) {
                        ListenBrainz.flushPending(filesDir)
                    }
                }
            }

        dataStore.data
            .map { it[DiscordTokenKey] to (it[EnableDiscordRPCKey] ?: true) }
            .debounce(300)
            .distinctUntilChanged()
            .collect(scope) { (key, enabled) ->
                if (discordRpc?.isRpcRunning() == true) {
                    discordRpc?.closeRPC()
                }
                discordRpc = null
                if (!key.isNullOrBlank() && enabled) {
                    discordRpc = DiscordRPC(this, key)
                    if (player.playbackState == Player.STATE_READY && player.playWhenReady) {
                        currentSong.value?.let {
                            discordRpc?.updateSong(it, player.currentPosition, player.playbackParameters.speed, dataStore.get(DiscordUseDetailsKey, false))
                        }
                    }
                }
            }

        dataStore.data
            .map { it[DiscordUseDetailsKey] ?: false }
            .debounce(1000)
            .distinctUntilChanged()
            .collect(scope) { useDetails ->
                if (player.playbackState == Player.STATE_READY && player.playWhenReady) {
                    currentSong.value?.let { song ->
                        discordUpdateJob?.cancel()
                        discordUpdateJob = scope.launch {
                            delay(1000)
                            discordRpc?.updateSong(song, player.currentPosition, player.playbackParameters.speed, useDetails)
                        }
                    }
                }
            }

        if (dataStore.get(PersistentQueueKey, true)) {
            runCatching {
                filesDir.resolve(PERSISTENT_QUEUE_FILE).inputStream().use { fis ->
                    ObjectInputStream(fis).use { oos ->
                        oos.readObject() as PersistQueue
                    }
                }
            }.onSuccess { queue ->
                val restoredQueue = queue.toQueue()
                playQueue(
                    queue = restoredQueue,
                    playWhenReady = false,
                )
            }

            runCatching {
                filesDir.resolve(PERSISTENT_AUTOMIX_FILE).inputStream().use { fis ->
                    ObjectInputStream(fis).use { oos ->
                        oos.readObject() as PersistQueue
                    }
                }
            }.onSuccess { queue ->
                automixItems.value = queue.items.map {
                    it.toMediaItem()
                }
            }

            runCatching {
                filesDir.resolve(PERSISTENT_PLAYER_STATE_FILE).inputStream().use { fis ->
                    ObjectInputStream(fis).use { oos ->
                        oos.readObject() as PersistPlayerState
                    }
                }
            }.onSuccess { playerState ->
                scope.launch {
                    delay(1000)
                    player.repeatMode = playerState.repeatMode
                    player.shuffleModeEnabled = playerState.shuffleModeEnabled
                    player.volume = playerState.volume
                    if (playerState.currentMediaItemIndex < player.mediaItemCount) {
                        player.seekTo(playerState.currentMediaItemIndex, playerState.currentPosition)
                    }
                }
            }
        }

        scope.launch {
            while (isActive) {
                delay(60.seconds)
                if (player.isPlaying && dataStore.get(PersistentQueueKey, true)) {
                    saveQueueToDiskAsync()
                }
            }
        }
    }

    override fun startForegroundService(service: Intent?): ComponentName? {
        return try {
            super.startForegroundService(service)
        } catch (e: Exception) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && e is ForegroundServiceStartNotAllowedException) {
                Log.w(TAG, "startForegroundService blocked while backgrounded", e)
                null
            } else if (e is IllegalStateException) {
                Log.w(TAG, "startForegroundService failed with IllegalStateException", e)
                null
            } else {
                throw e
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_WIDGET_PLAY) {
            scope.launch {
                var attempts = 0
                while (player.mediaItemCount == 0 && attempts < 30) {
                    delay(100)
                    attempts++
                }
                if (player.mediaItemCount > 0) {
                    if (player.playbackState == STATE_IDLE) {
                        player.prepare()
                    }
                    player.playWhenReady = true
                    MusicWidget.updateAllWidgets(this@MusicService)
                } else {
                    stopSelf()
                }
            }
        }
        return super.onStartCommand(intent, flags, startId)
    }

    override fun onUpdateNotification(session: MediaSession, startInForegroundRequired: Boolean) {
        if (!startInForegroundRequired && !isProcessForegroundOrFgs() && !player.playWhenReady) {
            return
        }
        try {
            super.onUpdateNotification(session, startInForegroundRequired)
        } catch (e: Exception) {
            if ((Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && e is ForegroundServiceStartNotAllowedException) ||
                e is IllegalStateException
            ) {
                Log.w(TAG, "onUpdateNotification suppressed while backgrounded", e)
            } else {
                throw e
            }
        }
    }

    private fun isProcessForegroundOrFgs(): Boolean {
        return runCatching {
            val am = getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager ?: return@runCatching true
            val pid = android.os.Process.myPid()
            val proc = am.runningAppProcesses?.firstOrNull { it.pid == pid } ?: return@runCatching true
            proc.importance <= ActivityManager.RunningAppProcessInfo.IMPORTANCE_FOREGROUND_SERVICE
        }.getOrDefault(true)
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private fun setupAudioFocusRequest() {
        audioFocusRequest = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
            .setAudioAttributes(
                android.media.AudioAttributes.Builder()
                    .setUsage(android.media.AudioAttributes.USAGE_MEDIA)
                    .setContentType(android.media.AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            .setOnAudioFocusChangeListener { focusChange ->
                handleAudioFocusChange(focusChange)
            }
            .setAcceptsDelayedFocusGain(true)
            .build()
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private fun handleAudioFocusChange(focusChange: Int) {
        when (focusChange) {
            AudioManager.AUDIOFOCUS_GAIN -> {
                hasAudioFocus = true
                if (wasPlayingBeforeAudioFocusLoss) {
                    player.play()
                    wasPlayingBeforeAudioFocusLoss = false
                }
                audioFocusDuckFactor = 1f
                applyPrimaryVolume()
                applySecondaryVolume()
                lastAudioFocusState = focusChange
            }
            AudioManager.AUDIOFOCUS_LOSS -> {
                hasAudioFocus = false
                wasPlayingBeforeAudioFocusLoss = false
                if (player.isPlaying) {
                    player.pause()
                }
                abandonAudioFocus()
                lastAudioFocusState = focusChange
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                hasAudioFocus = false
                wasPlayingBeforeAudioFocusLoss = player.isPlaying
                if (player.isPlaying) {
                    player.pause()
                }
                lastAudioFocusState = focusChange
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                hasAudioFocus = false
                wasPlayingBeforeAudioFocusLoss = player.isPlaying
                if (player.isPlaying) {
                    audioFocusDuckFactor = 0.2f
                    applyPrimaryVolume()
                    applySecondaryVolume()
                }
                lastAudioFocusState = focusChange
            }
            AudioManager.AUDIOFOCUS_GAIN_TRANSIENT -> {
                hasAudioFocus = true
                if (wasPlayingBeforeAudioFocusLoss) {
                    player.play()
                    wasPlayingBeforeAudioFocusLoss = false
                }
                audioFocusDuckFactor = 1f
                applyPrimaryVolume()
                applySecondaryVolume()
                lastAudioFocusState = focusChange
            }
            AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK -> {
                hasAudioFocus = true
                audioFocusDuckFactor = 1f
                applyPrimaryVolume()
                applySecondaryVolume()
                lastAudioFocusState = focusChange
            }
        }
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private fun requestAudioFocus(): Boolean {
        if (hasAudioFocus) return true
        audioFocusRequest?.let { request ->
            val result = audioManager.requestAudioFocus(request)
            hasAudioFocus = result == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
            return hasAudioFocus
        }
        return false
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private fun abandonAudioFocus() {
        if (hasAudioFocus) {
            audioFocusRequest?.let { request ->
                audioManager.abandonAudioFocusRequest(request)
                hasAudioFocus = false
            }
        }
    }

    fun hasAudioFocusForPlayback(): Boolean {
        return hasAudioFocus
    }

    private fun waitOnNetworkError() {
        waitingForNetworkConnection.value = true
    }

    private fun skipOnError() {
        consecutivePlaybackErr += 2
        val nextWindowIndex = player.nextMediaItemIndex
        if (consecutivePlaybackErr <= MAX_CONSECUTIVE_ERR && nextWindowIndex != C.INDEX_UNSET) {
            player.seekTo(nextWindowIndex, C.TIME_UNSET)
            player.prepare()
            player.play()
            return
        }
        player.pause()
        consecutivePlaybackErr = 0
    }

    private fun stopOnError() {
        player.pause()
    }

    private fun updateNotification() {
        val activePlayer = if (::multiDeviceController.isInitialized) {
            multiDeviceController.activePlayerFlow.value
        } else {
            player
        }
        mediaSession.setCustomLayout(
            listOf(
                CommandButton.Builder()
                    .setDisplayName(
                        getString(
                            if (currentSong.value?.song?.liked == true) {
                                R.string.action_remove_like
                            } else {
                                R.string.action_like
                            }
                        )
                    )
                    .setIconResId(if (currentSong.value?.song?.liked == true) R.drawable.favorite else R.drawable.favorite_border)
                    .setSessionCommand(CommandToggleLike)
                    .setEnabled(currentSong.value != null)
                    .build(),
                CommandButton.Builder()
                    .setDisplayName(
                        getString(
                            when (activePlayer.repeatMode) {
                                REPEAT_MODE_OFF -> R.string.repeat_mode_off
                                REPEAT_MODE_ONE -> R.string.repeat_mode_one
                                REPEAT_MODE_ALL -> R.string.repeat_mode_all
                                else -> throw IllegalStateException()
                            }
                        )
                    )
                    .setIconResId(
                        when (activePlayer.repeatMode) {
                            REPEAT_MODE_OFF -> R.drawable.repeat
                            REPEAT_MODE_ONE -> R.drawable.repeat_one_on
                            REPEAT_MODE_ALL -> R.drawable.repeat_on
                            else -> throw IllegalStateException()
                        }
                    )
                    .setSessionCommand(CommandToggleRepeatMode)
                    .build(),
                CommandButton.Builder()
                    .setDisplayName(getString(if (activePlayer.shuffleModeEnabled) R.string.action_shuffle_off else R.string.action_shuffle_on))
                    .setIconResId(if (activePlayer.shuffleModeEnabled) R.drawable.shuffle_on else R.drawable.shuffle)
                    .setSessionCommand(CommandToggleShuffle)
                    .build()
            )
        )
    }

    private suspend fun resolveCastStreamUrl(mediaId: String): CastResolvedMedia? =
        withContext(Dispatchers.IO) {
            val exportStreams = YTPlayerUtils.getAudioStreamsForExport(mediaId).getOrNull()
            if (!exportStreams.isNullOrEmpty()) {
                val mp4Choice = exportStreams.firstOrNull {
                    it.first.mimeType.startsWith("audio/mp4", ignoreCase = true)
                } ?: exportStreams.firstOrNull()
                if (mp4Choice != null) {
                    return@withContext CastResolvedMedia(
                        streamUrl = mp4Choice.second,
                        mimeType = mp4Choice.first.mimeType.substringBefore(";").trim(),
                    )
                }
            }

            songUrlCache[mediaId]?.takeIf { it.second > System.currentTimeMillis() }?.let { cached ->
                val fmtMime = database.format(mediaId).first()?.mimeType
                return@withContext CastResolvedMedia(cached.first, fmtMime)
            }

            YTPlayerUtils.playerResponseForPlayback(
                videoId = mediaId,
                audioQuality = audioQuality,
                connectivityManager = connectivityManager,
                context = this@MusicService,
            ).getOrNull()?.let { data ->
                return@withContext CastResolvedMedia(
                    streamUrl = data.streamUrl,
                    mimeType = data.format.mimeType.substringBefore(";").trim(),
                )
            }
            null
        }

    private suspend fun loadPersistentResumptionQueue(): MediaSession.MediaItemsWithStartPosition? =
        withContext(Dispatchers.IO) {
            val queue = runCatching {
                filesDir.resolve(PERSISTENT_QUEUE_FILE).inputStream().use { fis ->
                    ObjectInputStream(fis).use { oos ->
                        oos.readObject() as PersistQueue
                    }
                }
            }.getOrNull() ?: return@withContext null

            if (queue.items.isEmpty()) return@withContext null

            val savedState = runCatching {
                filesDir.resolve(PERSISTENT_PLAYER_STATE_FILE).inputStream().use { fis ->
                    ObjectInputStream(fis).use { oos ->
                        oos.readObject() as PersistPlayerState
                    }
                }
            }.getOrNull()

            val items = queue.items.map { it.toMediaItem() }
            val startIdx = (savedState?.currentMediaItemIndex ?: queue.mediaItemIndex)
                .coerceIn(0, items.lastIndex)
            val startPos = (savedState?.currentPosition ?: queue.position).coerceAtLeast(0L)
            MediaSession.MediaItemsWithStartPosition(items, startIdx, startPos)
        }

    private suspend fun recoverSong(mediaId: String, playbackData: YTPlayerUtils.PlaybackData? = null) {
        if (mediaId.startsWith("local:") || mediaId.startsWith("content://") || mediaId.startsWith("file://")) return
        val song = database.song(mediaId).first()
        val mediaMetadata = withContext(Dispatchers.Main) {
            player.findNextMediaItemById(mediaId)?.metadata
        } ?: return

        val isLiveTrack = playbackData?.isLive == true ||
            isMediaLive(mediaId) ||
            playbackData?.videoDetails?.isLive == true
        if (isLiveTrack) {
            liveMediaIds.add(mediaId)
            if (mediaId == activeMediaId) {
                isCurrentMediaLive.value = true
            }
        }

        val currentDbFormat = database.format(mediaId).first()
        val needsVideoType = !isLiveTrack && playbackData == null && mediaId !in MusicVideoEngine.detectedVideoIds.value
        val needsMetadata = (!isLiveTrack && song?.song?.duration == -1) ||
            (!isLiveTrack && currentDbFormat?.loudnessDb == null) ||
            needsVideoType
        val metadataResponse = if (needsMetadata) {
            YTPlayerUtils.playerResponseForMetadata(mediaId).getOrNull()
        } else null

        val duration = if (isLiveTrack) {
            -1
        } else {
            song?.song?.duration?.takeIf { it != -1 }
                ?: mediaMetadata.duration.takeIf { it != -1 }
                ?: (playbackData?.videoDetails ?: metadataResponse?.videoDetails)?.lengthSeconds?.toIntOrNull()?.takeIf { it > 0 }
                ?: -1
        }

        val resolvedVideoType = playbackData?.musicVideoType
            ?: metadataResponse?.videoDetails?.musicVideoType
        MusicVideoEngine.onVideoTypeResolved(mediaId, resolvedVideoType)

        val loudnessDb = playbackData?.audioConfig?.loudnessDb
            ?: metadataResponse?.playerConfig?.audioConfig?.loudnessDb

        val reconstructedFormat = if (currentDbFormat == null && !isLiveTrack) {
            val cachedContentLength = runCatching {
                val dlLen = ContentMetadata.getContentLength(downloadCache.getContentMetadata(mediaId))
                val plLen = ContentMetadata.getContentLength(playerCache.getContentMetadata(mediaId))
                when {
                    dlLen > 0L -> dlLen
                    plLen > 0L -> plLen
                    else -> 0L
                }
            }.getOrDefault(0L)

            val ytFormat = playbackData?.format ?: metadataResponse?.streamingData?.adaptiveFormats
                ?.filter { it.mimeType.startsWith("audio/", ignoreCase = true) }
                ?.let { audioFormats ->
                    if (cachedContentLength > 0L) {
                        audioFormats.firstOrNull { it.contentLength == cachedContentLength }
                    } else {
                        null
                    } ?: audioFormats.maxByOrNull { it.bitrate }
                }

            when {
                ytFormat != null -> FormatEntity(
                    id = mediaId,
                    itag = ytFormat.itag,
                    mimeType = ytFormat.mimeType.substringBefore(";").trim(),
                    codecs = ytFormat.mimeType.split("codecs=").getOrNull(1)?.removeSurrounding("\"")?.trim() ?: "",
                    bitrate = ytFormat.bitrate,
                    sampleRate = ytFormat.audioSampleRate,
                    contentLength = ytFormat.contentLength ?: cachedContentLength,
                    loudnessDb = loudnessDb,
                    playbackUrl = playbackData?.streamUrl,
                )
                else -> withContext(Dispatchers.Main) {
                    buildFormatEntityFromTracks(
                        mediaId = mediaId,
                        tracks = player.currentTracks,
                        contentLength = cachedContentLength,
                        loudnessDb = loudnessDb,
                    )
                }
            }
        } else {
            null
        }

        database.query {
            if (song == null) insert(mediaMetadata.copy(duration = duration))
            else if (!isLiveTrack && song.song.duration == -1 && duration > 0) update(song.song.copy(duration = duration))

            if (currentDbFormat != null && currentDbFormat.loudnessDb == null && loudnessDb != null) {
                upsert(currentDbFormat.copy(loudnessDb = loudnessDb))
            } else if (reconstructedFormat != null) {
                upsert(reconstructedFormat)
            }
        }
        preloadArtworkForNotification(song?.song?.thumbnailUrl ?: mediaMetadata.thumbnailUrl)

        if (!database.hasRelatedSongs(mediaId)) {
            val relatedEndpoint = YouTube.next(WatchEndpoint(videoId = mediaId)).getOrNull()?.relatedEndpoint ?: return
            val relatedPage = YouTube.related(relatedEndpoint).getOrNull() ?: return
            database.query {
                relatedPage.songs
                    .map(SongItem::toMediaMetadata)
                    .onEach(::insert)
                    .map { RelatedSongMap(songId = mediaId, relatedSongId = it.id) }
                    .forEach(::insert)
            }
        }
    }

    fun playQueue(queue: Queue, playWhenReady: Boolean = true) {
        if (!scope.isActive) scope = CoroutineScope(Dispatchers.Main) + Job()
        playQueueJob?.cancel()
        playQueueJob = null

        val isCasting = ::multiDeviceController.isInitialized && multiDeviceController.isCasting.value
        val canAttemptQueueCrossfade =
            crossfadeEnabled &&
                crossfadeManualSkipEnabled &&
                !isCrossfading &&
                !isCasting &&
                playWhenReady &&
                player.duration != C.TIME_UNSET &&
                player.playbackState != STATE_IDLE &&
                player.isPlaying

        currentQueue = queue
        queueTitle = if (togetherSessionState.value is TogetherSessionState.Hosting || togetherSessionState.value is TogetherSessionState.Joined) {
            getString(R.string.music_together)
        } else if (queue is YouTubeQueue) {
            when {
                queue.isSongRadioQueue && queue.preloadItem != null ->
                    if (queue.isRadio) getString(R.string.radio) else getString(R.string.song_mix, queue.preloadItem.title)
                !queue.fallbackTitle.isNullOrBlank() -> queue.fallbackTitle
                else -> null
            }
        } else {
            null
        }
        if (!canAttemptQueueCrossfade) {
            cancelCrossfadeIfActive()
            player.shuffleModeEnabled = false
        }

        val preloadItem = queue.preloadItem
        var preloadQueueCrossfadeStarted = false
        if (canAttemptQueueCrossfade && preloadItem != null) {
            YTPlayerUtils.rememberTrackMetadata(preloadItem)
            preloadArtworkForNotification(preloadItem.thumbnailUrl)
            preloadQueueCrossfadeStarted = startQueueCrossfadeWithPreload(queue)
            if (!preloadQueueCrossfadeStarted) {
                player.shuffleModeEnabled = false
            }
        }
        if (!preloadQueueCrossfadeStarted && preloadItem != null) {
            currentPlayerMediaId = preloadItem.id
            activeMediaId = preloadItem.id
            YTPlayerUtils.rememberTrackMetadata(preloadItem)
            preloadArtworkForNotification(preloadItem.thumbnailUrl)
            player.setMediaItem(preloadItem.toMediaItem())
            player.prepare()
            player.playWhenReady = playWhenReady
        }

        playQueueJob = scope.launch(SilentHandler) {
            val initialStatus = withContext(Dispatchers.IO) {
                queue.getInitialStatus().filterExplicit(dataStore.get(HideExplicitKey, false))
            }
            if (!isActive || currentQueue != queue) return@launch
            if (preloadItem != null && player.playbackState == STATE_IDLE) return@launch

            if (togetherSessionState.value is TogetherSessionState.Hosting || togetherSessionState.value is TogetherSessionState.Joined) {
                queueTitle = getString(R.string.music_together)
            } else {
                queueTitle = initialStatus.title?.takeIf { it.isNotBlank() }
                    ?: (queue as? YouTubeQueue)?.fallbackTitle?.takeIf { it.isNotBlank() }
            }

            if (initialStatus.items.isEmpty()) return@launch
            initialStatus.items.forEach { YTPlayerUtils.rememberTrackMetadata(it.metadata) }

            if (canAttemptQueueCrossfade && preloadItem == null) {
                if (startQueueCrossfade(initialStatus)) {
                    return@launch
                }
            }

            if (!isActive || currentQueue != queue) return@launch

            if (preloadItem != null) {
                val preloadedId = preloadItem.id
                val foundIndex = initialStatus.items.indexOfFirst { it.mediaId == preloadedId }
                val targetIndex = if (foundIndex != -1) foundIndex else initialStatus.mediaItemIndex

                if (player.mediaItemCount > 1) {
                    val currentId = player.currentMediaItem?.mediaId
                    if (currentId != preloadedId) return@launch
                    val curIdx = player.currentMediaItemIndex
                    if (curIdx > 0) player.removeMediaItems(0, curIdx)
                    if (player.mediaItemCount > 1) player.removeMediaItems(1, player.mediaItemCount)
                }

                if (targetIndex in initialStatus.items.indices) {
                    player.addMediaItems(0, initialStatus.items.subList(0, targetIndex))
                    player.addMediaItems(initialStatus.items.subList(targetIndex + 1, initialStatus.items.size))
                } else {
                    player.addMediaItems(initialStatus.items)
                }
                if (initialStatus.position > 0L) {
                    player.seekTo(targetIndex, initialStatus.position)
                }
            } else {
                player.setMediaItems(
                    initialStatus.items,
                    if (initialStatus.mediaItemIndex > 0) initialStatus.mediaItemIndex else 0,
                    initialStatus.position,
                )
                player.prepare()
                player.playWhenReady = playWhenReady
            }
            schedulePrewarmNextTrack()
        }
    }

    fun clearQueueContinuationForTogether() {
        playQueueJob?.cancel()
        playQueueJob = null
        currentQueue = EmptyQueue
    }

    fun preparePlayerForTogetherGuest() {
        clearQueueContinuationForTogether()
        automixItems.value = emptyList()
        cancelCrossfadeIfActive()
        queueTitle = getString(R.string.music_together)
    }

    fun startRadioSeamlessly() {
        if (togetherManager.isGuestActiveOrJoining) return
        val currentMediaMetadata = player.currentMetadata ?: return
        if (player.currentMediaItemIndex > 0) {
            player.removeMediaItems(0, player.currentMediaItemIndex)
        }
        if (player.currentMediaItemIndex < player.mediaItemCount - 1) {
            player.removeMediaItems(player.currentMediaItemIndex + 1, player.mediaItemCount)
        }

        scope.launch(SilentHandler) {
            val radioQueue = YouTubeQueue.radio(currentMediaMetadata, isRadio = true)
            val initialStatus = radioQueue.getInitialStatus()
            if (togetherSessionState.value is TogetherSessionState.Hosting || togetherSessionState.value is TogetherSessionState.Joined) {
                queueTitle = getString(R.string.music_together)
            } else {
                queueTitle = initialStatus.title
            }
            player.addMediaItems(initialStatus.items.drop(1))
            currentQueue = radioQueue
        }
    }

    fun getAutomixAlbum(albumId: String) {
        scope.launch(SilentHandler) {
            YouTube.album(albumId).onSuccess {
                getAutomix(it.album.playlistId)
            }
        }
    }

    fun getAutomix(playlistId: String) {
        if (dataStore[SimilarContent] == true && !(dataStore.get(DisableLoadMoreWhenRepeatAllKey, false) && player.repeatMode == REPEAT_MODE_ALL)) {
            scope.launch(SilentHandler) {
                YouTube.next(WatchEndpoint(playlistId = playlistId)).onSuccess {
                    YouTube.next(WatchEndpoint(playlistId = it.endpoint.playlistId)).onSuccess { result ->
                        automixItems.value = result.items.map { song -> song.toMediaItem() }
                    }
                }
            }
        }
    }

    fun addToQueueAutomix(item: MediaItem, position: Int) {
        automixItems.value = automixItems.value.toMutableList().apply { removeAt(position) }
        addToQueue(listOf(item))
    }

    fun playNextAutomix(item: MediaItem, position: Int) {
        automixItems.value = automixItems.value.toMutableList().apply { removeAt(position) }
        playNext(listOf(item))
    }

    fun clearAutomix() {
        automixItems.value = emptyList()
    }

    fun playNext(items: List<MediaItem>) {
        items.forEach { YTPlayerUtils.rememberTrackMetadata(it.metadata) }
        if (player.mediaItemCount == 0 || player.playbackState == STATE_IDLE) {
            player.setMediaItems(items)
            player.prepare()
            player.play()
            return
        }

        val insertIndex = player.currentMediaItemIndex + 1
        val shuffleEnabled = player.shuffleModeEnabled
        player.addMediaItems(insertIndex, items)
        player.prepare()

        if (shuffleEnabled) {
            val timeline = player.currentTimeline
            if (!timeline.isEmpty) {
                val size = timeline.windowCount
                val currentIndex = player.currentMediaItemIndex
                val newIndices = (insertIndex until (insertIndex + items.size)).toSet()
                val orderAfter = mutableListOf<Int>()
                var idx = currentIndex
                while (true) {
                    idx = timeline.getNextWindowIndex(idx, Player.REPEAT_MODE_OFF, true)
                    if (idx == C.INDEX_UNSET) break
                    if (idx != currentIndex) orderAfter.add(idx)
                }

                val prevList = mutableListOf<Int>()
                var pIdx = currentIndex
                while (true) {
                    pIdx = timeline.getPreviousWindowIndex(pIdx, Player.REPEAT_MODE_OFF, true)
                    if (pIdx == C.INDEX_UNSET) break
                    if (pIdx != currentIndex) prevList.add(pIdx)
                }
                prevList.reverse()

                val existingOrder = (prevList + orderAfter).filter { it != currentIndex && it !in newIndices }
                val nextBlock = (insertIndex until (insertIndex + items.size)).toList()
                val finalOrder = IntArray(size)
                var pos = 0
                finalOrder[pos++] = currentIndex

                nextBlock.forEach { if (it in 0 until size) finalOrder[pos++] = it }
                existingOrder.forEach { if (pos < size) finalOrder[pos++] = it }

                if (pos < size) {
                    for (i in 0 until size) {
                        if (!finalOrder.contains(i)) {
                            finalOrder[pos++] = i
                            if (pos == size) break
                        }
                    }
                }
                player.setShuffleOrder(DefaultShuffleOrder(finalOrder, System.currentTimeMillis()))
            }
        }
        schedulePrewarmNextTrack()
    }

    fun addToQueue(items: List<MediaItem>) {
        items.forEach { YTPlayerUtils.rememberTrackMetadata(it.metadata) }
        player.addMediaItems(items)
        player.prepare()
        schedulePrewarmNextTrack()
    }

    private fun toggleLibrary() {
        database.transaction {
            val metadata = currentMediaMetadata.value ?: return@transaction
            val song = getSongById(metadata.id)
            if (song != null) {
                update(song.song.toggleLibrary())
            } else {
                insert(metadata) { it.toggleLibrary() }
            }
        }
    }

    fun toggleLike() {
        var toggledArtist = ""
        var toggledTrack = ""
        var newLikedState: Boolean? = null
        database.transaction {
            val metadata = currentMediaMetadata.value ?: return@transaction
            val song = getSongById(metadata.id)
            val updated = if (song != null) {
                val toggled = song.song.toggleLike()
                update(toggled)
                toggled.liked
            } else {
                insert(metadata) { it.toggleLike() }
                true
            }
            toggledArtist = metadata.artists.joinToString(", ") { it.name }.trim()
            toggledTrack = metadata.title.trim()
            newLikedState = updated
        }
        val liked = newLikedState ?: return
        if (toggledArtist.isNotEmpty() && toggledTrack.isNotEmpty()) {
            scope.launch(Dispatchers.IO) {
                if (dataStore.get(LastFMUseSendLikes, false) && LastFM.isSignedIn()) {
                    LastFM.setLoveStatus(toggledArtist, toggledTrack, liked).onFailure {
                        Timber.tag(TAG).w(it, "Last.fm setLoveStatus failed")
                    }
                }
                if (dataStore.get(ListenBrainzUseSendLikesKey, false) && ListenBrainz.isSignedIn()) {
                    ListenBrainz.setLoveStatus(toggledArtist, toggledTrack, liked).onFailure {
                        Timber.tag(TAG).w(it, "ListenBrainz setLoveStatus failed")
                    }
                }
            }
        }
    }

    fun isAudioFadingEnabled(): Boolean = audioFadingEnabled

    fun isFadingVolume(): Boolean = isFadingVolume

    fun cancelVolumeFade() {
        fadeJob?.cancel()
        fadeJob = null
        isFadingVolume = false
    }

    fun togglePlayPauseWithFade() {
        val target = if (::multiDeviceController.isInitialized) multiDeviceController.activePlayerFlow.value else player
        val newPlayWhenReady = !target.playWhenReady

        if (isCrossfading || !audioFadingEnabled || target !== player) {
            if (newPlayWhenReady && target.playbackState == STATE_IDLE) {
                target.prepare()
            }
            target.playWhenReady = newPlayWhenReady
            return
        }

        fadeJob?.cancel()
        isFadingVolume = true
        fadeJob = scope.launch {
            val currentJob = kotlinx.coroutines.currentCoroutineContext()[Job]
            val targetVol = playerVolume.value.coerceIn(0f, 1f)
            try {
                if (!newPlayWhenReady) {
                    val startVol = player.volume.coerceIn(0f, targetVol)
                    val steps = 20
                    val delayMs = 300L / steps
                    if (player.isPlaying && startVol > 0.01f) {
                        for (i in steps downTo 0) {
                            val fraction = i.toFloat() / steps
                            player.volume = startVol * (fraction * fraction)
                            delay(delayMs)
                        }
                        delay(35L)
                    }
                    player.playWhenReady = false
                    delay(40L)
                    player.volume = targetVol
                } else {
                    player.volume = 0f
                    if (player.playbackState == STATE_IDLE) {
                        player.prepare()
                    }
                    player.playWhenReady = true
                    var waited = 0L
                    while (player.playWhenReady && player.playbackState == Player.STATE_BUFFERING && waited < 1500L) {
                        delay(25L)
                        waited += 25L
                    }
                    if (player.playWhenReady) {
                        val steps = 20
                        val delayMs = 360L / steps
                        for (i in 1..steps) {
                            if (!player.playWhenReady) break
                            val fraction = i.toFloat() / steps
                            player.volume = targetVol * (fraction * fraction)
                            delay(delayMs)
                        }
                    }
                    player.volume = targetVol
                }
            } finally {
                if (fadeJob === currentJob) {
                    isFadingVolume = false
                }
            }
        }
    }

    fun seekToNextWithFade() {
        val target = if (::multiDeviceController.isInitialized) multiDeviceController.activePlayerFlow.value else player
        if (!target.hasNextMediaItem()) return
        if (!audioFadingEnabled || target !== player || !player.isPlaying) {
            target.seekToNext()
            target.prepare()
            target.playWhenReady = true
            return
        }
        fadeJob?.cancel()
        isFadingVolume = true
        fadeJob = scope.launch {
            val currentJob = kotlinx.coroutines.currentCoroutineContext()[Job]
            val targetVol = playerVolume.value.coerceIn(0f, 1f)
            try {
                val startVol = player.volume.coerceIn(0f, targetVol)
                val fadeOutSteps = 16
                val fadeOutDelay = 240L / fadeOutSteps
                for (i in fadeOutSteps downTo 0) {
                    val fraction = i.toFloat() / fadeOutSteps
                    player.volume = startVol * (fraction * fraction)
                    delay(fadeOutDelay)
                }
                if (player.hasNextMediaItem()) {
                    player.seekToNext()
                    player.prepare()
                    player.playWhenReady = true
                }
                var waited = 0L
                while (player.playWhenReady && player.playbackState == Player.STATE_BUFFERING && waited < 1500L) {
                    delay(25L)
                    waited += 25L
                }
                if (player.playWhenReady) {
                    val fadeInSteps = 18
                    val fadeInDelay = 320L / fadeInSteps
                    for (i in 1..fadeInSteps) {
                        if (!player.playWhenReady) break
                        val fraction = i.toFloat() / fadeInSteps
                        player.volume = targetVol * (fraction * fraction)
                        delay(fadeInDelay)
                    }
                }
                player.volume = targetVol
            } finally {
                if (fadeJob === currentJob) {
                    isFadingVolume = false
                }
            }
        }
    }

    fun seekToPreviousWithFade() {
        val target = if (::multiDeviceController.isInitialized) multiDeviceController.activePlayerFlow.value else player
        if (!target.hasPreviousMediaItem() && target.currentPosition <= 3000) return
        if (!audioFadingEnabled || target !== player || !player.isPlaying) {
            target.seekToPrevious()
            target.prepare()
            target.playWhenReady = true
            return
        }
        fadeJob?.cancel()
        isFadingVolume = true
        fadeJob = scope.launch {
            val currentJob = kotlinx.coroutines.currentCoroutineContext()[Job]
            val targetVol = playerVolume.value.coerceIn(0f, 1f)
            try {
                val startVol = player.volume.coerceIn(0f, targetVol)
                val fadeOutSteps = 16
                val fadeOutDelay = 240L / fadeOutSteps
                for (i in fadeOutSteps downTo 0) {
                    val fraction = i.toFloat() / fadeOutSteps
                    player.volume = startVol * (fraction * fraction)
                    delay(fadeOutDelay)
                }
                if (player.hasPreviousMediaItem() || player.currentPosition > 3000) {
                    player.seekToPrevious()
                    player.prepare()
                    player.playWhenReady = true
                }
                var waited = 0L
                while (player.playWhenReady && player.playbackState == Player.STATE_BUFFERING && waited < 1500L) {
                    delay(25L)
                    waited += 25L
                }
                if (player.playWhenReady) {
                    val fadeInSteps = 18
                    val fadeInDelay = 320L / fadeInSteps
                    for (i in 1..fadeInSteps) {
                        if (!player.playWhenReady) break
                        val fraction = i.toFloat() / fadeInSteps
                        player.volume = targetVol * (fraction * fraction)
                        delay(fadeInDelay)
                    }
                }
                player.volume = targetVol
            } finally {
                if (fadeJob === currentJob) {
                    isFadingVolume = false
                }
            }
        }
    }

    fun refetchAudio(mediaId: String? = activePlayerFlow.value.currentMediaItem?.mediaId) {
        val targetId = mediaId?.takeIf { it.isNotBlank() } ?: return
        if (!isNetworkConnected.value) {
            android.widget.Toast.makeText(this, R.string.error_no_internet, android.widget.Toast.LENGTH_SHORT).show()
            return
        }

        val active = activePlayerFlow.value
        val isCurrentActive = active.currentMediaItem?.mediaId == targetId
        val hadError = isCurrentActive && active.playerError != null
        val wasDownloaded = mediaLibrarySessionCallback.downloadUtil.downloads.value[targetId]?.state ==
            Download.STATE_COMPLETED

        if (hadError) {
            val failedClient = currentPlaybackClient.value
                ?: YTPlayerUtils.getRememberedPlaybackClient(this, targetId)
                ?: YTPlayerUtils.getLastAttemptedClient(targetId)
            YTPlayerUtils.markClientFailed(targetId, failedClient)
        } else {
            YTPlayerUtils.clearFailedClients(targetId)
        }
        if (activeCachingMediaId == targetId) {
            activeTrackCacheJob?.cancel()
            activeCachingMediaId = null
        }
        songUrlCache.remove(targetId)
        liveMediaIds.remove(targetId)
        mediaLibrarySessionCallback.downloadUtil.clearCachedUrl(targetId)
        YTPlayerUtils.clearRememberedPlaybackClient(this, targetId)
        YTPlayerUtils.clearStreamHeaders(targetId)
        SaavnRepository.evict(targetId)
        SaavnDiagnostics.clearReportForMedia(targetId)

        if (isCurrentActive) {
            currentPlaybackClient.value = null
            isCurrentMediaLive.value = false
            consecutivePlaybackErr = 0
        }

        val currentItemSnapshot = if (isCurrentActive) active.currentMediaItem else null
        val indexSnapshot = if (isCurrentActive) active.currentMediaItemIndex else -1
        val posSnapshot = if (isCurrentActive) active.currentPosition.coerceAtLeast(0L) else 0L
        val wasPlayingSnapshot = if (isCurrentActive) active.playWhenReady else false

        if (wasDownloaded) {
            runCatching {
                DownloadService.sendRemoveDownload(
                    this,
                    ExoDownloadService::class.java,
                    targetId,
                    false,
                )
            }.onFailure {
                Log.w(TAG, "Failed to enqueue remove download during refetch for $targetId", it)
            }
        }

        scope.launch(Dispatchers.IO) {
            if (wasDownloaded) {
                var attempts = 0
                while (attempts < 15) {
                    val stillPresent = runCatching {
                        val len = ContentMetadata.getContentLength(downloadCache.getContentMetadata(targetId))
                        len > 0L && downloadCache.isCached(targetId, 0L, len)
                    }.getOrDefault(false)
                    if (!stillPresent) break
                    delay(50)
                    attempts++
                }
            }
            runCatching { playerCache.removeResource(targetId) }

            withContext(Dispatchers.Main) {
                if (isCurrentActive &&
                    currentItemSnapshot != null &&
                    indexSnapshot in 0 until active.mediaItemCount &&
                    active.currentMediaItem?.mediaId == targetId
                ) {
                    if (active === player) {
                        player.stop()
                        player.replaceMediaItem(indexSnapshot, currentItemSnapshot)
                        player.seekTo(indexSnapshot, posSnapshot)
                        player.prepare()
                        player.playWhenReady = wasPlayingSnapshot
                    } else {
                        active.replaceMediaItem(indexSnapshot, currentItemSnapshot)
                        active.seekTo(indexSnapshot, posSnapshot)
                        active.prepare()
                        active.playWhenReady = wasPlayingSnapshot
                    }
                }
                if (wasDownloaded) {
                    val downloadReq = DownloadRequest
                        .Builder(targetId, targetId.toUri())
                        .setCustomCacheKey(targetId)
                        .setData((currentItemSnapshot?.mediaMetadata?.title?.toString() ?: targetId).toByteArray())
                        .build()
                    runCatching {
                        DownloadService.sendAddDownload(
                            this@MusicService,
                            ExoDownloadService::class.java,
                            downloadReq,
                            false,
                        )
                    }.onFailure {
                        Log.w(TAG, "Failed to enqueue re-download during refetch for $targetId", it)
                    }
                }
            }
        }
    }

    data class RepairPlaybackSnapshot(
        val mediaItem: MediaItem,
        val mediaId: String,
        val index: Int,
        val positionMs: Long,
        val playWhenReady: Boolean,
    )

    suspend fun pauseActiveStreamForRepair(): RepairPlaybackSnapshot? = withContext(Dispatchers.Main) {
        val active = if (::multiDeviceController.isInitialized) multiDeviceController.activePlayerFlow.value else player
        if (active !== player) return@withContext null
        val item = active.currentMediaItem ?: return@withContext null
        val mediaId = item.mediaId
        if (mediaId.isBlank() || com.cgens67.avidtune.local.isLocalMediaId(mediaId)) {
            return@withContext null
        }
        val snapshot = RepairPlaybackSnapshot(
            mediaItem = item,
            mediaId = mediaId,
            index = active.currentMediaItemIndex,
            positionMs = active.currentPosition.coerceAtLeast(0L),
            playWhenReady = active.playWhenReady,
        )
        active.pause()
        active.stop()
        snapshot
    }

    fun clearAllStreamStateForRepair(): Pair<Int, Int> {
        val cancelledJob = if (activeTrackCacheJob?.isActive == true) {
            activeTrackCacheJob?.cancel()
            activeCachingMediaId = null
            1
        } else {
            activeCachingMediaId = null
            0
        }
        val clearedUrls = songUrlCache.size
        songUrlCache.clear()
        val clearedLive = liveMediaIds.size
        liveMediaIds.clear()
        currentPlaybackClient.value = null
        isCurrentMediaLive.value = false
        consecutivePlaybackErr = 0
        return (clearedUrls + cancelledJob) to clearedLive
    }

    suspend fun restoreActiveStreamAfterRepair(snapshot: RepairPlaybackSnapshot?) = withContext(Dispatchers.Main) {
        if (snapshot == null) return@withContext
        val active = if (::multiDeviceController.isInitialized) multiDeviceController.activePlayerFlow.value else player
        if (active !== player) return@withContext
        if (snapshot.index in 0 until player.mediaItemCount &&
            player.getMediaItemAt(snapshot.index).mediaId == snapshot.mediaId
        ) {
            player.replaceMediaItem(snapshot.index, snapshot.mediaItem)
            player.seekTo(snapshot.index, snapshot.positionMs)
            player.prepare()
            player.playWhenReady = snapshot.playWhenReady
        }
    }

    private fun applyEnhancerResult(enhancer: LoudnessEnhancer?, result: NormalizationGainResult): Boolean =
        try {
            if (enhancer != null) {
                enhancer.setTargetGain(result.enhancerGainMb)
                enhancer.enabled = result.enhancerGainMb > 0
            }
            true
        } catch (e: Exception) {
            Timber.tag(TAG).e(e, "Failed to apply LoudnessEnhancer gain=${result.enhancerGainMb} mB")
            reportException(e)
            false
        }

    private fun ensurePrimaryEnhancer(audioSessionId: Int): LoudnessEnhancer? {
        if (audioSessionId == C.AUDIO_SESSION_ID_UNSET || audioSessionId <= 0) return null
        if (loudnessEnhancer != null && loudnessEnhancerSessionId != audioSessionId) {
            releaseLoudnessEnhancer()
        }
        if (loudnessEnhancer == null) {
            try {
                loudnessEnhancer = LoudnessEnhancer(audioSessionId)
                loudnessEnhancerSessionId = audioSessionId
                Log.d(TAG, "LoudnessEnhancer created for sessionId=$audioSessionId")
            } catch (e: Exception) {
                reportException(e)
                loudnessEnhancer = null
                loudnessEnhancerSessionId = C.AUDIO_SESSION_ID_UNSET
            }
        }
        return loudnessEnhancer
    }

    private fun setupLoudnessEnhancer() {
        val targetPlayer = player
        val audioSessionId = targetPlayer.audioSessionId
        val currentMediaId = targetPlayer.currentMediaItem?.mediaId
        val normalizeAudio = audioNormalizationEnabled

        primaryNormalizationJob?.cancel()
        primaryNormalizationJob = null

        if (!normalizeAudio || currentMediaId == null) {
            primaryNormalizationFactor = 1f
            applyPrimaryVolume()
            if (!applyEnhancerResult(loudnessEnhancer, NormalizationGainResult(1f, 0))) {
                releaseLoudnessEnhancer()
            }
            return
        }

        val cachedLoudness = trackLoudnessCache[currentMediaId]
        if (cachedLoudness != null) {
            val result = AudioNormalizationMath.compute(true, cachedLoudness)
            primaryNormalizationFactor = result.volumeScale
            applyPrimaryVolume()
            val enhancer = ensurePrimaryEnhancer(audioSessionId)
            if (enhancer != null && !applyEnhancerResult(enhancer, result)) {
                releaseLoudnessEnhancer()
            }
            return
        }

        primaryNormalizationFactor = 1f
        applyPrimaryVolume()
        if (!applyEnhancerResult(loudnessEnhancer, NormalizationGainResult(1f, 0))) {
            releaseLoudnessEnhancer()
        }

        primaryNormalizationJob = scope.launch {
            try {
                val format = withContext(Dispatchers.IO) {
                    database.format(currentMediaId).first()
                }
                val resolvedLoudness = format?.loudnessDb?.toFloat()
                if (resolvedLoudness != null) {
                    trackLoudnessCache[currentMediaId] = resolvedLoudness
                }

                if (player !== targetPlayer || targetPlayer.currentMediaItem?.mediaId != currentMediaId) {
                    return@launch
                }

                val result = AudioNormalizationMath.compute(audioNormalizationEnabled, resolvedLoudness)
                primaryNormalizationFactor = result.volumeScale
                applyPrimaryVolume()

                val enhancer = ensurePrimaryEnhancer(targetPlayer.audioSessionId)
                if (enhancer != null && !applyEnhancerResult(enhancer, result)) {
                    releaseLoudnessEnhancer()
                }
            } catch (e: Exception) {
                if (e !is CancellationException) {
                    reportException(e)
                }
            }
        }
    }

    private fun releaseLoudnessEnhancer() {
        try {
            loudnessEnhancer?.release()
            Log.d(TAG, "LoudnessEnhancer released")
        } catch (e: Exception) {
            reportException(e)
            Log.e(TAG, "Error releasing LoudnessEnhancer: ${e.message}")
        } finally {
            loudnessEnhancer = null
            loudnessEnhancerSessionId = C.AUDIO_SESSION_ID_UNSET
        }
    }

    private fun releaseFadingLoudnessEnhancer() {
        try {
            fadingLoudnessEnhancer?.release()
        } catch (e: Exception) {
            reportException(e)
        } finally {
            fadingLoudnessEnhancer = null
        }
    }

    private fun ensureSecondaryEnhancer(audioSessionId: Int): LoudnessEnhancer? {
        if (audioSessionId == C.AUDIO_SESSION_ID_UNSET || audioSessionId <= 0) return null
        if (secondaryLoudnessEnhancer != null && secondaryLoudnessEnhancerSessionId != audioSessionId) {
            releaseSecondaryLoudnessEnhancer()
        }
        if (secondaryLoudnessEnhancer == null) {
            try {
                secondaryLoudnessEnhancer = LoudnessEnhancer(audioSessionId)
                secondaryLoudnessEnhancerSessionId = audioSessionId
                Log.d(TAG, "Secondary LoudnessEnhancer created for sessionId=$audioSessionId")
            } catch (e: Exception) {
                reportException(e)
                secondaryLoudnessEnhancer = null
                secondaryLoudnessEnhancerSessionId = C.AUDIO_SESSION_ID_UNSET
            }
        }
        return secondaryLoudnessEnhancer
    }

    private fun setupSecondaryLoudnessEnhancer(targetPlayer: ExoPlayer) {
        val currentMediaId = targetPlayer.currentMediaItem?.mediaId
        val normalizeAudio = audioNormalizationEnabled

        secondaryNormalizationJob?.cancel()
        secondaryNormalizationJob = null

        if (!normalizeAudio || currentMediaId == null) {
            secondaryNormalizationFactor = 1f
            applySecondaryVolume()
            if (!applyEnhancerResult(secondaryLoudnessEnhancer, NormalizationGainResult(1f, 0))) {
                releaseSecondaryLoudnessEnhancer()
            }
            return
        }

        val cachedLoudness = trackLoudnessCache[currentMediaId]
        if (cachedLoudness != null) {
            val result = AudioNormalizationMath.compute(true, cachedLoudness)
            secondaryNormalizationFactor = result.volumeScale
            applySecondaryVolume()
            val enhancer = ensureSecondaryEnhancer(targetPlayer.audioSessionId)
            if (enhancer != null && !applyEnhancerResult(enhancer, result)) {
                releaseSecondaryLoudnessEnhancer()
            }
            return
        }

        secondaryNormalizationFactor = 1f
        applySecondaryVolume()
        if (!applyEnhancerResult(secondaryLoudnessEnhancer, NormalizationGainResult(1f, 0))) {
            releaseSecondaryLoudnessEnhancer()
        }

        secondaryNormalizationJob = scope.launch {
            try {
                val format = withContext(Dispatchers.IO) {
                    database.format(currentMediaId).first()
                }
                val resolvedLoudness = format?.loudnessDb?.toFloat()
                if (resolvedLoudness != null) {
                    trackLoudnessCache[currentMediaId] = resolvedLoudness
                }

                if (secondaryPlayer !== targetPlayer || targetPlayer.currentMediaItem?.mediaId != currentMediaId) {
                    return@launch
                }

                val result = AudioNormalizationMath.compute(audioNormalizationEnabled, resolvedLoudness)
                secondaryNormalizationFactor = result.volumeScale
                applySecondaryVolume()

                val enhancer = ensureSecondaryEnhancer(targetPlayer.audioSessionId)
                if (enhancer != null && !applyEnhancerResult(enhancer, result)) {
                    releaseSecondaryLoudnessEnhancer()
                }
            } catch (e: Exception) {
                if (e !is CancellationException) {
                    reportException(e)
                }
            }
        }
    }

    private fun releaseSecondaryLoudnessEnhancer() {
        try {
            secondaryLoudnessEnhancer?.release()
        } catch (e: Exception) {
            reportException(e)
        } finally {
            secondaryLoudnessEnhancer = null
            secondaryLoudnessEnhancerSessionId = C.AUDIO_SESSION_ID_UNSET
        }
    }

    private fun openAudioEffectSession() {
        if (isAudioEffectSessionOpened) return
        isAudioEffectSessionOpened = true
        setupLoudnessEnhancer()
        sendBroadcast(
            Intent(AudioEffect.ACTION_OPEN_AUDIO_EFFECT_CONTROL_SESSION).apply {
                putExtra(AudioEffect.EXTRA_AUDIO_SESSION, player.audioSessionId)
                putExtra(AudioEffect.EXTRA_PACKAGE_NAME, packageName)
                putExtra(AudioEffect.EXTRA_CONTENT_TYPE, AudioEffect.CONTENT_TYPE_MUSIC)
            }
        )
    }

    private fun closeAudioEffectSession() {
        if (!isAudioEffectSessionOpened) return
        isAudioEffectSessionOpened = false
        releaseLoudnessEnhancer()
        sendBroadcast(
            Intent(AudioEffect.ACTION_CLOSE_AUDIO_EFFECT_CONTROL_SESSION).apply {
                putExtra(AudioEffect.EXTRA_AUDIO_SESSION, player.audioSessionId)
                putExtra(AudioEffect.EXTRA_PACKAGE_NAME, packageName)
            }
        )
    }

    fun setAbLoopStart(positionMs: Long? = null) {
        if (!abLoopEnabled.value) return
        val activePlayer = activePlayerFlow.value
        val mediaId = activePlayer.currentMediaItem?.mediaId ?: currentPlayerMediaId ?: return
        val dur = activePlayer.duration
        val rawPos = (positionMs ?: activePlayer.currentPosition).coerceAtLeast(0L)
        val clamped = if (dur != C.TIME_UNSET && dur > 0L) rawPos.coerceIn(0L, dur) else rawPos
        val existing = abLoopState.value.takeIf { it.mediaId == mediaId } ?: AbLoopState(mediaId = mediaId)
        val existingEnd = existing.endMs
        val nextState = when {
            existingEnd == null -> AbLoopState(mediaId = mediaId, startMs = clamped, endMs = null)
            clamped > existingEnd -> AbLoopState(mediaId = mediaId, startMs = existingEnd, endMs = clamped)
            kotlin.math.abs(existingEnd - clamped) < 500L -> AbLoopState(mediaId = mediaId, startMs = clamped, endMs = null)
            else -> AbLoopState(mediaId = mediaId, startMs = clamped, endMs = existingEnd)
        }
        abLoopState.value = nextState
        seekIntoAbLoopIfNeeded(activePlayer, nextState)
    }

    fun setAbLoopEnd(positionMs: Long? = null) {
        if (!abLoopEnabled.value) return
        val activePlayer = activePlayerFlow.value
        val mediaId = activePlayer.currentMediaItem?.mediaId ?: currentPlayerMediaId ?: return
        val dur = activePlayer.duration
        val rawPos = (positionMs ?: activePlayer.currentPosition).coerceAtLeast(0L)
        val clamped = if (dur != C.TIME_UNSET && dur > 0L) rawPos.coerceIn(0L, dur) else rawPos
        val existing = abLoopState.value.takeIf { it.mediaId == mediaId } ?: AbLoopState(mediaId = mediaId)
        val existingStart = existing.startMs
        val nextState = when {
            existingStart == null -> AbLoopState(mediaId = mediaId, startMs = null, endMs = clamped)
            clamped < existingStart -> AbLoopState(mediaId = mediaId, startMs = clamped, endMs = existingStart)
            kotlin.math.abs(clamped - existingStart) < 500L -> AbLoopState(mediaId = mediaId, startMs = existingStart, endMs = null)
            else -> AbLoopState(mediaId = mediaId, startMs = existingStart, endMs = clamped)
        }
        abLoopState.value = nextState
        seekIntoAbLoopIfNeeded(activePlayer, nextState)
    }

    private fun seekIntoAbLoopIfNeeded(activePlayer: Player, state: AbLoopState) {
        if (!state.isActive) return
        val startMs = state.startMs ?: return
        val endMs = state.endMs ?: return
        crossfadeTriggerJob?.cancel()
        crossfadeTriggerJob = null
        val currentPos = activePlayer.currentPosition
        if (currentPos < startMs || currentPos >= endMs) {
            activePlayer.seekTo(startMs)
        }
    }

    fun clearAbLoop() {
        abLoopState.value = AbLoopState()
    }

    override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
        val nextMediaId = mediaItem?.mediaId
        currentPlayerMediaId = nextMediaId
        if (currentSkipSegmentsVideoId.value != null && currentSkipSegmentsVideoId.value != nextMediaId) {
            clearCurrentSkipSegments()
        }
        val loopMediaId = abLoopState.value.mediaId
        if (loopMediaId != null && loopMediaId != nextMediaId) {
            clearAbLoop()
        }
        if (activeCachingMediaId != null && activeCachingMediaId != nextMediaId) {
            activeTrackCacheJob?.cancel()
            activeCachingMediaId = null
        }
        YTPlayerUtils.rememberTrackMetadata(mediaItem?.metadata)
        preloadArtworkForNotification(
            mediaItem?.mediaMetadata?.artworkUri?.toString()
                ?: mediaItem?.metadata?.thumbnailUrl
        )
        syncActivePlaybackClient(nextMediaId)
        lastPlaybackSpeed = -1.0f
        setupLoudnessEnhancer()
        discordUpdateJob?.cancel()
        consecutivePlaybackErr = 0

        if (dataStore.get(AutoLoadMoreKey, true) &&
            !togetherManager.isGuestActiveOrJoining &&
            reason != Player.MEDIA_ITEM_TRANSITION_REASON_REPEAT &&
            player.mediaItemCount - player.currentMediaItemIndex <= 5 &&
            currentQueue.hasNextPage() &&
            !(dataStore.get(DisableLoadMoreWhenRepeatAllKey, false) && player.repeatMode == REPEAT_MODE_ALL)
        ) {
            scope.launch(SilentHandler) {
                val mediaItems = currentQueue.nextPage().filterExplicit(dataStore.get(HideExplicitKey, false))
                if (player.playbackState != STATE_IDLE) {
                    player.addMediaItems(mediaItems.drop(1))
                    schedulePrewarmNextTrack()
                }
            }
        }

        updateWakeModeForCurrentTrack()
        schedulePrewarmNextTrack()

        if (dataStore.get(PersistentQueueKey, true)) {
            scheduleSaveQueueToDisk(500L)
        }
        scheduleCrossfade()
    }

    override fun onPlaybackStateChanged(@Player.State playbackState: Int) {
        if (dataStore.get(PersistentQueueKey, true) && playbackState != Player.STATE_BUFFERING) {
            scheduleSaveQueueToDisk(500L)
        }
        if (playbackState == Player.STATE_READY) {
            scheduleCrossfade()
        }
        if (playbackState == Player.STATE_ENDED && !isCrossfading) {
            val activeLoop = abLoopState.value
            if (abLoopEnabled.value && activeLoop.isActive && activeLoop.startMs != null &&
                (activeLoop.mediaId == null || activeLoop.mediaId == currentPlayerMediaId)
            ) {
                activePlayerFlow.value.seekTo(activeLoop.startMs)
                activePlayerFlow.value.play()
                return
            }
            scope.launch {
                delay(1000)
                if (!player.isPlaying && player.mediaItemCount == 0 && !isCrossfading) {
                    currentMediaMetadata.value = null
                    activeMediaId = null
                    currentPlaybackClient.value = null
                    isCurrentMediaLive.value = false
                }
            }
        }
    }

    override fun onAudioSessionIdChanged(audioSessionId: Int) {
        setupLoudnessEnhancer()
    }

    override fun onPositionDiscontinuity(
        oldPosition: Player.PositionInfo,
        newPosition: Player.PositionInfo,
        reason: Int,
    ) {
        if (reason == Player.DISCONTINUITY_REASON_SEEK) {
            scheduleCrossfade()
        }
    }

    override fun onTracksChanged(tracks: Tracks) {
        val mediaId = player.currentMediaItem?.mediaId ?: return
        if (mediaId.isBlank() || com.cgens67.avidtune.local.isLocalMediaId(mediaId)) return
        val fallbackFormat = buildFormatEntityFromTracks(mediaId, tracks) ?: return
        scope.launch(Dispatchers.IO) {
            if (database.format(mediaId).first() != null) return@launch
            val cachedLen = runCatching {
                val dlLen = ContentMetadata.getContentLength(downloadCache.getContentMetadata(mediaId))
                val plLen = ContentMetadata.getContentLength(playerCache.getContentMetadata(mediaId))
                when {
                    dlLen > 0L -> dlLen
                    plLen > 0L -> plLen
                    else -> 0L
                }
            }.getOrDefault(0L)
            database.query {
                upsert(
                    if (cachedLen > 0L && fallbackFormat.contentLength <= 0L) {
                        fallbackFormat.copy(contentLength = cachedLen)
                    } else {
                        fallbackFormat
                    }
                )
            }
        }
    }

    private fun buildFormatEntityFromTracks(
        mediaId: String,
        tracks: Tracks,
        contentLength: Long = 0L,
        loudnessDb: Double? = null,
    ): FormatEntity? {
        val audioFormat = tracks.groups
            .firstOrNull { it.type == C.TRACK_TYPE_AUDIO && it.isSelected }
            ?.let { group ->
                (0 until group.length)
                    .firstOrNull { group.isTrackSelected(it) }
                    ?.let { group.getTrackFormat(it) }
            } ?: return null

        val mimeType = (audioFormat.sampleMimeType ?: audioFormat.containerMimeType)
            ?.substringBefore(";")
            ?.trim()
            ?.takeIf { it.isNotBlank() }
            ?: return null
        val bitrate = listOf(audioFormat.bitrate, audioFormat.averageBitrate, audioFormat.peakBitrate)
            .firstOrNull { it > 0 }
            ?: 0
        val sampleRate = audioFormat.sampleRate.takeIf { it > 0 }
        return FormatEntity(
            id = mediaId,
            itag = 0,
            mimeType = mimeType,
            codecs = audioFormat.codecs?.trim().orEmpty(),
            bitrate = bitrate,
            sampleRate = sampleRate,
            contentLength = contentLength,
            loudnessDb = loudnessDb,
            playbackUrl = null,
        )
    }

    override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
        if (playWhenReady) {
            setupLoudnessEnhancer()
            updateWakeModeForCurrentTrack()
        } else if (dataStore.get(PersistentQueueKey, true)) {
            scheduleSaveQueueToDisk(300L)
        }
        scope.launch {
            delay(300)
            updateNotification()
        }
    }

    @RequiresApi(Build.VERSION_CODES.O)
    override fun onEvents(player: Player, events: Player.Events) {
        if (events.containsAny(
                Player.EVENT_PLAYBACK_STATE_CHANGED,
                Player.EVENT_PLAY_WHEN_READY_CHANGED,
                Player.EVENT_TIMELINE_CHANGED,
                Player.EVENT_TRACKS_CHANGED,
            )
        ) {
            scheduleCrossfade()
            val isBufferingOrReady = player.playbackState == Player.STATE_BUFFERING || player.playbackState == Player.STATE_READY
            if (isBufferingOrReady && player.playWhenReady) {
                val focusGranted = requestAudioFocus()
                if (focusGranted) {
                    openAudioEffectSession()
                }
            } else if (!isCrossfading) {
                closeAudioEffectSession()
                if (!player.playWhenReady || player.playbackState == Player.STATE_IDLE || player.playbackState == Player.STATE_ENDED) {
                    abandonAudioFocus()
                }
            }
        }

        if (events.containsAny(EVENT_TIMELINE_CHANGED, EVENT_POSITION_DISCONTINUITY)) {
            val newMetadata = player.currentMetadata
            currentPlayerMediaId = newMetadata?.id
            if (currentSkipSegmentsVideoId.value != null && currentSkipSegmentsVideoId.value != newMetadata?.id) {
                clearCurrentSkipSegments()
            }
            currentMediaMetadata.value = newMetadata
            if (activeMediaId != newMetadata?.id) {
                syncActivePlaybackClient(newMetadata?.id)
                schedulePrewarmNextTrack()
            } else {
                updateCurrentMediaLiveState(newMetadata?.id)
            }
            scope.launch {
                delay(200)
                updateNotification()
            }
        }

        if (events.containsAny(
                Player.EVENT_PLAYBACK_STATE_CHANGED,
                Player.EVENT_PLAY_WHEN_READY_CHANGED,
                Player.EVENT_MEDIA_ITEM_TRANSITION,
                Player.EVENT_SHUFFLE_MODE_ENABLED_CHANGED,
                Player.EVENT_REPEAT_MODE_CHANGED,
                Player.EVENT_IS_PLAYING_CHANGED,
            )
        ) {
            MusicWidget.updateAllWidgets(this)
        }

        if (events.containsAny(
                Player.EVENT_PLAYBACK_STATE_CHANGED,
                Player.EVENT_MEDIA_ITEM_TRANSITION,
                Player.EVENT_IS_PLAYING_CHANGED,
                Player.EVENT_POSITION_DISCONTINUITY,
                Player.EVENT_PLAYBACK_PARAMETERS_CHANGED,
                Player.EVENT_TIMELINE_CHANGED,
            ) && this.player === player
        ) {
            val durMs = player.duration.takeIf { it != C.TIME_UNSET && it > 0L } ?: 0L
            LiveWaveformState.updatePlaybackClock(
                mediaId = player.currentMediaItem?.mediaId,
                positionMs = player.currentPosition,
                durationMs = durMs,
                speed = player.playbackParameters.speed,
                isPlaying = player.isPlaying,
            )
        }

        if (events.containsAny(Player.EVENT_IS_PLAYING_CHANGED)) {
            isPlayerPlayingFlow.value = player.isPlaying
            updateWakeModeForCurrentTrack()
            if (player.isPlaying) {
                currentSong.value?.let { song ->
                    scope.launch {
                        discordRpc?.updateSong(song, player.currentPosition, player.playbackParameters.speed, dataStore.get(DiscordUseDetailsKey, false))
                    }
                }
            } else if (!isCrossfading && !events.containsAny(Player.EVENT_POSITION_DISCONTINUITY, Player.EVENT_MEDIA_ITEM_TRANSITION)) {
                scope.launch {
                    discordRpc?.stopActivity()
                }
            }
        }
    }

    override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
        updateNotification()
        if (shuffleModeEnabled) {
            if (player.mediaItemCount == 0) return
            val shuffledIndices = IntArray(player.mediaItemCount) { it }
            shuffledIndices.shuffle()
            shuffledIndices[shuffledIndices.indexOf(player.currentMediaItemIndex)] = shuffledIndices[0]
            shuffledIndices[0] = player.currentMediaItemIndex
            player.setShuffleOrder(DefaultShuffleOrder(shuffledIndices, System.currentTimeMillis()))
        }
        if (dataStore.get(PersistentQueueKey, true)) {
            scheduleSaveQueueToDisk(300L)
        }
        schedulePrewarmNextTrack()
    }

    override fun onRepeatModeChanged(repeatMode: Int) {
        updateNotification()
        scope.launch {
            dataStore.edit { settings ->
                settings[RepeatModeKey] = repeatMode
            }
        }
        if (dataStore.get(PersistentQueueKey, true)) {
            scheduleSaveQueueToDisk(300L)
        }
        schedulePrewarmNextTrack()
    }

    override fun onPlayerError(error: PlaybackException) {
        super.onPlayerError(error)
        Log.e(TAG, "Player error: ${error.errorCodeName}, message: ${error.message}", error)

        val failedMediaId = player.currentMediaItem?.mediaId
        val failedClient = currentPlaybackClient.value
            ?: failedMediaId?.let { YTPlayerUtils.getRememberedPlaybackClient(this, it) }
            ?: failedMediaId?.let { YTPlayerUtils.getLastAttemptedClient(it) }
        failedMediaId?.let { id ->
            songUrlCache.remove(id)
            runCatching { playerCache.removeResource(id) }
        }

        val httpCode = generateSequence<Throwable>(error.cause) { it.cause }
            .filterIsInstance<HttpDataSource.InvalidResponseCodeException>()
            .firstOrNull()
            ?.responseCode

        if (httpCode in setOf(403, 404, 410) && failedMediaId != null) {
            YTPlayerUtils.markClientFailed(failedMediaId, failedClient)
            YTPlayerUtils.clearRememberedPlaybackClient(this, failedMediaId)
            YTPlayerUtils.clearStreamHeaders(failedMediaId)
            currentPlaybackClient.value = null
            if (consecutivePlaybackErr < 6 && isNetworkConnected.value) {
                consecutivePlaybackErr++
                Timber.tag(TAG).w("HTTP $httpCode on client=${failedClient ?: "unknown"} for $failedMediaId; retrying with next fallback client (attempt $consecutivePlaybackErr)")
                player.prepare()
                player.play()
                return
            }
        }

        val isEofOrParseError = error.cause is java.io.EOFException ||
            error.cause?.cause is java.io.EOFException ||
            error.errorCode == PlaybackException.ERROR_CODE_PARSING_CONTAINER_MALFORMED ||
            error.errorCode == PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED ||
            error.errorCode == PlaybackException.ERROR_CODE_IO_READ_POSITION_OUT_OF_RANGE
        if (isEofOrParseError && consecutivePlaybackErr < 2 && isNetworkConnected.value) {
            consecutivePlaybackErr++
            player.prepare()
            player.play()
            return
        }

        val isConnectionError = (error.cause?.cause is PlaybackException) &&
            (error.cause?.cause as PlaybackException).errorCode == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED
        if (!isNetworkConnected.value || isConnectionError) {
            waitOnNetworkError()
            return
        }
        if (dataStore.get(AutoSkipNextOnErrorKey, false)) {
            skipOnError()
        } else {
            stopOnError()
        }
    }

    private val songUrlCache = java.util.concurrent.ConcurrentHashMap<String, Pair<String, Long>>()

    private fun updateCurrentMediaLiveState(mediaId: String?) {
        val timelineWindowLive = runCatching {
            val active = if (::multiDeviceController.isInitialized) multiDeviceController.activePlayerFlow.value else player
            val tl = active.currentTimeline
            val idx = active.currentMediaItemIndex
            !tl.isEmpty && idx in 0 until tl.windowCount && tl.getWindow(idx, Timeline.Window()).isLive
        }.getOrDefault(false)
        isCurrentMediaLive.value = timelineWindowLive || isMediaLive(mediaId)
    }

    private fun syncActivePlaybackClient(mediaId: String?) {
        activeMediaId = mediaId
        updateCurrentMediaLiveState(mediaId)
        if (mediaId.isNullOrBlank()) {
            currentPlaybackClient.value = null
            return
        }
        val remembered = YTPlayerUtils.getRememberedPlaybackClient(this, mediaId)
        if (!remembered.isNullOrBlank()) {
            currentPlaybackClient.value = remembered
            return
        }
        val isDownloaded = runCatching {
            val len = ContentMetadata.getContentLength(downloadCache.getContentMetadata(mediaId))
            len > 0L && downloadCache.isCached(mediaId, 0L, len)
        }.getOrDefault(false)
        val isCached = !isDownloaded && runCatching {
            val len = ContentMetadata.getContentLength(playerCache.getContentMetadata(mediaId))
            len > 0L && playerCache.isCached(mediaId, 0L, len)
        }.getOrDefault(false)
        currentPlaybackClient.value = when {
            isDownloaded -> getString(R.string.offline)
            isCached -> getString(R.string.cached)
            else -> null
        }
    }

    private fun preloadArtworkForNotification(artworkUrl: String?) {
        val rawUrl = artworkUrl?.takeIf { it.isNotBlank() } ?: return
        val candidates = linkedSetOf(rawUrl)
        val resizedUrl = rawUrl.resize(coverResolution.size, coverResolution.size)
        if (resizedUrl != rawUrl) {
            candidates.add(resizedUrl)
        }
        candidates.forEach { url ->
            imageLoader.enqueue(
                ImageRequest.Builder(this)
                    .data(url)
                    .allowHardware(false)
                    .memoryCachePolicy(CachePolicy.ENABLED)
                    .diskCachePolicy(CachePolicy.ENABLED)
                    .build()
            )
        }
    }

    fun refreshLocalMediaMetadata(item: com.cgens67.avidtune.local.LocalMediaItem) {
        val updatedMetadata = com.cgens67.avidtune.local.LocalMediaManager.toMediaMetadata(item)
        YTPlayerUtils.rememberTrackMetadata(updatedMetadata)
        val cleanTargetUriString = com.cgens67.avidtune.local.stripArtworkVersion(item.uriString)
        val artistDisplay = updatedMetadata.artists.joinToString(", ") { it.name }.ifBlank { "Local file" }

        scope.launch(Dispatchers.IO) {
            val existingSong = database.getSongById(item.playbackMediaId)
                ?: database.getSongById(cleanTargetUriString)
            if (existingSong != null) {
                database.update(existingSong, updatedMetadata.copy(id = existingSong.id))
            }
        }

        scope.launch(Dispatchers.Main) {
            var replacedAny = false
            var replacedActive = false
            val currentIdx = player.currentMediaItemIndex
            for (i in 0 until player.mediaItemCount) {
                val existing = player.getMediaItemAt(i)
                val existingRawUri = existing.localConfiguration?.uri?.toString()
                    ?.let { com.cgens67.avidtune.local.stripArtworkVersion(it) }
                val matches = existing.mediaId == item.playbackMediaId ||
                    existing.mediaId == cleanTargetUriString ||
                    existingRawUri == cleanTargetUriString
                if (matches) {
                    val slotMetadata = updatedMetadata.copy(id = existing.mediaId)
                    val itemForSlot = MediaItem.Builder()
                        .setMediaId(existing.mediaId)
                        .setUri(existing.localConfiguration?.uri ?: item.uri)
                        .setCustomCacheKey(existing.localConfiguration?.customCacheKey ?: existing.mediaId)
                        .setTag(slotMetadata)
                        .setMediaMetadata(
                            androidx.media3.common.MediaMetadata.Builder()
                                .setTitle(slotMetadata.title)
                                .setArtist(artistDisplay)
                                .setSubtitle(artistDisplay)
                                .setAlbumTitle(slotMetadata.album?.title)
                                .setArtworkUri(slotMetadata.thumbnailUrl?.toUri())
                                .setMediaType(androidx.media3.common.MediaMetadata.MEDIA_TYPE_MUSIC)
                                .build()
                        )
                        .build()
                    player.replaceMediaItem(i, itemForSlot)
                    replacedAny = true
                    if (i == currentIdx) {
                        replacedActive = true
                    }
                }
            }

            val activeMetaId = currentMediaMetadata.value?.id
            val activePlayerId = player.currentMediaItem?.mediaId
            val currentMatches = replacedActive ||
                activeMetaId == item.playbackMediaId ||
                activeMetaId == cleanTargetUriString ||
                activePlayerId == item.playbackMediaId ||
                activePlayerId == cleanTargetUriString

            if (currentMatches) {
                val preservedId = activeMetaId ?: activePlayerId ?: updatedMetadata.id
                val activeMeta = updatedMetadata.copy(id = preservedId)
                currentMediaMetadata.value = activeMeta
                preloadArtworkForNotification(activeMeta.thumbnailUrl)
                updateNotification()
                MusicWidget.updateAllWidgets(this@MusicService)
            }

            if (replacedAny && dataStore.get(PersistentQueueKey, true)) {
                forceSaveQueueSnapshot = true
                scheduleSaveQueueToDisk(300L)
            }
        }
    }

    private fun isCacheBlockedByWifiPreference(): Boolean =
        dataStore.get(CacheOnlyOnWifiKey, false) &&
            runCatching { connectivityManager.isActiveNetworkMetered }.getOrDefault(false)

    private fun scheduleCompleteActiveTrackCache(mediaId: String, streamUrl: String) {
        if (mediaId.isBlank() || streamUrl.isBlank()) return
        if (mediaId.startsWith("local:") || mediaId.startsWith("content://") || mediaId.startsWith("file://")) return
        if (mediaId != activeMediaId) return
        if (activeCachingMediaId == mediaId && activeTrackCacheJob?.isActive == true) return
        if (isMediaLive(mediaId) || YTPlayerUtils.isHlsUrl(streamUrl)) return
        if ((dataStore[MaxSongCacheSizeKey] ?: 1024) == 0) return
        if (isCacheBlockedByWifiPreference()) return

        activeTrackCacheJob?.cancel()
        activeCachingMediaId = mediaId
        activeTrackCacheJob = scope.launch(Dispatchers.IO) {
            try {
                delay(1_800L)
                if (mediaId != activeMediaId || !isNetworkConnected.value || isMediaLive(mediaId) || isCacheBlockedByWifiPreference()) {
                    return@launch
                }
                if (!::playerCacheDataSourceFactory.isInitialized) return@launch

                val downloadLen = runCatching {
                    ContentMetadata.getContentLength(downloadCache.getContentMetadata(mediaId))
                }.getOrDefault(0L)
                if (downloadLen > 0L && runCatching { downloadCache.isCached(mediaId, 0L, downloadLen) }.getOrDefault(false)) {
                    return@launch
                }

                val playerLen = runCatching {
                    ContentMetadata.getContentLength(playerCache.getContentMetadata(mediaId))
                }.getOrDefault(0L)
                if (playerLen > 0L && runCatching { playerCache.isCached(mediaId, 0L, playerLen) }.getOrDefault(false)) {
                    return@launch
                }

                val spec = DataSpec.Builder()
                    .setUri(streamUrl.toUri())
                    .setKey(mediaId)
                    .setPosition(0L)
                    .setLength(C.LENGTH_UNSET.toLong())
                    .build()
                val writer = CacheWriter(
                    playerCacheDataSourceFactory.createDataSource(),
                    spec,
                    null,
                    null,
                )
                currentCoroutineContext().job.invokeOnCompletion {
                    writer.cancel()
                }
                writer.cache()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Timber.tag(TAG).d(e, "Background full track cache did not finish for $mediaId")
            } finally {
                if (activeCachingMediaId == mediaId) {
                    activeCachingMediaId = null
                }
            }
        }
    }

    private fun schedulePrewarmNextTrack() {
        if (!isNetworkConnected.value) return
        nextTrackPrewarmJob?.cancel()
        nextTrackPrewarmJob = scope.launch(Dispatchers.Main) {
            delay(350)
            val nextIdx = player.nextMediaItemIndex
            if (nextIdx == C.INDEX_UNSET || nextIdx !in 0 until player.mediaItemCount) return@launch
            val nextItem = player.getMediaItemAt(nextIdx)
            val nextId = nextItem.mediaId
            if (nextId.isBlank() || nextId == activeMediaId) return@launch
            if (nextId.startsWith("local:") || nextId.startsWith("content://") || nextId.startsWith("file://")) return@launch
            preloadArtworkForNotification(
                nextItem.mediaMetadata.artworkUri?.toString()
                    ?: nextItem.metadata?.thumbnailUrl
            )
            if (isMediaLive(nextId)) return@launch
            if (isCacheBlockedByWifiPreference()) return@launch
            YTPlayerUtils.rememberTrackMetadata(nextItem.metadata)

            withContext(Dispatchers.IO) {
                val downloadLen = runCatching {
                    ContentMetadata.getContentLength(downloadCache.getContentMetadata(nextId))
                }.getOrDefault(0L)
                if (downloadLen > 0L && runCatching { downloadCache.isCached(nextId, 0L, downloadLen) }.getOrDefault(false)) {
                    return@withContext
                }

                val playerLen = runCatching {
                    ContentMetadata.getContentLength(playerCache.getContentMetadata(nextId))
                }.getOrDefault(0L)
                if (playerLen > 0L && runCatching { playerCache.isCached(nextId, 0L, playerLen) }.getOrDefault(false)) {
                    return@withContext
                }

                val cachedUrl = songUrlCache[nextId]?.takeIf { it.second > System.currentTimeMillis() }?.first
                if (YTPlayerUtils.isHlsUrl(cachedUrl)) {
                    liveMediaIds.add(nextId)
                    return@withContext
                }
                var streamUrlToPrewarm = cachedUrl
                var expectedContentLength = playerLen
                if (streamUrlToPrewarm == null) {
                    val playbackData = YTPlayerUtils.playerResponseForPlayback(
                        nextId,
                        audioQuality = audioQuality,
                        connectivityManager = connectivityManager,
                        context = this@MusicService,
                    ).getOrNull() ?: return@withContext

                    val format = playbackData.format
                    val resolvedUrl = playbackData.streamUrl
                    val isLive = playbackData.isLive || YTPlayerUtils.isHlsUrl(resolvedUrl)
                    if (isLive) {
                        liveMediaIds.add(nextId)
                        MusicVideoEngine.onLiveStreamResolved(
                            nextId,
                            resolvedUrl,
                            playbackData.clientName,
                            playbackData.musicVideoType,
                        )
                        return@withContext
                    } else {
                        MusicVideoEngine.onVideoTypeResolved(nextId, playbackData.musicVideoType)
                    }
                    YTPlayerUtils.rememberPlaybackClient(this@MusicService, nextId, playbackData.clientName)
                    songUrlCache[nextId] = resolvedUrl to System.currentTimeMillis() + (playbackData.streamExpiresInSeconds * 1000L)
                    streamUrlToPrewarm = resolvedUrl
                    expectedContentLength = format.contentLength ?: 0L

                    val prevFormat = runCatching { database.format(nextId).first() }.getOrNull()
                    val existingPlayerBytes = runCatching {
                        playerCache.getCachedBytes(nextId, 0L, Long.MAX_VALUE)
                    }.getOrDefault(0L)
                    if (existingPlayerBytes > 0L) {
                        val sameLen = playerLen > 0L && expectedContentLength > 0L && playerLen == expectedContentLength
                        val sameItag = prevFormat != null && prevFormat.itag == format.itag
                        if (!sameLen || !sameItag) {
                            runCatching { playerCache.removeResource(nextId) }
                        }
                    }

                    scope.launch(Dispatchers.IO) {
                        database.query {
                            upsert(
                                FormatEntity(
                                    id = nextId,
                                    itag = format.itag,
                                    mimeType = format.mimeType.substringBefore(";").trim(),
                                    codecs = format.mimeType.split("codecs=").getOrNull(1)?.removeSurrounding("\"")?.trim() ?: "",
                                    bitrate = format.bitrate,
                                    sampleRate = format.audioSampleRate,
                                    contentLength = format.contentLength ?: 0L,
                                    loudnessDb = playbackData.audioConfig?.loudnessDb,
                                    playbackUrl = resolvedUrl
                                )
                            )
                        }
                        recoverSong(nextId, playbackData)
                    }
                }

                // Pre-buffer opening bytes of the next track into playerCache for instant gapless handoff.
                if (streamUrlToPrewarm != null &&
                    (dataStore[MaxSongCacheSizeKey] ?: 1024) != 0 &&
                    ::playerCacheDataSourceFactory.isInitialized &&
                    !isCacheBlockedByWifiPreference()
                ) {
                    val prewarmTargetBytes = if (expectedContentLength > 0L) {
                        minOf(expectedContentLength, NEXT_TRACK_PREWARM_BYTES)
                    } else {
                        NEXT_TRACK_PREWARM_BYTES
                    }
                    val alreadyPrewarmed = runCatching {
                        playerCache.isCached(nextId, 0L, prewarmTargetBytes)
                    }.getOrDefault(false)
                    if (!alreadyPrewarmed && currentCoroutineContext().isActive && nextId != currentPlayerMediaId) {
                        val spec = DataSpec.Builder()
                            .setUri(streamUrlToPrewarm.toUri())
                            .setKey(nextId)
                            .setPosition(0L)
                            .setLength(prewarmTargetBytes)
                            .build()
                        val writer = CacheWriter(
                            playerCacheDataSourceFactory.createDataSource(),
                            spec,
                            null,
                            null,
                        )
                        currentCoroutineContext().job.invokeOnCompletion {
                            writer.cancel()
                        }
                        runCatching { writer.cache() }.onFailure { e ->
                            if (e is CancellationException) throw e
                            Timber.tag(TAG).d(e, "Next-track pre-buffer skipped for $nextId")
                        }
                    }
                }
            }
        }
    }

    private fun createCacheDataSource(): DataSource.Factory {
        val userAgent = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"
        val upstreamFactory = DefaultDataSource.Factory(
            this,
            OkHttpDataSource.Factory(
                OkHttpClient.Builder()
                    .proxy(YouTube.proxy)
                    .retryOnConnectionFailure(true)
                    .connectTimeout(30, TimeUnit.SECONDS)
                    .readTimeout(30, TimeUnit.SECONDS)
                    .addInterceptor { chain ->
                        val req = chain.request()
                        val host = req.url.host
                        when {
                            host.endsWith("saavncdn.com") || host.endsWith("jio.com") || host.endsWith("jiosaavn.com") -> {
                                chain.proceed(
                                    req.newBuilder()
                                        .header("Referer", "https://www.jiosaavn.com/")
                                        .header("Origin", "https://www.jiosaavn.com")
                                        .build()
                                )
                            }
                            host.endsWith("googlevideo.com") -> {
                                val clientHeaders = YTPlayerUtils.resolveMediaRequestHeaders(
                                    url = req.url,
                                    activeMediaId = currentPlayerMediaId ?: activeMediaId ?: resolvingMediaId,
                                )
                                if (clientHeaders.isNotEmpty()) {
                                    val builder = req.newBuilder()
                                    clientHeaders.forEach { (key, value) ->
                                        builder.header(key, value)
                                    }
                                    chain.proceed(builder.build())
                                } else {
                                    chain.proceed(req)
                                }
                            }
                            else -> chain.proceed(req)
                        }
                    }
                    .build()
            ).setUserAgent(userAgent)
        )
        upstreamHttpDataSourceFactory = upstreamFactory

        playerCacheDataSourceFactory = CacheDataSource.Factory()
            .setCache(playerCache)
            .setUpstreamDataSourceFactory(upstreamFactory)
            .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)

        return CacheDataSource.Factory()
            .setCache(downloadCache)
            .setUpstreamDataSourceFactory(playerCacheDataSourceFactory)
            .setCacheWriteDataSinkFactory(null)
            .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)
    }

    private fun createMediaSourceFactory(): androidx.media3.exoplayer.source.MediaSource.Factory {
        val progressiveFactory = DefaultMediaSourceFactory(
            createDataSourceFactory(),
            DefaultExtractorsFactory()
                .setConstantBitrateSeekingEnabled(true)
        ).setLoadErrorHandlingPolicy(
            DefaultLoadErrorHandlingPolicy(3)
        )
        val hlsUpstream = upstreamHttpDataSourceFactory ?: DefaultDataSource.Factory(this)
        return LivestreamMediaSourceFactory(
            progressiveFactory = progressiveFactory,
            hlsUpstreamFactory = hlsUpstream,
            resolveStreamKind = ::resolveStreamKindForMediaSource,
            resolveStreamKindFast = ::peekResolvedStreamKindForMediaSource,
        ).setLoadErrorHandlingPolicy(
            DefaultLoadErrorHandlingPolicy(3)
        )
    }

    private fun peekResolvedStreamKindForMediaSource(mediaId: String): ResolvedStreamKind? {
        if (mediaId.startsWith("local:") || mediaId.startsWith("content://") || mediaId.startsWith("file://")) {
            return ResolvedStreamKind.Progressive
        }
        val cachedUrl = songUrlCache[mediaId]?.takeIf { it.second > System.currentTimeMillis() }?.first
        if (cachedUrl != null) {
            return if (isMediaLive(mediaId) || YTPlayerUtils.isHlsUrl(cachedUrl)) {
                ResolvedStreamKind.HlsLive(cachedUrl)
            } else {
                ResolvedStreamKind.Progressive
            }
        }
        val downloadContentLength = runCatching {
            ContentMetadata.getContentLength(downloadCache.getContentMetadata(mediaId))
        }.getOrDefault(0L)
        if (downloadContentLength > 0L && runCatching { downloadCache.isCached(mediaId, 0L, downloadContentLength) }.getOrDefault(false)) {
            return ResolvedStreamKind.Progressive
        }
        val playerContentLength = runCatching {
            ContentMetadata.getContentLength(playerCache.getContentMetadata(mediaId))
        }.getOrDefault(0L)
        if (playerContentLength > 0L && runCatching { playerCache.isCached(mediaId, 0L, playerContentLength) }.getOrDefault(false)) {
            return ResolvedStreamKind.Progressive
        }
        return null
    }

    private suspend fun resolveStreamKindForMediaSource(mediaId: String): ResolvedStreamKind {
        if (mediaId.startsWith("local:") || mediaId.startsWith("content://") || mediaId.startsWith("file://")) {
            return ResolvedStreamKind.Progressive
        }
        val downloadContentLength = runCatching {
            ContentMetadata.getContentLength(downloadCache.getContentMetadata(mediaId))
        }.getOrDefault(0L)
        val isFullyDownloaded = downloadContentLength > 0L && runCatching {
            downloadCache.isCached(mediaId, 0L, downloadContentLength)
        }.getOrDefault(false)

        val playerContentLength = runCatching {
            ContentMetadata.getContentLength(playerCache.getContentMetadata(mediaId))
        }.getOrDefault(0L)
        val isFullyPlayerCached = playerContentLength > 0L && runCatching {
            playerCache.isCached(mediaId, 0L, playerContentLength)
        }.getOrDefault(false)

        val cachedUrl = songUrlCache[mediaId]?.takeIf { it.second > System.currentTimeMillis() }?.first
        if (cachedUrl != null) {
            val isHls = isMediaLive(mediaId) || YTPlayerUtils.isHlsUrl(cachedUrl)
            if (isHls) {
                liveMediaIds.add(mediaId)
                if (mediaId == activeMediaId || activeMediaId == null) {
                    activeMediaId = mediaId
                    isCurrentMediaLive.value = true
                }
                MusicVideoEngine.onLiveStreamResolved(
                    mediaId,
                    cachedUrl,
                    YTPlayerUtils.getRememberedPlaybackClient(this@MusicService, mediaId),
                )
                return ResolvedStreamKind.HlsLive(cachedUrl)
            }
            if (!isFullyDownloaded && !isFullyPlayerCached) {
                val existingCachedBytes = runCatching {
                    playerCache.getCachedBytes(mediaId, 0L, Long.MAX_VALUE)
                }.getOrDefault(0L)
                if (existingCachedBytes > 0L && playerContentLength <= 0L) {
                    runCatching { playerCache.removeResource(mediaId) }
                }
                if (mediaId == activeMediaId) {
                    scheduleCompleteActiveTrackCache(mediaId, cachedUrl)
                }
            }
            return ResolvedStreamKind.Progressive
        }

        if (isFullyDownloaded || isFullyPlayerCached) {
            return ResolvedStreamKind.Progressive
        }

        val existingCachedBytes = runCatching {
            playerCache.getCachedBytes(mediaId, 0L, Long.MAX_VALUE)
        }.getOrDefault(0L)
        val prevFormat = if (existingCachedBytes > 0L) {
            runCatching { database.format(mediaId).first() }.getOrNull()
        } else null

        val playbackData = resolvePlaybackStreamData(mediaId)
        val isLive = playbackData.isLive || YTPlayerUtils.isHlsUrl(playbackData.streamUrl)
        if (existingCachedBytes > 0L) {
            val expectedLength = playbackData.format.contentLength ?: -1L
            val sameLen = playerContentLength > 0L &&
                expectedLength > 0L &&
                playerContentLength == expectedLength
            val sameItag = prevFormat != null && prevFormat.itag == playbackData.format.itag
            if (isLive || !sameLen || !sameItag) {
                runCatching { playerCache.removeResource(mediaId) }
            }
        }
        return if (isLive) {
            ResolvedStreamKind.HlsLive(playbackData.streamUrl)
        } else {
            if (mediaId == activeMediaId || activeMediaId == null) {
                scheduleCompleteActiveTrackCache(mediaId, playbackData.streamUrl)
            }
            ResolvedStreamKind.Progressive
        }
    }

    private suspend fun resolvePlaybackStreamData(mediaId: String): YTPlayerUtils.PlaybackData {
        val ytLogTag = "YouTube"
        resolvingMediaId = mediaId
        try {
            val playbackData = YTPlayerUtils.playerResponseForPlayback(
                mediaId,
                audioQuality = audioQuality,
                connectivityManager = connectivityManager,
                context = this@MusicService,
            ).getOrElse { throwable ->
                when (throwable) {
                    is CancellationException -> throw throwable
                    is PlaybackException -> throw throwable
                    is ConnectException, is UnknownHostException -> {
                        throw PlaybackException(
                            getString(R.string.error_no_internet),
                            throwable,
                            PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED
                        )
                    }
                    is SocketTimeoutException -> {
                        throw PlaybackException(
                            getString(R.string.error_timeout),
                            throwable,
                            PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT
                        )
                    }
                    else -> throw PlaybackException(
                        getString(R.string.error_unknown),
                        throwable,
                        PlaybackException.ERROR_CODE_REMOTE_ERROR
                    )
                }
            }

            val format = playbackData.format
            val loudnessDb = playbackData.audioConfig?.loudnessDb
            val streamUrl = playbackData.streamUrl
            val isLive = playbackData.isLive || YTPlayerUtils.isHlsUrl(streamUrl)

            if (isLive) {
                liveMediaIds.add(mediaId)
            } else {
                liveMediaIds.remove(mediaId)
            }

            YTPlayerUtils.rememberPlaybackClient(this@MusicService, mediaId, playbackData.clientName)
            val isCurrentTrack = mediaId == currentPlayerMediaId || currentPlayerMediaId == null
            if (isCurrentTrack) {
                activeMediaId = mediaId
                currentPlaybackClient.value = playbackData.clientName
                isCurrentMediaLive.value = isLive
            }

            if (isLive) {
                MusicVideoEngine.onLiveStreamResolved(
                    mediaId,
                    streamUrl,
                    playbackData.clientName,
                    playbackData.musicVideoType,
                )
            } else {
                MusicVideoEngine.onVideoTypeResolved(mediaId, playbackData.musicVideoType)
            }
            songUrlCache[mediaId] = streamUrl to System.currentTimeMillis() + (playbackData.streamExpiresInSeconds * 1000L)

            scope.launch(Dispatchers.IO) {
                database.query {
                    upsert(
                        FormatEntity(
                            id = mediaId,
                            itag = format.itag,
                            mimeType = format.mimeType.substringBefore(";").trim(),
                            codecs = format.mimeType.split("codecs=").getOrNull(1)?.removeSurrounding("\"")?.trim() ?: "",
                            bitrate = format.bitrate,
                            sampleRate = format.audioSampleRate,
                            contentLength = format.contentLength ?: 0L,
                            loudnessDb = loudnessDb,
                            playbackUrl = streamUrl
                        )
                    )
                }
                recoverSong(mediaId, playbackData)
            }

            return playbackData
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Timber.tag(ytLogTag).e(e, "Stream resolution failed for $mediaId")
            throw e
        }
    }

    private fun createDataSourceFactory(): DataSource.Factory {
        val cacheFactory = createCacheDataSource()
        val localFactory = DefaultDataSource.Factory(this)
        val routingUpstreamFactory = DataSource.Factory {
            val cacheDs = cacheFactory.createDataSource()
            val localDs = localFactory.createDataSource()
            object : DataSource {
                private var active: DataSource = cacheDs
                override fun addTransferListener(transferListener: TransferListener) {
                    cacheDs.addTransferListener(transferListener)
                    localDs.addTransferListener(transferListener)
                }

                override fun open(dataSpec: DataSpec): Long {
                    val scheme = dataSpec.uri.scheme?.lowercase()
                    active = if (scheme == "content" || scheme == "file" || scheme == "android.resource") {
                        localDs
                    } else {
                        cacheDs
                    }
                    return active.open(dataSpec)
                }

                override fun read(buffer: ByteArray, offset: Int, length: Int): Int =
                    active.read(buffer, offset, length)

                override fun getUri(): Uri? = active.uri

                override fun getResponseHeaders(): Map<String, List<String>> = active.responseHeaders

                override fun close() = active.close()
            }
        }
        return ResolvingDataSource.Factory(routingUpstreamFactory) { dataSpec ->
            val scheme = dataSpec.uri.scheme?.lowercase()
            if (scheme == "content" || scheme == "file" || scheme == "android.resource") {
                return@Factory dataSpec
            }
            val rawKey = dataSpec.key
            if (rawKey != null && rawKey.startsWith("local:")) {
                return@Factory dataSpec.withUri(rawKey.removePrefix("local:").toUri())
            }
            if (rawKey != null && (rawKey.startsWith("content://") || rawKey.startsWith("file://"))) {
                return@Factory dataSpec.withUri(rawKey.toUri())
            }
            if (scheme == "http" || scheme == "https") {
                return@Factory dataSpec
            }

            val mediaId = rawKey ?: error("No media id")

            val downloadContentLength = ContentMetadata.getContentLength(downloadCache.getContentMetadata(mediaId))
            val isFullyDownloaded = downloadContentLength > 0L && downloadCache.isCached(mediaId, 0L, downloadContentLength)

            val playerContentLength = ContentMetadata.getContentLength(playerCache.getContentMetadata(mediaId))
            val isFullyPlayerCached = playerContentLength > 0L && playerCache.isCached(mediaId, 0L, playerContentLength)

            songUrlCache[mediaId]?.takeIf { it.second > System.currentTimeMillis() }?.let { cached ->
                if (mediaId == activeMediaId) {
                    syncActivePlaybackClient(mediaId)
                    if (!isFullyDownloaded && !isFullyPlayerCached) {
                        scheduleCompleteActiveTrackCache(mediaId, cached.first)
                    }
                }
                scope.launch(Dispatchers.IO) {
                    recoverSong(mediaId)
                }
                return@Factory dataSpec.withUri(cached.first.toUri())
            }

            if (isFullyDownloaded || isFullyPlayerCached) {
                if (mediaId == activeMediaId) {
                    syncActivePlaybackClient(mediaId)
                }
                scope.launch(Dispatchers.IO) {
                    recoverSong(mediaId)
                }
                return@Factory dataSpec
            }

            val playbackData = runBlocking(Dispatchers.IO) {
                resolvePlaybackStreamData(mediaId)
            }
            if (mediaId == activeMediaId && !playbackData.isLive && !YTPlayerUtils.isHlsUrl(playbackData.streamUrl)) {
                scheduleCompleteActiveTrackCache(mediaId, playbackData.streamUrl)
            }
            dataSpec.withUri(playbackData.streamUrl.toUri())
        }
    }

    private fun createRenderersFactory(
        eqProcessor: CustomEqualizerAudioProcessor,
        silenceProcessor: SilenceSkippingAudioProcessor,
        sonicProcessor: SonicAudioProcessor,
        waveformProcessor: WaveformAudioProcessor,
    ) =
        object : DefaultRenderersFactory(this) {
            init {
                setEnableDecoderFallback(true)
            }
            override fun buildAudioSink(
                context: Context,
                enableFloatOutput: Boolean,
                enableAudioTrackPlaybackParams: Boolean,
            ): androidx.media3.exoplayer.audio.AudioSink =
                DefaultAudioSink.Builder(this@MusicService)
                    .setEnableFloatOutput(enableFloatOutput)
                    .setEnableAudioTrackPlaybackParams(enableAudioTrackPlaybackParams)
                    .setEnableOnAudioPositionAdvancingFix(true)
                    .setAudioProcessorChain(
                        object : DefaultAudioSink.AudioProcessorChain {
                            private val processors: Array<AudioProcessor> = arrayOf(
                                eqProcessor,
                                silenceProcessor,
                                sonicProcessor,
                                waveformProcessor,
                            )

                            override fun getAudioProcessors(): Array<AudioProcessor> = processors

                            override fun applyPlaybackParameters(
                                playbackParameters: PlaybackParameters,
                            ): PlaybackParameters {
                                sonicProcessor.setSpeed(playbackParameters.speed)
                                sonicProcessor.setPitch(playbackParameters.pitch)
                                return playbackParameters
                            }

                            override fun applySkipSilenceEnabled(skipSilenceEnabled: Boolean): Boolean {
                                silenceProcessor.setEnabled(skipSilenceEnabled)
                                return skipSilenceEnabled
                            }

                            override fun getMediaDuration(playoutDuration: Long): Long =
                                if (sonicProcessor.isActive) {
                                    sonicProcessor.getMediaDuration(playoutDuration)
                                } else {
                                    playoutDuration
                                }

                            override fun getSkippedOutputFrameCount(): Long =
                                silenceProcessor.skippedFrames
                        }
                    ).build()
        }

    override fun onPlaybackStatsReady(eventTime: AnalyticsListener.EventTime, playbackStats: PlaybackStats) {
        val mediaItem = eventTime.timeline.getWindow(eventTime.windowIndex, Timeline.Window()).mediaItem
        if (playbackStats.totalPlayTimeMs >= (dataStore[HistoryDuration]?.times(1000f) ?: 30000f) &&
            !dataStore.get(PauseListenHistoryKey, false)
        ) {
            database.query {
                incrementTotalPlayTime(mediaItem.mediaId, playbackStats.totalPlayTimeMs)
                try {
                    insert(
                        Event(
                            songId = mediaItem.mediaId,
                            timestamp = LocalDateTime.now(),
                            playTime = playbackStats.totalPlayTimeMs,
                        )
                    )
                } catch (_: SQLException) {
                }
            }
            val PauseRemoteListenHistoryKey = booleanPreferencesKey("pauseRemoteListenHistory")
            val hasAuthCookie = !YouTube.cookie.isNullOrBlank()
            val isLocalItem = mediaItem.mediaId.startsWith("local:") ||
                mediaItem.mediaId.startsWith("content://") ||
                mediaItem.mediaId.startsWith("file://")
            if (!isLocalItem && hasAuthCookie && mediaItem.mediaId.isNotBlank() && !dataStore.get(PauseRemoteListenHistoryKey, false)) {
                CoroutineScope(Dispatchers.IO).launch {
                    val cpn = (1..16).map { "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789-_".random() }.joinToString("")
                    YouTube.registerPlayback(
                        videoId = mediaItem.mediaId,
                        clientPlaybackNonce = cpn,
                        isHistoryEnabled = { true }
                    ).onFailure {
                        Timber.tag(TAG).w(it, "Failed to register playback tracking")
                    }
                }
            }
        }

        val lastFmActive = dataStore.get(EnableLastFMScrobblingKey, false) && LastFM.isSignedIn()
        val listenBrainzActive = dataStore.get(EnableListenBrainzScrobblingKey, false) && ListenBrainz.isSignedIn()
        if (lastFmActive || listenBrainzActive) {
            val metadata = mediaItem.metadata
            val artistName = metadata?.artists?.joinToString(", ") { it.name }?.trim().orEmpty()
            val trackTitle = metadata?.title?.trim().orEmpty()
            val durationSec = metadata?.duration ?: 0
            val minDuration = dataStore.get(ScrobbleMinSongDurationKey, LastFM.DEFAULT_SCROBBLE_MIN_SONG_DURATION)
            val delayPercent = dataStore.get(ScrobbleDelayPercentKey, LastFM.DEFAULT_SCROBBLE_DELAY_PERCENT)
            val delaySeconds = dataStore.get(ScrobbleDelaySecondsKey, LastFM.DEFAULT_SCROBBLE_DELAY_SECONDS)
            val thresholdMs = if (durationSec > 0) {
                minOf((durationSec * 1000f * delayPercent).toLong(), delaySeconds * 1000L)
            } else {
                delaySeconds * 1000L
            }
            val durationOk = durationSec <= 0 || durationSec >= minDuration
            if (artistName.isNotEmpty() && trackTitle.isNotEmpty() && durationOk && playbackStats.totalPlayTimeMs >= thresholdMs) {
                val scrobbleTimestamp = (System.currentTimeMillis() - playbackStats.totalPlayTimeMs) / 1000L
                val pending = PendingScrobble(
                    artist = artistName,
                    track = trackTitle,
                    timestamp = scrobbleTimestamp,
                    album = metadata?.album?.title,
                    duration = durationSec.takeIf { it > 0 },
                )
                scope.launch(Dispatchers.IO) {
                    if (lastFmActive) {
                        LastFM.scrobble(listOf(pending)).onFailure {
                            Timber.tag(TAG).w(it, "Last.fm scrobble failed")
                        }
                    }
                    if (listenBrainzActive) {
                        ListenBrainz.scrobbleOrSave(filesDir, pending)
                    }
                }
            }
        }
    }

    private fun updateWakeModeForCurrentTrack() {
        val mediaId = player.currentMediaItem?.mediaId
        val targetMode = if (!player.playWhenReady || mediaId == null) {
            C.WAKE_MODE_LOCAL
        } else {
            val isDownloaded = runCatching {
                val len = ContentMetadata.getContentLength(downloadCache.getContentMetadata(mediaId))
                len > 0L && downloadCache.isCached(mediaId, 0L, len)
            }.getOrDefault(false)
            val isCached = isDownloaded || runCatching {
                val len = ContentMetadata.getContentLength(playerCache.getContentMetadata(mediaId))
                len > 0L && playerCache.isCached(mediaId, 0L, len)
            }.getOrDefault(false)
            if (isCached) C.WAKE_MODE_LOCAL else C.WAKE_MODE_NETWORK
        }
        if (currentWakeMode != targetMode) {
            currentWakeMode = targetMode
            player.setWakeMode(targetMode)
        }
    }

    private fun scheduleSaveQueueToDisk(delayMs: Long = 500L) {
        saveQueueJob?.cancel()
        saveQueueJob = scope.launch {
            delay(delayMs)
            saveQueueToDiskAsync()
        }
    }

    private suspend fun saveQueueToDiskAsync() {
        val snapshot = captureQueueSnapshot() ?: run {
            withContext(Dispatchers.IO) {
                deletePersistentQueueFiles()
            }
            return
        }
        withContext(Dispatchers.IO) {
            writeQueueSnapshot(snapshot)
        }
    }

    private data class QueueSaveSnapshot(
        val persistQueue: PersistQueue?,
        val queueIds: List<String>,
        val queueTitle: String?,
        val persistAutomix: PersistQueue?,
        val automixIds: List<String>,
        val playerState: PersistPlayerState,
    )

    private fun captureQueueSnapshot(): QueueSaveSnapshot? {
        if (player.playbackState == STATE_IDLE && player.mediaItemCount == 0) {
            lastSavedQueueIds = null
            lastSavedQueueTitle = null
            lastSavedAutomixIds = null
            return null
        }
        val mediaItemsSnapshot = player.mediaItems
        val queueIds = mediaItemsSnapshot.map { it.mediaId }
        val currentQueueTitle = queueTitle
        val queueChanged = lastSavedQueueIds != queueIds || lastSavedQueueTitle != currentQueueTitle || forceSaveQueueSnapshot

        val automixSnapshot = automixItems.value
        val automixIds = automixSnapshot.map { it.mediaId }
        val automixChanged = lastSavedAutomixIds != automixIds

        val currentPos = if (player.currentPosition >= 0) player.currentPosition else 0L
        val currentIdx = player.currentMediaItemIndex.coerceAtLeast(0)

        val persistQueue = if (queueChanged) {
            PersistQueue(
                title = currentQueueTitle,
                items = mediaItemsSnapshot.mapNotNull { it.metadata },
                mediaItemIndex = currentIdx,
                position = currentPos,
            )
        } else null

        val persistAutomix = if (automixChanged) {
            PersistQueue(
                title = "automix",
                items = automixSnapshot.mapNotNull { it.metadata },
                mediaItemIndex = 0,
                position = 0,
            )
        } else null

        val playerState = PersistPlayerState(
            repeatMode = player.repeatMode,
            shuffleModeEnabled = player.shuffleModeEnabled,
            volume = player.volume,
            currentMediaItemIndex = currentIdx,
            currentPosition = currentPos,
            playWhenReady = player.playWhenReady,
            playbackState = player.playbackState,
        )

        return QueueSaveSnapshot(
            persistQueue = persistQueue,
            queueIds = queueIds,
            queueTitle = currentQueueTitle,
            persistAutomix = persistAutomix,
            automixIds = automixIds,
            playerState = playerState,
        )
    }

    private fun deletePersistentQueueFiles() {
        filesDir.resolve(PERSISTENT_AUTOMIX_FILE).delete()
        filesDir.resolve(PERSISTENT_QUEUE_FILE).delete()
        filesDir.resolve(PERSISTENT_PLAYER_STATE_FILE).delete()
    }

    private fun writeQueueSnapshot(snapshot: QueueSaveSnapshot) {
        try {
            snapshot.persistQueue?.let { persistQueue ->
                runCatching {
                    filesDir.resolve(PERSISTENT_QUEUE_FILE).outputStream().use { fos ->
                        ObjectOutputStream(fos).use { oos ->
                            oos.writeObject(persistQueue)
                        }
                    }
                    lastSavedQueueIds = snapshot.queueIds
                    lastSavedQueueTitle = snapshot.queueTitle
                    forceSaveQueueSnapshot = false
                }.onFailure {
                    Log.e(TAG, "Error saving queue to disk", it)
                    reportException(it)
                }
            }

            snapshot.persistAutomix?.let { persistAutomix ->
                runCatching {
                    filesDir.resolve(PERSISTENT_AUTOMIX_FILE).outputStream().use { fos ->
                        ObjectOutputStream(fos).use { oos ->
                            oos.writeObject(persistAutomix)
                        }
                    }
                    lastSavedAutomixIds = snapshot.automixIds
                }.onFailure {
                    Log.e(TAG, "Error saving automix to disk", it)
                    reportException(it)
                }
            }

            runCatching {
                filesDir.resolve(PERSISTENT_PLAYER_STATE_FILE).outputStream().use { fos ->
                    ObjectOutputStream(fos).use { oos ->
                        oos.writeObject(snapshot.playerState)
                    }
                }
            }.onFailure {
                Log.e(TAG, "Error saving player state to disk", it)
                reportException(it)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error in writeQueueSnapshot", e)
            reportException(e)
        }
    }

    private fun saveQueueToDisk() {
        val snapshot = captureQueueSnapshot() ?: run {
            deletePersistentQueueFiles()
            return
        }
        writeQueueSnapshot(snapshot)
    }

    @RequiresApi(Build.VERSION_CODES.O)
    override fun onDestroy() {
        fadeJob?.cancel()
        playQueueJob?.cancel()
        crossfadeTriggerJob?.cancel()
        crossfadeTriggerJob = null
        crossfadeJob?.cancel()
        crossfadeJob = null
        primaryNormalizationJob?.cancel()
        primaryNormalizationJob = null
        secondaryNormalizationJob?.cancel()
        secondaryNormalizationJob = null
        saveQueueJob?.cancel()
        nextTrackPrewarmJob?.cancel()
        activeTrackCacheJob?.cancel()
        discordUpdateJob?.cancel()
        if (instance === this) {
            instance = null
        }
        if (dataStore.get(PersistentQueueKey, true)) {
            saveQueueToDisk()
        }
        if (discordRpc?.isRpcRunning() == true) {
            discordRpc?.closeRPC()
        }
        discordRpc = null
        if (::multiDeviceController.isInitialized) {
            multiDeviceController.release()
        }
        abandonAudioFocus()
        releaseFadingLoudnessEnhancer()
        releaseSecondaryLoudnessEnhancer()
        releaseLoudnessEnhancer()
        fadingPlayer?.let {
            runCatching {
                it.stop()
                it.clearMediaItems()
                releaseExoPlayer(it)
            }
        }
        fadingPlayer = null
        secondaryPlayer?.let {
            runCatching {
                it.stop()
                it.clearMediaItems()
                releaseExoPlayer(it)
            }
        }
        secondaryPlayer = null
        isCrossfading = false
        isCrossfadingFlow.value = false
        crossfadeOutgoingItem.value = null
        crossfadeIncomingItem.value = null
        crossfadeProgressFlow.value = 0f
        selfControllerFuture?.let { future ->
            runCatching { MediaController.releaseFuture(future) }
        }
        selfControllerFuture = null
        runCatching { stopForeground(STOP_FOREGROUND_REMOVE) }
        runCatching { NotificationManagerCompat.from(this).cancel(NOTIFICATION_ID) }
        scope.cancel()
        runCatching { player.stop() }
        mediaSession.release()
        player.removeListener(this)
        player.removeListener(sleepTimer)
        releaseExoPlayer(player)
        super.onDestroy()
    }

    private fun getCurrentShuffleOrderIndices(sourcePlayer: Player): IntArray? {
        val timeline = sourcePlayer.currentTimeline
        if (timeline.isEmpty) return null
        val currentIndex = sourcePlayer.currentMediaItemIndex
        if (currentIndex == C.INDEX_UNSET) return null

        val before = mutableListOf<Int>()
        var prev = currentIndex
        while (true) {
            prev = timeline.getPreviousWindowIndex(prev, REPEAT_MODE_OFF, true)
            if (prev == C.INDEX_UNSET) break
            before.add(prev)
        }
        before.reverse()

        val after = mutableListOf<Int>()
        var next = currentIndex
        while (true) {
            next = timeline.getNextWindowIndex(next, REPEAT_MODE_OFF, true)
            if (next == C.INDEX_UNSET) break
            after.add(next)
        }

        return (before + currentIndex + after).toIntArray()
    }

    private fun scheduleCrossfade() {
        crossfadeTriggerJob?.cancel()
        crossfadeTriggerJob = null
        if (isCrossfading) return
        if (togetherManager.isGuestActiveOrJoining) return
        if (abLoopEnabled.value && abLoopState.value.isActive) return
        if (!crossfadeEnabled || crossfadeDuration <= 0f || player.duration == C.TIME_UNSET || player.duration <= crossfadeDuration) return
        if (!player.hasNextMediaItem() && player.repeatMode != REPEAT_MODE_ONE) return

        val triggerTime = player.duration - crossfadeDuration.toLong()
        val delayMs = triggerTime - player.currentPosition
        if (delayMs <= 0) {
            if (player.isPlaying && player.currentPosition < player.duration - 400L && !sleepTimer.pauseWhenSongEnd) {
                startCrossfade()
            }
            return
        }

        val targetMediaId = player.currentMediaItem?.mediaId

        crossfadeTriggerJob = scope.launch {
            delay(delayMs)
            if (isActive && player.isPlaying && player.currentMediaItem?.mediaId == targetMediaId && !sleepTimer.pauseWhenSongEnd) {
                startCrossfade()
            }
        }
    }

    private fun isNextItemGapless(): Boolean {
        val current = player.currentMediaItem?.mediaMetadata ?: return false
        val nextIndex = player.nextMediaItemIndex
        if (nextIndex == C.INDEX_UNSET) return false
        val next = player.getMediaItemAt(nextIndex).mediaMetadata
        return current.albumTitle != null && current.albumTitle == next.albumTitle
    }

    private fun startCrossfade(trigger: CrossfadeTrigger = CrossfadeTrigger.AUTO) {
        if (isCrossfading) return
        if (trigger == CrossfadeTrigger.AUTO && crossfadeGapless && isNextItemGapless()) return

        val savedRepeatMode = runBlocking { dataStore.get(RepeatModeKey, REPEAT_MODE_OFF) }
        val savedShuffleEnabled = player.shuffleModeEnabled

        val targetIndex = when {
            trigger == CrossfadeTrigger.MANUAL_PREVIOUS -> {
                if (!player.hasPreviousMediaItem()) return
                player.previousMediaItemIndex
            }
            trigger == CrossfadeTrigger.AUTO && savedRepeatMode == REPEAT_MODE_ONE -> player.currentMediaItemIndex
            else -> player.nextMediaItemIndex
        }
        if (targetIndex == C.INDEX_UNSET) return

        secondaryPlayer = createExoPlayer()
        val secPlayer = secondaryPlayer!!
        secPlayer.addListener(secondaryPlayerListener)

        val itemCount = player.mediaItemCount
        val items = mutableListOf<MediaItem>()
        for (i in 0 until itemCount) {
            items.add(player.getMediaItemAt(i))
        }

        val preservedShuffleOrder =
            if (savedShuffleEnabled) getCurrentShuffleOrderIndices(player) else null

        secPlayer.setMediaItems(items)
        secPlayer.seekTo(targetIndex, 0)
        secPlayer.volume = 0f

        secPlayer.repeatMode = savedRepeatMode
        secPlayer.shuffleModeEnabled = savedShuffleEnabled

        val restoredShuffleOrder = savedShuffleEnabled &&
            preservedShuffleOrder != null &&
            preservedShuffleOrder.size == secPlayer.mediaItemCount

        if (restoredShuffleOrder) {
            secPlayer.setShuffleOrder(
                DefaultShuffleOrder(preservedShuffleOrder!!, System.currentTimeMillis())
            )
        }

        secPlayer.prepare()
        secPlayer.playWhenReady = true

        performCrossfadeSwap(trigger)

        if (savedShuffleEnabled && !restoredShuffleOrder) {
            applyFallbackShuffleOrder(player)
        }
    }

    private fun applyFallbackShuffleOrder(targetPlayer: ExoPlayer) {
        val count = targetPlayer.mediaItemCount
        if (count <= 0) return
        val currentIdx = targetPlayer.currentMediaItemIndex.coerceIn(0, count - 1)
        val shuffledIndices = IntArray(count) { it }
        shuffledIndices.shuffle()
        val posOfCurrent = shuffledIndices.indexOf(currentIdx)
        if (posOfCurrent >= 0) {
            shuffledIndices[posOfCurrent] = shuffledIndices[0]
            shuffledIndices[0] = currentIdx
        }
        targetPlayer.setShuffleOrder(DefaultShuffleOrder(shuffledIndices, System.currentTimeMillis()))
    }

    fun manualSkipToNextWithCrossfade(): Boolean {
        if (togetherManager.isGuestActiveOrJoining) return false
        if (!crossfadeEnabled || !crossfadeManualSkipEnabled) return false
        if (isCrossfading) return false
        if (::multiDeviceController.isInitialized && multiDeviceController.isCasting.value) return false
        if (!player.hasNextMediaItem()) return false
        if (player.duration == C.TIME_UNSET) return false
        if (crossfadeGapless && isNextItemGapless()) return false

        playQueueJob?.cancel()
        playQueueJob = null
        crossfadeTriggerJob?.cancel()
        crossfadeTriggerJob = null
        startCrossfade(CrossfadeTrigger.MANUAL_NEXT)
        return isCrossfading
    }

    fun manualSkipToPreviousWithCrossfade(): Boolean {
        // Strictly forward-facing crossfade; skipping to previous track jumps back instantly.
        cancelCrossfadeIfActive()
        return false
    }

    fun manualSeekToIndexWithCrossfade(targetIndex: Int): Boolean {
        if (togetherManager.isGuestActiveOrJoining) return false
        if (!crossfadeEnabled || !crossfadeManualSkipEnabled) return false
        if (isCrossfading) return false
        if (::multiDeviceController.isInitialized && multiDeviceController.isCasting.value) return false
        if (targetIndex < 0 || targetIndex >= player.mediaItemCount) return false
        if (targetIndex == player.currentMediaItemIndex) return false
        if (player.duration == C.TIME_UNSET) return false
        if (!player.isPlaying) return false

        playQueueJob?.cancel()
        playQueueJob = null
        crossfadeTriggerJob?.cancel()
        crossfadeTriggerJob = null
        startCrossfadeToIndex(targetIndex)
        return isCrossfading
    }

    private fun startCrossfadeToIndex(targetIndex: Int) {
        if (isCrossfading) return
        if (targetIndex < 0 || targetIndex >= player.mediaItemCount) return

        val savedRepeatMode = runBlocking { dataStore.get(RepeatModeKey, REPEAT_MODE_OFF) }
        val savedShuffleEnabled = player.shuffleModeEnabled

        secondaryPlayer = createExoPlayer()
        val secPlayer = secondaryPlayer!!
        secPlayer.addListener(secondaryPlayerListener)

        val itemCount = player.mediaItemCount
        val items = mutableListOf<MediaItem>()
        for (i in 0 until itemCount) {
            items.add(player.getMediaItemAt(i))
        }

        val preservedShuffleOrder =
            if (savedShuffleEnabled) getCurrentShuffleOrderIndices(player) else null

        secPlayer.setMediaItems(items)
        secPlayer.seekTo(targetIndex, 0)
        secPlayer.volume = 0f

        secPlayer.repeatMode = savedRepeatMode
        secPlayer.shuffleModeEnabled = savedShuffleEnabled

        val restoredShuffleOrder = savedShuffleEnabled &&
            preservedShuffleOrder != null &&
            preservedShuffleOrder.size == secPlayer.mediaItemCount

        if (restoredShuffleOrder) {
            secPlayer.setShuffleOrder(
                DefaultShuffleOrder(preservedShuffleOrder!!, System.currentTimeMillis())
            )
        }

        secPlayer.prepare()
        secPlayer.playWhenReady = true

        performCrossfadeSwap(CrossfadeTrigger.MANUAL_NEXT)

        if (savedShuffleEnabled && !restoredShuffleOrder) {
            applyFallbackShuffleOrder(player)
        }
    }

    private fun startQueueCrossfade(status: Queue.Status): Boolean {
        if (isCrossfading || secondaryPlayer != null) return false

        val savedRepeatMode = runBlocking { dataStore.get(RepeatModeKey, REPEAT_MODE_OFF) }
        val targetIndex = if (status.mediaItemIndex > 0) status.mediaItemIndex else 0

        val sameQueue = status.items.size == player.mediaItemCount &&
            status.items.indices.all { i ->
                status.items[i].mediaId == player.getMediaItemAt(i).mediaId
            }
        val carryingShuffle = false
        val preservedShuffleOrder =
            if (carryingShuffle && sameQueue) getCurrentShuffleOrderIndices(player) else null

        secondaryPlayer = createExoPlayer()
        val secPlayer = secondaryPlayer!!
        secPlayer.addListener(secondaryPlayerListener)

        secPlayer.setMediaItems(status.items, targetIndex, status.position)
        secPlayer.volume = 0f
        secPlayer.repeatMode = savedRepeatMode
        secPlayer.shuffleModeEnabled = carryingShuffle

        if (preservedShuffleOrder != null && preservedShuffleOrder.size == secPlayer.mediaItemCount) {
            secPlayer.setShuffleOrder(
                DefaultShuffleOrder(preservedShuffleOrder, System.currentTimeMillis())
            )
        }

        secPlayer.prepare()
        secPlayer.playWhenReady = true

        performCrossfadeSwap(CrossfadeTrigger.MANUAL_NEXT)
        return true
    }

    private fun startQueueCrossfadeWithPreload(queue: Queue): Boolean {
        val preloadItem = queue.preloadItem ?: return false
        if (isCrossfading || secondaryPlayer != null) return false

        val savedRepeatMode = runBlocking { dataStore.get(RepeatModeKey, REPEAT_MODE_OFF) }

        secondaryPlayer = createExoPlayer()
        val secPlayer = secondaryPlayer!!
        secPlayer.addListener(secondaryPlayerListener)

        secPlayer.setMediaItem(preloadItem.toMediaItem())
        secPlayer.volume = 0f
        secPlayer.repeatMode = savedRepeatMode
        secPlayer.shuffleModeEnabled = false

        secPlayer.prepare()
        secPlayer.playWhenReady = true

        performCrossfadeSwap(CrossfadeTrigger.MANUAL_NEXT)
        return true
    }

    private fun performCrossfadeSwap(trigger: CrossfadeTrigger = CrossfadeTrigger.AUTO) {
        val nextPlayer = secondaryPlayer ?: return
        val currentPlayer = player

        // Start incoming player silently and initialize its loudness normalization before fade-in
        primaryCrossfadeFactor = 1f
        secondaryCrossfadeFactor = 0f
        applyPrimaryVolume()
        applySecondaryVolume()
        setupSecondaryLoudnessEnhancer(nextPlayer)

        isCrossfading = true
        crossfadeOutgoingItem.value = currentPlayer.currentMetadata
        crossfadeIncomingItem.value = nextPlayer.currentMetadata
        crossfadeProgressFlow.value = 0f
        isCrossfadingFlow.value = true

        currentPlayer.pauseAtEndOfMediaItems = true

        // Sync play/pause from primary to incoming player only on explicit user request
        val playPauseListener = object : Player.Listener {
            override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
                if (isCrossfading && secondaryPlayer != null) {
                    if (reason == Player.PLAY_WHEN_READY_CHANGE_REASON_USER_REQUEST) {
                        secondaryPlayer?.playWhenReady = playWhenReady
                    }
                }
            }
        }
        currentPlayer.addListener(playPauseListener)

        crossfadeJob?.cancel()
        crossfadeJob = scope.launch {
            val configuredDurationMs = crossfadeDuration.toLong().coerceAtLeast(300L)
            var secondaryEnhancerReady = secondaryLoudnessEnhancer != null

            // Wait until incoming player is ready/buffered before fading out outgoing
            val waitStartMs = SystemClock.elapsedRealtime()
            val maxWaitMs = if (trigger == CrossfadeTrigger.AUTO && currentPlayer.duration != C.TIME_UNSET) {
                (currentPlayer.duration - currentPlayer.currentPosition - 400L).coerceIn(0L, 4000L)
            } else {
                4000L
            }
            while (
                isActive &&
                secondaryPlayer === nextPlayer &&
                nextPlayer.playbackState != Player.STATE_READY &&
                nextPlayer.playbackState != STATE_IDLE &&
                currentPlayer.playbackState != Player.STATE_ENDED
            ) {
                if (!secondaryEnhancerReady) {
                    setupSecondaryLoudnessEnhancer(nextPlayer)
                    secondaryEnhancerReady = secondaryLoudnessEnhancer != null
                }
                if (SystemClock.elapsedRealtime() - waitStartMs >= maxWaitMs) {
                    break
                }
                if (trigger == CrossfadeTrigger.AUTO &&
                    currentPlayer.duration != C.TIME_UNSET &&
                    currentPlayer.currentPosition >= (currentPlayer.duration - 350L).coerceAtLeast(0L)
                ) {
                    break
                }
                delay(25L)
            }

            // Re-sync effective fade duration to whatever tail remains after buffering on AUTO transitions
            val effectiveDurationMs = if (trigger == CrossfadeTrigger.AUTO && currentPlayer.duration != C.TIME_UNSET) {
                val remaining = currentPlayer.duration - currentPlayer.currentPosition
                remaining.coerceIn(300L, configuredDurationMs)
            } else {
                configuredDurationMs
            }

            var activeElapsedMs = 0L
            var lastTickAtMs = SystemClock.elapsedRealtime()
            while (isActive && secondaryPlayer === nextPlayer) {
                while (!currentPlayer.playWhenReady && !nextPlayer.playWhenReady && isActive &&
                    currentPlayer.playbackState != Player.STATE_ENDED
                ) {
                    delay(80L)
                    lastTickAtMs = SystemClock.elapsedRealtime()
                }

                if (!secondaryEnhancerReady) {
                    setupSecondaryLoudnessEnhancer(nextPlayer)
                    secondaryEnhancerReady = secondaryLoudnessEnhancer != null
                }

                // If outgoing track reached the end, finalize cleanly
                if (currentPlayer.playbackState == Player.STATE_ENDED ||
                    (!currentPlayer.isPlaying && currentPlayer.duration != C.TIME_UNSET &&
                        currentPlayer.currentPosition >= (currentPlayer.duration - 250L).coerceAtLeast(0L))
                ) {
                    break
                }

                val nowMs = SystemClock.elapsedRealtime()
                activeElapsedMs += (nowMs - lastTickAtMs).coerceAtLeast(0L)
                lastTickAtMs = nowMs

                val progress = (activeElapsedMs.toFloat() / effectiveDurationMs.toFloat()).coerceIn(0f, 1f)
                crossfadeProgressFlow.value = progress

                primaryCrossfadeFactor = crossfadeCurve.fadeOut(progress, crossfadeCustomCurve)
                secondaryCrossfadeFactor = crossfadeCurve.fadeIn(progress, crossfadeCustomCurve)
                applyPrimaryVolume()
                applySecondaryVolume()

                if (progress >= 1f) {
                    break
                }
                delay(33L)
            }

            try {
                currentPlayer.removeListener(playPauseListener)
                if (secondaryPlayer === nextPlayer) {
                    finalizeCrossfadeSwap(currentPlayer, nextPlayer)
                }
            } catch (e: Exception) {
                Timber.tag(TAG).e(e, "Error finalizing crossfade swap")
            }
        }
    }

    private fun finalizeCrossfadeSwap(oldPlayer: ExoPlayer, newPlayer: ExoPlayer) {
        val incomingMeta = newPlayer.currentMetadata
        Timber.tag(TAG).d("finalizeCrossfadeSwap: swapping to ${incomingMeta?.title} (id=${incomingMeta?.id})")

        fadingPlayer = oldPlayer
        player = newPlayer
        secondaryPlayer = null

        // Audio normalization handover: promote incoming player's enhancer and scale directly
        releaseFadingLoudnessEnhancer()
        fadingLoudnessEnhancer = loudnessEnhancer

        loudnessEnhancer = secondaryLoudnessEnhancer
        loudnessEnhancerSessionId = secondaryLoudnessEnhancerSessionId
        secondaryLoudnessEnhancer = null
        secondaryLoudnessEnhancerSessionId = C.AUDIO_SESSION_ID_UNSET

        primaryNormalizationFactor = secondaryNormalizationFactor
        secondaryNormalizationFactor = 1f
        primaryCrossfadeFactor = 1f
        secondaryCrossfadeFactor = 0f

        oldPlayer.removeListener(this)
        oldPlayer.removeListener(sleepTimer)

        newPlayer.removeListener(secondaryPlayerListener)
        newPlayer.addListener(this)
        newPlayer.addListener(sleepTimer)

        sleepTimer.player = player
        togetherManager.player = player
        if (::multiDeviceController.isInitialized) {
            multiDeviceController.updateLocalPlayer(player)
        }
        MusicVideoEngine.attach(player)

        try {
            mediaSession.player = player
        } catch (e: Exception) {
            Timber.tag(TAG).e(e, "Failed to swap player in MediaSession")
        }

        val incomingId = incomingMeta?.id
        currentPlayerMediaId = incomingId
        activeMediaId = incomingId
        if (currentSkipSegmentsVideoId.value != null && currentSkipSegmentsVideoId.value != incomingId) {
            clearCurrentSkipSegments()
        }
        currentMediaMetadata.value = incomingMeta
        YTPlayerUtils.rememberTrackMetadata(incomingMeta)
        preloadArtworkForNotification(
            newPlayer.currentMediaItem?.mediaMetadata?.artworkUri?.toString()
                ?: incomingMeta?.thumbnailUrl
        )
        syncActivePlaybackClient(incomingId)
        consecutivePlaybackErr = 0

        try {
            applyPrimaryVolume()
            player.pauseAtEndOfMediaItems = false
            player.playWhenReady = true
            player.play()
        } catch (_: Exception) {}

        if (loudnessEnhancer == null || loudnessEnhancerSessionId != player.audioSessionId) {
            setupLoudnessEnhancer()
        }

        // Emit new player FIRST so PlayerConnection attaches before old player is released
        _playerFlow.value = null
        _playerFlow.value = player

        cleanupCrossfade()

        updateWakeModeForCurrentTrack()
        updateNotification()
        MusicWidget.updateAllWidgets(this)

        scheduleCrossfade()
        if (dataStore.get(AutoLoadMoreKey, true) &&
            !togetherManager.isGuestActiveOrJoining &&
            player.mediaItemCount - player.currentMediaItemIndex <= 5 &&
            currentQueue.hasNextPage() &&
            !(dataStore.get(DisableLoadMoreWhenRepeatAllKey, false) && player.repeatMode == REPEAT_MODE_ALL)
        ) {
            scope.launch(SilentHandler) {
                val mediaItems = currentQueue.nextPage().filterExplicit(dataStore.get(HideExplicitKey, false))
                if (player.playbackState != STATE_IDLE) {
                    player.addMediaItems(mediaItems.drop(1))
                    schedulePrewarmNextTrack()
                }
            }
        }
        schedulePrewarmNextTrack()
        if (dataStore.get(PersistentQueueKey, true)) {
            scheduleSaveQueueToDisk(500L)
        }
        if (player.playWhenReady && player.playbackState == Player.STATE_READY) {
            incomingId?.let { mediaId ->
                scope.launch {
                    database.song(mediaId).first()?.let { song ->
                        discordRpc?.updateSong(song, player.currentPosition, player.playbackParameters.speed, dataStore.get(DiscordUseDetailsKey, false))
                    }
                }
            }
        }
    }

    private fun cleanupCrossfade() {
        fadingPlayer?.stop()
        fadingPlayer?.clearMediaItems()
        fadingPlayer?.let { releaseExoPlayer(it) }
        fadingPlayer = null
        releaseFadingLoudnessEnhancer()
        releaseSecondaryLoudnessEnhancer()
        primaryCrossfadeFactor = 1f
        secondaryCrossfadeFactor = 0f
        secondaryNormalizationFactor = 1f
        isCrossfading = false
        isCrossfadingFlow.value = false
        crossfadeOutgoingItem.value = null
        crossfadeIncomingItem.value = null
        crossfadeProgressFlow.value = 0f
        sleepTimer.notifySongTransition()
    }

    fun cancelCrossfadeIfActive() {
        if (!isCrossfading && secondaryPlayer == null) return
        crossfadeJob?.cancel()
        crossfadeJob = null
        secondaryNormalizationJob?.cancel()
        secondaryNormalizationJob = null
        cleanupCrossfade()
        releaseSecondaryLoudnessEnhancer()
        secondaryPlayer?.let {
            try {
                it.stop()
                it.clearMediaItems()
                releaseExoPlayer(it)
            } catch (_: Exception) {}
        }
        secondaryPlayer = null
        primaryCrossfadeFactor = 1f
        applyPrimaryVolume()
    }

    override fun onBind(intent: Intent?) = super.onBind(intent) ?: binder

    override fun onTaskRemoved(rootIntent: Intent?) {
        val stopOnClear = dataStore.get(StopMusicOnTaskClearKey, false)
        val shouldStop = stopOnClear || !player.playWhenReady
        if (shouldStop) {
            if (dataStore.get(PersistentQueueKey, true)) {
                saveQueueToDisk()
            }
            runCatching {
                player.playWhenReady = false
                player.pause()
                player.stop()
            }
            abandonAudioFocus()
            runCatching { stopForeground(STOP_FOREGROUND_REMOVE) }
            runCatching { NotificationManagerCompat.from(this).cancel(NOTIFICATION_ID) }
            stopSelf()
        }
        super.onTaskRemoved(rootIntent)
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo) = mediaSession

    inner class MusicBinder : Binder() {
        val service: MusicService
            get() = this@MusicService
    }

    companion object {
        const val ROOT = "root"
        const val QUICK_PICKS = "quick_picks"
        const val QUEUE = "queue"
        const val SEARCH = "search"
        const val SONG = "song"
        const val ARTIST = "artist"
        const val ALBUM = "album"
        const val PLAYLIST = "playlist"
        const val CHANNEL_ID = "music_channel_01"
        const val NOTIFICATION_ID = 888
        const val PERSISTENT_PLAYER_STATE_FILE = "persistent_player_state.data"
        const val MAX_CONSECUTIVE_ERR = 5
        const val CHUNK_LENGTH = 512 * 1024L
        const val PERSISTENT_QUEUE_FILE = "persistent_queue.data"
        const val PERSISTENT_AUTOMIX_FILE = "persistent_automix.data"
        const val ACTION_WIDGET_PLAY = "com.cgens67.avidtune.ACTION_WIDGET_PLAY"
        private const val MAX_GAIN_MB = 800
        private const val MIN_GAIN_MB = -800
        private const val NEXT_TRACK_PREWARM_BYTES = 1_536_000L
        private const val TAG = "MusicService"

        @Volatile
        var instance: MusicService? = null
            private set
    }
}