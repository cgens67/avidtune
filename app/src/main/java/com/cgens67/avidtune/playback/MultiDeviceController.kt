package com.cgens67.avidtune.playback

import android.app.UiModeManager
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.media3.cast.CastPlayer
import androidx.media3.cast.SessionAvailabilityListener
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaLibraryService.MediaLibrarySession
import androidx.mediarouter.media.MediaControlIntent
import androidx.mediarouter.media.MediaRouteSelector
import androidx.mediarouter.media.MediaRouter
import com.cgens67.avidtune.constants.AutoResumeOnCarConnectKey
import com.cgens67.avidtune.constants.EnableCastSupportKey
import com.cgens67.avidtune.constants.ShowWatchQuickActionsKey
import com.cgens67.avidtune.extensions.mediaItems
import com.cgens67.avidtune.utils.dataStore
import com.google.android.gms.cast.CastMediaControlIntent
import com.google.android.gms.cast.framework.CastContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import timber.log.Timber

enum class AudioOutputKind {
    SPEAKER,
    WIRED,
    BLUETOOTH,
    USB,
    HDMI,
    OTHER,
}

data class AudioOutputDeviceUi(
    val id: Int,
    val name: String,
    val kind: AudioOutputKind,
    val isCommunicationOnly: Boolean = false,
)

data class CastRouteUi(
    val id: String,
    val name: String,
    val description: String?,
    val isSelected: Boolean,
    val isConnecting: Boolean,
    val isConnected: Boolean,
    val deviceType: Int,
)

data class EcosystemStatusUi(
    val castEnabled: Boolean = true,
    val castAvailable: Boolean = false,
    val isCasting: Boolean = false,
    val activeCastDeviceName: String? = null,
    val castRoutesCount: Int = 0,
    val androidAutoConnected: Boolean = false,
    val wearConnected: Boolean = false,
    val autoResumeOnCarConnect: Boolean = true,
    val showWatchQuickActions: Boolean = true,
    val connectedControllerPackages: Set<String> = emptySet(),
    val activeOutputName: String? = null,
    val activeOutputKind: AudioOutputKind = AudioOutputKind.SPEAKER,
)

data class CastResolvedMedia(
    val streamUrl: String,
    val mimeType: String?,
)

