@file:OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class,
    ExperimentalFoundationApi::class,
)

package com.cgens67.avidtune.ui.player

import android.content.res.Configuration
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
import com.cgens67.avidtune.ui.component.AnimatedArtworkVideo
import com.cgens67.avidtune.ui.component.BottomSheetState
import com.cgens67.avidtune.ui.component.LocalBottomSheetPageState
import com.cgens67.avidtune.ui.component.LocalMenuState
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
    val playerConnection = LocalPlayerConnection.current ?: return
    val menuState = LocalMenuState.current
    val bottomSheetPageState = LocalBottomSheetPageState.current
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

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
    LaunchedEffect(isPlaying, isFullscreenVideoActive, state.isCollapsed) {
        if (scrubbedPosition == null) {
            val rawDuration = playerConnection.player.duration
            val livePos = playerConnection.player.currentPosition.coerceAtLeast(0L)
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
                    val rawDuration = playerConnection.player.duration
                    val livePos = playerConnection.player.currentPosition.coerceAtLeast(0L)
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
        val isOverlayOpen = activeOverlay != WaveOverlay.NONE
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
                        WaveArtworkCard(
                            mediaMetadata = currentMetadata,
                            coverResolution = coverResolution,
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
                            onOpenLyrics = { activeOverlay = WaveOverlay.LYRICS },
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
                        WaveArtworkCard(
                            mediaMetadata = currentMetadata,
                            coverResolution = coverResolution,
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

                    Spacer(Modifier.height(22.dp))

                    WaveMetadataRow(
                        title = currentMetadata?.title.orEmpty(),
                        artist = currentMetadata?.artists?.joinToString(", ") { it.name }.orEmpty(),
                        isLiked = isLiked,
                        waveColors = waveColors,
                        onArtistClick = openArtist,
                        onToggleLike = { playerConnection.toggleLike() },
                        onMenuClick = openMenu,
                    )

                    Spacer(Modifier.height(14.dp))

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
                        onOpenLyrics = { activeOverlay = WaveOverlay.LYRICS },
                        onOpenQueue = { activeOverlay = WaveOverlay.QUEUE },
                    )

                    Spacer(Modifier.height(10.dp))
                }
            }
        }

        // Dedicated Wave (v4) Lyrics overlay
        AnimatedVisibility(
            visible = activeOverlay == WaveOverlay.LYRICS,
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
            LyricsV4(
                mediaMetadata = currentMetadata,
                waveColors = waveColors,
                positionMs = currentDisplayPos,
                durationMs = duration,
                isPlaying = isPlaying,
                isLive = isUnboundedLive,
                controlsEnabled = !isUnboundedLive && !playerConnection.isGuestPlaybackRestricted,
                onSeekTo = { pos ->
                    playerConnection.player.seekTo(pos)
                    position = pos
                },
                onTogglePlayPause = { playerConnection.togglePlayPause() },
                onClose = { activeOverlay = WaveOverlay.NONE },
                modifier = Modifier.fillMaxSize(),
            )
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
    val coverCorner by animateDpAsState(
        targetValue = when {
            showsVideo -> 24.dp
            isPlaying -> 36.dp
            else -> 28.dp
        },
        animationSpec = defaultSpatialDp,
        label = "waveCoverCorner",
    )
    val backingCorner by animateDpAsState(
        targetValue = if (isPlaying) 38.dp else 30.dp,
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
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val fadeWidthPx = with(density) { fadeWidth.toPx() }

    BoxWithConstraints(modifier = modifier) {
        val maxWidthPx = constraints.maxWidth
        val overflows = remember(text, style, maxWidthPx) {
            if (text.isEmpty() || maxWidthPx <= 0 || maxWidthPx == Int.MAX_VALUE) {
                false
            } else {
                val measured = textMeasurer.measure(
                    text = text,
                    style = style,
                    maxLines = 1,
                    softWrap = false,
                )
                measured.size.width > maxWidthPx
            }
        }

        Text(
            text = text,
            style = style,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Clip,
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (overflows) {
                        Modifier
                            .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                            .drawWithContent {
                                drawContent()
                                val w = size.width
                                if (w > 1f) {
                                    val edgeStop = (fadeWidthPx / w).coerceIn(0.02f, 0.22f)
                                    drawRect(
                                        brush = Brush.horizontalGradient(
                                            0f to Color.Transparent,
                                            edgeStop to Color.Black,
                                            (1f - edgeStop) to Color.Black,
                                            1f to Color.Transparent,
                                        ),
                                        blendMode = BlendMode.DstIn,
                                    )
                                }
                            }
                            .basicMarquee(
                                iterations = Int.MAX_VALUE,
                                initialDelayMillis = 1200,
                                repeatDelayMillis = 1200,
                                spacing = androidx.compose.foundation.MarqueeSpacing(28.dp),
                            )
                    } else {
                        Modifier
                    }
                ),
        )
    }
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
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.4).sp,
                    ),
                    color = waveColors.primaryText,
                    fadeWidth = 20.dp,
                )
                if (trackArtist.isNotBlank()) {
                    WaveMarqueeText(
                        text = trackArtist,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Normal,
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
) {
    val safeDuration = durationMs.coerceAtLeast(1L)
    val fraction = if (isLive) 1f else (positionMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)
    val remainingMs = (durationMs - positionMs).coerceAtLeast(0L)

    Column(modifier = modifier.fillMaxWidth()) {
        WaveScrubber(
            mediaId = mediaId,
            progress = fraction,
            isPlaying = isPlaying,
            enabled = enabled,
            activeColor = waveColors.waveActive,
            trackColor = waveColors.waveTrack,
            thumbColor = waveColors.waveThumb,
            onProgressChange = { newFrac ->
                onScrubChange((newFrac * safeDuration).toLong().coerceIn(0L, safeDuration))
            },
            onProgressChangeFinished = { finalFrac ->
                onScrubFinished((finalFrac * safeDuration).toLong().coerceIn(0L, safeDuration))
            },
        )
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

    // Smooth M3 Expressive wave baseline multiplier: expressive when playing, calm when paused/scrubbing
    val amplitudeFactor by animateFloatAsState(
        targetValue = when {
            isDragging -> 0.30f
            isPlaying -> 1f
            else -> 0.16f
        },
        animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
        label = "waveAmplitude",
    )
    val thumbScale by animateFloatAsState(
        targetValue = if (isDragging) 1.42f else 1f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "waveThumbScale",
    )

    // Real PCM audio energy, zero-crossing density & live oscilloscope trace
    var liveRms by remember { mutableFloatStateOf(0f) }
    var livePeak by remember { mutableFloatStateOf(0f) }
    var liveZcr by remember { mutableFloatStateOf(0f) }
    val liveTrace = remember { FloatArray(LiveWaveformState.LIVE_WAVE_SAMPLES) }
    val bucketPeak = remember { FloatArray(LiveWaveformState.TRACK_BUCKETS) }
    val bucketRms = remember { FloatArray(LiveWaveformState.TRACK_BUCKETS) }
    val bucketZcr = remember { FloatArray(LiveWaveformState.TRACK_BUCKETS) }
    val bucketFilled = remember { BooleanArray(LiveWaveformState.TRACK_BUCKETS) }
    var frameTick by remember { mutableIntStateOf(0) }

    LaunchedEffect(isPlaying, isDragging, mediaId) {
        LiveWaveformState.snapshotTrackBuckets(mediaId, bucketPeak, bucketRms, bucketZcr, bucketFilled)
        LiveWaveformState.copyLiveWaveTrace(liveTrace)
        if (!isPlaying && !isDragging) return@LaunchedEffect

        while (isActive) {
            val now = withFrameNanos { it }
            val freshnessMs = (now - LiveWaveformState.lastUpdateNanos) / 1_000_000L
            val hasFreshPcm = isPlaying && freshnessMs in 0..450L

            val targetRms = if (hasFreshPcm) LiveWaveformState.currentAmplitude else 0f
            val targetPeak = if (hasFreshPcm) LiveWaveformState.peakAmplitude else 0f
            val targetZcr = if (hasFreshPcm) LiveWaveformState.zeroCrossingRate else 0f

            // Very snappy attack for unmistakable beat/kick response, clean release
            liveRms += (targetRms - liveRms) * (if (targetRms > liveRms) 0.72f else 0.25f)
            livePeak += (targetPeak - livePeak) * (if (targetPeak > livePeak) 0.80f else 0.20f)
            liveZcr += (targetZcr - liveZcr) * 0.30f

            if (isPlaying && hasFreshPcm && !isDragging) {
                LiveWaveformState.recordBucket(
                    mediaId = currentMediaId,
                    progressFraction = currentDisplayProgress,
                    rms = targetRms,
                    peak = targetPeak,
                    zcr = targetZcr,
                )
            }
            LiveWaveformState.copyLiveWaveTrace(liveTrace)
            LiveWaveformState.snapshotTrackBuckets(currentMediaId, bucketPeak, bucketRms, bucketZcr, bucketFilled)
            frameTick = (frameTick + 1) and 0x7FFF
        }
    }

    val currentOnProgressChange by rememberUpdatedState(onProgressChange)
    val currentOnProgressChangeFinished by rememberUpdatedState(onProgressChangeFinished)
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
                fun xToFraction(x: Float): Float {
                    val usableW = (size.width - padX * 2f).coerceAtLeast(1f)
                    return ((x - padX) / usableW).coerceIn(0f, 1f)
                }
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val startFrac = xToFraction(down.position.x)
                    var dragged = false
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
            // Read frameTick so Canvas invalidates cleanly with live PCM frames
            val unusedTick = frameTick
            @Suppress("UNUSED_EXPRESSION")
            unusedTick

            val centerY = size.height / 2f
            val padX = 8.dp.toPx()
            val usableW = (size.width - padX * 2f).coerceAtLeast(1f)
            val thumbX = padX + usableW * displayProgress
            val maxAmp = (size.height * 0.46f) * amplitudeFactor
            val strokePx = 2.6.dp.toPx()
            val trackStrokePx = 3.dp.toPx()
            val bucketCount = LiveWaveformState.TRACK_BUCKETS
            val traceLen = LiveWaveformState.LIVE_WAVE_SAMPLES
            val freshnessMs = (System.nanoTime() - LiveWaveformState.lastUpdateNanos) / 1_000_000L
            val hasFreshPcm = isPlaying && freshnessMs in 0..450L

            // Inactive flat line on the right of the thumb
            if (thumbX < size.width - padX) {
                drawLine(
                    color = trackColor,
                    start = Offset(thumbX, centerY),
                    end = Offset(size.width - padX, centerY),
                    strokeWidth = trackStrokePx,
                    cap = StrokeCap.Round,
                )
            }

            // Active sculpted waveform driven strictly by real decoded PCM audio
            if (thumbX > padX + 1f) {
                wavePath.reset()
                val playedW = (thumbX - padX).coerceAtLeast(1f)
                val stepPx = 2.8.dp.toPx()
                val samples = (playedW / stepPx).toInt().coerceAtLeast(4)

                // Live oscilloscope window length right behind the thumb (shows real-time PCM motion)
                val liveWindowFrac = (64.dp.toPx() / playedW).coerceIn(0.18f, 0.72f)
                val liveStartT = 1f - liveWindowFrac

                var prevX = padX
                var prevY = centerY
                for (i in 0..samples) {
                    val t = i.toFloat() / samples.toFloat()
                    val x = padX + playedW * t
                    val songFrac = (t * displayProgress).coerceIn(0f, 0.9999f)

                    // 1. Frozen song-position real audio envelope (beats STAY anchored where they played!)
                    val fIdx = songFrac * (bucketCount - 1)
                    val b0 = fIdx.toInt().coerceIn(0, bucketCount - 1)
                    val b1 = (b0 + 1).coerceAtMost(bucketCount - 1)
                    val bFrac = fIdx - b0
                    val has0 = bucketFilled[b0]
                    val has1 = bucketFilled[b1]

                    val yHistoryOffset: Float = if (has0 || has1) {
                        val peakVal = when {
                            has0 && has1 -> bucketPeak[b0] + (bucketPeak[b1] - bucketPeak[b0]) * bFrac
                            has0 -> bucketPeak[b0]
                            else -> bucketPeak[b1]
                        }
                        val rmsVal = when {
                            has0 && has1 -> bucketRms[b0] + (bucketRms[b1] - bucketRms[b0]) * bFrac
                            has0 -> bucketRms[b0]
                            else -> bucketRms[b1]
                        }
                        val zcrVal = when {
                            has0 && has1 -> bucketZcr[b0] + (bucketZcr[b1] - bucketZcr[b0]) * bFrac
                            has0 -> bucketZcr[b0]
                            else -> bucketZcr[b1]
                        }
                        // Blend RMS body + real peak transients for authentic dynamic peaks
                        val amp = (rmsVal * 0.48f + peakVal * 0.62f).coerceIn(0f, 1.05f)
                        // Position-anchored alternating wave carrier modulated by actual frequency density (ZCR)
                        // (Does NOT slide like a fake treadmill sine wave!)
                        val carrier = sin(songFrac * (58f + zcrVal * 34f) * PI.toFloat())
                        val harmonic = 0.32f * cos(songFrac * (112f + zcrVal * 48f) * PI.toFloat())
                        (carrier + harmonic) * 0.78f * amp * maxAmp
                    } else {
                        // Unrecorded skipped-ahead segment stays honestly flat
                        0f
                    }

                    // 2. Real-time decoded signed PCM oscilloscope trace right behind the thumb
                    val yOffset = if (hasFreshPcm && !isDragging && t >= liveStartT) {
                        val u = ((t - liveStartT) / liveWindowFrac).coerceIn(0f, 1f)
                        val tracePos = u * (traceLen - 1)
                        val t0 = tracePos.toInt().coerceIn(0, traceLen - 1)
                        val t1 = (t0 + 1).coerceAtMost(traceLen - 1)
                        val rawSample = liveTrace[t0] + (liveTrace[t1] - liveTrace[t0]) * (tracePos - t0)
                        // Scale live trace with actual transient energy & keep smooth edge blend
                        val liveScale = (0.45f + 0.65f * maxOf(liveRms, livePeak)).coerceIn(0.15f, 1.15f)
                        val yLive = rawSample * maxAmp * liveScale
                        // Smooth crossfade from anchored history into live oscilloscope trace, tapering into thumb
                        val blendIn = sin(u * (PI / 2.0)).toFloat()
                        val taperThumb = sin((1f - u) * (PI / 2.0)).toFloat().pow(0.42f)
                        val mixed = yHistoryOffset * (1f - blendIn * 0.85f) + yLive * (blendIn * 0.85f)
                        mixed * (0.28f + 0.72f * taperThumb)
                    } else {
                        yHistoryOffset
                    }

                    // Subtle start/end taper so line merges organically into start cap and thumb
                    val endTaper = if (t < 0.04f) t / 0.04f else 1f
                    val y = (centerY + yOffset * endTaper).coerceIn(strokePx, size.height - strokePx)

                    if (i == 0) {
                        wavePath.moveTo(x, y)
                    } else {
                        val midX = (prevX + x) * 0.5f
                        val midY = (prevY + y) * 0.5f
                        wavePath.quadraticTo(prevX, prevY, midX, midY)
                    }
                    prevX = x
                    prevY = y
                }
                wavePath.lineTo(thumbX, centerY)

                // Soft dynamic glow reacting directly to live PCM loudness
                drawPath(
                    path = wavePath,
                    color = activeColor.copy(alpha = (0.08f + 0.24f * livePeak).coerceIn(0f, 0.34f)),
                    style = Stroke(width = strokePx * 2.5f, cap = StrokeCap.Round, join = StrokeJoin.Round),
                )
                drawPath(
                    path = wavePath,
                    color = activeColor,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round, join = StrokeJoin.Round),
                )
            }

            // Thumb dot pulsing crisply with real audio transients
            val liveThumbPulse = if (hasFreshPcm && !isDragging) 1f + livePeak * 0.24f else 1f
            val thumbRadius = 6.5.dp.toPx() * thumbScale * liveThumbPulse
            drawCircle(
                color = thumbColor.copy(alpha = (0.14f + 0.28f * livePeak).coerceIn(0.14f, 0.42f)),
                radius = thumbRadius * 1.65f,
                center = Offset(thumbX, centerY),
            )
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
