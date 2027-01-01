@file:OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class,
    ExperimentalFoundationApi::class
)

package com.cgens67.avidtune.ui.player

import android.content.res.Configuration
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import com.cgens67.avidtune.rememberAppSystemBarsInsets
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.BluetoothAudio
import androidx.compose.material.icons.rounded.CastConnected
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.Usb
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.RoundedPolygon
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.navigation.NavController
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.cgens67.avidtune.LocalDatabase
import com.cgens67.avidtune.LocalPlayerConnection
import com.cgens67.avidtune.R
import com.cgens67.avidtune.constants.CoverResolution
import com.cgens67.avidtune.constants.CoverResolutionKey
import com.cgens67.avidtune.constants.DarkModeKey
import com.cgens67.avidtune.constants.EnableAnimatedArtworkKey
import com.cgens67.avidtune.constants.PlayerBackgroundStyle
import com.cgens67.avidtune.constants.PlayerBackgroundStyleKey
import com.cgens67.avidtune.constants.PlayerTextAlignmentKey
import com.cgens67.avidtune.constants.SwipeThumbnailKey
import com.cgens67.avidtune.extensions.currentMetadata
import com.cgens67.avidtune.extensions.metadata
import com.cgens67.avidtune.local.isLocalMediaId
import com.cgens67.avidtune.local.localAlbumRoute
import com.cgens67.avidtune.local.localArtistRoute
import com.cgens67.avidtune.models.MediaMetadata
import com.cgens67.avidtune.playback.AudioOutputKind
import com.cgens67.avidtune.playback.EcosystemStatusUi
import com.cgens67.avidtune.ui.component.AnimatedArtworkVideo
import com.cgens67.avidtune.ui.component.AppConfig
import com.cgens67.avidtune.ui.component.BottomSheetState
import com.cgens67.avidtune.ui.component.DeviceOutputBottomSheet
import com.cgens67.avidtune.ui.component.LiveStatusBadge
import com.cgens67.avidtune.ui.component.LocalBottomSheetPageState
import com.cgens67.avidtune.ui.component.LocalMenuState
import com.cgens67.avidtune.ui.component.WavyPlayerSlider
import com.cgens67.avidtune.ui.component.rememberAnimatedArtworkUrl
import com.cgens67.avidtune.ui.menu.PlayerMenu
import com.cgens67.avidtune.ui.menu.ShowMediaInfo
import com.cgens67.avidtune.ui.screens.settings.DarkMode
import com.cgens67.avidtune.ui.screens.settings.PlayerTextAlignment
import com.cgens67.avidtune.ui.utils.resize
import com.cgens67.avidtune.utils.makeTimeString
import com.cgens67.avidtune.utils.rememberEnumPreference
import com.cgens67.avidtune.utils.rememberPreference
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlin.math.roundToInt

