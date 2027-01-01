@file:OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class,
    ExperimentalFoundationApi::class,
)

package com.cgens67.avidtune.ui.player

import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import kotlinx.coroutines.withTimeoutOrNull
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.navigation.NavController
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.cgens67.avidtune.LocalPlayerConnection
import com.cgens67.avidtune.R
import com.cgens67.avidtune.constants.CoverResolution
import com.cgens67.avidtune.constants.CoverResolutionKey
import com.cgens67.avidtune.constants.DarkModeKey
import com.cgens67.avidtune.constants.EnableAnimatedArtworkKey
import com.cgens67.avidtune.constants.PlayerBackgroundStyle
import com.cgens67.avidtune.constants.PlayerBackgroundStyleKey
import com.cgens67.avidtune.constants.SwipeThumbnailKey
import com.cgens67.avidtune.extensions.currentMetadata
import com.cgens67.avidtune.extensions.metadata
import com.cgens67.avidtune.extensions.toggleRepeatMode
import com.cgens67.avidtune.local.isLocalMediaId
import com.cgens67.avidtune.local.localArtistRoute
import com.cgens67.avidtune.models.MediaMetadata
import com.cgens67.avidtune.playback.LiveWaveformState
import com.cgens67.avidtune.rememberAppSystemBarsInsets
import com.cgens67.avidtune.ui.component.AppConfig
import com.cgens67.avidtune.ui.component.AnimatedArtworkVideo
import com.cgens67.avidtune.ui.component.BottomSheetState
import com.cgens67.avidtune.ui.component.LocalBottomSheetPageState
import com.cgens67.avidtune.ui.component.LocalMenuState
import com.cgens67.avidtune.ui.component.LyricsV2
import com.cgens67.avidtune.ui.component.rememberAnimatedArtworkUrl
import com.cgens67.avidtune.ui.menu.PlayerMenu
import com.cgens67.avidtune.ui.menu.ShowMediaInfo
import com.cgens67.avidtune.ui.screens.settings.DarkMode
import com.cgens67.avidtune.ui.utils.resize
import com.cgens67.avidtune.utils.makeTimeString
import com.cgens67.avidtune.utils.rememberEnumPreference
import com.cgens67.avidtune.utils.rememberPreference
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

@Immutable
internal data class WaveThemeColors(
    val backdropTop: Color,
    val backdropBottom: Color,
    val podSurface: Color,
    val podInnerButton: Color,
    val podIcon: Color,
    val podHalo: Color,
    val waveActive: Color,
    val waveTrack: Color,
    val waveThumb: Color,
    val primaryText: Color,
    val secondaryText: Color,
    val pillInactive: Color,
    val pillInactiveText: Color,
    val pillActive: Color,
    val pillActiveText: Color,
    val backingCard: Color,
)

@Composable
internal fun rememberWaveThemeColors(
    gradientColors: List<Color>,
    playerBackground: PlayerBackgroundStyle,
    isDarkTheme: Boolean,
): WaveThemeColors {
    val seed = gradientColors.firstOrNull() ?: MaterialTheme.colorScheme.primary
    val useDarkVisuals = playerBackground != PlayerBackgroundStyle.DEFAULT || isDarkTheme

    return remember(seed, gradientColors, useDarkVisuals, playerBackground) {
        if (useDarkVisuals) {
            val baseDark = Color(0xFF10100E)
            val tintedTop = lerp(baseDark, seed, 0.14f)
            val tintedBottom = lerp(Color(0xFF0A0A09), seed, 0.06f)
            val warmCream = lerp(Color(0xFFEAE3DA), seed, 0.10f)
            val softSand = lerp(Color(0xFFC5B1A0), seed, 0.22f)
            WaveThemeColors(
                backdropTop = if (playerBackground == PlayerBackgroundStyle.DEFAULT) tintedTop else Color.Transparent,
                backdropBottom = if (playerBackground == PlayerBackgroundStyle.DEFAULT) tintedBottom else Color.Transparent,
                podSurface = warmCream.copy(alpha = 0.94f),
                podInnerButton = lerp(warmCream, Color.White, 0.24f),
                podIcon = Color(0xFF1C1A18),
                podHalo = warmCream,
                waveActive = softSand,
                waveTrack = warmCream.copy(alpha = 0.28f),
                waveThumb = softSand,
                primaryText = Color(0xFFF7F4F0),
                secondaryText = Color(0xFFF7F4F0).copy(alpha = 0.66f),
                pillInactive = Color(0xFF262422).copy(alpha = if (playerBackground == PlayerBackgroundStyle.DEFAULT) 0.95f else 0.72f),
                pillInactiveText = Color(0xFFF2EDE7),
                pillActive = warmCream,
                pillActiveText = Color(0xFF1A1816),
                backingCard = lerp(Color(0xFF8C7E71), seed, 0.25f).copy(alpha = 0.36f),
            )
        } else {
            val baseLight = Color(0xFFF5F1EB)
            val tintedTop = lerp(baseLight, seed, 0.08f)
            val tintedBottom = lerp(Color(0xFFEBE4DA), seed, 0.12f)
            val darkInk = Color(0xFF1E1B18)
            val warmPod = Color(0xFFFFFFFF).copy(alpha = 0.92f)
            val accent = lerp(Color(0xFF6B5344), seed, 0.35f)
            WaveThemeColors(
                backdropTop = tintedTop,
                backdropBottom = tintedBottom,
                podSurface = warmPod,
                podInnerButton = lerp(Color(0xFFF4EFE9), seed, 0.08f),
                podIcon = darkInk,
                podHalo = accent,
                waveActive = accent,
                waveTrack = darkInk.copy(alpha = 0.16f),
                waveThumb = accent,
                primaryText = darkInk,
                secondaryText = darkInk.copy(alpha = 0.62f),
                pillInactive = Color(0xFFE3DBD1).copy(alpha = 0.9f),
                pillInactiveText = darkInk,
                pillActive = darkInk,
                pillActiveText = Color(0xFFF7F3EE),
                backingCard = lerp(Color(0xFF9E8A78), seed, 0.22f).copy(alpha = 0.28f),
            )
        }
    }
}

private enum class WaveOverlay {
    NONE,
    LYRICS,
    QUEUE,
}