@UnstableApi
class MultiDeviceController(
    private val context: Context,
    private val scope: CoroutineScope,
    private var exoPlayer: ExoPlayer,
    private val mediaSession: MediaLibrarySession,
    private val audioManager: AudioManager,
    private val connectedExternalControllers: StateFlow<Set<String>>,
    private val resolveStreamUrl: suspend (String) -> CastResolvedMedia?,
    private val onCastStateChanged: () -> Unit,
) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private val _activePlayerFlow = MutableStateFlow<Player>(exoPlayer)
    val activePlayerFlow: StateFlow<Player> = _activePlayerFlow.asStateFlow()

    fun updateLocalPlayer(newPlayer: ExoPlayer) {
        exoPlayer = newPlayer
        if (!_isCasting.value) {
            _activePlayerFlow.value = newPlayer
        }
    }

    private val _isCasting = MutableStateFlow(false)
    val isCasting: StateFlow<Boolean> = _isCasting.asStateFlow()

    private val _castDeviceName = MutableStateFlow<String?>(null)
    val castDeviceName: StateFlow<String?> = _castDeviceName.asStateFlow()

    private val _castAvailable = MutableStateFlow(false)
    val castAvailable: StateFlow<Boolean> = _castAvailable.asStateFlow()

    private val _castRoutes = MutableStateFlow<List<CastRouteUi>>(emptyList())
    val castRoutes: StateFlow<List<CastRouteUi>> = _castRoutes.asStateFlow()

    private val _audioOutputs = MutableStateFlow<List<AudioOutputDeviceUi>>(emptyList())
    val audioOutputs: StateFlow<List<AudioOutputDeviceUi>> = _audioOutputs.asStateFlow()

    private val enableCastFlow = context.dataStore.data
        .map { it[EnableCastSupportKey] ?: true }
        .distinctUntilChanged()

    private val autoResumeFlow = context.dataStore.data
        .map { it[AutoResumeOnCarConnectKey] ?: true }
        .distinctUntilChanged()

    private val watchActionsFlow = context.dataStore.data
        .map { it[ShowWatchQuickActionsKey] ?: true }
        .distinctUntilChanged()

    val ecosystemStatus: StateFlow<EcosystemStatusUi> = combine(
        combine(enableCastFlow, _castAvailable, _isCasting, _castDeviceName, _castRoutes) {
            enabled, available, casting, name, routes ->
            CastSnapshot(enabled, available, casting, name, routes.size)
        },
        combine(autoResumeFlow, watchActionsFlow, connectedExternalControllers, _audioOutputs) {
            autoResume, watchActions, controllers, outputs ->
            DeviceSnapshot(autoResume, watchActions, controllers, outputs)
        },
    ) { cast, dev ->
        val uiModeManager = context.getSystemService(Context.UI_MODE_SERVICE) as? UiModeManager
        val isCarMode = uiModeManager?.currentModeType == Configuration.UI_MODE_TYPE_CAR
        val autoConnected = isCarMode || dev.controllers.any {
            MediaLibrarySessionCallback.isAutoPackage(it)
        }
        val wearConnected = dev.controllers.any {
            MediaLibrarySessionCallback.isWearPackage(it)
        }
        val primaryExternal = dev.outputs.firstOrNull {
            it.kind == AudioOutputKind.BLUETOOTH ||
                it.kind == AudioOutputKind.USB ||
                it.kind == AudioOutputKind.WIRED ||
                it.kind == AudioOutputKind.HDMI
        } ?: dev.outputs.firstOrNull()

        EcosystemStatusUi(
            castEnabled = cast.enabled,
            castAvailable = cast.available,
            isCasting = cast.casting,
            activeCastDeviceName = cast.name,
            castRoutesCount = cast.routesCount,
            androidAutoConnected = autoConnected,
            wearConnected = wearConnected,
            autoResumeOnCarConnect = dev.autoResume,
            showWatchQuickActions = dev.watchActions,
            connectedControllerPackages = dev.controllers,
            activeOutputName = if (cast.casting) cast.name else primaryExternal?.name,
            activeOutputKind = primaryExternal?.kind ?: AudioOutputKind.SPEAKER,
        )
    }.stateIn(scope, SharingStarted.Eagerly, EcosystemStatusUi())

    private var castContext: CastContext? = null
    private var castPlayer: CastPlayer? = null
    private var mediaRouter: MediaRouter? = null
    private var castHandoffJob: Job? = null
    private var isDiscoveryActive = false

    private val castSelector: MediaRouteSelector by lazy {
        MediaRouteSelector.Builder()
            .addControlCategory(
                CastMediaControlIntent.categoryForCast(
                    CastMediaControlIntent.DEFAULT_MEDIA_RECEIVER_APPLICATION_ID
                )
            )
            .addControlCategory(MediaControlIntent.CATEGORY_LIVE_AUDIO)
            .build()
    }

    private val routerCallback = object : MediaRouter.Callback() {
        override fun onRouteAdded(router: MediaRouter, route: MediaRouter.RouteInfo) {
            refreshCastRoutes(router)
        }

        override fun onRouteRemoved(router: MediaRouter, route: MediaRouter.RouteInfo) {
            refreshCastRoutes(router)
        }

        override fun onRouteChanged(router: MediaRouter, route: MediaRouter.RouteInfo) {
            refreshCastRoutes(router)
        }

        override fun onRouteSelected(
            router: MediaRouter,
            route: MediaRouter.RouteInfo,
            reason: Int,
        ) {
            refreshCastRoutes(router)
        }

        override fun onRouteUnselected(
            router: MediaRouter,
            route: MediaRouter.RouteInfo,
            reason: Int,
        ) {
            refreshCastRoutes(router)
        }
    }

    private val audioDeviceCallback = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>) {
            refreshAudioOutputs()
        }

        override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>) {
            refreshAudioOutputs()
        }
    }

    init {
        refreshAudioOutputs()
        runCatching {
            audioManager.registerAudioDeviceCallback(audioDeviceCallback, mainHandler)
        }.onFailure {
            Timber.tag(TAG).w(it, "Failed to register AudioDeviceCallback")
        }

        scope.launch {
            enableCastFlow.collect { enabled ->
                if (enabled) {
                    initializeCastIfNeeded()
                    if (isDiscoveryActive || _isCasting.value) {
                        attachMediaRouter(activeScan = isDiscoveryActive)
                    } else {
                        detachMediaRouter()
                    }
                } else {
                    if (_isCasting.value) {
                        disconnectCast()
                    }
                    detachMediaRouter()
                    _castRoutes.value = emptyList()
                }
            }
        }
    }

    private val castPlayerListener = object : Player.Listener {
        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            onCastStateChanged()
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            onCastStateChanged()
        }

        override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
            onCastStateChanged()
        }
    }

    fun setRouteDiscoveryActive(active: Boolean) {
        isDiscoveryActive = active
        if (ecosystemStatus.value.castEnabled) {
            if (active || _isCasting.value) {
                attachMediaRouter(activeScan = active)
            } else {
                detachMediaRouter()
            }
        }
    }

    private fun initializeCastIfNeeded() {
        if (castContext != null) return
        runCatching {
            CastContext.getSharedInstance(context, ContextCompat.getMainExecutor(context))
                .addOnSuccessListener { ctx ->
                    castContext = ctx
                    _castAvailable.value = true
                    if (castPlayer == null) {
                        castPlayer = CastPlayer(ctx).apply {
                            addListener(castPlayerListener)
                            setSessionAvailabilityListener(object : SessionAvailabilityListener {
                                override fun onCastSessionAvailable() {
                                    handleCastSessionAvailable(this@apply)
                                }

                                override fun onCastSessionUnavailable() {
                                    handleCastSessionUnavailable(this@apply)
                                }
                            })
                        }
                        if (castPlayer?.isCastSessionAvailable == true) {
                            handleCastSessionAvailable(castPlayer!!)
                        }
                    }
                }
                .addOnFailureListener { err ->
                    Timber.tag(TAG).w(err, "Google Cast unavailable on this device")
                    _castAvailable.value = false
                }
        }.onFailure { err ->
            Timber.tag(TAG).w(err, "CastContext initialization skipped")
            _castAvailable.value = false
        }
    }

    private fun attachMediaRouter(activeScan: Boolean) {
        runCatching {
            val router = mediaRouter ?: MediaRouter.getInstance(context).also { mediaRouter = it }
            router.removeCallback(routerCallback)
            val flags = if (activeScan) {
                MediaRouter.CALLBACK_FLAG_PERFORM_ACTIVE_SCAN or
                    MediaRouter.CALLBACK_FLAG_REQUEST_DISCOVERY
            } else {
                0
            }
            router.addCallback(castSelector, routerCallback, flags)
            refreshCastRoutes(router)
        }.onFailure {
            Timber.tag(TAG).w(it, "MediaRouter unavailable")
        }
    }

    private fun detachMediaRouter() {
        runCatching {
            mediaRouter?.removeCallback(routerCallback)
        }
    }

    private fun refreshCastRoutes(router: MediaRouter) {
        val castCat = CastMediaControlIntent.categoryForCast(
            CastMediaControlIntent.DEFAULT_MEDIA_RECEIVER_APPLICATION_ID
        )
        val routes = router.routes
            .asSequence()
            .filter { route ->
                !route.isDefault &&
                    route.isEnabled &&
                    route.supportsControlCategory(castCat)
            }
            .map { route ->
                CastRouteUi(
                    id = route.id,
                    name = route.name.orEmpty(),
                    description = route.description?.takeIf { it.isNotBlank() },
                    isSelected = route.isSelected,
                    isConnecting = route.connectionState == MediaRouter.RouteInfo.CONNECTION_STATE_CONNECTING,
                    isConnected = route.connectionState == MediaRouter.RouteInfo.CONNECTION_STATE_CONNECTED,
                    deviceType = route.deviceType,
                )
            }
            .sortedWith(compareByDescending<CastRouteUi> { it.isSelected }.thenBy { it.name })
            .toList()
        _castRoutes.value = routes
    }

    fun selectCastRoute(routeId: String): Boolean {
        val router = mediaRouter ?: return false
        val target = router.routes.firstOrNull { it.id == routeId } ?: return false
        initializeCastIfNeeded()
        router.selectRoute(target)
        refreshCastRoutes(router)
        return true
    }

    fun disconnectCast() {
        castHandoffJob?.cancel()
        runCatching {
            mediaRouter?.let { router ->
                router.unselect(MediaRouter.UNSELECT_REASON_STOPPED)
                router.selectRoute(router.defaultRoute)
            }
            castContext?.sessionManager?.endCurrentSession(true)
        }
        castPlayer?.let { handleCastSessionUnavailable(it) }
    }

    private fun handleCastSessionAvailable(remotePlayer: CastPlayer) {
        val friendlyName = castContext?.sessionManager?.currentCastSession?.castDevice?.friendlyName
        _castDeviceName.value = friendlyName
        _isCasting.value = true

        val localIndex = exoPlayer.currentMediaItemIndex.coerceAtLeast(0)
        val localPos = exoPlayer.currentPosition.coerceAtLeast(0L)
        val localPlaying = exoPlayer.playWhenReady
        val localItems = exoPlayer.mediaItems

        exoPlayer.playWhenReady = false
        mediaSession.setPlayer(remotePlayer)
        _activePlayerFlow.value = remotePlayer
        onCastStateChanged()

        castHandoffJob?.cancel()
        castHandoffJob = scope.launch {
            val currentItem = localItems.getOrNull(localIndex) ?: return@launch
            val resolvedCurrent = withContext(Dispatchers.IO) {
                toCastMediaItem(currentItem)
            } ?: return@launch

            remotePlayer.setMediaItem(resolvedCurrent, localPos)
            remotePlayer.prepare()
            remotePlayer.playWhenReady = localPlaying
            onCastStateChanged()

            val upcoming = localItems.drop(localIndex + 1).take(20)
            if (upcoming.isNotEmpty()) {
                val resolvedUpcoming = withContext(Dispatchers.IO) {
                    upcoming.mapNotNull { item -> toCastMediaItem(item) }
                }
                if (_isCasting.value && resolvedUpcoming.isNotEmpty()) {
                    remotePlayer.addMediaItems(resolvedUpcoming)
                }
            }
        }
    }

    private fun handleCastSessionUnavailable(remotePlayer: CastPlayer) {
        castHandoffJob?.cancel()
        if (_activePlayerFlow.value !== exoPlayer) {
            val castMediaId = remotePlayer.currentMediaItem?.mediaId
            val castIndex = remotePlayer.currentMediaItemIndex
            val castPos = remotePlayer.currentPosition.coerceAtLeast(0L)
            val castPlaying = remotePlayer.playWhenReady

            mediaSession.setPlayer(exoPlayer)
            _activePlayerFlow.value = exoPlayer

            if (exoPlayer.mediaItemCount > 0) {
                val matchedIdx = if (!castMediaId.isNullOrBlank()) {
                    exoPlayer.mediaItems.indexOfFirst { it.mediaId == castMediaId }
                } else {
                    -1
                }
                val targetIdx = when {
                    matchedIdx >= 0 -> matchedIdx
                    castIndex in 0 until exoPlayer.mediaItemCount -> castIndex
                    else -> exoPlayer.currentMediaItemIndex.coerceAtLeast(0)
                }
                exoPlayer.seekTo(targetIdx, castPos)
                if (exoPlayer.playbackState == Player.STATE_IDLE) {
                    exoPlayer.prepare()
                }
                exoPlayer.playWhenReady = castPlaying
            }
        }
        _isCasting.value = false
        _castDeviceName.value = null
        mediaRouter?.let { refreshCastRoutes(it) }
        if (!isDiscoveryActive) {
            detachMediaRouter()
        }
        onCastStateChanged()
    }

    private suspend fun toCastMediaItem(source: MediaItem): MediaItem? {
        val resolved = resolveStreamUrl(source.mediaId) ?: return null
        val inferredMime = resolved.mimeType?.takeIf { it.isNotBlank() }
            ?: MimeTypes.AUDIO_MP4
        return MediaItem.Builder()
            .setMediaId(source.mediaId)
            .setUri(resolved.streamUrl.toUri())
            .setMimeType(inferredMime)
            .setMediaMetadata(source.mediaMetadata)
            .build()
    }

    fun refreshAudioOutputs() {
        val rawDevices = audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
        val mapped = rawDevices.mapNotNull { info ->
            val kind = when (info.type) {
                AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
                AudioDeviceInfo.TYPE_BLE_HEADSET,
                AudioDeviceInfo.TYPE_BLE_SPEAKER,
                AudioDeviceInfo.TYPE_BLE_BROADCAST -> AudioOutputKind.BLUETOOTH

                AudioDeviceInfo.TYPE_BLUETOOTH_SCO -> return@mapNotNull null

                AudioDeviceInfo.TYPE_WIRED_HEADSET,
                AudioDeviceInfo.TYPE_WIRED_HEADPHONES -> AudioOutputKind.WIRED

                AudioDeviceInfo.TYPE_USB_DEVICE,
                AudioDeviceInfo.TYPE_USB_HEADSET,
                AudioDeviceInfo.TYPE_USB_ACCESSORY -> AudioOutputKind.USB

                AudioDeviceInfo.TYPE_HDMI,
                AudioDeviceInfo.TYPE_HDMI_ARC,
                AudioDeviceInfo.TYPE_HDMI_EARC -> AudioOutputKind.HDMI

                AudioDeviceInfo.TYPE_BUILTIN_SPEAKER -> AudioOutputKind.SPEAKER

                AudioDeviceInfo.TYPE_BUILTIN_EARPIECE,
                AudioDeviceInfo.TYPE_BUILTIN_SPEAKER_SAFE,
                AudioDeviceInfo.TYPE_TELEPHONY -> return@mapNotNull null

                else -> AudioOutputKind.OTHER
            }
            val label = info.productName?.toString()?.trim().takeUnless { it.isNullOrEmpty() }
                ?: Build.MODEL
            AudioOutputDeviceUi(
                id = info.id,
                name = label,
                kind = kind,
            )
        }
            .distinctBy { it.kind to it.name }
            .sortedBy {
                when (it.kind) {
                    AudioOutputKind.BLUETOOTH -> 0
                    AudioOutputKind.USB -> 1
                    AudioOutputKind.WIRED -> 2
                    AudioOutputKind.HDMI -> 3
                    AudioOutputKind.SPEAKER -> 4
                    AudioOutputKind.OTHER -> 5
                }
            }
        _audioOutputs.value = mapped
    }

    fun openSystemOutputSwitcher(): Boolean {
        val intents = buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                add(
                    Intent("com.android.settings.panel.action.MEDIA_OUTPUT").apply {
                        putExtra("com.android.settings.panel.extra.PACKAGE_NAME", context.packageName)
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                )
            }
            add(
                Intent(Settings.ACTION_BLUETOOTH_SETTINGS).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
            add(
                Intent(Settings.ACTION_SOUND_SETTINGS).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
        }
        for (intent in intents) {
            val started = runCatching {
                context.startActivity(intent)
                true
            }.getOrDefault(false)
            if (started) return true
        }
        return false
    }

    fun release() {
        castHandoffJob?.cancel()
        runCatching { audioManager.unregisterAudioDeviceCallback(audioDeviceCallback) }
        detachMediaRouter()
        runCatching { castPlayer?.release() }
        castPlayer = null
    }

    private data class CastSnapshot(
        val enabled: Boolean,
        val available: Boolean,
        val casting: Boolean,
        val name: String?,
        val routesCount: Int,
    )

    private data class DeviceSnapshot(
        val autoResume: Boolean,
        val watchActions: Boolean,
        val controllers: Set<String>,
        val outputs: List<AudioOutputDeviceUi>,
    )

    companion object {
        private const val TAG = "MultiDeviceController"
    }
}