fun Morph.toComposePath(progress: Float, path: Path = Path()): Path {
    var first = true
    path.rewind()
    forEachCubic(progress) { bezier ->
        if (first) {
            path.moveTo(bezier.anchor0X, bezier.anchor0Y)
            first = false
        }
        path.cubicTo(
            bezier.control0X,
            bezier.control0Y,
            bezier.control1X,
            bezier.control1Y,
            bezier.anchor1X,
            bezier.anchor1Y
        )
    }
    path.close()
    return path
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
class MorphPolygonShape(
    start: RoundedPolygon,
    end: RoundedPolygon,
    private val progress: Float
) : Shape {
    private val morph = Morph(start, end)

    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val path = morph.toComposePath(progress = progress)
        path.transform(Matrix().apply { scale(x = size.width, y = size.height) })
        val bounds = path.getBounds()
        val boundsCenter = Offset(bounds.left + bounds.width / 2f, bounds.top + bounds.height / 2f)
        val sizeCenter = Offset(size.width / 2f, size.height / 2f)
        path.translate(sizeCenter - boundsCenter)
        return Outline.Generic(path)
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun MorphingSurface(
    onClick: () -> Unit,
    startShape: RoundedPolygon,
    endShape: RoundedPolygon,
    containerColor: Color,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable BoxScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val progress by animateFloatAsState(
        targetValue = if (isPressed) 1f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "morphProgress"
    )
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.93f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "buttonScale"
    )

    val shape = remember(startShape, endShape, progress) {
        MorphPolygonShape(startShape, endShape, progress)
    }

    Box(
        modifier = modifier
            .scale(scale)
            .clip(shape)
            .background(containerColor)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center,
        content = content
    )
}

@Composable
fun PlayerV3(
    state: BottomSheetState,
    navController: NavController,
    onOpenFullscreenLyrics: () -> Unit,
    onOpenFullscreenVideo: () -> Unit = {},
    onOpenVideoQuality: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val database = LocalDatabase.current
    val menuState = LocalMenuState.current
    val bottomSheetPageState = LocalBottomSheetPageState.current
    val playerConnection = LocalPlayerConnection.current ?: return

    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    val mediaMetadata by playerConnection.mediaMetadata.collectAsState()
    val isPlaying by playerConnection.isPlaying.collectAsState()
    val isLivePlayback by playerConnection.isLivePlayback.collectAsState()
    val isLiveDvrSeekable by playerConnection.isLiveDvrSeekable.collectAsState()
    val playbackState by playerConnection.playbackState.collectAsState()
    val error by playerConnection.error.collectAsState()
    val currentSong by playerConnection.currentSong.collectAsState(initial = null)
    val isLiked = currentSong?.song?.liked == true
    val rawMediaMetadata = mediaMetadata ?: playerConnection.player.currentMediaItem?.metadata ?: playerConnection.player.currentMetadata
    val resolvedMetadata = rememberResolvedPlayerMetadata(
        rawMediaMetadata = rawMediaMetadata,
        currentSong = currentSong
    )

    val shuffleModeEnabled by playerConnection.shuffleModeEnabled.collectAsState()
    val canSkipPrevious by playerConnection.canSkipPrevious.collectAsState()
    val canSkipNext by playerConnection.canSkipNext.collectAsState()

    val playerVolume by playerConnection.service.playerVolume.collectAsState()
    val isMuted by playerConnection.isMuted.collectAsState()
    val ecosystemStatus by playerConnection.service.multiDeviceController.ecosystemStatus.collectAsState()
    val currentMetadata = resolvedMetadata ?: mediaMetadata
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
    val surfaceLuminance = MaterialTheme.colorScheme.surface.luminance()
    val isDarkTheme = useDarkTheme && surfaceLuminance < 0.5f

    val playerBackground by rememberEnumPreference(
        key = PlayerBackgroundStyleKey,
        defaultValue = PlayerBackgroundStyle.DEFAULT
    )

    val isAppleMusicStyle = playerBackground == PlayerBackgroundStyle.APPLE_MUSIC || playerBackground == PlayerBackgroundStyle.IMMERSIVE_ARTWORK

    val (coverResolution) = rememberEnumPreference(
        key = CoverResolutionKey,
        defaultValue = CoverResolution.RES_1080
    )
    val swipeThumbnail by rememberPreference(SwipeThumbnailKey, true)
    val isSwipeToSkipEnabled = swipeThumbnail && !state.isCollapsed && !playerConnection.isGuestPlaybackRestricted
    val playerTextAlignment by rememberEnumPreference(
        key = PlayerTextAlignmentKey,
        defaultValue = PlayerTextAlignment.SIDED
    )
    val isTextCentered = playerTextAlignment == PlayerTextAlignment.CENTER

    val thumbnailCornerRadius by remember(context) {
        AppConfig.thumbnailCornerRadiusFlow(context)
    }.collectAsState(initial = 16f)

    var position by remember { mutableLongStateOf(0L) }
    var duration by remember { mutableLongStateOf(0L) }
    var scrubbedPosition by remember { mutableStateOf<Long?>(null) }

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
        fun syncProgress() {
            if (scrubbedPosition == null) {
                val rawDuration = activePlayerForSync.duration
                position = activePlayerForSync.currentPosition.coerceAtLeast(0L)
                duration = if (rawDuration == C.TIME_UNSET || rawDuration < 0) 0L else rawDuration
            }
        }
        val lifecycleObserver = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_START || event == Lifecycle.Event.ON_RESUME) {
                syncProgress()
                lifecycleResumeTick++
            }
        }
        val listener = object : Player.Listener {
            override fun onPositionDiscontinuity(
                oldPosition: Player.PositionInfo,
                newPosition: Player.PositionInfo,
                reason: Int
            ) {
                syncProgress()
            }

            override fun onMediaItemTransition(mediaItem: androidx.media3.common.MediaItem?, reason: Int) {
                syncProgress()
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                syncProgress()
            }
        }
        lifecycleOwner.lifecycle.addObserver(lifecycleObserver)
        activePlayerForSync.addListener(listener)
        syncProgress()
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(lifecycleObserver)
            activePlayerForSync.removeListener(listener)
        }
    }

    LaunchedEffect(isPlaying, mediaMetadata?.id, isFullscreenVideoActive, state.isCollapsed, lifecycleResumeTick) {
        if (scrubbedPosition == null) {
            val target = playerConnection.activePlayer
            val rawDuration = target.duration
            position = target.currentPosition.coerceAtLeast(0L)
            duration = if (rawDuration == C.TIME_UNSET || rawDuration < 0) 0L else rawDuration
        }
        if (isPlaying && !isFullscreenVideoActive && !state.isCollapsed) {
            while (isActive) {
                delay(250L)
                if (scrubbedPosition == null) {
                    val target = playerConnection.activePlayer
                    val rawDuration = target.duration
                    position = target.currentPosition.coerceAtLeast(0L)
                    duration = if (rawDuration == C.TIME_UNSET || rawDuration < 0) 0L else rawDuration
                }
            }
        }
    }

    val currentDisplayPos = scrubbedPosition ?: position
    val isUnboundedLive = isLivePlayback

    val adaptivePrimary = when (playerBackground) {
        PlayerBackgroundStyle.DEFAULT -> if (isDarkTheme) Color.White else MaterialTheme.colorScheme.onSurface
        else -> Color.White
    }
    val adaptiveSecondary = when (playerBackground) {
        PlayerBackgroundStyle.DEFAULT -> if (isDarkTheme) Color.White.copy(alpha = 0.65f) else MaterialTheme.colorScheme.onSurfaceVariant
        else -> Color.White.copy(alpha = 0.65f)
    }

    val adaptiveSurface = when (playerBackground) {
        PlayerBackgroundStyle.DEFAULT -> if (isDarkTheme) Color(0xFF262628) else MaterialTheme.colorScheme.surfaceContainerHigh
        else -> Color.White.copy(alpha = 0.22f)
    }

    var showQueueSheet by remember { mutableStateOf(false) }
    var showDeviceOutputSheet by remember { mutableStateOf(false) }

    val appSystemBarsInsets = rememberAppSystemBarsInsets()
    if (isLandscape) {
        Row(
            modifier = modifier
                .fillMaxSize()
                .windowInsetsPadding(appSystemBarsInsets)
                .padding(horizontal = 24.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(28.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .weight(0.95f)
                    .fillMaxHeight(),
                contentAlignment = Alignment.Center
            ) {
                val showsVideo = rememberShowsMusicVideo(mediaMetadata)
                val videoAspect by MusicVideoEngine.aspect.collectAsState()
                val animatedAspect by animateFloatAsState(
                    targetValue = if (showsVideo) videoAspect.coerceAtLeast(0.5f) else 1f,
                    animationSpec = tween(durationMillis = 300),
                    label = "v3LandscapeAspect"
                )
                val maxBoxHeight = maxHeight * 0.9f
                val (boxW, boxH) = if (showsVideo) {
                    if (maxWidth / animatedAspect <= maxBoxHeight) {
                        maxWidth to (maxWidth / animatedAspect)
                    } else {
                        (maxBoxHeight * animatedAspect) to maxBoxHeight
                    }
                } else {
                    val square = minOf(maxWidth, maxBoxHeight)
                    square to square
                }

                androidx.compose.animation.AnimatedVisibility(
                    visible = error == null,
                    enter = fadeIn(),
                    exit = fadeOut(),
                ) {
                    ArtworkWithGestureBox(
                        mediaMetadata = mediaMetadata,
                        coverResolution = coverResolution,
                        thumbnailCornerRadius = thumbnailCornerRadius,
                        adaptiveSurface = adaptiveSurface,
                        isAppleMusicStyle = isAppleMusicStyle,
                        canSkipPrevious = canSkipPrevious,
                        canSkipNext = canSkipNext,
                        swipeEnabled = isSwipeToSkipEnabled,
                        showSeekFeedback = showSeekFeedback,
                        seekDirectionText = seekDirectionText,
                        onOpenFullscreenLyrics = onOpenFullscreenLyrics,
                        onSwipePrevious = { if (canSkipPrevious) playerConnection.seekToPrevious() },
                        onSwipeNext = { if (canSkipNext) playerConnection.seekToNext() },
                        onDoubleTapRewind = {
                            if (!isLivePlayback || isLiveDvrSeekable) {
                                playerConnection.rewind()
                                seekDirectionText = "-${playerConnection.seekIncrementMs / 1000}s"
                                showSeekFeedback = true
                            }
                        },
                        onDoubleTapForward = {
                            if (!isLivePlayback || isLiveDvrSeekable) {
                                playerConnection.fastForward()
                                seekDirectionText = "+${playerConnection.seekIncrementMs / 1000}s"
                                showSeekFeedback = true
                            }
                        },
                        onOpenFullscreenVideo = onOpenFullscreenVideo,
                        onOpenVideoQuality = onOpenVideoQuality,
                        isArtworkActive = !state.isCollapsed && !isFullscreenVideoActive,
                        modifier = Modifier.size(width = boxW, height = boxH)
                    )
                }

                androidx.compose.animation.AnimatedVisibility(
                    visible = error != null,
                    enter = fadeIn(),
                    exit = fadeOut(),
                ) {
                    error?.let { err ->
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState()),
                            contentAlignment = Alignment.Center
                        ) {
                            PlaybackError(
                                error = err,
                                mediaId = mediaMetadata?.id,
                                retry = {
                                    playerConnection.player.prepare()
                                    playerConnection.player.play()
                                }
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .weight(1.1f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { state.collapseSoft() },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.expand_more),
                            contentDescription = stringResource(R.string.back),
                            tint = adaptivePrimary,
                            modifier = Modifier.size(26.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .width(38.dp)
                            .height(5.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(adaptivePrimary.copy(alpha = 0.25f))
                            .clickable { state.collapseSoft() }
                    )

                    IconButton(
                        onClick = {
                            menuState.show {
                                PlayerMenu(
                                    mediaMetadata = resolvedMetadata ?: mediaMetadata,
                                    navController = navController,
                                    playerBottomSheetState = state,
                                    onShowDetailsDialog = {
                                        (resolvedMetadata ?: mediaMetadata)?.id?.let {
                                            bottomSheetPageState.show {
                                                ShowMediaInfo(it) { bottomSheetPageState.dismiss() }
                                            }
                                        }
                                    },
                                    onDismiss = menuState::dismiss
                                )
                            }
                        },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.more_horiz),
                            contentDescription = stringResource(R.string.more_options),
                            tint = adaptivePrimary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))

                Column(modifier = Modifier.fillMaxWidth()) {
                    if (!originLabel.isNullOrBlank()) {
                        PlayingFromOriginCaption(
                            originLabel = originLabel,
                            playerBackground = playerBackground,
                            isDarkTheme = isDarkTheme,
                            textAlign = if (isTextCentered) TextAlign.Center else TextAlign.Start,
                            onClick = {
                                navigateFromOriginCaption(
                                    metadata = currentMetadata,
                                    queueTitle = queueTitle,
                                    state = state,
                                    navController = navController,
                                    onOpenQueue = { showQueueSheet = true }
                                )
                            },
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(vertical = 2.dp),
                        )
                        Spacer(Modifier.height(4.dp))
                    }
                    TitleAndSquircleActionsRow(
                        mediaMetadata = currentMetadata,
                        adaptivePrimary = adaptivePrimary,
                        adaptiveSecondary = adaptiveSecondary,
                        adaptiveSurface = adaptiveSurface,
                        isLiked = isLiked,
                        shuffleModeEnabled = shuffleModeEnabled,
                        onToggleLike = { playerConnection.toggleLike() },
                        onToggleShuffle = { playerConnection.toggleShuffle() },
                        onOpenFullscreenLyrics = onOpenFullscreenLyrics,
                        navController = navController,
                        state = state,
                        isCentered = isTextCentered,
                    )
                }

                Spacer(Modifier.height(10.dp))

                PlayerV3ExpressiveBottomControls(
                    playerBackground = playerBackground,
                    isDarkTheme = isDarkTheme,
                    adaptivePrimary = adaptivePrimary,
                    adaptiveSecondary = adaptiveSecondary,
                    adaptiveSurface = adaptiveSurface,
                    currentDisplayPos = currentDisplayPos,
                    duration = duration,
                    isPlaying = isPlaying,
                    isLive = isLivePlayback,
                    isUnboundedLive = isUnboundedLive,
                    playbackState = playbackState,
                    canSkipPrevious = canSkipPrevious,
                    canSkipNext = canSkipNext,
                    isMuted = isMuted,
                    playerVolume = playerVolume,
                    ecosystemStatus = ecosystemStatus,
                    compact = true,
                    onSeekChange = { newPos ->
                        if (!isUnboundedLive && duration > 0) scrubbedPosition = newPos
                    },
                    onSeekFinish = {
                        scrubbedPosition?.let {
                            playerConnection.player.seekTo(it)
                            position = it
                        }
                        scrubbedPosition = null
                    },
                    onSeekToLiveEdge = playerConnection::seekToLiveEdge,
                    onSkipPrevious = { playerConnection.seekToPrevious() },
                    onPlayPauseToggle = {
                        if (playbackState == Player.STATE_ENDED) {
                            playerConnection.player.seekTo(0, 0)
                            playerConnection.player.playWhenReady = true
                        } else {
                            playerConnection.togglePlayPause()
                        }
                    },
                    onSkipNext = { playerConnection.seekToNext() },
                    onToggleMute = { playerConnection.toggleMute() },
                    onVolumeChange = { volume -> playerConnection.setVolume(volume) },
                    onOpenDeviceOutput = { showDeviceOutputSheet = true },
                    onOpenQueue = { showQueueSheet = true },
                )
            }
        }
    } else {
        Column(
            modifier = modifier
                .fillMaxSize()
                .windowInsetsPadding(appSystemBarsInsets)
                .padding(horizontal = 20.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Top
        ) {
            // Top Bar
            Box(modifier = Modifier.fillMaxWidth()) {
                IconButton(
                    onClick = { state.collapseSoft() },
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .size(40.dp)
                ) {
                    Icon(
                        painter = painterResource(R.drawable.expand_more),
                        contentDescription = stringResource(R.string.back),
                        tint = adaptivePrimary,
                        modifier = Modifier.size(28.dp)
                    )
                }

                Column(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(horizontal = 48.dp, vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .width(38.dp)
                            .height(5.dp)
                            .clip(CircleShape)
                            .background(
                                if (playerBackground != PlayerBackgroundStyle.DEFAULT || isDarkTheme) {
                                    Color.White.copy(alpha = 0.45f)
                                } else {
                                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.25f)
                                }
                            )
                            .clickable { state.collapseSoft() }
                    )
                    if (!originLabel.isNullOrBlank()) {
                        Spacer(Modifier.height(6.dp))
                        PlayingFromOriginCaption(
                            originLabel = originLabel,
                            playerBackground = playerBackground,
                            isDarkTheme = isDarkTheme,
                            textAlign = TextAlign.Center,
                            onClick = {
                                navigateFromOriginCaption(
                                    metadata = currentMetadata,
                                    queueTitle = queueTitle,
                                    state = state,
                                    navController = navController,
                                    onOpenQueue = { showQueueSheet = true }
                                )
                            },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 2.dp),
                        )
                    }
                }

                IconButton(
                    onClick = {
                        menuState.show {
                            PlayerMenu(
                                mediaMetadata = resolvedMetadata ?: mediaMetadata,
                                navController = navController,
                                playerBottomSheetState = state,
                                onShowDetailsDialog = {
                                    (resolvedMetadata ?: mediaMetadata)?.id?.let {
                                        bottomSheetPageState.show {
                                            ShowMediaInfo(it) { bottomSheetPageState.dismiss() }
                                        }
                                    }
                                },
                                onDismiss = menuState::dismiss
                            )
                        }
                    },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(40.dp)
                ) {
                    Icon(
                        painter = painterResource(R.drawable.more_horiz),
                        contentDescription = stringResource(R.string.more_options),
                        tint = adaptivePrimary,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }

            Spacer(Modifier.height(6.dp))

            val showsVideo = rememberShowsMusicVideo(mediaMetadata)
            val videoAspect by MusicVideoEngine.aspect.collectAsState()
            val animatedAspect by animateFloatAsState(
                targetValue = if (showsVideo) videoAspect.coerceAtLeast(0.75f) else 1f,
                animationSpec = tween(durationMillis = 300),
                label = "v3PortraitAspect"
            )

            // Artwork Section
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                val (artWidth, artHeight) = if (error != null) {
                    maxWidth to maxHeight
                } else if (maxWidth / animatedAspect <= maxHeight) {
                    maxWidth to (maxWidth / animatedAspect)
                } else {
                    (maxHeight * animatedAspect) to maxHeight
                }

                androidx.compose.animation.AnimatedVisibility(
                    visible = error == null,
                    enter = fadeIn(),
                    exit = fadeOut(),
                ) {
                    ArtworkWithGestureBox(
                        mediaMetadata = mediaMetadata,
                        coverResolution = coverResolution,
                        thumbnailCornerRadius = thumbnailCornerRadius,
                        adaptiveSurface = adaptiveSurface,
                        isAppleMusicStyle = isAppleMusicStyle,
                        canSkipPrevious = canSkipPrevious,
                        canSkipNext = canSkipNext,
                        swipeEnabled = isSwipeToSkipEnabled,
                        showSeekFeedback = showSeekFeedback,
                        seekDirectionText = seekDirectionText,
                        onOpenFullscreenLyrics = onOpenFullscreenLyrics,
                        onSwipePrevious = { if (canSkipPrevious) playerConnection.seekToPrevious() },
                        onSwipeNext = { if (canSkipNext) playerConnection.seekToNext() },
                        onDoubleTapRewind = {
                            if (!isLivePlayback || isLiveDvrSeekable) {
                                playerConnection.rewind()
                                seekDirectionText = "-${playerConnection.seekIncrementMs / 1000}s"
                                showSeekFeedback = true
                            }
                        },
                        onDoubleTapForward = {
                            if (!isLivePlayback || isLiveDvrSeekable) {
                                playerConnection.fastForward()
                                seekDirectionText = "+${playerConnection.seekIncrementMs / 1000}s"
                                showSeekFeedback = true
                            }
                        },
                        onOpenFullscreenVideo = onOpenFullscreenVideo,
                        onOpenVideoQuality = onOpenVideoQuality,
                        isArtworkActive = !state.isCollapsed && !isFullscreenVideoActive,
                        modifier = Modifier.size(width = artWidth, height = artHeight)
                    )
                }

                androidx.compose.animation.AnimatedVisibility(
                    visible = error != null,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier.fillMaxSize()
                ) {
                    error?.let { err ->
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState()),
                            contentAlignment = Alignment.Center
                        ) {
                            PlaybackError(
                                error = err,
                                mediaId = mediaMetadata?.id,
                                retry = {
                                    playerConnection.player.prepare()
                                    playerConnection.player.play()
                                }
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // Title and Squircles
            TitleAndSquircleActionsRow(
                mediaMetadata = resolvedMetadata ?: mediaMetadata,
                adaptivePrimary = adaptivePrimary,
                adaptiveSecondary = adaptiveSecondary,
                adaptiveSurface = adaptiveSurface,
                isLiked = isLiked,
                shuffleModeEnabled = shuffleModeEnabled,
                onToggleLike = { playerConnection.toggleLike() },
                onToggleShuffle = { playerConnection.toggleShuffle() },
                onOpenFullscreenLyrics = onOpenFullscreenLyrics,
                navController = navController,
                state = state,
                isCentered = isTextCentered,
            )

            Spacer(Modifier.height(12.dp))

            PlayerV3ExpressiveBottomControls(
                playerBackground = playerBackground,
                isDarkTheme = isDarkTheme,
                adaptivePrimary = adaptivePrimary,
                adaptiveSecondary = adaptiveSecondary,
                adaptiveSurface = adaptiveSurface,
                currentDisplayPos = currentDisplayPos,
                duration = duration,
                isPlaying = isPlaying,
                isLive = isLivePlayback,
                isUnboundedLive = isUnboundedLive,
                playbackState = playbackState,
                canSkipPrevious = canSkipPrevious,
                canSkipNext = canSkipNext,
                isMuted = isMuted,
                playerVolume = playerVolume,
                ecosystemStatus = ecosystemStatus,
                compact = false,
                onSeekChange = { newPos ->
                    if (!isUnboundedLive && duration > 0) scrubbedPosition = newPos
                },
                onSeekFinish = {
                    scrubbedPosition?.let {
                        playerConnection.player.seekTo(it)
                        position = it
                    }
                    scrubbedPosition = null
                },
                onSeekToLiveEdge = playerConnection::seekToLiveEdge,
                onSkipPrevious = { playerConnection.seekToPrevious() },
                onPlayPauseToggle = {
                    if (playbackState == Player.STATE_ENDED) {
                        playerConnection.player.seekTo(0, 0)
                        playerConnection.player.playWhenReady = true
                    } else {
                        playerConnection.togglePlayPause()
                    }
                },
                onSkipNext = { playerConnection.seekToNext() },
                onToggleMute = { playerConnection.toggleMute() },
                onVolumeChange = { volume -> playerConnection.setVolume(volume) },
                onOpenDeviceOutput = { showDeviceOutputSheet = true },
                onOpenQueue = { showQueueSheet = true },
            )

            Spacer(Modifier.height(6.dp))
        }
    }

    if (showDeviceOutputSheet) {
        DeviceOutputBottomSheet(
            onDismiss = { showDeviceOutputSheet = false },
            onOpenSettings = {
                showDeviceOutputSheet = false
                state.collapseSoft()
                navController.navigate("settings/multi_device")
            },
        )
    }

    if (showQueueSheet) {
        val queueSheetNestedScrollConnection = remember {
            object : NestedScrollConnection {
                override fun onPostScroll(
                    consumed: Offset,
                    available: Offset,
                    source: NestedScrollSource
                ): Offset = Offset(0f, available.y)
            }
        }
        ModalBottomSheet(
            onDismissRequest = { showQueueSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            contentWindowInsets = { WindowInsets(0, 0, 0, 0) }
        ) {
            QueueV2(
                navController = navController,
                playerBottomSheetState = state,
                useThemeColors = true,
                modifier = Modifier
                    .fillMaxSize()
                    .nestedScroll(queueSheetNestedScrollConnection)
            )
        }
    }
}

@Composable
private fun ArtworkWithGestureBox(
    mediaMetadata: MediaMetadata?,
    coverResolution: CoverResolution,
    thumbnailCornerRadius: Float,
    adaptiveSurface: Color,
    isAppleMusicStyle: Boolean,
    canSkipPrevious: Boolean,
    canSkipNext: Boolean,
    swipeEnabled: Boolean,
    showSeekFeedback: Boolean,
    seekDirectionText: String,
    onOpenFullscreenLyrics: () -> Unit,
    onSwipePrevious: () -> Unit,
    onSwipeNext: () -> Unit,
    onDoubleTapRewind: () -> Unit,
    onDoubleTapForward: () -> Unit,
    onOpenFullscreenVideo: () -> Unit = {},
    onOpenVideoQuality: () -> Unit = {},
    isArtworkActive: Boolean = true,
    modifier: Modifier = Modifier
) {
    val showsVideo = rememberShowsMusicVideo(mediaMetadata)
    val enableAnimatedArtwork by rememberPreference(EnableAnimatedArtworkKey, true)
    val animatedArtworkUrl = rememberAnimatedArtworkUrl(
        mediaMetadata = mediaMetadata,
        enabled = enableAnimatedArtwork && !isAppleMusicStyle && !showsVideo
    )
    var videoRendered by remember(mediaMetadata?.id) { mutableStateOf(false) }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(thumbnailCornerRadius.dp))
            .background(
                if (showsVideo) Color.Black
                else if (isAppleMusicStyle) Color.Transparent
                else adaptiveSurface
            )
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = { onOpenFullscreenLyrics() },
                    onDoubleTap = { offset ->
                        if (offset.x < size.width / 2f) {
                            onDoubleTapRewind()
                        } else {
                            onDoubleTapForward()
                        }
                    }
                )
            }
            .SwipeGesture(
                enabled = swipeEnabled,
                onSwipeLeft = onSwipeNext,
                onSwipeRight = onSwipePrevious
            ),
        contentAlignment = Alignment.Center
    ) {
        if (isAppleMusicStyle && showsVideo && !videoRendered) {
            VideoLoadingBackdrop(
                modifier = Modifier.fillMaxSize(),
                videoId = mediaMetadata?.id,
            )
        } else if (!isAppleMusicStyle) {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(mediaMetadata?.thumbnailUrl?.resize(coverResolution.size, coverResolution.size))
                    .memoryCachePolicy(CachePolicy.ENABLED)
                    .diskCachePolicy(CachePolicy.ENABLED)
                    .crossfade(true)
                    .build(),
                contentDescription = stringResource(R.string.cover_art),
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
            if (animatedArtworkUrl != null && !showsVideo) {
                AnimatedArtworkVideo(
                    videoUrl = animatedArtworkUrl,
                    isActive = isArtworkActive,
                    modifier = Modifier.fillMaxSize()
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
                showLoadingOverlay = !isAppleMusicStyle,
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
            enter = fadeIn(tween(150)) + scaleIn(animationSpec = tween(150)),
            exit = fadeOut(tween(250)) + scaleOut(animationSpec = tween(250)),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color.Black.copy(alpha = 0.75f),
                shadowElevation = 8.dp
            ) {
                Text(
                    text = seekDirectionText,
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
                )
            }
        }
    }
}

@Composable
private fun TitleAndSquircleActionsRow(
    mediaMetadata: MediaMetadata?,
    adaptivePrimary: Color,
    adaptiveSecondary: Color,
    adaptiveSurface: Color,
    isLiked: Boolean,
    shuffleModeEnabled: Boolean,
    onToggleLike: () -> Unit,
    onToggleShuffle: () -> Unit,
    onOpenFullscreenLyrics: () -> Unit,
    navController: NavController,
    state: BottomSheetState,
    isCentered: Boolean = false,
) {
    val isLocalTrack = isLocalMediaId(mediaMetadata?.id)
    val artistsList = mediaMetadata?.artists.orEmpty()
    val annotatedArtistString = remember(artistsList, adaptiveSecondary, isLocalTrack) {
        buildAnnotatedString {
            artistsList.forEachIndexed { index, artist ->
                val annotationValue = if (isLocalTrack) artist.name else artist.id.orEmpty()
                pushStringAnnotation(tag = "artist_$index", annotation = annotationValue)
                withStyle(SpanStyle(color = adaptiveSecondary, fontSize = 14.sp, fontWeight = FontWeight.Medium)) {
                    append(artist.name)
                }
                pop()
                if (index != artistsList.lastIndex) {
                    append(", ")
                }
            }
        }
    }

    val isExplicit = mediaMetadata?.explicit == true
    val explicitTransitionState = remember { MutableTransitionState(isExplicit) }
    LaunchedEffect(isExplicit) {
        explicitTransitionState.targetState = isExplicit
    }

    var layoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }
    var clickOffset by remember { mutableStateOf<Offset?>(null) }

    val titleAndArtistColumn: @Composable (Modifier) -> Unit = { colModifier ->
        Column(
            modifier = colModifier,
            horizontalAlignment = if (isCentered) Alignment.CenterHorizontally else Alignment.Start
        ) {
            FadingMarqueeText(
                text = mediaMetadata?.title ?: stringResource(R.string.unknown),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = adaptivePrimary,
                centered = isCentered,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {
                            if (isLocalTrack) {
                                val localAlbumTitle = mediaMetadata?.album?.title?.takeIf { it.isNotBlank() }
                                if (localAlbumTitle != null) {
                                    state.collapseSoft()
                                    navController.navigate(localAlbumRoute(localAlbumTitle))
                                }
                            } else {
                                mediaMetadata?.album?.id?.takeIf { it.isNotBlank() }?.let { albumId ->
                                    state.collapseSoft()
                                    val dest = if (albumId.startsWith("MPSP")) {
                                        "online_playlist/$albumId"
                                    } else {
                                        "album/$albumId"
                                    }
                                    navController.navigate(dest)
                                }
                            }
                        }
                    )
            )
            Spacer(Modifier.height(3.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = if (isCentered) Arrangement.Center else Arrangement.Start,
                modifier = Modifier.fillMaxWidth()
            ) {
                AnimatedVisibility(
                    visibleState = explicitTransitionState,
                    enter = fadeIn(tween(350)) +
                        expandHorizontally(
                            spring(
                                dampingRatio = Spring.DampingRatioNoBouncy,
                                stiffness = Spring.StiffnessMediumLow
                            ),
                            expandFrom = Alignment.Start
                        ) +
                        scaleIn(
                            initialScale = 0.3f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMediumLow
                            )
                        ),
                    exit = fadeOut(tween(200)) +
                        shrinkHorizontally(
                            spring(
                                dampingRatio = Spring.DampingRatioNoBouncy,
                                stiffness = Spring.StiffnessMediumLow
                            ),
                            shrinkTowards = Alignment.Start
                        ) +
                        scaleOut(
                            targetScale = 0.3f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMediumLow
                            )
                        )
                ) {
                    Icon(
                        painter = painterResource(R.drawable.explicit),
                        contentDescription = stringResource(R.string.hide_explicit),
                        tint = adaptiveSecondary,
                        modifier = Modifier
                            .padding(end = 6.dp)
                            .size(15.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .basicMarquee()
                ) {
                    Text(
                        text = annotatedArtistString,
                        style = MaterialTheme.typography.bodyMedium.copy(color = adaptiveSecondary),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        onTextLayout = { layoutResult = it },
                        modifier = Modifier
                            .pointerInput(Unit) {
                                awaitPointerEventScope {
                                    while (true) {
                                        val event = awaitPointerEvent()
                                        val tapPosition = event.changes.firstOrNull()?.position
                                        if (tapPosition != null) {
                                            clickOffset = tapPosition
                                        }
                                    }
                                }
                            }
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = {
                                    val tapPosition = clickOffset
                                    val layout = layoutResult
                                    var navigated = false
                                    if (isLocalTrack) {
                                        if (tapPosition != null && layout != null) {
                                            val offset = layout.getOffsetForPosition(tapPosition)
                                            annotatedArtistString.getStringAnnotations(offset, offset)
                                                .firstOrNull()
                                                ?.let { ann ->
                                                    val value = ann.item.trim()
                                                    if (value.isNotEmpty() && value != "Local file") {
                                                        navController.navigate(localArtistRoute(value))
                                                        state.collapseSoft()
                                                        navigated = true
                                                    }
                                                }
                                        }
                                        if (!navigated) {
                                            val firstArtist = artistsList.firstOrNull {
                                                it.name.isNotBlank() && it.name != "Local file"
                                            }?.name
                                            if (firstArtist != null) {
                                                navController.navigate(localArtistRoute(firstArtist))
                                                state.collapseSoft()
                                            }
                                        }
                                    } else {
                                        if (tapPosition != null && layout != null) {
                                            val offset = layout.getOffsetForPosition(tapPosition)
                                            annotatedArtistString.getStringAnnotations(offset, offset)
                                                .firstOrNull()
                                                ?.let { ann ->
                                                    val artistId = ann.item
                                                    if (artistId.isNotBlank()) {
                                                        val dest = when {
                                                            artistId.startsWith("MPSP") -> "online_playlist/$artistId"
                                                            artistId.startsWith("MPREb_") -> "album/$artistId"
                                                            else -> "artist/$artistId"
                                                        }
                                                        navController.navigate(dest)
                                                        state.collapseSoft()
                                                        navigated = true
                                                    }
                                                }
                                        }
                                        if (!navigated) {
                                            val firstId = artistsList.firstOrNull { !it.id.isNullOrBlank() }?.id
                                            if (!firstId.isNullOrBlank()) {
                                                val dest = when {
                                                    firstId.startsWith("MPSP") -> "online_playlist/$firstId"
                                                    firstId.startsWith("MPREb_") -> "album/$firstId"
                                                    else -> "artist/$firstId"
                                                }
                                                navController.navigate(dest)
                                                state.collapseSoft()
                                            }
                                        }
                                    }
                                }
                            )
                    )
                }
            }
        }
    }

    val actionsRow: @Composable () -> Unit = {
        Row(
            horizontalArrangement = Arrangement.spacedBy(if (isCentered) 12.dp else 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 1. Like Button
            val likedHeartColor = adaptiveLikedHeartColor(adaptivePrimary.luminance() > 0.5f)
            MorphingSurface(
                onClick = onToggleLike,
                startShape = MaterialShapes.Square,
                endShape = MaterialShapes.Circle,
                containerColor = if (isLiked) likedHeartColor.copy(alpha = 0.2f) else adaptiveSurface,
                modifier = Modifier.size(44.dp)
            ) {
                Icon(
                    painter = painterResource(if (isLiked) R.drawable.favorite else R.drawable.favorite_border),
                    contentDescription = stringResource(R.string.action_like),
                    tint = if (isLiked) likedHeartColor else adaptivePrimary,
                    modifier = Modifier.size(20.dp)
                )
            }

            // 2. Lyrics Button
            MorphingSurface(
                onClick = onOpenFullscreenLyrics,
                startShape = MaterialShapes.Square,
                endShape = MaterialShapes.Circle,
                containerColor = adaptiveSurface,
                modifier = Modifier.size(44.dp)
            ) {
                Icon(
                    painter = painterResource(R.drawable.lyrics),
                    contentDescription = stringResource(R.string.lyrics),
                    tint = adaptivePrimary,
                    modifier = Modifier.size(20.dp)
                )
            }

            // 3. Shuffle Button
            MorphingSurface(
                onClick = onToggleShuffle,
                startShape = MaterialShapes.Square,
                endShape = MaterialShapes.Circle,
                containerColor = if (shuffleModeEnabled) MaterialTheme.colorScheme.primaryContainer else adaptiveSurface,
                modifier = Modifier.size(44.dp)
            ) {
                Icon(
                    painter = painterResource(R.drawable.shuffle),
                    contentDescription = stringResource(R.string.shuffle),
                    tint = if (shuffleModeEnabled) MaterialTheme.colorScheme.onPrimaryContainer else adaptivePrimary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }

    if (isCentered) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            titleAndArtistColumn(Modifier.fillMaxWidth())
            Spacer(Modifier.height(10.dp))
            actionsRow()
        }
    } else {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            titleAndArtistColumn(
                Modifier
                    .weight(1f)
                    .padding(end = 12.dp)
            )
            actionsRow()
        }
    }
}

@Composable
private fun PlayerV3ExpressiveBottomControls(
    playerBackground: PlayerBackgroundStyle,
    isDarkTheme: Boolean,
    adaptivePrimary: Color,
    adaptiveSecondary: Color,
    adaptiveSurface: Color,
    currentDisplayPos: Long,
    duration: Long,
    isPlaying: Boolean,
    isLive: Boolean,
    isUnboundedLive: Boolean,
    playbackState: Int,
    canSkipPrevious: Boolean,
    canSkipNext: Boolean,
    isMuted: Boolean,
    playerVolume: Float,
    ecosystemStatus: EcosystemStatusUi,
    compact: Boolean,
    onSeekChange: (Long) -> Unit,
    onSeekFinish: () -> Unit,
    onSeekToLiveEdge: () -> Unit,
    onSkipPrevious: () -> Unit,
    onPlayPauseToggle: () -> Unit,
    onSkipNext: () -> Unit,
    onToggleMute: () -> Unit,
    onVolumeChange: (Float) -> Unit,
    onOpenDeviceOutput: () -> Unit,
    onOpenQueue: () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val isDefaultStyle = playerBackground == PlayerBackgroundStyle.DEFAULT

    val baseActiveTrackColor = if (isDefaultStyle) {
        MaterialTheme.colorScheme.onSurface
    } else {
        Color.White
    }
    val baseInactiveTrackColor = if (isDefaultStyle) {
        MaterialTheme.colorScheme.surfaceVariant
    } else {
        Color.White.copy(alpha = 0.28f)
    }
    val v3Metadata by com.cgens67.avidtune.LocalPlayerConnection.current?.mediaMetadata?.collectAsState()
        ?: remember { mutableStateOf(null) }
    val coloredSliderAccent = rememberColoredPlayerSliderColor(
        thumbnailUrl = v3Metadata?.thumbnailUrl,
        playerBackground = playerBackground,
    )
    val activeTrackColor = coloredSliderAccent ?: baseActiveTrackColor
    val inactiveTrackColor = coloredSliderAccent?.copy(alpha = if (isDefaultStyle) 0.26f else 0.28f)
        ?: baseInactiveTrackColor

    val sideButtonContainerColor = if (isDefaultStyle) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.78f)
    } else {
        Color.White.copy(alpha = 0.18f)
    }
    val sideButtonContentColor = if (isDefaultStyle) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        Color.White
    }

    val playButtonContainerColor = if (isDefaultStyle) {
        MaterialTheme.colorScheme.primary
    } else {
        Color.White
    }
    val playButtonContentColor = if (isDefaultStyle) {
        MaterialTheme.colorScheme.onPrimary
    } else {
        Color(0xFF141414)
    }

    val footerChipContainerColor = if (isDefaultStyle) {
        MaterialTheme.colorScheme.surfaceContainerHigh
    } else {
        Color.White.copy(alpha = 0.16f)
    }
    val footerChipContentColor = if (isDefaultStyle) {
        MaterialTheme.colorScheme.onSurface
    } else {
        Color.White
    }

    val transportHeight = if (compact) 68.dp else 78.dp
    val volumeHeight = if (compact) 48.dp else 52.dp
    val sectionGap = if (compact) 12.dp else 16.dp

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(sectionGap),
    ) {
        // 1. Wavy Progress Row: [0:00] ~~~~~~|-------- [3:45]
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (isLive) {
                LiveStatusBadge(
                    isPlaying = isPlaying,
                    contentColor = adaptivePrimary,
                    containerColor = adaptiveSurface,
                    compact = true,
                    modifier = Modifier.clickable(onClick = onSeekToLiveEdge),
                )
            } else {
                Text(
                    text = makeTimeString(currentDisplayPos),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = adaptiveSecondary,
                )
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 44.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (isUnboundedLive) {
                    LinearWavyProgressIndicator(
                        modifier = Modifier.fillMaxWidth(),
                        color = activeTrackColor,
                        trackColor = inactiveTrackColor,
                        wavelength = 28.dp,
                        waveSpeed = if (isPlaying) 18.dp else 0.dp,
                    )
                } else {
                    val safeMax = duration.coerceAtLeast(1L).toFloat()
                    com.cgens67.avidtune.ui.component.AbLoopSliderContainer(
                        durationMs = duration,
                        isLive = isLive,
                        enabled = duration > 0L,
                        horizontalPadding = 0.dp,
                        trackInset = 4.dp,
                        accentColor = activeTrackColor,
                        modifier = Modifier.fillMaxWidth(),
                    ) { _ ->
                        WavyPlayerSlider(
                            value = currentDisplayPos.toFloat().coerceIn(0f, safeMax),
                            valueRange = 0f..safeMax,
                            onValueChange = { onSeekChange(it.toLong()) },
                            onValueChangeFinished = onSeekFinish,
                            enabled = duration > 0L,
                            isPlaying = isPlaying,
                            trackThickness = 4.dp,
                            wavelength = 32.dp,
                            amplitude = 3.5.dp,
                            thumbHeight = 24.dp,
                            colors = SliderDefaults.colors(
                                thumbColor = activeTrackColor,
                                activeTrackColor = activeTrackColor,
                                inactiveTrackColor = inactiveTrackColor,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("player_v3_wavy_slider"),
                        )
                    }
                }
            }

            Text(
                text = if (isLive) stringResource(R.string.live_badge) else makeTimeString(duration),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = adaptiveSecondary,
            )
        }

        // 2. Large Expressive Transport ButtonGroup: [ Prev ] [  Play/Pause  ] [ Next ]
        val prevInteraction = remember { MutableInteractionSource() }
        val playInteraction = remember { MutableInteractionSource() }
        val nextInteraction = remember { MutableInteractionSource() }
        ButtonGroup(
            overflowIndicator = { menuState ->
                androidx.compose.material3.ButtonGroupDefaults.OverflowIndicator(menuState = menuState)
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(transportHeight),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            customItem(
                buttonGroupContent = {
                    SquircleExpressiveButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                            onSkipPrevious()
                        },
                        enabled = canSkipPrevious,
                        containerColor = sideButtonContainerColor,
                        restCornerRadius = 26.dp,
                        pressedCornerRadius = 16.dp,
                        interactionSource = prevInteraction,
                        modifier = Modifier
                            .weight(1f)
                            .animateWidth(prevInteraction)
                            .fillMaxHeight()
                            .testTag("player_v3_prev_button"),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.skip_previous),
                            contentDescription = null,
                            tint = if (canSkipPrevious) sideButtonContentColor else sideButtonContentColor.copy(alpha = 0.38f),
                            modifier = Modifier.size(30.dp),
                        )
                    }
                },
                menuContent = {},
            )

            customItem(
                buttonGroupContent = {
                    SquircleExpressiveButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                            onPlayPauseToggle()
                        },
                        enabled = true,
                        containerColor = playButtonContainerColor,
                        restCornerRadius = 28.dp,
                        pressedCornerRadius = 18.dp,
                        interactionSource = playInteraction,
                        modifier = Modifier
                            .weight(1.32f)
                            .animateWidth(playInteraction)
                            .fillMaxHeight()
                            .testTag("player_v3_play_pause_button"),
                    ) {
                        Icon(
                            painter = painterResource(
                                when {
                                    playbackState == Player.STATE_ENDED -> R.drawable.replay
                                    isPlaying -> R.drawable.pause
                                    else -> R.drawable.play
                                }
                            ),
                            contentDescription = null,
                            tint = playButtonContentColor,
                            modifier = Modifier.size(34.dp),
                        )
                    }
                },
                menuContent = {},
            )

            customItem(
                buttonGroupContent = {
                    SquircleExpressiveButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                            onSkipNext()
                        },
                        enabled = canSkipNext,
                        containerColor = sideButtonContainerColor,
                        restCornerRadius = 26.dp,
                        pressedCornerRadius = 16.dp,
                        interactionSource = nextInteraction,
                        modifier = Modifier
                            .weight(1f)
                            .animateWidth(nextInteraction)
                            .fillMaxHeight()
                            .testTag("player_v3_next_button"),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.skip_next),
                            contentDescription = null,
                            tint = if (canSkipNext) sideButtonContentColor else sideButtonContentColor.copy(alpha = 0.38f),
                            modifier = Modifier.size(30.dp),
                        )
                    }
                },
                menuContent = {},
            )
        }

        // 3. Capsule-in-Capsule Expressive Volume Bar with right-edge mute toggle
        PlayerV3CapsuleVolumeBar(
            playerVolume = playerVolume,
            isMuted = isMuted,
            isDefaultStyle = isDefaultStyle,
            isDarkTheme = isDarkTheme,
            barHeight = volumeHeight,
            onVolumeChange = onVolumeChange,
            onToggleMute = onToggleMute,
        )

        // 4. Bottom Endpoint Pills: [ Speaker • Output Device ]   [ ≡ Queue ]
        val castName = ecosystemStatus.activeCastDeviceName?.takeIf { it.isNotBlank() }
        val localOutputName = ecosystemStatus.activeOutputName?.takeIf { it.isNotBlank() }
        val outputLabel = when {
            ecosystemStatus.isCasting && castName != null -> castName
            localOutputName != null -> localOutputName
            else -> stringResource(R.string.this_device)
        }
        val outputIcon = when {
            ecosystemStatus.isCasting -> Icons.Rounded.CastConnected
            ecosystemStatus.activeOutputKind == AudioOutputKind.BLUETOOTH -> Icons.Rounded.BluetoothAudio
            ecosystemStatus.activeOutputKind == AudioOutputKind.WIRED -> Icons.Rounded.Headphones
            ecosystemStatus.activeOutputKind == AudioOutputKind.USB -> Icons.Rounded.Usb
            ecosystemStatus.activeOutputKind == AudioOutputKind.HDMI -> Icons.Rounded.Tv
            ecosystemStatus.activeOutputKind == AudioOutputKind.SPEAKER -> Icons.Rounded.Smartphone
            else -> Icons.Rounded.Speaker
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                    onOpenDeviceOutput()
                },
                shape = RoundedCornerShape(14.dp),
                color = footerChipContainerColor,
                modifier = Modifier
                    .widthIn(max = 220.dp)
                    .testTag("player_v3_output_pill"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = outputIcon,
                        contentDescription = stringResource(R.string.output_devices),
                        tint = footerChipContentColor,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = outputLabel,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Medium,
                        color = footerChipContentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Surface(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                    onOpenQueue()
                },
                shape = RoundedCornerShape(14.dp),
                color = footerChipContainerColor,
                modifier = Modifier.testTag("player_v3_queue_pill"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                        contentDescription = stringResource(R.string.queue),
                        tint = footerChipContentColor,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = stringResource(R.string.queue),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Medium,
                        color = footerChipContentColor,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun SquircleExpressiveButton(
    onClick: () -> Unit,
    enabled: Boolean,
    containerColor: Color,
    restCornerRadius: Dp,
    pressedCornerRadius: Dp,
    modifier: Modifier = Modifier,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    content: @Composable BoxScope.() -> Unit,
) {
    val isPressed by interactionSource.collectIsPressedAsState()

    val cornerRadius by animateDpAsState(
        targetValue = if (isPressed && enabled) pressedCornerRadius else restCornerRadius,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "squircleCorner",
    )

    val shape = RoundedCornerShape(cornerRadius)

    Box(
        modifier = modifier
            .clip(shape)
            .background(containerColor, shape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
        content = content,
    )
}

@Composable
private fun PlayerV3CapsuleVolumeBar(
    playerVolume: Float,
    isMuted: Boolean,
    isDefaultStyle: Boolean,
    isDarkTheme: Boolean,
    barHeight: Dp,
    onVolumeChange: (Float) -> Unit,
    onToggleMute: () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val effectiveVolume = if (isMuted) 0f else playerVolume.coerceIn(0f, 1f)
    var scrubbedVolume by remember { mutableStateOf<Float?>(null) }
    var isDragging by remember { mutableStateOf(false) }
    var isTapPressing by remember { mutableStateOf(false) }
    var lastHapticStep by remember { mutableIntStateOf(-1) }
    var lastHapticAtEdge by remember { mutableStateOf<Boolean?>(null) }
    var iconBounceTrigger by remember { mutableIntStateOf(0) }

    val muteInteractionSource = remember { MutableInteractionSource() }
    val isMutePressed by muteInteractionSource.collectIsPressedAsState()
    val isInteracting = isDragging || isTapPressing || isMutePressed

    val targetFill = (scrubbedVolume ?: effectiveVolume).coerceIn(0f, 1f)
    val springFill by animateFloatAsState(
        targetValue = targetFill,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "v3VolumeFill",
    )
    val visualFill = scrubbedVolume ?: springFill

    val outerCorner by animateDpAsState(
        targetValue = if (isInteracting) 16.dp else barHeight / 2f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "v3VolumeCorner",
    )
    val innerCorner = (outerCorner - 4.dp).coerceAtLeast(12.dp)
    val innerShape = RoundedCornerShape(innerCorner)
    val barScale by animateFloatAsState(
        targetValue = if (isInteracting) 0.985f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "v3VolumeScale",
    )

    var iconExpanded by remember { mutableStateOf(false) }
    LaunchedEffect(iconBounceTrigger) {
        if (iconBounceTrigger > 0) {
            iconExpanded = true
            delay(110)
            iconExpanded = false
        }
    }
    val iconScale by animateFloatAsState(
        targetValue = when {
            isMutePressed -> 0.86f
            iconExpanded -> 1.16f
            else -> 1f
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "v3VolumeIconScale",
    )

    val isVisualMuted = (scrubbedVolume == null && isMuted) || visualFill <= 0.001f

    val trackContainerColor = if (isDefaultStyle) {
        if (isDarkTheme) MaterialTheme.colorScheme.surfaceContainerHighest else MaterialTheme.colorScheme.surfaceContainerHigh
    } else {
        Color.White.copy(alpha = 0.16f)
    }
    val trackBorderColor = if (isDefaultStyle) {
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
    } else {
        Color.White.copy(alpha = 0.24f)
    }
    val innerFillColor = if (isDefaultStyle) {
        if (isMuted && scrubbedVolume == null) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
        } else {
            MaterialTheme.colorScheme.primary
        }
    } else {
        if (isMuted && scrubbedVolume == null) {
            Color.White.copy(alpha = 0.35f)
        } else {
            Color.White
        }
    }

    val iconTintTarget = when {
        visualFill >= 0.85f && !(isMuted && scrubbedVolume == null) -> {
            if (isDefaultStyle) MaterialTheme.colorScheme.onPrimary else Color(0xFF141414)
        }
        isDefaultStyle -> MaterialTheme.colorScheme.onSurfaceVariant
        else -> Color.White
    }
    val iconTint by animateColorAsState(
        targetValue = iconTintTarget,
        animationSpec = tween(durationMillis = 160),
        label = "v3VolumeIconTint",
    )

    val speakerIcon = when {
        isVisualMuted -> Icons.AutoMirrored.Rounded.VolumeOff
        visualFill < 0.5f -> Icons.AutoMirrored.Rounded.VolumeDown
        else -> Icons.AutoMirrored.Rounded.VolumeUp
    }

    val outerShape = RoundedCornerShape(outerCorner)

    fun triggerDragHaptics(newVol: Float) {
        val step = (newVol * 20f).roundToInt()
        val atEdge = newVol <= 0.01f || newVol >= 0.99f
        if (atEdge && lastHapticAtEdge != true) {
            haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
        } else if (step != lastHapticStep) {
            haptic.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
        }
        lastHapticStep = step
        lastHapticAtEdge = atEdge
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .height(barHeight)
            .scale(barScale)
            .clip(outerShape)
            .background(trackContainerColor, outerShape)
            .border(width = 1.dp, color = trackBorderColor, shape = outerShape)
            .semantics {
                progressBarRangeInfo = ProgressBarRangeInfo(
                    current = visualFill,
                    range = 0f..1f,
                )
            }
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        isTapPressing = true
                        tryAwaitRelease()
                        isTapPressing = false
                    },
                    onTap = { offset ->
                        val width = size.width.toFloat().coerceAtLeast(1f)
                        val newVol = (offset.x / width).coerceIn(0f, 1f)
                        scrubbedVolume = null
                        haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                        if (newVol <= 0.01f || newVol >= 0.99f) {
                            iconBounceTrigger++
                        }
                        onVolumeChange(newVol)
                    },
                )
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { startOffset ->
                        isDragging = true
                        lastHapticStep = -1
                        lastHapticAtEdge = null
                        val width = size.width.toFloat().coerceAtLeast(1f)
                        val newVol = (startOffset.x / width).coerceIn(0f, 1f)
                        scrubbedVolume = newVol
                        triggerDragHaptics(newVol)
                        onVolumeChange(newVol)
                    },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        val width = size.width.toFloat().coerceAtLeast(1f)
                        val newVol = (change.position.x / width).coerceIn(0f, 1f)
                        scrubbedVolume = newVol
                        triggerDragHaptics(newVol)
                        onVolumeChange(newVol)
                    },
                    onDragEnd = {
                        isDragging = false
                        scrubbedVolume = null
                    },
                    onDragCancel = {
                        isDragging = false
                        scrubbedVolume = null
                    },
                )
            }
            .testTag("player_v3_volume_bar"),
        contentAlignment = Alignment.CenterStart,
    ) {
        // Concentric clipped inner fill capsule (zero overflow or flat clipping at low volume)
        val innerTrackPath = remember { Path() }
        Canvas(modifier = Modifier.fillMaxSize()) {
            val insetPx = 4.dp.toPx()
            val innerW = (size.width - insetPx * 2f).coerceAtLeast(0f)
            val innerH = (size.height - insetPx * 2f).coerceAtLeast(0f)
            if (innerW <= 0f || innerH <= 0f) return@Canvas
            val maxRadius = innerH / 2f
            val innerR = innerCorner.toPx().coerceIn(0f, maxRadius)

            innerTrackPath.reset()
            innerTrackPath.addRoundRect(
                RoundRect(
                    left = insetPx,
                    top = insetPx,
                    right = insetPx + innerW,
                    bottom = insetPx + innerH,
                    cornerRadius = CornerRadius(innerR, innerR),
                )
            )

            if (visualFill > 0.001f) {
                clipPath(innerTrackPath) {
                    val fillW = (innerW * visualFill).coerceIn(0f, innerW)
                    val drawLeft = insetPx + (fillW - innerH).coerceAtMost(0f)
                    val drawRight = insetPx + fillW
                    val drawWidth = (drawRight - drawLeft).coerceAtLeast(0f)
                    drawRoundRect(
                        color = innerFillColor,
                        topLeft = Offset(drawLeft, insetPx),
                        size = Size(drawWidth, innerH),
                        cornerRadius = CornerRadius(innerR, innerR),
                    )
                }
            }
        }

        // Right-edge mute/unmute icon button
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 2.dp)
                .size(48.dp)
                .clip(CircleShape)
                .clickable(
                    interactionSource = muteInteractionSource,
                    indication = null,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                        iconBounceTrigger++
                        onToggleMute()
                    },
                )
                .testTag("player_v3_mute_button"),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = speakerIcon,
                contentDescription = stringResource(
                    if (isVisualMuted) R.string.unmute else R.string.mute
                ),
                tint = iconTint,
                modifier = Modifier
                    .size(22.dp)
                    .scale(iconScale),
            )
        }
    }
}