@Composable
fun PlayerV4(
    state: BottomSheetState,
    navController: NavController,
    gradientColors: List<Color>,
    onOpenFullscreenVideo: () -> Unit = {},
    onOpenVideoQuality: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val playerConnection = LocalPlayerConnection.current ?: return
    val menuState = LocalMenuState.current
    val bottomSheetPageState = LocalBottomSheetPageState.current
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    val thumbnailCornerRadius by remember(context) {
        AppConfig.thumbnailCornerRadiusFlow(context)
    }.collectAsState(initial = 16f)

    val mediaMetadata by playerConnection.mediaMetadata.collectAsState()
    val isPlaying by playerConnection.isPlaying.collectAsState()
    val isLivePlayback by playerConnection.isLivePlayback.collectAsState()
    val isLiveDvrSeekable by playerConnection.isLiveDvrSeekable.collectAsState()
    val playbackState by playerConnection.playbackState.collectAsState()
    val currentSong by playerConnection.currentSong.collectAsState(initial = null)
    val isLiked = currentSong?.song?.liked == true
    val rawMediaMetadata =
        mediaMetadata ?: playerConnection.player.currentMediaItem?.metadata ?: playerConnection.player.currentMetadata
    val resolvedMetadata = rememberResolvedPlayerMetadata(
        rawMediaMetadata = rawMediaMetadata,
        currentSong = currentSong,
    )
    val currentMetadata = resolvedMetadata ?: mediaMetadata

    val shuffleModeEnabled by playerConnection.shuffleModeEnabled.collectAsState()
    val repeatMode by playerConnection.repeatMode.collectAsState()
    val canSkipPrevious by playerConnection.canSkipPrevious.collectAsState()
    val canSkipNext by playerConnection.canSkipNext.collectAsState()
    val queueTitle by playerConnection.queueTitle.collectAsState()
    val originLabel = remember(queueTitle, currentMetadata?.album?.title) {
        queueTitle?.takeIf { it.isNotBlank() }
            ?: currentMetadata?.album?.title?.takeIf { it.isNotBlank() }
    }

    val isSystemDark = isSystemInDarkTheme()
    val darkTheme by rememberEnumPreference(DarkModeKey, defaultValue = DarkMode.AUTO)
    val useDarkTheme = remember(darkTheme, isSystemDark) {
        if (darkTheme == DarkMode.AUTO) isSystemDark else darkTheme == DarkMode.ON
    }
    val isDarkTheme = useDarkTheme && MaterialTheme.colorScheme.surface.luminance() < 0.5f

    val playerBackground by rememberEnumPreference(
        key = PlayerBackgroundStyleKey,
        defaultValue = PlayerBackgroundStyle.DEFAULT,
    )
    val (coverResolution) = rememberEnumPreference(
        key = CoverResolutionKey,
        defaultValue = CoverResolution.RES_1080,
    )
    val swipeThumbnail by rememberPreference(SwipeThumbnailKey, true)
    val isSwipeToSkipEnabled =
        swipeThumbnail && !state.isCollapsed && !playerConnection.isGuestPlaybackRestricted

    val waveColors = rememberWaveThemeColors(
        gradientColors = gradientColors,
        playerBackground = playerBackground,
        isDarkTheme = isDarkTheme,
    )

    var position by remember { mutableLongStateOf(0L) }
    var duration by remember { mutableLongStateOf(0L) }
    var scrubbedPosition by remember { mutableStateOf<Long?>(null) }
    var seekLockUntilMs by remember { mutableLongStateOf(0L) }
    var activeOverlay by remember { mutableStateOf(WaveOverlay.NONE) }

    val isImmersiveBackground = playerBackground == PlayerBackgroundStyle.APPLE_MUSIC ||
        playerBackground == PlayerBackgroundStyle.IMMERSIVE_ARTWORK
    val showsVideo = rememberShowsMusicVideo(currentMetadata)
    val videoAspect by MusicVideoEngine.aspect.collectAsState()
    val targetCardAspect = if (showsVideo) videoAspect.coerceIn(1.2f, 2.0f) else 1f
    val animatedCardAspect by animateFloatAsState(
        targetValue = targetCardAspect,
        animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
        label = "waveCardAspect",
    )

    var showSeekFeedback by remember { mutableStateOf(false) }
    var seekDirectionText by remember { mutableStateOf("") }
    LaunchedEffect(showSeekFeedback) {
        if (showSeekFeedback) {
            delay(800)
            showSeekFeedback = false
        }
    }

    val isFullscreenVideoActive = LocalIsFullscreenVideoActive.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var lifecycleResumeTick by remember { mutableIntStateOf(0) }
    val activePlayerForSync = playerConnection.activePlayer

    DisposableEffect(lifecycleOwner, activePlayerForSync) {
        fun syncProgress(force: Boolean = false) {
            if (scrubbedPosition == null) {
                val rawDuration = activePlayerForSync.duration
                val livePos = activePlayerForSync.currentPosition.coerceAtLeast(0L)
                val now = System.currentTimeMillis()
                if (force || now >= seekLockUntilMs || kotlin.math.abs(livePos - position) < 1_200L) {
                    position = livePos
                    if (force) {
                        seekLockUntilMs = 0L
                    }
                }
                duration = if (rawDuration == C.TIME_UNSET || rawDuration < 0L) 0L else rawDuration
            }
        }
        val lifecycleObserver = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_START || event == Lifecycle.Event.ON_RESUME) {
                syncProgress(force = true)
                lifecycleResumeTick++
            }
        }
        val listener = object : Player.Listener {
            override fun onPositionDiscontinuity(
                oldPosition: Player.PositionInfo,
                newPosition: Player.PositionInfo,
                reason: Int
            ) {
                syncProgress(force = false)
            }

            override fun onMediaItemTransition(mediaItem: androidx.media3.common.MediaItem?, reason: Int) {
                syncProgress(force = true)
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                syncProgress(force = false)
            }
        }
        lifecycleOwner.lifecycle.addObserver(lifecycleObserver)
        activePlayerForSync.addListener(listener)
        syncProgress(force = true)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(lifecycleObserver)
            activePlayerForSync.removeListener(listener)
        }
    }

    LaunchedEffect(isPlaying, mediaMetadata?.id, isFullscreenVideoActive, state.isCollapsed, lifecycleResumeTick) {
        if (scrubbedPosition == null) {
            val target = playerConnection.activePlayer
            val rawDuration = target.duration
            val livePos = target.currentPosition.coerceAtLeast(0L)
            val now = System.currentTimeMillis()
            if (now >= seekLockUntilMs || kotlin.math.abs(livePos - position) < 1_200L) {
                position = livePos
            }
            duration = if (rawDuration == C.TIME_UNSET || rawDuration < 0) 0L else rawDuration
        }
        if (isPlaying && !isFullscreenVideoActive && !state.isCollapsed) {
            while (isActive) {
                delay(120L)
                if (scrubbedPosition == null) {
                    val target = playerConnection.activePlayer
                    val rawDuration = target.duration
                    val livePos = target.currentPosition.coerceAtLeast(0L)
                    val now = System.currentTimeMillis()
                    val caughtUp = kotlin.math.abs(livePos - position) < 1_200L
                    if (now >= seekLockUntilMs || caughtUp) {
                        position = livePos
                        if (caughtUp && now < seekLockUntilMs) {
                            seekLockUntilMs = 0L
                        }
                    }
                    duration = if (rawDuration == C.TIME_UNSET || rawDuration < 0) 0L else rawDuration
                }
            }
        }
    }

    LaunchedEffect(state.isCollapsed) {
        if (state.isCollapsed) {
            activeOverlay = WaveOverlay.NONE
        }
    }

    val currentDisplayPos = scrubbedPosition ?: position
    val isBuffering = playbackState == Player.STATE_BUFFERING
    val isUnboundedLive = isLivePlayback && !isLiveDvrSeekable

    val appSystemBarsInsets = rememberAppSystemBarsInsets()

    val openMenu: () -> Unit = {
        val meta = currentMetadata
        if (meta != null) {
            menuState.show {
                PlayerMenu(
                    mediaMetadata = meta,
                    navController = navController,
                    playerBottomSheetState = state,
                    onShowDetailsDialog = {
                        bottomSheetPageState.show {
                            ShowMediaInfo(meta.id) { bottomSheetPageState.dismiss() }
                        }
                    },
                    onDismiss = menuState::dismiss,
                )
            }
        }
    }

    val openArtist: () -> Unit = {
        val meta = currentMetadata
        val firstArtist = meta?.artists?.firstOrNull()
        if (firstArtist != null) {
            if (isLocalMediaId(meta.id) && firstArtist.name.isNotBlank()) {
                state.collapseSoft()
                navController.navigate(localArtistRoute(firstArtist.name))
            } else if (!firstArtist.id.isNullOrBlank()) {
                state.collapseSoft()
                navController.navigate("artist/${firstArtist.id}")
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .then(
                if (playerBackground == PlayerBackgroundStyle.DEFAULT) {
                    Modifier.background(
                        Brush.verticalGradient(
                            colors = listOf(waveColors.backdropTop, waveColors.backdropBottom),
                        )
                    )
                } else {
                    Modifier
                }
            ),
    ) {
        // Expressive M3 motion specs driven by the active MotionScheme
        val overlaySpatialSpec = MaterialTheme.motionScheme.defaultSpatialSpec<IntOffset>()
        val overlayEffectsSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
        val fastSpatialFloat = MaterialTheme.motionScheme.fastSpatialSpec<Float>()
        val slowSpatialFloat = MaterialTheme.motionScheme.slowSpatialSpec<Float>()
        BackHandler(enabled = activeOverlay == WaveOverlay.LYRICS) {
            activeOverlay = WaveOverlay.NONE
        }

        val isOverlayOpen = activeOverlay == WaveOverlay.QUEUE
        val playerDepthScale by animateFloatAsState(
            targetValue = if (isOverlayOpen) 0.94f else 1f,
            animationSpec = slowSpatialFloat,
            label = "v4PlayerDepthScale",
        )
        val playerDepthAlpha by animateFloatAsState(
            targetValue = if (isOverlayOpen) 0f else 1f,
            animationSpec = overlayEffectsSpec,
            label = "v4PlayerDepthAlpha",
        )

        // Main Player v4 surface
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = playerDepthScale
                    scaleY = playerDepthScale
                    alpha = playerDepthAlpha
                }
                .windowInsetsPadding(appSystemBarsInsets),
        ) {
            if (isLandscape) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 24.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(28.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .weight(0.9f)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.Center,
                    ) {
                        AnimatedContent(
                            targetState = activeOverlay == WaveOverlay.LYRICS,
                            transitionSpec = {
                                (fadeIn(overlayEffectsSpec) + scaleIn(initialScale = 0.96f, animationSpec = fastSpatialFloat)) togetherWith
                                    (fadeOut(overlayEffectsSpec) + scaleOut(targetScale = 0.96f, animationSpec = fastSpatialFloat))
                            },
                            label = "v4LandscapeCoverOrLyrics",
                            modifier = Modifier.fillMaxSize(),
                        ) { showInlineLyrics ->
                            if (showInlineLyrics) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(RoundedCornerShape(28.dp))
                                        .background(waveColors.pillInactive.copy(alpha = 0.45f)),
                                ) {
                                    LyricsV2(
                                        mediaMetadata = currentMetadata,
                                        showLyrics = true,
                                        positionProvider = { currentDisplayPos },
                                        textColor = waveColors.primaryText,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                    IconButton(
                                        onClick = { activeOverlay = WaveOverlay.NONE },
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(6.dp)
                                            .testTag("player_v4_close_inline_lyrics"),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(waveColors.backdropBottom.copy(alpha = 0.55f)),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                painter = painterResource(R.drawable.close),
                                                contentDescription = stringResource(R.string.close),
                                                tint = waveColors.primaryText,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }
                                }
                            } else {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    WaveArtworkCard(
                                        mediaMetadata = currentMetadata,
                                        coverResolution = coverResolution,
                                        thumbnailCornerRadius = thumbnailCornerRadius,
                                        waveColors = waveColors,
                                        isPlaying = isPlaying,
                                        isImmersiveBackground = isImmersiveBackground,
                                        isArtworkActive = !state.isCollapsed && activeOverlay == WaveOverlay.NONE,
                                        swipeEnabled = isSwipeToSkipEnabled,
                                        showSeekFeedback = showSeekFeedback,
                                        seekDirectionText = seekDirectionText,
                                        onTap = { activeOverlay = WaveOverlay.LYRICS },
                                        onLongPress = openMenu,
                                        onSwipePrevious = { if (canSkipPrevious) playerConnection.seekToPrevious() },
                                        onSwipeNext = { if (canSkipNext) playerConnection.seekToNext() },
                                        onDoubleTapRewind = {
                                            if (!isUnboundedLive) {
                                                playerConnection.rewind()
                                                val newPos = playerConnection.player.currentPosition.coerceAtLeast(0L)
                                                position = newPos
                                                seekLockUntilMs = System.currentTimeMillis() + 500L
                                                seekDirectionText = "-${playerConnection.seekIncrementMs / 1000}s"
                                                showSeekFeedback = true
                                            }
                                        },
                                        onDoubleTapForward = {
                                            if (!isUnboundedLive) {
                                                playerConnection.fastForward()
                                                val newPos = playerConnection.player.currentPosition.coerceAtLeast(0L)
                                                position = newPos
                                                seekLockUntilMs = System.currentTimeMillis() + 500L
                                                seekDirectionText = "+${playerConnection.seekIncrementMs / 1000}s"
                                                showSeekFeedback = true
                                            }
                                        },
                                        onOpenFullscreenVideo = onOpenFullscreenVideo,
                                        onOpenVideoQuality = onOpenVideoQuality,
                                        modifier = Modifier
                                            .fillMaxHeight(0.86f)
                                            .aspectRatio(animatedCardAspect),
                                    )
                                }
                            }
                        }
                    }

                    Column(
                        modifier = Modifier
                            .weight(1.1f)
                            .fillMaxHeight()
                            .widthIn(max = 520.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        WaveOriginHeader(
                            originLabel = originLabel,
                            waveColors = waveColors,
                            playerBackground = playerBackground,
                            isDarkTheme = isDarkTheme,
                            onClick = {
                                navigateFromOriginCaption(
                                    metadata = currentMetadata,
                                    queueTitle = queueTitle,
                                    state = state,
                                    navController = navController,
                                    onOpenQueue = { activeOverlay = WaveOverlay.QUEUE },
                                )
                            },
                        )

                        WaveMetadataRow(
                            title = currentMetadata?.title.orEmpty(),
                            artist = currentMetadata?.artists?.joinToString(", ") { it.name }.orEmpty(),
                            isLiked = isLiked,
                            waveColors = waveColors,
                            onArtistClick = openArtist,
                            onToggleLike = { playerConnection.toggleLike() },
                            onMenuClick = openMenu,
                        )

                        WaveScrubberWithTimes(
                            mediaId = currentMetadata?.id,
                            positionMs = currentDisplayPos,
                            durationMs = duration,
                            isPlaying = isPlaying,
                            isLive = isUnboundedLive,
                            waveColors = waveColors,
                            enabled = !isUnboundedLive && !playerConnection.isGuestPlaybackRestricted,
                            onScrubChange = { scrubbedPosition = it },
                            onScrubFinished = { finalPos ->
                                seekLockUntilMs = System.currentTimeMillis() + 700L
                                position = finalPos
                                scrubbedPosition = null
                                playerConnection.player.seekTo(finalPos)
                            },
                            playerBackground = playerBackground,
                            thumbnailUrl = currentMetadata?.thumbnailUrl,
                            surroundingColors = gradientColors,
                        )

                        WaveTransportPod(
                            isPlaying = isPlaying,
                            isBuffering = isBuffering,
                            canSkipPrevious = canSkipPrevious,
                            canSkipNext = canSkipNext,
                            waveColors = waveColors,
                            onPrevious = { playerConnection.seekToPrevious() },
                            onPlayPause = { playerConnection.togglePlayPause() },
                            onNext = { playerConnection.seekToNext() },
                            podHeight = 100.dp,
                            playButtonSize = 64.dp,
                            sideButtonSize = 48.dp,
                        )

                        WaveBottomActionBar(
                            shuffleEnabled = shuffleModeEnabled,
                            repeatMode = repeatMode,
                            isLyricsOpen = activeOverlay == WaveOverlay.LYRICS,
                            isQueueOpen = activeOverlay == WaveOverlay.QUEUE,
                            controlsEnabled = !playerConnection.isGuestPlaybackRestricted,
                            waveColors = waveColors,
                            onToggleShuffle = {
                                playerConnection.player.shuffleModeEnabled = !shuffleModeEnabled
                            },
                            onToggleRepeat = { playerConnection.player.toggleRepeatMode() },
                            onOpenLyrics = {
                                activeOverlay = if (activeOverlay == WaveOverlay.LYRICS) {
                                    WaveOverlay.NONE
                                } else {
                                    WaveOverlay.LYRICS
                                }
                            },
                            onOpenQueue = { activeOverlay = WaveOverlay.QUEUE },
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 24.dp, vertical = 10.dp)
                        .widthIn(max = 520.dp)
                        .align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    WaveOriginHeader(
                        originLabel = originLabel,
                        waveColors = waveColors,
                        playerBackground = playerBackground,
                        isDarkTheme = isDarkTheme,
                        onClick = {
                            navigateFromOriginCaption(
                                metadata = currentMetadata,
                                queueTitle = queueTitle,
                                state = state,
                                navController = navController,
                                onOpenQueue = { activeOverlay = WaveOverlay.QUEUE },
                            )
                        },
                        modifier = Modifier.padding(top = 2.dp, bottom = 10.dp),
                    )

                    BoxWithConstraints(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center,
                    ) {
                        val availW = (maxWidth - 8.dp).coerceAtLeast(180.dp)
                        val availH = (maxHeight - 12.dp).coerceAtLeast(180.dp)
                        val (cardW, cardH) = if (availW / animatedCardAspect <= availH) {
                            availW to (availW / animatedCardAspect)
                        } else {
                            (availH * animatedCardAspect) to availH
                        }
                        AnimatedContent(
                            targetState = activeOverlay == WaveOverlay.LYRICS,
                            transitionSpec = {
                                (fadeIn(overlayEffectsSpec) + scaleIn(initialScale = 0.96f, animationSpec = fastSpatialFloat)) togetherWith
                                    (fadeOut(overlayEffectsSpec) + scaleOut(targetScale = 0.96f, animationSpec = fastSpatialFloat))
                            },
                            label = "v4PortraitCoverOrLyrics",
                            modifier = Modifier.fillMaxSize(),
                        ) { showInlineLyrics ->
                            if (showInlineLyrics) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(RoundedCornerShape(28.dp))
                                        .background(waveColors.pillInactive.copy(alpha = 0.45f)),
                                ) {
                                    LyricsV2(
                                        mediaMetadata = currentMetadata,
                                        showLyrics = true,
                                        positionProvider = { currentDisplayPos },
                                        textColor = waveColors.primaryText,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                    IconButton(
                                        onClick = { activeOverlay = WaveOverlay.NONE },
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(6.dp)
                                            .testTag("player_v4_close_inline_lyrics"),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(waveColors.backdropBottom.copy(alpha = 0.55f)),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                painter = painterResource(R.drawable.close),
                                                contentDescription = stringResource(R.string.close),
                                                tint = waveColors.primaryText,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }
                                }
                            } else {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    WaveArtworkCard(
                                        mediaMetadata = currentMetadata,
                                        coverResolution = coverResolution,
                                        thumbnailCornerRadius = thumbnailCornerRadius,
                                        waveColors = waveColors,
                                        isPlaying = isPlaying,
                                        isImmersiveBackground = isImmersiveBackground,
                                        isArtworkActive = !state.isCollapsed && activeOverlay == WaveOverlay.NONE,
                                        swipeEnabled = isSwipeToSkipEnabled,
                                        showSeekFeedback = showSeekFeedback,
                                        seekDirectionText = seekDirectionText,
                                        onTap = { activeOverlay = WaveOverlay.LYRICS },
                                        onLongPress = openMenu,
                                        onSwipePrevious = { if (canSkipPrevious) playerConnection.seekToPrevious() },
                                        onSwipeNext = { if (canSkipNext) playerConnection.seekToNext() },
                                        onDoubleTapRewind = {
                                            if (!isUnboundedLive) {
                                                playerConnection.rewind()
                                                val newPos = playerConnection.player.currentPosition.coerceAtLeast(0L)
                                                position = newPos
                                                seekLockUntilMs = System.currentTimeMillis() + 500L
                                                seekDirectionText = "-${playerConnection.seekIncrementMs / 1000}s"
                                                showSeekFeedback = true
                                            }
                                        },
                                        onDoubleTapForward = {
                                            if (!isUnboundedLive) {
                                                playerConnection.fastForward()
                                                val newPos = playerConnection.player.currentPosition.coerceAtLeast(0L)
                                                position = newPos
                                                seekLockUntilMs = System.currentTimeMillis() + 500L
                                                seekDirectionText = "+${playerConnection.seekIncrementMs / 1000}s"
                                                showSeekFeedback = true
                                            }
                                        },
                                        onOpenFullscreenVideo = onOpenFullscreenVideo,
                                        onOpenVideoQuality = onOpenVideoQuality,
                                        modifier = Modifier.size(width = cardW, height = cardH),
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    WaveMetadataRow(
                        title = currentMetadata?.title.orEmpty(),
                        artist = currentMetadata?.artists?.joinToString(", ") { it.name }.orEmpty(),
                        isLiked = isLiked,
                        waveColors = waveColors,
                        onArtistClick = openArtist,
                        onToggleLike = { playerConnection.toggleLike() },
                        onMenuClick = openMenu,
                    )

                    Spacer(Modifier.height(10.dp))

                    WaveScrubberWithTimes(
                        mediaId = currentMetadata?.id,
                        positionMs = currentDisplayPos,
                        durationMs = duration,
                        isPlaying = isPlaying,
                        isLive = isUnboundedLive,
                        waveColors = waveColors,
                        enabled = !isUnboundedLive && !playerConnection.isGuestPlaybackRestricted,
                        onScrubChange = { scrubbedPosition = it },
                        onScrubFinished = { finalPos ->
                            seekLockUntilMs = System.currentTimeMillis() + 700L
                            position = finalPos
                            scrubbedPosition = null
                            playerConnection.player.seekTo(finalPos)
                        },
                        playerBackground = playerBackground,
                        thumbnailUrl = currentMetadata?.thumbnailUrl,
                        surroundingColors = gradientColors,
                    )

                    Spacer(Modifier.height(16.dp))

                    WaveTransportPod(
                        isPlaying = isPlaying,
                        isBuffering = isBuffering,
                        canSkipPrevious = canSkipPrevious,
                        canSkipNext = canSkipNext,
                        waveColors = waveColors,
                        onPrevious = { playerConnection.seekToPrevious() },
                        onPlayPause = { playerConnection.togglePlayPause() },
                        onNext = { playerConnection.seekToNext() },
                    )

                    Spacer(Modifier.height(22.dp))

                    WaveBottomActionBar(
                        shuffleEnabled = shuffleModeEnabled,
                        repeatMode = repeatMode,
                        isLyricsOpen = activeOverlay == WaveOverlay.LYRICS,
                        isQueueOpen = activeOverlay == WaveOverlay.QUEUE,
                        controlsEnabled = !playerConnection.isGuestPlaybackRestricted,
                        waveColors = waveColors,
                        onToggleShuffle = {
                            playerConnection.player.shuffleModeEnabled = !shuffleModeEnabled
                        },
                        onToggleRepeat = { playerConnection.player.toggleRepeatMode() },
                        onOpenLyrics = {
                            activeOverlay = if (activeOverlay == WaveOverlay.LYRICS) {
                                WaveOverlay.NONE
                            } else {
                                WaveOverlay.LYRICS
                            }
                        },
                        onOpenQueue = { activeOverlay = WaveOverlay.QUEUE },
                    )

                    Spacer(Modifier.height(10.dp))
                }
            }
        }

        // Dedicated Wave (v4) Queue overlay
        AnimatedVisibility(
            visible = activeOverlay == WaveOverlay.QUEUE,
            enter = slideInVertically(
                initialOffsetY = { it / 3 },
                animationSpec = overlaySpatialSpec,
            ) + scaleIn(
                initialScale = 0.96f,
                animationSpec = fastSpatialFloat,
            ) + fadeIn(overlayEffectsSpec),
            exit = slideOutVertically(
                targetOffsetY = { it / 3 },
                animationSpec = overlaySpatialSpec,
            ) + scaleOut(
                targetScale = 0.96f,
                animationSpec = fastSpatialFloat,
            ) + fadeOut(overlayEffectsSpec),
        ) {
            QueueV4(
                navController = navController,
                playerBottomSheetState = state,
                waveColors = waveColors,
                onClose = { activeOverlay = WaveOverlay.NONE },
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
private fun WaveOriginHeader(
    originLabel: String?,
    waveColors: WaveThemeColors,
    playerBackground: PlayerBackgroundStyle,
    isDarkTheme: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        if (!originLabel.isNullOrBlank()) {
            PlayingFromOriginCaption(
                originLabel = originLabel,
                playerBackground = playerBackground,
                isDarkTheme = isDarkTheme,
                textAlign = TextAlign.Center,
                onClick = onClick,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            )
        } else {
            Spacer(Modifier.height(28.dp))
        }
    }
}

@Composable
private fun WaveArtworkCard(
    mediaMetadata: MediaMetadata?,
    coverResolution: CoverResolution,
    thumbnailCornerRadius: Float,
    waveColors: WaveThemeColors,
    isPlaying: Boolean,
    isImmersiveBackground: Boolean,
    isArtworkActive: Boolean,
    swipeEnabled: Boolean,
    showSeekFeedback: Boolean,
    seekDirectionText: String,
    onTap: () -> Unit,
    onLongPress: () -> Unit,
    onSwipePrevious: () -> Unit,
    onSwipeNext: () -> Unit,
    onDoubleTapRewind: () -> Unit,
    onDoubleTapForward: () -> Unit,
    onOpenFullscreenVideo: () -> Unit,
    onOpenVideoQuality: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val showsVideo = rememberShowsMusicVideo(mediaMetadata)
    val enableAnimatedArtwork by rememberPreference(EnableAnimatedArtworkKey, true)
    val animatedArtworkUrl = rememberAnimatedArtworkUrl(
        mediaMetadata = mediaMetadata,
        enabled = enableAnimatedArtwork && !showsVideo && !isImmersiveBackground,
    )
    var videoRendered by remember(mediaMetadata?.id) { mutableStateOf(false) }

    val slowSpatialFloat = MaterialTheme.motionScheme.slowSpatialSpec<Float>()
    val defaultSpatialFloat = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    val defaultSpatialDp = MaterialTheme.motionScheme.defaultSpatialSpec<Dp>()
    val fastSpatialFloat = MaterialTheme.motionScheme.fastSpatialSpec<Float>()
    val fastEffectsFloat = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
    val defaultEffectsFloat = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()

    val backTilt by animateFloatAsState(
        targetValue = if (showsVideo || isImmersiveBackground) 0f else if (isPlaying) -6.5f else -3.5f,
        animationSpec = slowSpatialFloat,
        label = "waveBackTilt",
    )
    val coverScale by animateFloatAsState(
        targetValue = if (isPlaying || showsVideo) 1f else 0.955f,
        animationSpec = defaultSpatialFloat,
        label = "waveCoverScale",
    )
    val resolvedCornerDp = thumbnailCornerRadius.coerceAtLeast(0f).dp
    val coverCorner by animateDpAsState(
        targetValue = resolvedCornerDp,
        animationSpec = defaultSpatialDp,
        label = "waveCoverCorner",
    )
    val backingCorner by animateDpAsState(
        targetValue = if (thumbnailCornerRadius <= 0f) 0.dp else (thumbnailCornerRadius + 2f).dp,
        animationSpec = defaultSpatialDp,
        label = "waveBackingCorner",
    )
    val coverShape = RoundedCornerShape(coverCorner)
    val showBackingCard = !showsVideo && !isImmersiveBackground
    val hideStaticArtwork = isImmersiveBackground && !showsVideo

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        // Tilted translucent backing card behind the cover (hidden for video & Apple Music/Immersive Artwork)
        if (showBackingCard) {
            Box(
                modifier = Modifier
                    .fillMaxSize(0.95f)
                    .graphicsLayer {
                        rotationZ = backTilt
                        scaleX = coverScale * 1.01f
                        scaleY = coverScale * 1.01f
                    }
                    .clip(RoundedCornerShape(backingCorner))
                    .background(waveColors.backingCard),
            )
        }

        // Foreground album cover / animated artwork / video / transparent gesture zone for immersive themes
        Box(
            modifier = Modifier
                .fillMaxSize(if (showsVideo || isImmersiveBackground) 1f else 0.95f)
                .graphicsLayer {
                    scaleX = coverScale
                    scaleY = coverScale
                }
                .then(
                    if (hideStaticArtwork) {
                        Modifier
                    } else {
                        Modifier
                            .shadow(elevation = 18.dp, shape = coverShape, clip = false)
                            .clip(coverShape)
                            .background(if (showsVideo) Color.Black else Color(0xFF1F1D1B))
                    }
                )
                .pointerInput(Unit) {
                    detectTapGestures(
                        onTap = { onTap() },
                        onLongPress = { onLongPress() },
                        onDoubleTap = { offset ->
                            if (offset.x < size.width / 2f) onDoubleTapRewind()
                            else onDoubleTapForward()
                        },
                    )
                }
                .SwipeGesture(
                    enabled = swipeEnabled,
                    onSwipeLeft = onSwipeNext,
                    onSwipeRight = onSwipePrevious,
                )
                .testTag("player_v4_artwork"),
            contentAlignment = Alignment.Center,
        ) {
            if (isImmersiveBackground && showsVideo && !videoRendered) {
                VideoLoadingBackdrop(
                    modifier = Modifier.fillMaxSize(),
                    videoId = mediaMetadata?.id,
                )
            } else if (!hideStaticArtwork && !showsVideo) {
                AnimatedContent(
                    targetState = mediaMetadata?.thumbnailUrl,
                    transitionSpec = {
                        (fadeIn(defaultEffectsFloat) + scaleIn(defaultSpatialFloat, initialScale = 0.94f)) togetherWith
                            (fadeOut(fastEffectsFloat) + scaleOut(fastSpatialFloat, targetScale = 1.04f))
                    },
                    label = "waveArtworkTransition",
                ) { thumbnailUrl ->
                    AsyncImage(
                        model = ImageRequest.Builder(LocalContext.current)
                            .data(thumbnailUrl?.resize(coverResolution.size, coverResolution.size))
                            .memoryCachePolicy(CachePolicy.ENABLED)
                            .diskCachePolicy(CachePolicy.ENABLED)
                            .crossfade(true)
                            .build(),
                        contentDescription = stringResource(R.string.cover_art),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                if (animatedArtworkUrl != null) {
                    AnimatedArtworkVideo(
                        videoUrl = animatedArtworkUrl,
                        isActive = isArtworkActive,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }

            if (showsVideo && mediaMetadata != null) {
                AndroidMusicVideo(
                    videoId = mediaMetadata.id,
                    fit = true,
                    onRenderedChanged = { videoRendered = it },
                    modifier = Modifier.fillMaxSize(),
                    priority = 1,
                    showLoadingOverlay = !isImmersiveBackground,
                )
                VideoCornerControls(
                    fullscreen = false,
                    onToggleFullscreen = onOpenFullscreenVideo,
                    onOpenQuality = onOpenVideoQuality,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp),
                )
            }

            AnimatedVisibility(
                visible = showSeekFeedback,
                enter = fadeIn(fastEffectsFloat) + scaleIn(fastSpatialFloat, initialScale = 0.72f),
                exit = fadeOut(fastEffectsFloat) + scaleOut(fastSpatialFloat, targetScale = 0.72f),
                modifier = Modifier.align(Alignment.Center),
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color.Black.copy(alpha = 0.72f),
                    shadowElevation = 6.dp,
                ) {
                    Text(
                        text = seekDirectionText,
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                    )
                }
            }
        }
    }
}

@Composable
internal fun WaveMarqueeText(
    text: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    fadeWidth: Dp = 18.dp,
) {
    FadingMarqueeText(
        text = text,
        style = style,
        color = color,
        modifier = modifier,
        initialDelayMillis = 1200L,
        gapWidth = 28.dp,
        fadeWidth = fadeWidth,
    )
}

@Composable
private fun WaveMetadataRow(
    title: String,
    artist: String,
    isLiked: Boolean,
    waveColors: WaveThemeColors,
    onArtistClick: () -> Unit,
    onToggleLike: () -> Unit,
    onMenuClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val metaSpatialOffset = MaterialTheme.motionScheme.defaultSpatialSpec<IntOffset>()
        val metaEffectsFloat = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
        val metaFastEffectsFloat = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
        val likeFastSpatialFloat = MaterialTheme.motionScheme.fastSpatialSpec<Float>()
        val likeFastEffectsColor = MaterialTheme.motionScheme.fastEffectsSpec<Color>()
        val likeTint by animateColorAsState(
            targetValue = if (isLiked) waveColors.waveActive else waveColors.secondaryText,
            animationSpec = likeFastEffectsColor,
            label = "v4MetadataLikeTint",
        )

        AnimatedContent(
            targetState = title to artist,
            transitionSpec = {
                (slideInVertically(metaSpatialOffset) { it / 3 } + fadeIn(metaEffectsFloat)) togetherWith
                    (slideOutVertically(metaSpatialOffset) { -it / 3 } + fadeOut(metaFastEffectsFloat))
            },
            modifier = Modifier.weight(1f),
            label = "waveMetadataTransition",
        ) { (trackTitle, trackArtist) ->
            Column(
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                WaveMarqueeText(
                    text = trackTitle,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 21.sp,
                        lineHeight = 26.sp,
                    ),
                    color = waveColors.primaryText,
                    fadeWidth = 20.dp,
                )
                if (trackArtist.isNotBlank()) {
                    WaveMarqueeText(
                        text = trackArtist,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Medium,
                            fontSize = 16.sp,
                            lineHeight = 20.sp,
                        ),
                        color = waveColors.secondaryText,
                        fadeWidth = 14.dp,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onArtistClick),
                    )
                }
            }
        }

        Spacer(Modifier.width(4.dp))

        IconButton(
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                onToggleLike()
            },
            modifier = Modifier.testTag("player_v4_like_button"),
        ) {
            AnimatedContent(
                targetState = isLiked,
                transitionSpec = {
                    (scaleIn(likeFastSpatialFloat, initialScale = 0.52f) + fadeIn(metaFastEffectsFloat)) togetherWith
                        (scaleOut(likeFastSpatialFloat, targetScale = 0.52f) + fadeOut(metaFastEffectsFloat))
                },
                label = "v4LikeIconMorph",
            ) { liked ->
                Icon(
                    painter = painterResource(if (liked) R.drawable.favorite else R.drawable.favorite_border),
                    contentDescription = stringResource(if (liked) R.string.v4_liked else R.string.like),
                    tint = likeTint,
                    modifier = Modifier.size(24.dp),
                )
            }
        }

        IconButton(
            onClick = onMenuClick,
            modifier = Modifier.testTag("player_v4_more_button"),
        ) {
            Icon(
                painter = painterResource(R.drawable.more_vert),
                contentDescription = stringResource(R.string.more_options),
                tint = waveColors.secondaryText,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

@Composable
internal fun WaveScrubberWithTimes(
    positionMs: Long,
    durationMs: Long,
    isPlaying: Boolean,
    isLive: Boolean,
    waveColors: WaveThemeColors,
    enabled: Boolean,
    onScrubChange: (Long) -> Unit,
    onScrubFinished: (Long) -> Unit,
    modifier: Modifier = Modifier,
    mediaId: String? = null,
    playerBackground: PlayerBackgroundStyle = PlayerBackgroundStyle.DEFAULT,
    thumbnailUrl: String? = null,
    surroundingColors: List<Color> = emptyList(),
) {
    val coloredAccent = rememberColoredPlayerSliderColor(
        thumbnailUrl = thumbnailUrl,
        playerBackground = playerBackground,
        fallbackColor = waveColors.waveActive,
        surroundingColors = surroundingColors,
    ) ?: waveColors.waveActive
    val effectiveActiveColor = coloredAccent
    val effectiveThumbColor = coloredAccent
    val effectiveTrackColor = if (coloredAccent != waveColors.waveActive) {
        coloredAccent.copy(alpha = 0.24f)
    } else {
        waveColors.waveTrack
    }
    val safeDuration = durationMs.coerceAtLeast(1L)
    val fraction = if (isLive) 1f else (positionMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)
    val remainingMs = (durationMs - positionMs).coerceAtLeast(0L)

    Column(modifier = modifier.fillMaxWidth()) {
        com.cgens67.avidtune.ui.component.AbLoopSliderContainer(
            durationMs = durationMs,
            isLive = isLive,
            enabled = enabled,
            horizontalPadding = 0.dp,
            trackInset = 8.dp,
            accentColor = effectiveActiveColor,
            useInitialPassLongPress = false,
        ) { onLongPressFraction ->
            WaveScrubber(
                mediaId = mediaId,
                progress = fraction,
                isPlaying = isPlaying,
                enabled = enabled,
                activeColor = effectiveActiveColor,
                trackColor = effectiveTrackColor,
                thumbColor = effectiveThumbColor,
                onProgressChange = { newFrac ->
                    onScrubChange((newFrac * safeDuration).toLong().coerceIn(0L, safeDuration))
                },
                onProgressChangeFinished = { finalFrac ->
                    onScrubFinished((finalFrac * safeDuration).toLong().coerceIn(0L, safeDuration))
                },
                onLongPressFraction = onLongPressFraction,
            )
        }
        Spacer(Modifier.height(2.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = makeTimeString(positionMs.coerceAtLeast(0L)),
                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                color = waveColors.secondaryText,
            )
            Text(
                text = if (isLive) stringResource(R.string.live_badge) else "-${makeTimeString(remainingMs)}",
                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                color = waveColors.secondaryText,
            )
        }
    }
}

@Composable
internal fun WaveScrubber(
    progress: Float,
    isPlaying: Boolean,
    enabled: Boolean,
    activeColor: Color,
    trackColor: Color,
    thumbColor: Color,
    onProgressChange: (Float) -> Unit,
    onProgressChangeFinished: (Float) -> Unit,
    modifier: Modifier = Modifier,
    mediaId: String? = null,
    onLongPressFraction: ((Float) -> Unit)? = null,
) {
    val haptic = LocalHapticFeedback.current
    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(progress.coerceIn(0f, 1f)) }
    var lastHapticTick by remember { mutableIntStateOf(-1) }

    val displayProgress = if (isDragging) dragFraction else progress.coerceIn(0f, 1f)
    val currentDisplayProgress by rememberUpdatedState(displayProgress)
    val currentMediaId by rememberUpdatedState(mediaId)

    LaunchedEffect(mediaId) {
        if (mediaId != null) {
            LiveWaveformState.ensureTrack(mediaId)
        }
    }

    // Smoothly calm down on drag or pause while preserving the real recorded wave shape
    val amplitudeFactor by animateFloatAsState(
        targetValue = when {
            isDragging -> 0.42f
            isPlaying -> 1f
            else -> 0.56f
        },
        animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
        label = "waveAmplitude",
    )
    val thumbScale by animateFloatAsState(
        targetValue = if (isDragging) 1.42f else 1f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "waveThumbScale",
    )

    // Real decoded PCM telemetry smoothed just enough to prevent jitter while preserving true dynamics
    var liveRms by remember { mutableFloatStateOf(0f) }
    var livePeak by remember { mutableFloatStateOf(0f) }
    var liveBass by remember { mutableFloatStateOf(0f) }
    var liveZcr by remember { mutableFloatStateOf(0f) }
    var wavePhase by remember { mutableFloatStateOf(0f) }

    val bucketPeak = remember { FloatArray(LiveWaveformState.TRACK_BUCKETS) }
    val bucketRms = remember { FloatArray(LiveWaveformState.TRACK_BUCKETS) }
    val bucketBass = remember { FloatArray(LiveWaveformState.TRACK_BUCKETS) }
    val bucketZcr = remember { FloatArray(LiveWaveformState.TRACK_BUCKETS) }
    val bucketFilled = remember { BooleanArray(LiveWaveformState.TRACK_BUCKETS) }

    val recentRms = remember { FloatArray(LiveWaveformState.HISTORY_SIZE) }
    val recentPeak = remember { FloatArray(LiveWaveformState.HISTORY_SIZE) }
    val recentBass = remember { FloatArray(LiveWaveformState.HISTORY_SIZE) }
    val yScratch = remember { FloatArray(512) }
    var frameTick by remember { mutableIntStateOf(0) }

    LaunchedEffect(isPlaying, isDragging, mediaId) {
        LiveWaveformState.snapshotTrackBuckets(
            mediaId = mediaId,
            outPeak = bucketPeak,
            outRms = bucketRms,
            outZcr = bucketZcr,
            outFilled = bucketFilled,
            outBass = bucketBass,
        )
        LiveWaveformState.copyRecentEnvelopes(recentRms, recentPeak, recentBass)
        frameTick = (frameTick + 1) and 0x7FFF

        if (!isPlaying && !isDragging && liveRms < 0.004f && livePeak < 0.004f && liveBass < 0.004f) {
            return@LaunchedEffect
        }

        var lastFrameNanos = 0L
        while (isActive) {
            val now = withFrameNanos { it }
            val dtSec = if (lastFrameNanos == 0L) 0f else ((now - lastFrameNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
            lastFrameNanos = now

            val freshnessMs = (now - LiveWaveformState.lastUpdateNanos) / 1_000_000L
            val hasFreshPcm = isPlaying && freshnessMs in 0..450L

            val targetRms = if (hasFreshPcm) LiveWaveformState.currentAmplitude else 0f
            val targetPeak = if (hasFreshPcm) LiveWaveformState.peakAmplitude else 0f
            val targetBass = if (hasFreshPcm) LiveWaveformState.currentBass else 0f
            val targetZcr = if (hasFreshPcm) LiveWaveformState.zeroCrossingRate else liveZcr * 0.92f

            val rmsRate = if (targetRms > liveRms) 0.22f else 0.09f
            val peakRate = if (targetPeak > livePeak) 0.28f else 0.10f
            val bassRate = if (targetBass > liveBass) 0.22f else 0.09f
            liveRms += (targetRms - liveRms) * rmsRate
            livePeak += (targetPeak - livePeak) * peakRate
            liveBass += (targetBass - liveBass) * bassRate
            liveZcr += (targetZcr - liveZcr) * 0.16f

            if (isPlaying && !isDragging) {
                val loudness = maxOf(liveRms, livePeak * 0.85f).coerceIn(0f, 1f)
                if (loudness > 0.015f) {
                    val speedRadPerSec = 0.7f + loudness.pow(1.1f) * 8.2f
                    wavePhase = (wavePhase + dtSec * speedRadPerSec) % (2f * PI.toFloat() * 128f)
                }
            }

            if (isPlaying && hasFreshPcm && !isDragging) {
                LiveWaveformState.recordBucket(
                    mediaId = currentMediaId,
                    progressFraction = currentDisplayProgress,
                    rms = targetRms,
                    peak = targetPeak,
                    zcr = targetZcr,
                    bass = targetBass,
                )
            }
            LiveWaveformState.snapshotTrackBuckets(
                mediaId = currentMediaId,
                outPeak = bucketPeak,
                outRms = bucketRms,
                outZcr = bucketZcr,
                outFilled = bucketFilled,
                outBass = bucketBass,
            )
            LiveWaveformState.copyRecentEnvelopes(recentRms, recentPeak, recentBass)
            frameTick = (frameTick + 1) and 0x7FFF

            if (!isPlaying && !isDragging && liveRms < 0.004f && livePeak < 0.004f && liveBass < 0.004f) {
                liveRms = 0f
                livePeak = 0f
                liveBass = 0f
                break
            }
        }
    }

    val currentOnProgressChange by rememberUpdatedState(onProgressChange)
    val currentOnProgressChangeFinished by rememberUpdatedState(onProgressChangeFinished)
    val currentOnLongPressFraction by rememberUpdatedState(onLongPressFraction)
    val wavePath = remember { Path() }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .semantics {
                progressBarRangeInfo = ProgressBarRangeInfo(displayProgress, 0f..1f)
            }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                val padX = 8.dp.toPx()
                val touchSlop = viewConfiguration.touchSlop
                val longPressTimeout = viewConfiguration.longPressTimeoutMillis
                fun xToFraction(x: Float): Float {
                    val usableW = (size.width - padX * 2f).coerceAtLeast(1f)
                    return ((x - padX) / usableW).coerceIn(0f, 1f)
                }
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val downPos = down.position
                    val startFrac = xToFraction(downPos.x)

                    val longPressCb = currentOnLongPressFraction
                    var longPressTriggered = false
                    var startedDragging = false
                    var releasedEarly = false

                    if (longPressCb != null) {
                        val outcome = withTimeoutOrNull(longPressTimeout) {
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id } ?: return@withTimeoutOrNull "released"
                                if (!change.pressed) return@withTimeoutOrNull "released"
                                if ((change.position - downPos).getDistance() > touchSlop) {
                                    return@withTimeoutOrNull "drag"
                                }
                            }
                            @Suppress("UNREACHABLE_CODE")
                            "released"
                        }
                        when (outcome) {
                            null -> {
                                longPressTriggered = true
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                longPressCb(startFrac)
                                while (true) {
                                    val event = awaitPointerEvent()
                                    event.changes.forEach { it.consume() }
                                    if (event.changes.none { it.pressed }) break
                                }
                            }
                            "drag" -> startedDragging = true
                            "released" -> releasedEarly = true
                        }
                    }

                    if (longPressTriggered) {
                        return@awaitEachGesture
                    }

                    if (releasedEarly) {
                        haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                        currentOnProgressChangeFinished(startFrac)
                        return@awaitEachGesture
                    }

                    var dragged = startedDragging
                    dragFraction = startFrac
                    isDragging = true
                    lastHapticTick = -1
                    currentOnProgressChange(startFrac)

                    val completed = horizontalDrag(down.id) { change ->
                        change.consume()
                        dragged = true
                        val frac = xToFraction(change.position.x)
                        dragFraction = frac
                        val tick = (frac * 24f).roundToInt()
                        if (tick != lastHapticTick) {
                            haptic.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
                            lastHapticTick = tick
                        }
                        currentOnProgressChange(frac)
                    }

                    val finalFrac = dragFraction
                    isDragging = false
                    if (completed || !dragged) {
                        if (!dragged) {
                            haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                        }
                        currentOnProgressChangeFinished(finalFrac)
                    }
                }
            }
            .testTag("player_v4_wave_scrubber"),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val unusedTick = frameTick
            @Suppress("UNUSED_EXPRESSION")
            unusedTick

            val centerY = size.height / 2f
            val padX = 8.dp.toPx()
            val usableW = (size.width - padX * 2f).coerceAtLeast(1f)
            val thumbX = padX + usableW * displayProgress
            val maxAmp = (size.height * 0.34f) * amplitudeFactor
            val strokePx = 3.2.dp.toPx()
            val trackStrokePx = 3.dp.toPx()
            val bucketCount = LiveWaveformState.TRACK_BUCKETS
            val twoPi = (2.0 * PI).toFloat()

            // Inactive flat line ahead of the thumb
            if (thumbX < size.width - padX) {
                drawLine(
                    color = trackColor,
                    start = Offset(thumbX, centerY),
                    end = Offset(size.width - padX, centerY),
                    strokeWidth = trackStrokePx,
                    cap = StrokeCap.Round,
                )
            }

            // Real decoded PCM waveform behind the thumb
            if (thumbX > padX + 1f) {
                wavePath.reset()
                val playedW = (thumbX - padX).coerceAtLeast(1f)
                val targetStepPx = 2.8.dp.toPx()
                val samples = (playedW / targetStepPx).toInt().coerceIn(6, yScratch.size - 1)
                val stepPx = playedW / samples.toFloat()
                val liveTailPx = minOf(playedW, 60.dp.toPx())
                val historyWindowFrames = 40
                val historyLen = recentRms.size

                val minWaveLenPx = 20.dp.toPx()
                val maxWaveLenPx = 46.dp.toPx()

                // Integrate spectral phase backwards from thumbX so local wave density responds cleanly to real audio ZCR
                var accumPhase = -wavePhase
                for (i in samples downTo 0) {
                    val t = i.toFloat() / samples.toFloat()
                    val x = padX + playedW * t
                    val distFromThumbPx = thumbX - x
                    val songFrac = (t * displayProgress).coerceIn(0f, 0.9999f)

                    val fIdx = songFrac * (bucketCount - 1)
                    val b0 = fIdx.toInt().coerceIn(0, bucketCount - 1)
                    val b1 = (b0 + 1).coerceAtMost(bucketCount - 1)
                    val bFrac = fIdx - b0
                    val has0 = bucketFilled[b0]
                    val has1 = bucketFilled[b1]

                    val recordedRms = when {
                        has0 && has1 -> bucketRms[b0] + (bucketRms[b1] - bucketRms[b0]) * bFrac
                        has0 -> bucketRms[b0]
                        has1 -> bucketRms[b1]
                        else -> 0f
                    }
                    val recordedPeak = when {
                        has0 && has1 -> bucketPeak[b0] + (bucketPeak[b1] - bucketPeak[b0]) * bFrac
                        has0 -> bucketPeak[b0]
                        has1 -> bucketPeak[b1]
                        else -> 0f
                    }
                    val recordedBass = when {
                        has0 && has1 -> bucketBass[b0] + (bucketBass[b1] - bucketBass[b0]) * bFrac
                        has0 -> bucketBass[b0]
                        has1 -> bucketBass[b1]
                        else -> 0f
                    }
                    val recordedZcr = when {
                        has0 && has1 -> bucketZcr[b0] + (bucketZcr[b1] - bucketZcr[b0]) * bFrac
                        has0 -> bucketZcr[b0]
                        has1 -> bucketZcr[b1]
                        else -> liveZcr
                    }

                    val hasRecorded = has0 || has1
                    val rawRecorded = if (hasRecorded) {
                        (recordedRms * 0.56f + recordedPeak * 0.28f + recordedBass * 0.16f).coerceIn(0f, 1f)
                    } else {
                        0f
                    }
                    // True dynamic scaling with zero artificial baseline: silence stays flat, drops hit 100%
                    val recordedEnergy = if (rawRecorded < 0.015f) 0f else rawRecorded.pow(0.84f)

                    // Near the playhead, blend in the real rolling recent PCM ring buffer so live beats ripple out cleanly
                    val liveBlend = if (distFromThumbPx < liveTailPx && liveTailPx > 1f) {
                        val u = (1f - distFromThumbPx / liveTailPx).coerceIn(0f, 1f)
                        u * u * (3f - 2f * u)
                    } else {
                        0f
                    }

                    val finalEnergy: Float
                    val localBass: Float
                    val localZcr: Float
                    if (liveBlend > 0f && historyLen >= historyWindowFrames) {
                        val distFrac = (distFromThumbPx / liveTailPx).coerceIn(0f, 1f)
                        val histPos = ((historyLen - 1) - distFrac * (historyWindowFrames - 1))
                            .coerceIn(0f, (historyLen - 1).toFloat())
                        val h0 = histPos.toInt()
                        val h1 = (h0 + 1).coerceAtMost(historyLen - 1)
                        val hFrac = histPos - h0
                        val hRms = recentRms[h0] + (recentRms[h1] - recentRms[h0]) * hFrac
                        val hPeak = recentPeak[h0] + (recentPeak[h1] - recentPeak[h0]) * hFrac
                        val hBass = recentBass[h0] + (recentBass[h1] - recentBass[h0]) * hFrac
                        val rawLive = (hRms * 0.55f + hPeak * 0.28f + hBass * 0.17f).coerceIn(0f, 1f)
                        val liveScaled = if (rawLive < 0.015f) 0f else rawLive.pow(0.84f)

                        finalEnergy = recordedEnergy * (1f - liveBlend) + liveScaled * liveBlend
                        localBass = recordedBass * (1f - liveBlend) + hBass * liveBlend
                        localZcr = recordedZcr * (1f - liveBlend) + liveZcr * liveBlend
                    } else {
                        finalEnergy = recordedEnergy
                        localBass = recordedBass
                        localZcr = recordedZcr
                    }

                    val localWaveLenPx = (maxWaveLenPx - localZcr * (maxWaveLenPx - minWaveLenPx))
                        .coerceIn(minWaveLenPx, maxWaveLenPx)
                    if (i < samples) {
                        accumPhase += (stepPx / localWaveLenPx) * twoPi
                    }

                    val primary = sin(accumPhase)
                    val bassSwell = 0.24f * localBass * sin(accumPhase * 0.5f + 0.4f)
                    val waveValue = (primary + bassSwell) / (1f + 0.24f * localBass)

                    val startTaper = (t / 0.05f).coerceIn(0f, 1f)
                    val endTaper = ((1f - t) / 0.05f).coerceIn(0f, 1f)
                    val smoothCap = sin(minOf(startTaper, endTaper) * (PI / 2.0)).toFloat()

                    val yOffset = waveValue * maxAmp * finalEnergy * smoothCap
                    yScratch[i] = (centerY + yOffset).coerceIn(strokePx, size.height - strokePx)
                }

                var prevX = padX
                var prevY = yScratch[0]
                wavePath.moveTo(prevX, prevY)
                for (i in 1..samples) {
                    val t = i.toFloat() / samples.toFloat()
                    val x = padX + playedW * t
                    val y = yScratch[i]
                    val midX = (prevX + x) * 0.5f
                    val midY = (prevY + y) * 0.5f
                    wavePath.quadraticTo(prevX, prevY, midX, midY)
                    prevX = x
                    prevY = y
                }
                wavePath.lineTo(thumbX, centerY)

                // Soft ambient glow lifting strictly with real live loudness
                if (liveRms > 0.02f) {
                    drawPath(
                        path = wavePath,
                        color = activeColor.copy(alpha = (0.22f * liveRms).coerceIn(0f, 0.24f)),
                        style = Stroke(width = strokePx * 2.4f, cap = StrokeCap.Round, join = StrokeJoin.Round),
                    )
                }
                drawPath(
                    path = wavePath,
                    color = activeColor,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round, join = StrokeJoin.Round),
                )
            }

            // Thumb dot with gentle real beat pulse
            val liveThumbPulse = if (isPlaying && !isDragging) 1f + liveRms * 0.08f else 1f
            val thumbRadius = 6.5.dp.toPx() * thumbScale * liveThumbPulse
            if (livePeak > 0.02f) {
                drawCircle(
                    color = thumbColor.copy(alpha = (0.28f * livePeak).coerceIn(0f, 0.30f)),
                    radius = thumbRadius * 1.6f,
                    center = Offset(thumbX, centerY),
                )
            }
            drawCircle(
                color = thumbColor,
                radius = thumbRadius,
                center = Offset(thumbX, centerY),
            )
        }
    }
}

@Composable
private fun WaveTransportPod(
    isPlaying: Boolean,
    isBuffering: Boolean,
    canSkipPrevious: Boolean,
    canSkipNext: Boolean,
    waveColors: WaveThemeColors,
    onPrevious: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
    podHeight: Dp = 120.dp,
    playButtonSize: Dp = 70.dp,
    sideButtonSize: Dp = 52.dp,
) {
    val haptic = LocalHapticFeedback.current
    val prevInteraction = remember { MutableInteractionSource() }
    val playInteraction = remember { MutableInteractionSource() }
    val nextInteraction = remember { MutableInteractionSource() }

    val prevPressed by prevInteraction.collectIsPressedAsState()
    val playPressed by playInteraction.collectIsPressedAsState()
    val nextPressed by nextInteraction.collectIsPressedAsState()

    val fastSpatialFloat = MaterialTheme.motionScheme.fastSpatialSpec<Float>()
    val fastSpatialDp = MaterialTheme.motionScheme.fastSpatialSpec<Dp>()
    val slowSpatialFloat = MaterialTheme.motionScheme.slowSpatialSpec<Float>()
    val defaultEffectsFloat = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    val fastEffectsFloat = MaterialTheme.motionScheme.fastEffectsSpec<Float>()

    val prevScale by animateFloatAsState(
        targetValue = if (prevPressed) 0.86f else 1f,
        animationSpec = fastSpatialFloat,
        label = "v4PrevScale",
    )
    val prevCorner by animateDpAsState(
        targetValue = if (prevPressed) 16.dp else sideButtonSize / 2,
        animationSpec = fastSpatialDp,
        label = "v4PrevCorner",
    )
    val playScale by animateFloatAsState(
        targetValue = if (playPressed) 0.89f else 1f,
        animationSpec = fastSpatialFloat,
        label = "v4PlayScale",
    )
    val playCorner by animateDpAsState(
        targetValue = when {
            playPressed -> 21.dp
            isPlaying -> 25.dp
            else -> playButtonSize / 2
        },
        animationSpec = fastSpatialDp,
        label = "v4PlayCorner",
    )
    val nextScale by animateFloatAsState(
        targetValue = if (nextPressed) 0.86f else 1f,
        animationSpec = fastSpatialFloat,
        label = "v4NextScale",
    )
    val nextCorner by animateDpAsState(
        targetValue = if (nextPressed) 16.dp else sideButtonSize / 2,
        animationSpec = fastSpatialDp,
        label = "v4NextCorner",
    )
    val bulgeFactor by animateFloatAsState(
        targetValue = if (isPlaying) 1f else 0.72f,
        animationSpec = slowSpatialFloat,
        label = "v4PodBulge",
    )

    val infiniteTransition = rememberInfiniteTransition(label = "v4PlayHalo")
    val haloBreath by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "v4HaloBreath",
    )
    val haloStrength by animateFloatAsState(
        targetValue = if (isPlaying) 1f else 0f,
        animationSpec = defaultEffectsFloat,
        label = "v4HaloStrength",
    )

    val podPath = remember { Path() }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(podHeight),
        contentAlignment = Alignment.Center,
    ) {
        // Sculpted hourglass / organic bulge capsule + breathing halo rings
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cy = h / 2f
            val endR = h * 0.35f
            val bulgeY = h * (0.08f - 0.06f * bulgeFactor)

            // Continuous silky-smooth hourglass silhouette with horizontal tangents at top/bottom crests
            podPath.reset()
            podPath.moveTo(endR, cy - endR)
            // Top curve: gentle transition from left cap into a smooth rounded dome apex (dy/dx = 0 at 0.50w)
            podPath.cubicTo(
                w * 0.25f, cy - endR * 1.0f,
                w * 0.36f, bulgeY,
                w * 0.50f, bulgeY,
            )
            podPath.cubicTo(
                w * 0.64f, bulgeY,
                w * 0.75f, cy - endR * 1.0f,
                w - endR, cy - endR,
            )
            // Right semicircular cap
            podPath.arcTo(
                rect = androidx.compose.ui.geometry.Rect(w - endR * 2f, cy - endR, w, cy + endR),
                startAngleDegrees = -90f,
                sweepAngleDegrees = 180f,
                forceMoveTo = false,
            )
            // Bottom curve mirroring the top with horizontal tangents at (0.50w, h - bulgeY)
            podPath.cubicTo(
                w * 0.75f, cy + endR * 1.0f,
                w * 0.64f, h - bulgeY,
                w * 0.50f, h - bulgeY,
            )
            podPath.cubicTo(
                w * 0.36f, h - bulgeY,
                w * 0.25f, cy + endR * 1.0f,
                endR, cy + endR,
            )
            // Left semicircular cap
            podPath.arcTo(
                rect = androidx.compose.ui.geometry.Rect(0f, cy - endR, endR * 2f, cy + endR),
                startAngleDegrees = 90f,
                sweepAngleDegrees = 180f,
                forceMoveTo = false,
            )
            podPath.close()

            drawPath(path = podPath, color = waveColors.podSurface)

            // Concentric sculpted halo rings matching the Play/Pause button's morphing corner radius
            val btnSizePx = playButtonSize.toPx()
            val btnCornerPx = playCorner.toPx()
            val cx = w / 2f
            fun drawHalo(pad: Float, alpha: Float, strokeW: Float) {
                val half = btnSizePx / 2f + pad
                val r = (btnCornerPx + pad * 0.7f).coerceAtMost(half)
                drawRoundRect(
                    color = waveColors.podIcon.copy(alpha = alpha),
                    topLeft = Offset(cx - half, cy - half),
                    size = androidx.compose.ui.geometry.Size(half * 2f, half * 2f),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(r, r),
                    style = Stroke(width = strokeW),
                )
            }
            drawHalo(pad = 8.dp.toPx(), alpha = 0.08f, strokeW = 1.4.dp.toPx())
            drawHalo(pad = 15.dp.toPx(), alpha = 0.05f, strokeW = 1.dp.toPx())
            if (haloStrength > 0.01f) {
                val expand = haloBreath * 18.dp.toPx()
                val ringAlpha = (1f - haloBreath) * 0.16f * haloStrength
                drawHalo(pad = expand, alpha = ringAlpha, strokeW = 1.8.dp.toPx())
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Previous morphing button
            val prevShape = RoundedCornerShape(prevCorner)
            Box(
                modifier = Modifier
                    .size(sideButtonSize)
                    .scale(prevScale)
                    .shadow(elevation = 4.dp, shape = prevShape, clip = false)
                    .clip(prevShape)
                    .background(waveColors.podInnerButton)
                    .border(0.5.dp, waveColors.podIcon.copy(alpha = 0.07f), prevShape)
                    .clickable(
                        interactionSource = prevInteraction,
                        indication = androidx.compose.material3.ripple(),
                        enabled = canSkipPrevious,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                            onPrevious()
                        },
                    )
                    .testTag("player_v4_prev_button"),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.skip_previous),
                    contentDescription = stringResource(R.string.previous_action),
                    tint = waveColors.podIcon.copy(alpha = if (canSkipPrevious) 1f else 0.35f),
                    modifier = Modifier.size(26.dp),
                )
            }

            // Center Play/Pause M3 Expressive morphing button (circle <-> squircle)
            val playShape = RoundedCornerShape(playCorner)
            Box(
                modifier = Modifier
                    .size(playButtonSize)
                    .scale(playScale)
                    .shadow(elevation = 8.dp, shape = playShape, clip = false)
                    .clip(playShape)
                    .background(waveColors.podInnerButton)
                    .border(1.dp, waveColors.podIcon.copy(alpha = 0.08f), playShape)
                    .clickable(
                        interactionSource = playInteraction,
                        indication = androidx.compose.material3.ripple(),
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                            onPlayPause()
                        },
                    )
                    .testTag("player_v4_play_pause_button"),
                contentAlignment = Alignment.Center,
            ) {
                AnimatedContent(
                    targetState = when {
                        isBuffering -> 0
                        isPlaying -> 1
                        else -> 2
                    },
                    transitionSpec = {
                        (scaleIn(fastSpatialFloat, initialScale = 0.62f) + fadeIn(fastEffectsFloat)) togetherWith
                            (scaleOut(fastSpatialFloat, targetScale = 0.62f) + fadeOut(fastEffectsFloat))
                    },
                    label = "v4PlayIconMorph",
                ) { state ->
                    if (state == 0) {
                        CircularWavyProgressIndicator(
                            color = waveColors.podIcon,
                            trackColor = waveColors.podIcon.copy(alpha = 0.16f),
                            modifier = Modifier.size(34.dp),
                        )
                    } else {
                        Icon(
                            painter = painterResource(if (state == 1) R.drawable.pause else R.drawable.play),
                            contentDescription = stringResource(if (state == 1) R.string.pause_action else R.string.play),
                            tint = waveColors.podIcon,
                            modifier = Modifier.size(34.dp),
                        )
                    }
                }
            }

            // Next morphing button
            val nextShape = RoundedCornerShape(nextCorner)
            Box(
                modifier = Modifier
                    .size(sideButtonSize)
                    .scale(nextScale)
                    .shadow(elevation = 4.dp, shape = nextShape, clip = false)
                    .clip(nextShape)
                    .background(waveColors.podInnerButton)
                    .border(0.5.dp, waveColors.podIcon.copy(alpha = 0.07f), nextShape)
                    .clickable(
                        interactionSource = nextInteraction,
                        indication = androidx.compose.material3.ripple(),
                        enabled = canSkipNext,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                            onNext()
                        },
                    )
                    .testTag("player_v4_next_button"),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.skip_next),
                    contentDescription = stringResource(R.string.next_action),
                    tint = waveColors.podIcon.copy(alpha = if (canSkipNext) 1f else 0.35f),
                    modifier = Modifier.size(26.dp),
                )
            }
        }
    }
}

@Composable
private fun WaveBottomActionBar(
    shuffleEnabled: Boolean,
    repeatMode: Int,
    isLyricsOpen: Boolean,
    isQueueOpen: Boolean,
    controlsEnabled: Boolean,
    waveColors: WaveThemeColors,
    onToggleShuffle: () -> Unit,
    onToggleRepeat: () -> Unit,
    onOpenLyrics: () -> Unit,
    onOpenQueue: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val actionFastSpatialFloat = MaterialTheme.motionScheme.fastSpatialSpec<Float>()
        val actionFastEffectsFloat = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
        val actionFastEffectsColor = MaterialTheme.motionScheme.fastEffectsSpec<Color>()
        val actionFastSpatialDp = MaterialTheme.motionScheme.fastSpatialSpec<Dp>()

        // Slot 1: Connected Shuffle + Repeat split pill
        val modeContainer by animateColorAsState(
            targetValue = if (shuffleEnabled || repeatMode != Player.REPEAT_MODE_OFF) {
                waveColors.pillActive
            } else {
                waveColors.pillInactive
            },
            animationSpec = actionFastEffectsColor,
            label = "v4ModeContainer",
        )
        val isAnyModeOn = shuffleEnabled || repeatMode != Player.REPEAT_MODE_OFF
        val inactiveGlyphColor = if (isAnyModeOn) waveColors.pillActiveText else waveColors.pillInactiveText
        val shuffleCorner by animateDpAsState(
            targetValue = if (shuffleEnabled) 12.dp else 20.dp,
            animationSpec = actionFastSpatialDp,
            label = "v4ShuffleCorner",
        )
        val repeatActive = repeatMode != Player.REPEAT_MODE_OFF
        val repeatCorner by animateDpAsState(
            targetValue = if (repeatActive) 12.dp else 20.dp,
            animationSpec = actionFastSpatialDp,
            label = "v4RepeatCorner",
        )

        Surface(
            color = modeContainer,
            shape = CircleShape,
            modifier = Modifier
                .weight(1.08f)
                .height(48.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(shuffleCorner))
                        .background(
                            if (shuffleEnabled) {
                                if (isAnyModeOn) waveColors.pillActiveText else waveColors.pillActive
                            } else {
                                Color.Transparent
                            }
                        )
                        .clickable(enabled = controlsEnabled, onClick = onToggleShuffle)
                        .testTag("player_v4_shuffle_button"),
                    contentAlignment = Alignment.Center,
                ) {
                    AnimatedContent(
                        targetState = shuffleEnabled,
                        transitionSpec = {
                            (scaleIn(actionFastSpatialFloat, initialScale = 0.65f) + fadeIn(actionFastEffectsFloat)) togetherWith
                                (scaleOut(actionFastSpatialFloat, targetScale = 0.65f) + fadeOut(actionFastEffectsFloat))
                        },
                        label = "v4ShuffleIconMorph",
                    ) { on ->
                        Icon(
                            painter = painterResource(if (on) R.drawable.shuffle_on else R.drawable.shuffle),
                            contentDescription = stringResource(R.string.shuffle),
                            tint = if (on) {
                                if (isAnyModeOn) waveColors.pillActive else waveColors.pillActiveText
                            } else {
                                inactiveGlyphColor
                            },
                            modifier = Modifier.size(19.dp),
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(repeatCorner))
                        .background(
                            if (repeatActive) {
                                if (isAnyModeOn) waveColors.pillActiveText else waveColors.pillActive
                            } else {
                                Color.Transparent
                            }
                        )
                        .clickable(enabled = controlsEnabled, onClick = onToggleRepeat)
                        .testTag("player_v4_repeat_button"),
                    contentAlignment = Alignment.Center,
                ) {
                    AnimatedContent(
                        targetState = repeatMode,
                        transitionSpec = {
                            (scaleIn(actionFastSpatialFloat, initialScale = 0.65f) + fadeIn(actionFastEffectsFloat)) togetherWith
                                (scaleOut(actionFastSpatialFloat, targetScale = 0.65f) + fadeOut(actionFastEffectsFloat))
                        },
                        label = "v4RepeatIconMorph",
                    ) { mode ->
                        Icon(
                            painter = painterResource(
                                when (mode) {
                                    Player.REPEAT_MODE_ONE -> R.drawable.repeat_one_on
                                    Player.REPEAT_MODE_ALL -> R.drawable.repeat_on
                                    else -> R.drawable.repeat
                                }
                            ),
                            contentDescription = stringResource(R.string.repeat),
                            tint = if (mode != Player.REPEAT_MODE_OFF) {
                                if (isAnyModeOn) waveColors.pillActive else waveColors.pillActiveText
                            } else {
                                inactiveGlyphColor
                            },
                            modifier = Modifier.size(19.dp),
                        )
                    }
                }
            }
        }

        // Slot 2: Dedicated Lyrics v4 pill
        WaveActionPill(
            active = isLyricsOpen,
            waveColors = waveColors,
            onClick = onOpenLyrics,
            modifier = Modifier
                .weight(0.92f)
                .testTag("player_v4_lyrics_button"),
        ) { contentColor ->
            Text(
                text = stringResource(R.string.lyrics),
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                fontWeight = FontWeight.SemiBold,
                color = contentColor,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }

        // Slot 3: Dedicated Queue v4 pill
        WaveActionPill(
            active = isQueueOpen,
            waveColors = waveColors,
            onClick = onOpenQueue,
            modifier = Modifier
                .weight(1.0f)
                .testTag("player_v4_queue_button"),
        ) { contentColor ->
            Icon(
                painter = painterResource(R.drawable.queue_music),
                contentDescription = stringResource(R.string.queue),
                tint = contentColor,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = stringResource(R.string.queue),
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                fontWeight = FontWeight.SemiBold,
                color = contentColor,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun WaveActionPill(
    active: Boolean,
    waveColors: WaveThemeColors,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable (Color) -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.92f else 1f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "wavePillScale",
    )
    val corner by animateDpAsState(
        targetValue = when {
            isPressed -> 12.dp
            active -> 16.dp
            else -> 24.dp
        },
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "wavePillCorner",
    )
    val bg by animateColorAsState(
        targetValue = if (active) waveColors.pillActive else waveColors.pillInactive,
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "wavePillBg",
    )
    val fg by animateColorAsState(
        targetValue = if (active) waveColors.pillActiveText else waveColors.pillInactiveText,
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "wavePillFg",
    )
    val shape = RoundedCornerShape(corner)

    Row(
        modifier = modifier
            .height(48.dp)
            .scale(scale)
            .clip(shape)
            .background(bg, shape)
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(),
                onClick = onClick,
            )
            .padding(horizontal = 6.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        content(fg)
    }
}

@Composable
internal fun WaveMiniBars(
    isPlaying: Boolean,
    color: Color,
    modifier: Modifier = Modifier,
) {
    val infiniteTransition = rememberInfiniteTransition(label = "waveMiniBars")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "waveMiniBarsPhase",
    )
    val energy by animateFloatAsState(
        targetValue = if (isPlaying) 1f else 0.25f,
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "waveMiniBarsEnergy",
    )

    Canvas(modifier = modifier) {
        val barCount = 4
        val gap = size.width * 0.14f
        val barWidth = (size.width - gap * (barCount - 1)) / barCount
        for (i in 0 until barCount) {
            val hFrac = (0.35f + 0.65f * ((sin(phase + i * 1.15f) + 1f) / 2f)) * energy
            val barH = (size.height * hFrac).coerceAtLeast(size.height * 0.18f)
            val left = i * (barWidth + gap)
            val top = (size.height - barH) / 2f
            drawRoundRect(
                color = color,
                topLeft = Offset(left, top),
                size = androidx.compose.ui.geometry.Size(barWidth, barH),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(barWidth / 2f, barWidth / 2f),
            )
        }
    }
}
