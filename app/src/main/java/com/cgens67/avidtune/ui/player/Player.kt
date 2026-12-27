@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.cgens67.avidtune.ui.player

import android.app.Activity
import android.content.Context
import android.content.res.Configuration
import android.graphics.drawable.BitmapDrawable
import android.text.format.Formatter
import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import com.cgens67.avidtune.rememberAppSystemBarsInsets
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import androidx.core.view.WindowCompat
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.Player.STATE_ENDED
import androidx.media3.common.Player.STATE_READY
import androidx.navigation.NavController
import androidx.palette.graphics.Palette
import coil.compose.AsyncImage
import coil.compose.SubcomposeAsyncImage
import coil.imageLoader
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.cgens67.avidtune.LocalDatabase
import com.cgens67.avidtune.LocalDownloadUtil
import com.cgens67.avidtune.LocalPlayerConnection
import com.cgens67.avidtune.R
import com.cgens67.avidtune.constants.CoverResolution
import com.cgens67.avidtune.constants.CoverResolutionKey
import com.cgens67.avidtune.constants.DarkModeKey
import com.cgens67.avidtune.constants.DisableBlurKey
import com.cgens67.avidtune.constants.EnableAnimatedArtworkKey
import com.cgens67.avidtune.constants.MinimalPlayerDesignKey
import com.cgens67.avidtune.constants.PlayerBackgroundStyle
import com.cgens67.avidtune.constants.PlayerBackgroundStyleKey
import com.cgens67.avidtune.constants.PlayerButtonsStyle
import com.cgens67.avidtune.constants.PlayerButtonsStyleKey
import com.cgens67.avidtune.constants.PlayerHorizontalPadding
import com.cgens67.avidtune.constants.PlayerTextAlignmentKey
import com.cgens67.avidtune.constants.PlayerVersion
import com.cgens67.avidtune.constants.PlayerVersionKey
import com.cgens67.avidtune.constants.PureBlackKey
import com.cgens67.avidtune.constants.QueuePeekHeight
import com.cgens67.avidtune.constants.SliderStyle
import com.cgens67.avidtune.constants.SliderStyleKey
import com.cgens67.avidtune.constants.SwipeThumbnailKey
import com.cgens67.avidtune.constants.ThumbnailCornerRadius
import com.cgens67.avidtune.extensions.currentMetadata
import com.cgens67.avidtune.extensions.metadata
import com.cgens67.avidtune.models.MediaMetadata
import com.cgens67.avidtune.playback.PlayerConnection
import com.cgens67.avidtune.ui.component.AnimatedArtworkVideo
import com.cgens67.avidtune.ui.component.AppConfig
import com.cgens67.avidtune.ui.component.BottomSheet
import com.cgens67.avidtune.ui.component.BottomSheetState
import com.cgens67.avidtune.ui.component.LiveStatusBadge
import com.cgens67.avidtune.ui.component.LocalMenuState
import com.cgens67.avidtune.ui.component.PlayerSliderTrack
import com.cgens67.avidtune.ui.component.SlimPlayerSlider
import com.cgens67.avidtune.ui.component.AbLoopSliderContainer
import com.cgens67.avidtune.ui.component.SponsorBlockOverlay
import com.cgens67.avidtune.ui.component.WavyPlayerSlider
import com.cgens67.avidtune.ui.component.rememberAnimatedArtworkUrl
import com.cgens67.avidtune.ui.component.rememberBottomSheetState
import com.cgens67.avidtune.ui.menu.MediaInfoBottomSheet
import com.cgens67.avidtune.ui.menu.PlayerMenu
import com.cgens67.avidtune.ui.screens.settings.DarkMode
import com.cgens67.avidtune.ui.screens.settings.PlayerTextAlignment
import com.cgens67.avidtune.ui.theme.PlayerColorExtractor
import com.cgens67.avidtune.ui.utils.resize
import com.cgens67.avidtune.utils.ShareUtils
import com.cgens67.avidtune.utils.makeTimeString
import com.cgens67.avidtune.utils.rememberEnumPreference
import com.cgens67.avidtune.utils.rememberPreference
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

val LocalIsFullscreenVideoActive = compositionLocalOf { false }

private fun smootherStep(t: Float): Float {
    val x = t.coerceIn(0f, 1f)
    return x * x * x * (x * (x * 6f - 15f) + 10f)
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class, androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun BottomSheetPlayer(
    state: BottomSheetState,
    navController: NavController,
    onOpenFullscreenLyrics: () -> Unit,
    onOpenFullscreenVideo: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val database = LocalDatabase.current
    val menuState = LocalMenuState.current
    val view = LocalView.current
    val coroutineScope = rememberCoroutineScope()

    val clipboardManager = LocalClipboardManager.current
    val playerConnection = LocalPlayerConnection.current ?: return
    val isFullscreenVideoActive = LocalIsFullscreenVideoActive.current

    val currentSkipSegments by playerConnection.currentSkipSegments.collectAsState()
    val sponsorBlockEnabled by playerConnection.sponsorBlockEnabled.collectAsState()

    val playerTextAlignment by rememberEnumPreference(
        PlayerTextAlignmentKey,
        PlayerTextAlignment.SIDED
    )
    val isPlayerTextCentered = playerTextAlignment == PlayerTextAlignment.CENTER

    val minimalPlayerDesign by rememberPreference(MinimalPlayerDesignKey, false)
    val disableBlur by rememberPreference(DisableBlurKey, false)

    val (playerVersion) = rememberEnumPreference(
        PlayerVersionKey,
        defaultValue = PlayerVersion.V2
    )

    val playerBackground by rememberEnumPreference(
        key = PlayerBackgroundStyleKey,
        defaultValue = PlayerBackgroundStyle.DEFAULT
    )

    val isSystemInDarkTheme = isSystemInDarkTheme()
    val darkTheme by rememberEnumPreference(DarkModeKey, defaultValue = DarkMode.AUTO)
    val pureBlack by rememberPreference(PureBlackKey, defaultValue = false)
    val useDarkTheme = remember(darkTheme, isSystemInDarkTheme) {
        if (darkTheme == DarkMode.AUTO) isSystemInDarkTheme else darkTheme == DarkMode.ON
    }

    val useBlackBackground =
        remember(isSystemInDarkTheme, darkTheme, pureBlack) {
            val isDark = if (darkTheme == DarkMode.AUTO) isSystemInDarkTheme else darkTheme == DarkMode.ON
            isDark && pureBlack
        }

    val bottomSheetBackgroundColor = when (playerBackground) {
        PlayerBackgroundStyle.LIVE_MESH, PlayerBackgroundStyle.BLUR, PlayerBackgroundStyle.GRADIENT, PlayerBackgroundStyle.APPLE_MUSIC, PlayerBackgroundStyle.IMMERSIVE_ARTWORK ->
            if (useDarkTheme) MaterialTheme.colorScheme.surfaceContainer else Color(0xFF424242)
        else ->
            if (useBlackBackground) Color.Black
            else MaterialTheme.colorScheme.surfaceContainer
    }

    val playbackState by playerConnection.playbackState.collectAsState()
    val isPlaying by playerConnection.isPlaying.collectAsState()
    val isLivePlayback by playerConnection.isLivePlayback.collectAsState()
    val isLiveDvrSeekable by playerConnection.isLiveDvrSeekable.collectAsState()
    val mediaMetadata by playerConnection.mediaMetadata.collectAsState()
    val currentSong by playerConnection.currentSong.collectAsState(initial = null)
    val currentSongLiked = currentSong?.song?.liked == true
    val repeatMode by playerConnection.repeatMode.collectAsState()

    val canSkipPrevious by playerConnection.canSkipPrevious.collectAsState()
    val canSkipNext by playerConnection.canSkipNext.collectAsState()

    val sliderStyle by rememberEnumPreference(SliderStyleKey, SliderStyle.DEFAULT)

    var position by rememberSaveable(playbackState, mediaMetadata?.id) {
        mutableLongStateOf(playerConnection.player.currentPosition.coerceAtLeast(0L))
    }
    var duration by rememberSaveable(playbackState, mediaMetadata?.id) {
        val raw = playerConnection.player.duration
        mutableLongStateOf(if (raw == C.TIME_UNSET || raw < 0L) 0L else raw)
    }
    var sliderPosition by remember {
        mutableStateOf<Long?>(null)
    }

    val currentThumbUrl = mediaMetadata?.thumbnailUrl
    var gradientColors by remember(currentThumbUrl) {
        mutableStateOf(
            if (currentThumbUrl != null) PlayerColorExtractor.gradientCache.get(currentThumbUrl) ?: emptyList()
            else emptyList()
        )
    }

    val playerButtonsStyle by rememberEnumPreference(
        key = PlayerButtonsStyleKey,
        defaultValue = PlayerButtonsStyle.DEFAULT
    )

    val fallbackTopColor = MaterialTheme.colorScheme.surfaceContainerHigh
    val fallbackBottomColor = MaterialTheme.colorScheme.surfaceContainer
    val fallbackColorArgb = fallbackTopColor.toArgb()

    LaunchedEffect(mediaMetadata, playerBackground, fallbackColorArgb) {
        if (useBlackBackground && playerBackground == PlayerBackgroundStyle.DEFAULT) {
            gradientColors = listOf(Color.Black, Color.Black)
            return@LaunchedEffect
        } else if (playerBackground == PlayerBackgroundStyle.GRADIENT || playerBackground == PlayerBackgroundStyle.APPLE_MUSIC || playerBackground == PlayerBackgroundStyle.IMMERSIVE_ARTWORK || playerBackground == PlayerBackgroundStyle.LIVE_MESH) {
            val thumbUrl = mediaMetadata?.thumbnailUrl
            if (thumbUrl == null) {
                gradientColors = listOf(fallbackTopColor, fallbackBottomColor)
                return@LaunchedEffect
            }
            val cached = PlayerColorExtractor.gradientCache.get(thumbUrl)
            if (cached != null && cached.isNotEmpty()) {
                gradientColors = cached
                return@LaunchedEffect
            }

            withContext(Dispatchers.IO) {
                val result = runCatching {
                    context.imageLoader
                        .execute(
                            ImageRequest
                                .Builder(context)
                                .data(thumbUrl)
                                .size(192, 192)
                                .allowHardware(false)
                                .build(),
                        ).drawable as? BitmapDrawable
                }.getOrNull()

                val bitmap = result?.bitmap
                if (bitmap != null) {
                    val palette = Palette.from(bitmap)
                        .maximumColorCount(24)
                        .resizeBitmapArea(120 * 120)
                        .generate()

                    val extractedColors = PlayerColorExtractor.extractGradientColors(
                        palette = palette,
                        fallbackColor = fallbackColorArgb
                    )

                    PlayerColorExtractor.gradientCache.put(thumbUrl, extractedColors)

                    withContext(Dispatchers.Main) {
                        gradientColors = extractedColors
                    }
                } else {
                    withContext(Dispatchers.Main) {
                        gradientColors = listOf(fallbackTopColor, fallbackBottomColor)
                    }
                }
            }
        } else {
            gradientColors = emptyList()
        }
    }

    val isOverHalfExpanded by remember {
        derivedStateOf { state.progress > 0.5f }
    }

    LaunchedEffect(isOverHalfExpanded, playerBackground, useDarkTheme) {
        val window = (context as? Activity)?.window
        if (window != null) {
            val insetsController = WindowCompat.getInsetsController(window, view)
            if (isOverHalfExpanded && playerBackground != PlayerBackgroundStyle.DEFAULT) {
                insetsController.isAppearanceLightStatusBars = false
            } else {
                insetsController.isAppearanceLightStatusBars = !useDarkTheme
            }
        }
    }

    val isCustomBackground = playerBackground != PlayerBackgroundStyle.DEFAULT

    val queueOnBgColor = when (playerBackground) {
        PlayerBackgroundStyle.DEFAULT -> MaterialTheme.colorScheme.secondary
        else -> if (useDarkTheme) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onPrimary
    }

    val TextBackgroundColor = when (playerBackground) {
        PlayerBackgroundStyle.DEFAULT -> MaterialTheme.colorScheme.onBackground
        else -> Color.White
    }

    val secondaryTextBackgroundColor = when (playerBackground) {
        PlayerBackgroundStyle.DEFAULT -> if (useDarkTheme) Color.White.copy(alpha = 0.65f) else MaterialTheme.colorScheme.onSurfaceVariant
        else -> Color.White.copy(alpha = 0.65f)
    }

    val icBackgroundColor = when (playerBackground) {
        PlayerBackgroundStyle.DEFAULT -> MaterialTheme.colorScheme.surface
        else -> Color.Black
    }

    val (textButtonColor, iconButtonColor) = when (playerButtonsStyle) {
        PlayerButtonsStyle.DEFAULT -> {
            if (playerBackground == PlayerBackgroundStyle.LIVE_MESH) {
                Pair(Color.White.copy(alpha = 0.2f), Color.White)
            } else {
                Pair(TextBackgroundColor, icBackgroundColor)
            }
        }
        PlayerButtonsStyle.PRIMARY -> Pair(
            MaterialTheme.colorScheme.primary,
            MaterialTheme.colorScheme.onPrimary
        )
        PlayerButtonsStyle.TERTIARY -> Pair(
            MaterialTheme.colorScheme.tertiary,
            MaterialTheme.colorScheme.onTertiary
        )
    }

    var showDetailsDialog by rememberSaveable {
        mutableStateOf(false)
    }
    var showVideoQualitySheet by rememberSaveable {
        mutableStateOf(false)
    }

    val currentFormat by playerConnection.currentFormat.collectAsState(initial = null)

    if (showDetailsDialog) {
        mediaMetadata?.id?.let { mediaId ->
            MediaInfoBottomSheet(
                videoId = mediaId,
                onDismiss = { showDetailsDialog = false },
            )
        } ?: run { showDetailsDialog = false }
    }

    val appSystemBarsInsets = rememberAppSystemBarsInsets()
    val queueSheetState = rememberBottomSheetState(
        dismissedBound = QueuePeekHeight + appSystemBarsInsets.asPaddingValues().calculateBottomPadding(),
        expandedBound = state.expandedBound,
    )

    LaunchedEffect(playbackState, isPlaying, isFullscreenVideoActive, state.isExpanded, playerVersion) {
        if (playbackState == STATE_READY) {
            position = playerConnection.player.currentPosition
            duration = playerConnection.player.duration
            val shouldPoll = !isFullscreenVideoActive && (playerVersion == PlayerVersion.V1 || !state.isExpanded)
            if (isPlaying && shouldPoll) {
                while (isActive) {
                    delay(250L)
                    position = playerConnection.player.currentPosition
                    duration = playerConnection.player.duration
                }
            }
        }
    }

    val isLoading = playbackState == Player.STATE_BUFFERING

    if (playerVersion == PlayerVersion.V2) {
        BottomSheet(
            state = state,
            modifier = modifier,
            slidingBackground = playerBackground == PlayerBackgroundStyle.APPLE_MUSIC || playerBackground == PlayerBackgroundStyle.IMMERSIVE_ARTWORK,
            background = {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(bottomSheetBackgroundColor)
                ) {
                    if (isCustomBackground) {
                        PlayerBackground(
                            playerBackground = playerBackground,
                            mediaMetadata = mediaMetadata,
                            gradientColors = gradientColors,
                            disableBlur = disableBlur,
                            isPlaying = isPlaying,
                            isSheetVisibleProvider = { !state.isCollapsed && !isFullscreenVideoActive },
                        )
                        if (playerBackground != PlayerBackgroundStyle.APPLE_MUSIC && playerBackground != PlayerBackgroundStyle.IMMERSIVE_ARTWORK) {
                            val scrimAlpha = if (playerBackground == PlayerBackgroundStyle.GRADIENT) {
                                if (useDarkTheme) 0.18f else 0.25f
                            } else {
                                if (useDarkTheme) 0.3f else 0.45f
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.Black.copy(alpha = scrimAlpha))
                            )
                        }
                    }
                }
            },
            onDismiss = {
                coroutineScope.launch {
                    val player = playerConnection.player
                    val currentVol = player.volume
                    val steps = 10
                    val delayMs = 25L
                    for (i in steps downTo 1) {
                        player.volume = currentVol * (i / steps.toFloat())
                        delay(delayMs)
                    }
                    player.pause()
                    player.stop()
                    player.clearMediaItems()
                    player.volume = currentVol
                }
            },
            collapsedContent = {
                MiniPlayer(
                    position = position,
                    duration = duration,
                )
            },
        ) {
            PlayerV2(
                state = state,
                navController = navController,
                onOpenFullscreenVideo = onOpenFullscreenVideo,
                onOpenVideoQuality = { showVideoQualitySheet = true },
                modifier = Modifier.fillMaxSize()
            )
        }
        if (showVideoQualitySheet) {
            VideoQualitySheet(onDismiss = { showVideoQualitySheet = false })
        }
        return
    }

    if (playerVersion == PlayerVersion.V3) {
        BottomSheet(
            state = state,
            modifier = modifier,
            slidingBackground = playerBackground == PlayerBackgroundStyle.APPLE_MUSIC || playerBackground == PlayerBackgroundStyle.IMMERSIVE_ARTWORK,
            background = {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(bottomSheetBackgroundColor)
                ) {
                    if (isCustomBackground) {
                        PlayerBackground(
                            playerBackground = playerBackground,
                            mediaMetadata = mediaMetadata,
                            gradientColors = gradientColors,
                            disableBlur = disableBlur,
                            isPlaying = isPlaying,
                            isSheetVisibleProvider = { !state.isCollapsed && !isFullscreenVideoActive },
                        )
                        if (playerBackground != PlayerBackgroundStyle.APPLE_MUSIC && playerBackground != PlayerBackgroundStyle.IMMERSIVE_ARTWORK) {
                            val scrimAlpha = if (playerBackground == PlayerBackgroundStyle.GRADIENT) {
                                if (useDarkTheme) 0.18f else 0.25f
                            } else {
                                if (useDarkTheme) 0.3f else 0.45f
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.Black.copy(alpha = scrimAlpha))
                            )
                        }
                    }
                }
            },
            onDismiss = {
                coroutineScope.launch {
                    val player = playerConnection.player
                    val currentVol = player.volume
                    val steps = 10
                    val delayMs = 25L
                    for (i in steps downTo 1) {
                        player.volume = currentVol * (i / steps.toFloat())
                        delay(delayMs)
                    }
                    player.pause()
                    player.stop()
                    player.clearMediaItems()
                    player.volume = currentVol
                }
            },
            collapsedContent = {
                MiniPlayer(
                    position = position,
                    duration = duration,
                )
            },
        ) {
            PlayerV3(
                state = state,
                navController = navController,
                onOpenFullscreenLyrics = onOpenFullscreenLyrics,
                onOpenFullscreenVideo = onOpenFullscreenVideo,
                onOpenVideoQuality = { showVideoQualitySheet = true },
                modifier = Modifier.fillMaxSize()
            )
        }
        if (showVideoQualitySheet) {
            VideoQualitySheet(onDismiss = { showVideoQualitySheet = false })
        }
        return
    }

    if (playerVersion == PlayerVersion.V4) {
        BottomSheet(
            state = state,
            modifier = modifier,
            slidingBackground = playerBackground == PlayerBackgroundStyle.APPLE_MUSIC || playerBackground == PlayerBackgroundStyle.IMMERSIVE_ARTWORK,
            background = {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(bottomSheetBackgroundColor)
                ) {
                    if (isCustomBackground) {
                        PlayerBackground(
                            playerBackground = playerBackground,
                            mediaMetadata = mediaMetadata,
                            gradientColors = gradientColors,
                            disableBlur = disableBlur,
                            isPlaying = isPlaying,
                            isSheetVisibleProvider = { !state.isCollapsed && !isFullscreenVideoActive },
                        )
                        if (playerBackground != PlayerBackgroundStyle.APPLE_MUSIC && playerBackground != PlayerBackgroundStyle.IMMERSIVE_ARTWORK) {
                            val scrimAlpha = if (playerBackground == PlayerBackgroundStyle.GRADIENT) {
                                if (useDarkTheme) 0.18f else 0.25f
                            } else {
                                if (useDarkTheme) 0.3f else 0.45f
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.Black.copy(alpha = scrimAlpha))
                            )
                        }
                    }
                }
            },
            onDismiss = {
                coroutineScope.launch {
                    val player = playerConnection.player
                    val currentVol = player.volume
                    val steps = 10
                    val delayMs = 25L
                    for (i in steps downTo 1) {
                        player.volume = currentVol * (i / steps.toFloat())
                        delay(delayMs)
                    }
                    player.pause()
                    player.stop()
                    player.clearMediaItems()
                    player.volume = currentVol
                }
            },
            collapsedContent = {
                MiniPlayer(
                    position = position,
                    duration = duration,
                )
            },
        ) {
            PlayerV4(
                state = state,
                navController = navController,
                gradientColors = gradientColors,
                onOpenFullscreenVideo = onOpenFullscreenVideo,
                onOpenVideoQuality = { showVideoQualitySheet = true },
                modifier = Modifier.fillMaxSize(),
            )
        }
        if (showVideoQualitySheet) {
            VideoQualitySheet(onDismiss = { showVideoQualitySheet = false })
        }
        return
    }

    val rawV1Metadata = mediaMetadata ?: playerConnection.player.currentMediaItem?.metadata ?: playerConnection.player.currentMetadata
    val resolvedV1Metadata = rememberResolvedPlayerMetadata(
        rawMediaMetadata = rawV1Metadata,
        currentSong = currentSong
    )

    BottomSheet(
        state = state,
        modifier = modifier,
        slidingBackground = playerBackground == PlayerBackgroundStyle.APPLE_MUSIC || playerBackground == PlayerBackgroundStyle.IMMERSIVE_ARTWORK,
        background = {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(bottomSheetBackgroundColor)
            ) {
                if (isCustomBackground) {
                    PlayerBackground(
                        playerBackground = playerBackground,
                        mediaMetadata = mediaMetadata,
                        gradientColors = gradientColors,
                        disableBlur = disableBlur,
                        isPlaying = isPlaying,
                        isSheetVisibleProvider = { !state.isCollapsed && !isFullscreenVideoActive },
                    )
                    if (playerBackground != PlayerBackgroundStyle.APPLE_MUSIC && playerBackground != PlayerBackgroundStyle.IMMERSIVE_ARTWORK) {
                        val scrimAlpha = if (playerBackground == PlayerBackgroundStyle.GRADIENT) {
                            if (useDarkTheme) 0.18f else 0.25f
                        } else {
                            if (useDarkTheme) 0.3f else 0.45f
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = scrimAlpha))
                        )
                    }
                }
            }
        },
        onDismiss = {
            coroutineScope.launch {
                val player = playerConnection.player
                val currentVol = player.volume
                val steps = 10
                val delayMs = 25L
                for (i in steps downTo 1) {
                    player.volume = currentVol * (i / steps.toFloat())
                    delay(delayMs)
                }
                player.pause()
                player.stop()
                player.clearMediaItems()
                player.volume = currentVol
            }
        },
        collapsedContent = {
            MiniPlayer(
                position = position,
                duration = duration,
            )
        },
    ) {
        when (LocalConfiguration.current.orientation) {
            Configuration.ORIENTATION_LANDSCAPE -> {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(appSystemBarsInsets.only(WindowInsetsSides.Horizontal))
                        .padding(bottom = queueSheetState.collapsedBound)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(0.9f)
                            .fillMaxHeight(),
                    ) {
                        val screenHeight = LocalConfiguration.current.screenHeightDp
                        val thumbnailSize = (screenHeight * 0.75).dp

                        PlayerV1Artwork(
                            onOpenFullscreenLyrics = onOpenFullscreenLyrics,
                            modifier = Modifier.fillMaxSize(),
                            isPlayerExpanded = state.isExpanded,
                            isLandscape = true,
                            onOpenFullscreenVideo = onOpenFullscreenVideo,
                            onOpenVideoQuality = { showVideoQualitySheet = true }
                        )
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .weight(1.1f)
                            .fillMaxHeight()
                            .padding(end = 24.dp)
                            .windowInsetsPadding(appSystemBarsInsets.only(WindowInsetsSides.Top)),
                    ) {
                        (resolvedV1Metadata ?: mediaMetadata)?.let { currentMetadata ->
                            val queueTitle by playerConnection.queueTitle.collectAsState()
                            val originLabel = remember(queueTitle, currentMetadata.album?.title) {
                                queueTitle?.takeIf { it.isNotBlank() }
                                    ?: currentMetadata.album?.title?.takeIf { it.isNotBlank() }
                            }
                            if (!originLabel.isNullOrBlank()) {
                                PlayingFromOriginCaption(
                                    originLabel = originLabel,
                                    playerBackground = playerBackground,
                                    isDarkTheme = useDarkTheme,
                                    textAlign = if (isPlayerTextCentered) TextAlign.Center else TextAlign.Start,
                                    onClick = {
                                        navigateFromOriginCaption(
                                            metadata = currentMetadata,
                                            queueTitle = queueTitle,
                                            state = state,
                                            navController = navController,
                                            onOpenQueue = {
                                                coroutineScope.launch {
                                                    queueSheetState.expandSoft()
                                                }
                                            }
                                        )
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = PlayerHorizontalPadding),
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                            }
                            if (isPlayerTextCentered) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = PlayerHorizontalPadding),
                                ) {
                                    PlayerTitleSection(
                                        mediaMetadata = currentMetadata,
                                        textBackgroundColor = TextBackgroundColor,
                                        secondaryTextColor = secondaryTextBackgroundColor,
                                        navController = navController,
                                        state = state,
                                        isCentered = true,
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    if (minimalPlayerDesign) {
                                        PlayerTopActionsV3(
                                            mediaMetadata = currentMetadata,
                                            textBackgroundColor = TextBackgroundColor,
                                            currentSongLiked = currentSongLiked,
                                            context = context,
                                            playerConnection = playerConnection,
                                            onMoreOptions = {
                                                menuState.show {
                                                    PlayerMenu(
                                                        mediaMetadata = currentMetadata,
                                                        navController = navController,
                                                        playerBottomSheetState = state,
                                                        onShowDetailsDialog = { showDetailsDialog = true },
                                                        onDismiss = menuState::dismiss,
                                                    )
                                                }
                                            }
                                        )
                                    } else {
                                        PlayerTopActionsV4(
                                            mediaMetadata = currentMetadata,
                                            textBackgroundColor = TextBackgroundColor,
                                            currentSongLiked = currentSongLiked,
                                            onShare = {
                                                ShareUtils.shareSong(
                                                    context = context,
                                                    videoId = currentMetadata.id,
                                                    title = currentMetadata.title,
                                                    positionMs = if (isLivePlayback) 0L else position
                                                )
                                            },
                                            onToggleLike = { playerConnection.toggleLike() },
                                            onMoreOptions = {
                                                menuState.show {
                                                    PlayerMenu(
                                                        mediaMetadata = currentMetadata,
                                                        navController = navController,
                                                        playerBottomSheetState = state,
                                                        onShowDetailsDialog = { showDetailsDialog = true },
                                                        onDismiss = menuState::dismiss,
                                                    )
                                                }
                                            }
                                        )
                                    }
                                }
                            } else {
                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = PlayerHorizontalPadding),
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        PlayerTitleSection(
                                            mediaMetadata = currentMetadata,
                                            textBackgroundColor = TextBackgroundColor,
                                            secondaryTextColor = secondaryTextBackgroundColor,
                                            navController = navController,
                                            state = state,
                                            isCentered = false,
                                        )
                                    }

                                    Spacer(modifier = Modifier.width(12.dp))

                                    if (minimalPlayerDesign) {
                                        PlayerTopActionsV3(
                                            mediaMetadata = currentMetadata,
                                            textBackgroundColor = TextBackgroundColor,
                                            currentSongLiked = currentSongLiked,
                                            context = context,
                                            playerConnection = playerConnection,
                                            onMoreOptions = {
                                                menuState.show {
                                                    PlayerMenu(
                                                        mediaMetadata = currentMetadata,
                                                        navController = navController,
                                                        playerBottomSheetState = state,
                                                        onShowDetailsDialog = { showDetailsDialog = true },
                                                        onDismiss = menuState::dismiss,
                                                    )
                                                }
                                            }
                                        )
                                    } else {
                                        PlayerTopActionsV4(
                                            mediaMetadata = currentMetadata,
                                            textBackgroundColor = TextBackgroundColor,
                                            currentSongLiked = currentSongLiked,
                                            onShare = {
                                                ShareUtils.shareSong(
                                                    context = context,
                                                    videoId = currentMetadata.id,
                                                    title = currentMetadata.title,
                                                    positionMs = if (isLivePlayback) 0L else position
                                                )
                                            },
                                            onToggleLike = { playerConnection.toggleLike() },
                                            onMoreOptions = {
                                                menuState.show {
                                                    PlayerMenu(
                                                        mediaMetadata = currentMetadata,
                                                        navController = navController,
                                                        playerBottomSheetState = state,
                                                        onShowDetailsDialog = { showDetailsDialog = true },
                                                        onDismiss = menuState::dismiss,
                                                    )
                                                }
                                            }
                                        )
                                    }
                                }
                            }

                            Spacer(Modifier.height(16.dp))

                            PlayerSliderV4(
                                sliderStyle = sliderStyle,
                                sliderPosition = sliderPosition,
                                position = position,
                                duration = duration,
                                isPlaying = isPlaying,
                                textBackgroundColor = TextBackgroundColor,
                                onValueChange = { pos -> sliderPosition = pos },
                                onValueChangeFinished = {
                                    sliderPosition?.let { pos ->
                                        playerConnection.seekTo(pos)
                                        position = pos
                                    }
                                    sliderPosition = null
                                },
                                currentSkipSegments = currentSkipSegments,
                                sponsorBlockEnabled = sponsorBlockEnabled,
                                isLive = isLivePlayback,
                                isSeekable = !isLivePlayback || isLiveDvrSeekable,
                            )

                            Spacer(Modifier.height(4.dp))

                            PlayerTimeLabelV4(
                                sliderPosition = sliderPosition,
                                position = position,
                                duration = duration,
                                textBackgroundColor = TextBackgroundColor,
                                isLive = isLivePlayback,
                                isPlaying = isPlaying,
                                onSeekToLiveEdge = playerConnection::seekToLiveEdge,
                            )

                            Spacer(Modifier.height(12.dp))

                            if (minimalPlayerDesign) {
                                PlayerPlaybackControlsV3(
                                    playbackState = playbackState,
                                    isPlaying = isPlaying,
                                    isLoading = isLoading,
                                    repeatMode = repeatMode,
                                    canSkipPrevious = canSkipPrevious,
                                    canSkipNext = canSkipNext,
                                    textBackgroundColor = TextBackgroundColor,
                                    textButtonColor = textButtonColor,
                                    iconButtonColor = iconButtonColor,
                                    playerConnection = playerConnection,
                                    shuffleModeEnabled = playerConnection.player.shuffleModeEnabled
                                )
                            } else {
                                PlayerPlaybackControlsV4(
                                    playbackState = playbackState,
                                    isPlaying = isPlaying,
                                    isLoading = isLoading,
                                    repeatMode = repeatMode,
                                    canSkipPrevious = canSkipPrevious,
                                    canSkipNext = canSkipNext,
                                    textButtonColor = textButtonColor,
                                    iconButtonColor = iconButtonColor,
                                    textBackgroundColor = TextBackgroundColor,
                                    icBackgroundColor = icBackgroundColor,
                                    playerConnection = playerConnection,
                                    shuffleModeEnabled = playerConnection.player.shuffleModeEnabled
                                )
                            }
                        }
                    }
                }
            }

            else -> {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .windowInsetsPadding(appSystemBarsInsets.only(WindowInsetsSides.Horizontal))
                        .padding(bottom = queueSheetState.collapsedBound),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                    ) {
                        PlayerV1Artwork(
                            onOpenFullscreenLyrics = onOpenFullscreenLyrics,
                            isPlayerExpanded = state.isExpanded,
                            onOpenFullscreenVideo = onOpenFullscreenVideo,
                            onOpenVideoQuality = { showVideoQualitySheet = true },
                            modifier = Modifier
                                .fillMaxSize()
                                .nestedScroll(state.preUpPostDownNestedScrollConnection)
                        )
                    }

                    Spacer(Modifier.height(10.dp))

                    (resolvedV1Metadata ?: mediaMetadata)?.let { currentMetadata ->
                        if (isPlayerTextCentered) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp),
                            ) {
                                PlayerTitleSection(
                                    mediaMetadata = currentMetadata,
                                    textBackgroundColor = TextBackgroundColor,
                                    secondaryTextColor = secondaryTextBackgroundColor,
                                    navController = navController,
                                    state = state,
                                    isCentered = true,
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                if (minimalPlayerDesign) {
                                    PlayerTopActionsV3(
                                        mediaMetadata = currentMetadata,
                                        textBackgroundColor = TextBackgroundColor,
                                        currentSongLiked = currentSongLiked,
                                        context = context,
                                        playerConnection = playerConnection,
                                        onMoreOptions = {
                                            menuState.show {
                                                PlayerMenu(
                                                    mediaMetadata = currentMetadata,
                                                    navController = navController,
                                                    playerBottomSheetState = state,
                                                    onShowDetailsDialog = { showDetailsDialog = true },
                                                    onDismiss = menuState::dismiss,
                                                )
                                            }
                                        }
                                    )
                                } else {
                                    PlayerTopActionsV4(
                                        mediaMetadata = currentMetadata,
                                        textBackgroundColor = TextBackgroundColor,
                                        currentSongLiked = currentSongLiked,
                                        onShare = {
                                            ShareUtils.shareSong(
                                                context = context,
                                                videoId = currentMetadata.id,
                                                title = currentMetadata.title,
                                                positionMs = if (isLivePlayback) 0L else position
                                            )
                                        },
                                        onToggleLike = { playerConnection.toggleLike() },
                                        onMoreOptions = {
                                            menuState.show {
                                                PlayerMenu(
                                                    mediaMetadata = currentMetadata,
                                                    navController = navController,
                                                    playerBottomSheetState = state,
                                                    onShowDetailsDialog = { showDetailsDialog = true },
                                                    onDismiss = menuState::dismiss,
                                                )
                                            }
                                        }
                                    )
                                }
                            }
                        } else {
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp),
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    PlayerTitleSection(
                                        mediaMetadata = currentMetadata,
                                        textBackgroundColor = TextBackgroundColor,
                                        secondaryTextColor = secondaryTextBackgroundColor,
                                        navController = navController,
                                        state = state,
                                        isCentered = false,
                                    )
                                }

                                Spacer(modifier = Modifier.width(12.dp))

                                if (minimalPlayerDesign) {
                                    PlayerTopActionsV3(
                                        mediaMetadata = currentMetadata,
                                        textBackgroundColor = TextBackgroundColor,
                                        currentSongLiked = currentSongLiked,
                                        context = context,
                                        playerConnection = playerConnection,
                                        onMoreOptions = {
                                            menuState.show {
                                                PlayerMenu(
                                                    mediaMetadata = currentMetadata,
                                                    navController = navController,
                                                    playerBottomSheetState = state,
                                                    onShowDetailsDialog = { showDetailsDialog = true },
                                                    onDismiss = menuState::dismiss,
                                                )
                                            }
                                        }
                                    )
                                } else {
                                    PlayerTopActionsV4(
                                        mediaMetadata = currentMetadata,
                                        textBackgroundColor = TextBackgroundColor,
                                        currentSongLiked = currentSongLiked,
                                        onShare = {
                                            ShareUtils.shareSong(
                                                context = context,
                                                videoId = currentMetadata.id,
                                                title = currentMetadata.title,
                                                positionMs = if (isLivePlayback) 0L else position
                                            )
                                        },
                                        onToggleLike = { playerConnection.toggleLike() },
                                        onMoreOptions = {
                                            menuState.show {
                                                PlayerMenu(
                                                    mediaMetadata = currentMetadata,
                                                    navController = navController,
                                                    playerBottomSheetState = state,
                                                    onShowDetailsDialog = { showDetailsDialog = true },
                                                    onDismiss = menuState::dismiss,
                                                )
                                            }
                                        }
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(12.dp))

                        PlayerSliderV4(
                            sliderStyle = sliderStyle,
                            sliderPosition = sliderPosition,
                            position = position,
                            duration = duration,
                            isPlaying = isPlaying,
                            textBackgroundColor = TextBackgroundColor,
                            onValueChange = { pos -> sliderPosition = pos },
                            onValueChangeFinished = {
                                sliderPosition?.let { pos ->
                                    playerConnection.seekTo(pos)
                                    position = pos
                                }
                                sliderPosition = null
                            },
                            currentSkipSegments = currentSkipSegments,
                            sponsorBlockEnabled = sponsorBlockEnabled,
                            horizontalPadding = 20.dp,
                            isLive = isLivePlayback,
                            isSeekable = !isLivePlayback || isLiveDvrSeekable,
                        )

                        Spacer(Modifier.height(4.dp))

                        PlayerTimeLabelV4(
                            sliderPosition = sliderPosition,
                            position = position,
                            duration = duration,
                            textBackgroundColor = TextBackgroundColor,
                            horizontalPadding = 20.dp,
                            isLive = isLivePlayback,
                            isPlaying = isPlaying,
                            onSeekToLiveEdge = playerConnection::seekToLiveEdge,
                        )

                        Spacer(Modifier.height(12.dp))

                        if (minimalPlayerDesign) {
                            PlayerPlaybackControlsV3(
                                playbackState = playbackState,
                                isPlaying = isPlaying,
                                isLoading = isLoading,
                                repeatMode = repeatMode,
                                canSkipPrevious = canSkipPrevious,
                                canSkipNext = canSkipNext,
                                textBackgroundColor = TextBackgroundColor,
                                textButtonColor = textButtonColor,
                                iconButtonColor = iconButtonColor,
                                playerConnection = playerConnection,
                                shuffleModeEnabled = playerConnection.player.shuffleModeEnabled
                            )
                        } else {
                            PlayerPlaybackControlsV4(
                                playbackState = playbackState,
                                isPlaying = isPlaying,
                                isLoading = isLoading,
                                repeatMode = repeatMode,
                                canSkipPrevious = canSkipPrevious,
                                canSkipNext = canSkipNext,
                                textButtonColor = textButtonColor,
                                iconButtonColor = iconButtonColor,
                                textBackgroundColor = TextBackgroundColor,
                                icBackgroundColor = icBackgroundColor,
                                playerConnection = playerConnection,
                                shuffleModeEnabled = playerConnection.player.shuffleModeEnabled
                            )
                        }
                    }

                    Spacer(Modifier.height(30.dp))
                }
            }
        }

        Queue(
            state = queueSheetState,
            playerBottomSheetState = state,
            navController = navController,
            backgroundColor = bottomSheetBackgroundColor,
            onBackgroundColor = queueOnBgColor,
            textBackgroundColor = TextBackgroundColor,
        )
    }

    if (showVideoQualitySheet) {
        VideoQualitySheet(onDismiss = { showVideoQualitySheet = false })
    }
}

@Composable
fun PlayerBackground(
    playerBackground: PlayerBackgroundStyle,
    mediaMetadata: MediaMetadata?,
    gradientColors: List<Color>,
    disableBlur: Boolean,
    isPlaying: Boolean = true,
    isSheetVisibleProvider: () -> Boolean = { true },
) {
    val context = LocalContext.current
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE

    Box(modifier = Modifier.fillMaxSize()) {
        when (playerBackground) {
            PlayerBackgroundStyle.BLUR -> {
                AnimatedContent(
                    targetState = mediaMetadata?.thumbnailUrl,
                    transitionSpec = {
                        fadeIn(tween(300)) togetherWith fadeOut(tween(300))
                    },
                    label = "blurBackground"
                ) { thumbnailUrl ->
                    if (thumbnailUrl != null) {
                        val useDarkTheme = isSystemInDarkTheme()
                        Box(modifier = Modifier.fillMaxSize()) {
                            AsyncImage(
                                model = ImageRequest.Builder(context)
                                    .data(if (disableBlur) thumbnailUrl.resize(1200, 1200) else thumbnailUrl)
                                    .size(if (disableBlur) 512 else 128)
                                    .allowHardware(true)
                                    .build(),
                                contentDescription = stringResource(R.string.blurred_background),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .let { if (!disableBlur) it.blur(if (useDarkTheme) 48.dp else 40.dp) else it }
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.Black.copy(alpha = 0.3f))
                            )
                        }
                    }
                }
            }
            PlayerBackgroundStyle.GRADIENT -> {
                AnimatedContent(
                    targetState = gradientColors,
                    transitionSpec = {
                        fadeIn(tween(300)) togetherWith fadeOut(tween(300))
                    },
                    label = "gradientBackground"
                ) { colors ->
                    val displayColors = if (colors.isNotEmpty()) colors else listOf(
                        Color(0xFF171717),
                        Color(0xFF0B0B0B),
                    )
                    val gradientColorStops = when {
                        displayColors.size >= 3 -> {
                            val top = displayColors[0]
                            val mid = displayColors[1]
                            val bottom = displayColors[2]
                            arrayOf(
                                0.0f to top,
                                0.25f to lerp(top, mid, 0.35f),
                                0.55f to mid,
                                0.8f to lerp(mid, bottom, 0.55f),
                                1.0f to bottom,
                            )
                        }
                        displayColors.size == 2 -> {
                            val top = displayColors[0]
                            val bottom = displayColors[1]
                            arrayOf(
                                0.0f to top,
                                0.5f to lerp(top, bottom, 0.5f),
                                1.0f to bottom,
                            )
                        }
                        else -> {
                            val base = displayColors[0]
                            val darkBottom = lerp(base, Color(0xFF0B0B0B), 0.72f)
                            arrayOf(
                                0.0f to base,
                                0.55f to lerp(base, darkBottom, 0.45f),
                                1.0f to darkBottom,
                            )
                        }
                    }
                    Box(
                        Modifier
                            .fillMaxSize()
                            .background(Brush.verticalGradient(colorStops = gradientColorStops))
                    )
                }
            }
            PlayerBackgroundStyle.APPLE_MUSIC -> {
                val enableAnimatedArtwork by rememberPreference(EnableAnimatedArtworkKey, true)
                val showsVideo = rememberShowsMusicVideo(mediaMetadata)
                val animatedArtworkUrl = rememberAnimatedArtworkUrl(
                    mediaMetadata = mediaMetadata,
                    enabled = enableAnimatedArtwork && !showsVideo
                )
                AnimatedContent(
                    targetState = mediaMetadata?.thumbnailUrl,
                    transitionSpec = {
                        fadeIn(tween(300)) togetherWith fadeOut(tween(300))
                    },
                    label = "appleMusicBackground"
                ) { thumbnailUrl ->
                    if (thumbnailUrl != null) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            AsyncImage(
                                model = ImageRequest.Builder(context)
                                    .data(thumbnailUrl.resize(1200, 1200))
                                    .allowHardware(true)
                                    .build(),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                filterQuality = androidx.compose.ui.graphics.FilterQuality.High,
                                modifier = Modifier.fillMaxSize()
                            )
                            if (animatedArtworkUrl != null && !showsVideo) {
                                AnimatedArtworkVideo(
                                    videoUrl = animatedArtworkUrl,
                                    isActiveProvider = isSheetVisibleProvider,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            AsyncImage(
                                model = ImageRequest.Builder(context)
                                    .data(thumbnailUrl)
                                    .size(if (disableBlur) 512 else 128)
                                    .allowHardware(true)
                                    .build(),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .let { if (!disableBlur) it.blur(48.dp) else it }
                                    .graphicsLayer(
                                        alpha = 1f, 
                                        clip = true,
                                        compositingStrategy = CompositingStrategy.Offscreen
                                    )
                                    .drawWithContent {
                                        drawContent()
                                        drawRect(
                                            brush = Brush.verticalGradient(
                                                0.4f to Color.Transparent,
                                                0.6f to Color.Black
                                            ),
                                            blendMode = BlendMode.DstIn
                                        )
                                    }
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(
                                                Color.Transparent,
                                                Color.Black.copy(alpha = 0.3f),
                                                Color.Black.copy(alpha = 0.7f)
                                            ),
                                            startY = 0.4f
                                        )
                                    )
                            )
                        }
                    }
                }
            }
            PlayerBackgroundStyle.IMMERSIVE_ARTWORK -> {
                val enableAnimatedArtwork by rememberPreference(EnableAnimatedArtworkKey, true)
                val showsVideo = rememberShowsMusicVideo(mediaMetadata)
                val animatedArtworkUrl = rememberAnimatedArtworkUrl(
                    mediaMetadata = mediaMetadata,
                    enabled = enableAnimatedArtwork && !showsVideo
                )
                val isBgAnimating by remember(isPlaying) {
                    derivedStateOf { isPlaying && isSheetVisibleProvider() }
                }
                val coverScaleAnimatable = remember { Animatable(1.0f) }
                var zoomingIn by remember { mutableStateOf(true) }
                LaunchedEffect(isBgAnimating) {
                    if (isBgAnimating) {
                        while (true) {
                            val target = if (zoomingIn) 1.035f else 1.0f
                            val remainingFraction = if (zoomingIn) {
                                ((1.035f - coverScaleAnimatable.value) / 0.035f).coerceIn(0.05f, 1f)
                            } else {
                                ((coverScaleAnimatable.value - 1.0f) / 0.035f).coerceIn(0.05f, 1f)
                            }
                            coverScaleAnimatable.animateTo(
                                targetValue = target,
                                animationSpec = tween(
                                    durationMillis = (8000 * remainingFraction).toInt().coerceAtLeast(100),
                                    easing = FastOutSlowInEasing
                                )
                            )
                            zoomingIn = !zoomingIn
                        }
                    }
                }
                val coverScale = coverScaleAnimatable.value

                AnimatedContent(
                    targetState = mediaMetadata?.thumbnailUrl,
                    transitionSpec = {
                        fadeIn(tween(800)) togetherWith fadeOut(tween(800))
                    },
                    label = "immersiveArtworkBackground"
                ) { thumbnailUrl ->
                    if (thumbnailUrl != null) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            if (isLandscape) {
                                val blurredRequest = remember(thumbnailUrl) {
                                    ImageRequest.Builder(context)
                                        .data(thumbnailUrl)
                                        .size(96, 96)
                                        .crossfade(600)
                                        .allowHardware(true)
                                        .build()
                                }

                                // Layer 1a: Base Full-Screen Blurred Backdrop
                                AsyncImage(
                                    model = blurredRequest,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    alignment = Alignment.Center,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer {
                                            scaleX = 1.15f
                                            scaleY = 1.15f
                                        }
                                        .let { if (!disableBlur) it.blur(56.dp) else it }
                                )

                                // Layer 1b: Mirrored Top-Center Blurred Layer (faded smoothly over right side)
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                                        .drawWithContent {
                                            drawContent()
                                            drawRect(
                                                brush = Brush.radialGradient(
                                                    colors = listOf(
                                                        Color.Black.copy(alpha = 0.85f),
                                                        Color.Black.copy(alpha = 0.45f),
                                                        Color.Transparent
                                                    ),
                                                    center = Offset(size.width * 0.78f, size.height * 0.24f),
                                                    radius = size.width * 0.62f
                                                ),
                                                blendMode = BlendMode.DstIn
                                            )
                                        }
                                ) {
                                    AsyncImage(
                                        model = blurredRequest,
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        alignment = Alignment.TopCenter,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .graphicsLayer {
                                                scaleX = -1.25f
                                                scaleY = 1.25f
                                            }
                                            .let { if (!disableBlur) it.blur(56.dp) else it }
                                    )
                                }

                                // Layer 1c: Inverted Bottom-Center Blurred Layer (faded smoothly over lower-right)
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                                        .drawWithContent {
                                            drawContent()
                                            drawRect(
                                                brush = Brush.radialGradient(
                                                    colors = listOf(
                                                        Color.Black.copy(alpha = 0.78f),
                                                        Color.Black.copy(alpha = 0.35f),
                                                        Color.Transparent
                                                    ),
                                                    center = Offset(size.width * 0.62f, size.height * 0.85f),
                                                    radius = size.width * 0.58f
                                                ),
                                                blendMode = BlendMode.DstIn
                                            )
                                        }
                                ) {
                                    AsyncImage(
                                        model = blurredRequest,
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        alignment = Alignment.BottomCenter,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .graphicsLayer {
                                                scaleX = 1.3f
                                                scaleY = -1.3f
                                            }
                                            .let { if (!disableBlur) it.blur(56.dp) else it }
                                    )
                                }

                                // Layer 1.5: Horizontal Artwork Depth Scrim
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.horizontalGradient(
                                                0.00f to Color.Black.copy(alpha = 0.22f),
                                                0.45f to Color.Black.copy(alpha = 0.46f),
                                                1.00f to Color.Black.copy(alpha = 0.64f)
                                            )
                                        )
                                )

                                // Layer 2: Clear Artwork on Left (Dissolves horizontally along smootherStep into backdrop)
                                val hasLandscapeAnimatedArtwork = animatedArtworkUrl != null && !showsVideo
                                if (hasLandscapeAnimatedArtwork) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.CenterStart)
                                            .fillMaxHeight()
                                            .fillMaxWidth(0.58f)
                                            .clipToBounds()
                                    ) {
                                        AsyncImage(
                                            model = ImageRequest.Builder(context)
                                                .data(thumbnailUrl.resize(1200, 1200))
                                                .crossfade(600)
                                                .allowHardware(true)
                                                .build(),
                                            contentDescription = null,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .graphicsLayer {
                                                    scaleX = coverScale
                                                    scaleY = coverScale
                                                }
                                        )
                                        AnimatedArtworkVideo(
                                            videoUrl = animatedArtworkUrl!!,
                                            isActiveProvider = isSheetVisibleProvider,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .graphicsLayer {
                                                    scaleX = coverScale
                                                    scaleY = coverScale
                                                }
                                        )
                                        // Blurred dissolve overlay on top of TextureView (avoids Offscreen DstIn wrapping TextureView)
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .graphicsLayer {
                                                    clip = true
                                                    compositingStrategy = CompositingStrategy.Offscreen
                                                }
                                                .drawWithContent {
                                                    drawContent()
                                                    if (size.width <= 0f || size.height <= 0f) return@drawWithContent
                                                    val fadeStops = buildList {
                                                        add(0f to Color.Transparent)
                                                        for (i in 0..16) {
                                                            val t = i / 16f
                                                            val pos = 0.58f + t * 0.42f
                                                            add(pos to Color.Black.copy(alpha = smootherStep(t)))
                                                        }
                                                    }
                                                    drawRect(
                                                        brush = Brush.horizontalGradient(
                                                            colorStops = fadeStops.toTypedArray(),
                                                            startX = 0f,
                                                            endX = size.width,
                                                        ),
                                                        blendMode = BlendMode.DstIn
                                                    )
                                                }
                                        ) {
                                            AsyncImage(
                                                model = blurredRequest,
                                                contentDescription = null,
                                                contentScale = ContentScale.Crop,
                                                alignment = Alignment.Center,
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .let { if (!disableBlur) it.blur(56.dp) else it }
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .background(Color.Black.copy(alpha = 0.36f))
                                            )
                                        }
                                    }
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.CenterStart)
                                            .fillMaxHeight()
                                            .fillMaxWidth(0.58f)
                                            .graphicsLayer {
                                                clip = true
                                                compositingStrategy = CompositingStrategy.Offscreen
                                            }
                                            .drawWithContent {
                                                drawContent()
                                                if (size.width <= 0f || size.height <= 0f) return@drawWithContent

                                                val horizontalStops = buildList {
                                                    add(0f to Color.Black)
                                                    for (i in 0..16) {
                                                        val t = i / 16f
                                                        val pos = 0.58f + t * 0.42f
                                                        add(pos to Color.Black.copy(alpha = 1f - smootherStep(t)))
                                                    }
                                                }
                                                drawRect(
                                                    brush = Brush.horizontalGradient(
                                                        colorStops = horizontalStops.toTypedArray(),
                                                        startX = 0f,
                                                        endX = size.width,
                                                    ),
                                                    blendMode = BlendMode.DstIn
                                                )
                                            }
                                    ) {
                                        AsyncImage(
                                            model = ImageRequest.Builder(context)
                                                .data(thumbnailUrl.resize(1200, 1200))
                                                .crossfade(600)
                                                .allowHardware(true)
                                                .build(),
                                            contentDescription = null,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .graphicsLayer {
                                                    scaleX = coverScale
                                                    scaleY = coverScale
                                                }
                                        )
                                    }
                                }
                            } else {
                                // Layer 1: Full-Screen Blurred Backdrop
                                AsyncImage(
                                    model = ImageRequest.Builder(context)
                                        .data(thumbnailUrl)
                                        .size(128, 128)
                                        .crossfade(600)
                                        .allowHardware(false)
                                        .build(),
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .let { if (!disableBlur) it.blur(100.dp) else it }
                                )

                                // Layer 1.5: Artwork Depth Scrim
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.verticalGradient(
                                                0.00f to Color.Black.copy(alpha = 0.34f),
                                                0.55f to Color.Black.copy(alpha = 0.48f),
                                                1.00f to Color.Black.copy(alpha = 0.64f)
                                            )
                                        )
                                )

                                // Layer 2: Clear Artwork (Dissolves along smootherStep into backdrop)
                                val hasPortraitAnimatedArtwork = animatedArtworkUrl != null && !showsVideo
                                if (hasPortraitAnimatedArtwork) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .fillMaxHeight(0.65f)
                                            .clipToBounds()
                                    ) {
                                        AsyncImage(
                                            model = ImageRequest.Builder(context)
                                                .data(thumbnailUrl.resize(1200, 1200))
                                                .crossfade(600)
                                                .allowHardware(true)
                                                .build(),
                                            contentDescription = null,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .graphicsLayer {
                                                    scaleX = coverScale
                                                    scaleY = coverScale
                                                }
                                        )
                                        AnimatedArtworkVideo(
                                            videoUrl = animatedArtworkUrl!!,
                                            isActiveProvider = isSheetVisibleProvider,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .graphicsLayer {
                                                    scaleX = coverScale
                                                    scaleY = coverScale
                                                }
                                        )
                                    }
                                    // Full-screen blurred backdrop + scrim dissolve overlay on top of TextureView
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .graphicsLayer {
                                                clip = true
                                                compositingStrategy = CompositingStrategy.Offscreen
                                            }
                                            .drawWithContent {
                                                drawContent()
                                                if (size.width <= 0f || size.height <= 0f) return@drawWithContent
                                                val fadeStops = buildList {
                                                    add(0f to Color.Transparent)
                                                    val startFrac = 0.65f * 0.58f
                                                    val rangeFrac = 0.65f * 0.42f
                                                    for (i in 0..16) {
                                                        val t = i / 16f
                                                        val pos = startFrac + t * rangeFrac
                                                        add(pos to Color.Black.copy(alpha = smootherStep(t)))
                                                    }
                                                    add(1f to Color.Black)
                                                }
                                                drawRect(
                                                    brush = Brush.verticalGradient(
                                                        colorStops = fadeStops.toTypedArray(),
                                                        startY = 0f,
                                                        endY = size.height,
                                                    ),
                                                    blendMode = BlendMode.DstIn
                                                )
                                            }
                                    ) {
                                        AsyncImage(
                                            model = ImageRequest.Builder(context)
                                                .data(thumbnailUrl)
                                                .size(128, 128)
                                                .crossfade(600)
                                                .allowHardware(false)
                                                .build(),
                                            contentDescription = null,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .let { if (!disableBlur) it.blur(100.dp) else it }
                                        )
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(
                                                    Brush.verticalGradient(
                                                        0.00f to Color.Black.copy(alpha = 0.34f),
                                                        0.55f to Color.Black.copy(alpha = 0.48f),
                                                        1.00f to Color.Black.copy(alpha = 0.64f)
                                                    )
                                                )
                                        )
                                    }
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .fillMaxHeight(0.65f)
                                            .graphicsLayer {
                                                clip = true
                                                compositingStrategy = CompositingStrategy.Offscreen
                                            }
                                            .drawWithContent {
                                                drawContent()
                                                if (size.width <= 0f || size.height <= 0f) return@drawWithContent

                                                val verticalStops = buildList {
                                                    add(0f to Color.Black)
                                                    for (i in 0..16) {
                                                        val t = i / 16f
                                                        val pos = 0.58f + t * 0.42f
                                                        add(pos to Color.Black.copy(alpha = 1f - smootherStep(t)))
                                                    }
                                                }
                                                drawRect(
                                                    brush = Brush.verticalGradient(
                                                        colorStops = verticalStops.toTypedArray(),
                                                        startY = 0f,
                                                        endY = size.height,
                                                    ),
                                                    blendMode = BlendMode.DstIn
                                                )
                                            }
                                    ) {
                                        AsyncImage(
                                            model = ImageRequest.Builder(context)
                                                .data(thumbnailUrl.resize(1200, 1200))
                                                .crossfade(600)
                                                .allowHardware(true)
                                                .build(),
                                            contentDescription = null,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .graphicsLayer {
                                                    scaleX = coverScale
                                                    scaleY = coverScale
                                                }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            PlayerBackgroundStyle.LIVE_MESH -> {
                AnimatedContent(
                    targetState = mediaMetadata?.thumbnailUrl,
                    transitionSpec = {
                        fadeIn(tween(300)) togetherWith fadeOut(tween(300))
                    },
                    label = "liveMeshBackground"
                ) { thumbnailUrl ->
                    if (thumbnailUrl != null) {
                        var anchorRotation by remember { mutableFloatStateOf(0f) }
                        var fastRotation by remember { mutableFloatStateOf(35f) }
                        var slowRotation by remember { mutableFloatStateOf(140f) }
                        val isBgAnimating by remember(isPlaying) {
                            derivedStateOf { isPlaying && isSheetVisibleProvider() }
                        }
                        LaunchedEffect(isBgAnimating) {
                            if (!isBgAnimating) return@LaunchedEffect
                            var lastNanos = 0L
                            while (true) {
                                withFrameNanos { frameNanos ->
                                    if (lastNanos != 0L) {
                                        val dtSec = ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                                        anchorRotation = (anchorRotation - dtSec * (360f / 80f)) % 360f
                                        fastRotation = (fastRotation + dtSec * (360f / 40f)) % 360f
                                        slowRotation = (slowRotation + dtSec * (360f / 60f)) % 360f
                                    }
                                    lastNanos = frameNanos
                                }
                            }
                        }
                        
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            val imageRequest = remember(thumbnailUrl) {
                                ImageRequest.Builder(context)
                                    .data(thumbnailUrl)
                                    .size(96, 96)
                                    .allowHardware(true)
                                    .build()
                            }
                            val saturationMatrix = remember { ColorMatrix().apply { setToSaturation(1.8f) } }
                            val baseBlur = if (!disableBlur) 24.dp else 0.dp

                            AsyncImage(
                                model = imageRequest,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                colorFilter = ColorFilter.colorMatrix(saturationMatrix),
                                modifier = Modifier
                                    .graphicsLayer { 
                                        scaleX = 10f
                                        scaleY = 10f
                                        rotationZ = anchorRotation
                                    }
                                    .let { if (baseBlur > 0.dp) it.blur(baseBlur) else it }
                                    .size(200.dp)
                            )

                            AsyncImage(
                                model = imageRequest,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                alignment = Alignment.TopStart,
                                colorFilter = ColorFilter.colorMatrix(saturationMatrix),
                                modifier = Modifier
                                    .graphicsLayer { 
                                        scaleX = 10f
                                        scaleY = 10f
                                        rotationZ = fastRotation
                                        alpha = 0.6f
                                    }
                                    .let { if (baseBlur > 0.dp) it.blur(baseBlur) else it }
                                    .size(200.dp)
                            )

                            AsyncImage(
                                model = imageRequest,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                alignment = Alignment.BottomEnd,
                                colorFilter = ColorFilter.colorMatrix(saturationMatrix),
                                modifier = Modifier
                                    .graphicsLayer { 
                                        scaleX = 10f
                                        scaleY = 10f
                                        rotationZ = slowRotation
                                        alpha = 0.5f
                                    }
                                    .let { if (baseBlur > 0.dp) it.blur(baseBlur) else it }
                                    .size(200.dp)
                            )
                            
                            Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.2f)))
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.25f))
                                        )
                                    )
                            )
                        }
                    }
                }
            }
            else -> {
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerSliderV4(
    sliderStyle: SliderStyle,
    sliderPosition: Long?,
    position: Long,
    duration: Long,
    isPlaying: Boolean,
    textBackgroundColor: Color,
    onValueChange: (Long) -> Unit,
    onValueChangeFinished: () -> Unit,
    currentSkipSegments: List<Pair<Long, Long>> = emptyList(),
    sponsorBlockEnabled: Boolean = false,
    horizontalPadding: Dp = PlayerHorizontalPadding,
    isLive: Boolean = false,
    isSeekable: Boolean = true,
) {
    val hasValidDuration = duration != C.TIME_UNSET && duration > 0L
    val isUnboundedLive = isLive
    if (isUnboundedLive) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = horizontalPadding)
                .height(32.dp),
            contentAlignment = Alignment.Center
        ) {
            LinearWavyProgressIndicator(
                modifier = Modifier.fillMaxWidth(),
                color = textBackgroundColor,
                trackColor = textBackgroundColor.copy(alpha = 0.25f),
            )
        }
        return
    }
    val sliderEnabled = hasValidDuration
    val effectiveValue = (sliderPosition ?: position).toFloat()
    val effectiveRange = 0f..(if (hasValidDuration) duration.toFloat() else 0f)

    val sponsorFractions = remember(currentSkipSegments, duration, sponsorBlockEnabled, isLive) {
        if (isLive || !sponsorBlockEnabled || !hasValidDuration) emptyList()
        else currentSkipSegments.map { (startMs, endMs) ->
            (startMs.toFloat() / duration).coerceIn(0f, 1f) to (endMs.toFloat() / duration).coerceIn(0f, 1f)
        }
    }
    val currentProgressFrac = when {
        isUnboundedLive -> 1f
        hasValidDuration -> ((sliderPosition ?: position).toFloat() / duration).coerceIn(0f, 1f)
        else -> 0f
    }
    val sliderColors = SliderDefaults.colors(
        activeTrackColor = textBackgroundColor,
        inactiveTrackColor = textBackgroundColor.copy(alpha = 0.3f),
        thumbColor = textBackgroundColor,
        disabledActiveTrackColor = textBackgroundColor,
        disabledInactiveTrackColor = textBackgroundColor.copy(alpha = 0.3f),
        disabledThumbColor = textBackgroundColor,
    )

    AbLoopSliderContainer(
        durationMs = duration,
        isLive = isLive,
        enabled = sliderEnabled,
        horizontalPadding = horizontalPadding,
        trackInset = if (sliderStyle == SliderStyle.EXPANDING) 4.dp else 10.dp,
        accentColor = textBackgroundColor,
    ) { _ ->
        when (sliderStyle) {
            SliderStyle.EXPANDING -> {
                val trackInteractionSource = remember { MutableInteractionSource() }
                val isTrackDragged by trackInteractionSource.collectIsDraggedAsState()
                val isTrackPressed by trackInteractionSource.collectIsPressedAsState()
                val isTrackActive = sliderEnabled && (isTrackDragged || isTrackPressed)

                val trackHeight by animateDpAsState(
                    targetValue = if (isTrackActive) 12.dp else 6.dp,
                    animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium),
                    label = "trackScale"
                )

                val playerSliderState = com.cgens67.avidtune.ui.component.rememberSyncedSliderState(
                    value = effectiveValue,
                    valueRange = effectiveRange,
                )
                Slider(
                    state = playerSliderState,
                    enabled = sliderEnabled,
                    onValueChange = { newValue ->
                        if (sliderEnabled) {
                            playerSliderState.value = newValue
                            onValueChange(newValue.toLong())
                        }
                    },
                    onValueChangeFinished = { if (sliderEnabled) onValueChangeFinished() },
                    interactionSource = trackInteractionSource,
                    colors = sliderColors,
                    thumb = { Spacer(modifier = Modifier.size(0.dp)) },
                    track = { sliderState ->
                        PlayerSliderTrack(
                            sliderState = sliderState,
                            trackHeight = trackHeight,
                            colors = sliderColors,
                            sponsorSegments = sponsorFractions
                        )
                    },
                    modifier = Modifier.padding(horizontal = horizontalPadding),
                )
            }
            SliderStyle.DEFAULT -> {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = horizontalPadding)
                ) {
                    Slider(
                        value = effectiveValue,
                        valueRange = effectiveRange,
                        enabled = sliderEnabled,
                        onValueChange = { if (sliderEnabled) onValueChange(it.toLong()) },
                        onValueChangeFinished = { if (sliderEnabled) onValueChangeFinished() },
                        colors = sliderColors,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    SponsorBlockOverlay(
                        sponsorSegments = sponsorFractions,
                        activeProgress = currentProgressFrac,
                        trackHeight = 4.dp,
                        thumbOffset = 10.dp
                    )
                }
            }
            SliderStyle.SQUIGGLY -> {
                WavyPlayerSlider(
                    value = effectiveValue,
                    valueRange = effectiveRange,
                    enabled = sliderEnabled,
                    onValueChange = { if (sliderEnabled) onValueChange(it.toLong()) },
                    onValueChangeFinished = { if (sliderEnabled) onValueChangeFinished() },
                    isPlaying = isPlaying && !LocalIsFullscreenVideoActive.current,
                    colors = sliderColors,
                    sponsorSegments = sponsorFractions,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = horizontalPadding)
                )
            }
            SliderStyle.SLIM -> {
                SlimPlayerSlider(
                    value = effectiveValue,
                    valueRange = effectiveRange,
                    enabled = sliderEnabled,
                    onValueChange = { if (sliderEnabled) onValueChange(it.toLong()) },
                    onValueChangeFinished = { if (sliderEnabled) onValueChangeFinished() },
                    colors = sliderColors,
                    sponsorSegments = sponsorFractions,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = horizontalPadding)
                )
            }
        }
    }
}

@Composable
fun PlayerTimeLabelV4(
    sliderPosition: Long?,
    position: Long,
    duration: Long,
    textBackgroundColor: Color,
    horizontalPadding: Dp = PlayerHorizontalPadding,
    isLive: Boolean = false,
    isPlaying: Boolean = true,
    onSeekToLiveEdge: (() -> Unit)? = null,
) {
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPadding + 2.dp),
    ) {
        Text(
            text = if (isLive) {
                stringResource(R.string.streaming_live)
            } else {
                makeTimeString(sliderPosition ?: position)
            },
            style = MaterialTheme.typography.labelMedium,
            color = textBackgroundColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )

        if (isLive) {
            LiveStatusBadge(
                isPlaying = isPlaying,
                contentColor = textBackgroundColor,
                onClick = onSeekToLiveEdge,
            )
        } else {
            Text(
                text = if (duration != C.TIME_UNSET && duration >= 0L) makeTimeString(duration) else "",
                style = MaterialTheme.typography.labelMedium,
                color = textBackgroundColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class, androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun PlayerTitleSection(
    mediaMetadata: MediaMetadata,
    textBackgroundColor: Color,
    secondaryTextColor: Color = textBackgroundColor.copy(alpha = 0.65f),
    navController: NavController,
    state: BottomSheetState,
    isCentered: Boolean = false,
) {
    val clipboardManager = androidx.compose.ui.platform.LocalClipboardManager.current
    val context = LocalContext.current

    FadingMarqueeText(
        text = mediaMetadata.title,
        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
        color = textBackgroundColor,
        centered = isCentered,
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                enabled = true,
                indication = null,
                interactionSource = remember { MutableInteractionSource() },
                onClick = {
                    if (com.cgens67.avidtune.local.isLocalMediaId(mediaMetadata.id)) {
                        val localAlbumTitle = mediaMetadata.album?.title?.takeIf { it.isNotBlank() }
                        if (localAlbumTitle != null) {
                            state.collapseSoft()
                            navController.navigate(com.cgens67.avidtune.local.localAlbumRoute(localAlbumTitle))
                        }
                    } else {
                        mediaMetadata.album?.id?.takeIf { it.isNotBlank() }?.let { albumId ->
                            state.collapseSoft()
                            val dest = if (albumId.startsWith("MPSP")) {
                                "online_playlist/$albumId"
                            } else {
                                "album/$albumId"
                            }
                            navController.navigate(dest)
                        }
                    }
                },
                onLongClick = {
                    clipboardManager.setText(AnnotatedString(mediaMetadata.title))
                    Toast.makeText(context, R.string.copied, Toast.LENGTH_SHORT).show()
                }
            ),
    )

    Spacer(Modifier.height(3.dp))

    val artistsList = mediaMetadata.artists
    val annotatedString = remember(artistsList, secondaryTextColor) {
        buildAnnotatedString {
            artistsList.forEachIndexed { index, artist ->
                val tag = "artist_${artist.id ?: artist.name}"
                pushStringAnnotation(tag = tag, annotation = artist.id ?: artist.name)
                withStyle(SpanStyle(color = secondaryTextColor, fontSize = 14.sp, fontWeight = FontWeight.Medium)) {
                    append(artist.name)
                }
                pop()
                if (index != artistsList.lastIndex) append(", ")
            }
        }
    }

    val explicitTransitionState = remember { MutableTransitionState(mediaMetadata.explicit) }
    LaunchedEffect(mediaMetadata.explicit) {
        explicitTransitionState.targetState = mediaMetadata.explicit
    }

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
                tint = secondaryTextColor,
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
            var layoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }
            var clickOffset by remember { mutableStateOf<Offset?>(null) }
            Text(
                text = annotatedString,
                style = MaterialTheme.typography.bodyMedium.copy(color = secondaryTextColor),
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
                    .combinedClickable(
                        enabled = true,
                        indication = null,
                        interactionSource = remember { MutableInteractionSource() },
                        onClick = {
                            val tapPosition = clickOffset
                            val layout = layoutResult
                            var navigated = false
                            val isLocal = com.cgens67.avidtune.local.isLocalMediaId(mediaMetadata.id)
                            if (tapPosition != null && layout != null) {
                                val offset = layout.getOffsetForPosition(tapPosition)
                                annotatedString.getStringAnnotations(offset, offset)
                                    .firstOrNull()
                                    ?.let { ann ->
                                        val value = ann.item
                                        if (isLocal) {
                                            if (value.isNotBlank()) {
                                                navController.navigate(com.cgens67.avidtune.local.localArtistRoute(value))
                                                state.collapseSoft()
                                                navigated = true
                                            }
                                        } else {
                                            val matchedArtist = artistsList.firstOrNull {
                                                it.id == value || it.name == value
                                            }
                                            val artistId = matchedArtist?.id
                                            if (!artistId.isNullOrBlank()) {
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
                            }
                            if (!navigated) {
                                if (isLocal) {
                                    val firstArtist = artistsList.firstOrNull { it.name.isNotBlank() }?.name
                                    if (!firstArtist.isNullOrBlank()) {
                                        navController.navigate(com.cgens67.avidtune.local.localArtistRoute(firstArtist))
                                        state.collapseSoft()
                                    }
                                } else {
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
                        },
                        onLongClick = {
                            clipboardManager.setText(annotatedString)
                            Toast.makeText(context, R.string.copied, Toast.LENGTH_SHORT).show()
                        }
                    )
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun PlayerTopActionsV4(
    mediaMetadata: MediaMetadata,
    textBackgroundColor: Color,
    currentSongLiked: Boolean,
    onShare: () -> Unit,
    onToggleLike: () -> Unit,
    onMoreOptions: () -> Unit
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val shareInteraction = remember { MutableInteractionSource() }
        val sharePressed by shareInteraction.collectIsPressedAsState()
        val shareCorner by animateDpAsState(
            targetValue = if (sharePressed) 9.dp else 13.dp,
            animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow),
            label = "shareCorner"
        )
        val shareScale by animateFloatAsState(
            targetValue = if (sharePressed) 0.94f else 1f,
            animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMedium),
            label = "shareScale"
        )
        Surface(
            onClick = onShare,
            interactionSource = shareInteraction,
            shape = RoundedCornerShape(shareCorner),
            color = textBackgroundColor.copy(alpha = 0.12f),
            modifier = Modifier
                .scale(shareScale)
                .height(44.dp)
                .width(44.dp)
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                Icon(
                    painter = painterResource(R.drawable.share),
                    contentDescription = null,
                    tint = textBackgroundColor,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        val likeInteraction = remember { MutableInteractionSource() }
        val likePressed by likeInteraction.collectIsPressedAsState()
        val likeCorner by animateDpAsState(
            targetValue = if (likePressed) 9.dp else 13.dp,
            animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow),
            label = "likeCorner"
        )
        val likeScale by animateFloatAsState(
            targetValue = if (likePressed) 0.94f else 1f,
            animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMedium),
            label = "likeScale"
        )
        val likedHeartColor = adaptiveLikedHeartColor(textBackgroundColor.luminance() > 0.5f)
        Surface(
            onClick = onToggleLike,
            interactionSource = likeInteraction,
            shape = RoundedCornerShape(likeCorner),
            color = if (currentSongLiked)
                likedHeartColor.copy(alpha = 0.25f)
            else textBackgroundColor.copy(alpha = 0.12f),
            modifier = Modifier
                .scale(likeScale)
                .height(44.dp)
                .width(44.dp)
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                Icon(
                    painter = painterResource(
                        if (currentSongLiked) R.drawable.favorite
                        else R.drawable.favorite_border
                    ),
                    contentDescription = null,
                    tint = if (currentSongLiked)
                        likedHeartColor
                    else textBackgroundColor,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        val moreInteraction = remember { MutableInteractionSource() }
        val morePressed by moreInteraction.collectIsPressedAsState()
        val moreCorner by animateDpAsState(
            targetValue = if (morePressed) 9.dp else 13.dp,
            animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow),
            label = "moreCorner"
        )
        val moreScale by animateFloatAsState(
            targetValue = if (morePressed) 0.94f else 1f,
            animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMedium),
            label = "moreScale"
        )
        Surface(
            onClick = onMoreOptions,
            interactionSource = moreInteraction,
            shape = RoundedCornerShape(moreCorner),
            color = textBackgroundColor.copy(alpha = 0.12f),
            modifier = Modifier
                .scale(moreScale)
                .height(44.dp)
                .width(44.dp)
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                Icon(
                    painter = painterResource(R.drawable.more_horiz),
                    contentDescription = null,
                    tint = textBackgroundColor,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun PlayerPlaybackControlsV4(
    playbackState: Int,
    isPlaying: Boolean,
    isLoading: Boolean,
    repeatMode: Int,
    canSkipPrevious: Boolean,
    canSkipNext: Boolean,
    textButtonColor: Color,
    iconButtonColor: Color,
    textBackgroundColor: Color,
    icBackgroundColor: Color,
    playerConnection: PlayerConnection,
    shuffleModeEnabled: Boolean
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = PlayerHorizontalPadding)
    ) {
        val baseLarge = 56.dp
        val baseSmall = 46.dp
        val baseGap = 12.dp
        val baseLargeIcon = 28.dp
        val baseSmallIcon = 22.dp
        val baseLargeRadius = 18.dp
        val baseSmallRadius = 16.dp
        val centerSize = 88.dp
        val centerPadding = 40.dp
        val sideTotal = (maxWidth - centerSize - centerPadding) / 2f
        val scale =
            ((sideTotal - baseGap) / (baseLarge + baseSmall)).coerceAtMost(1f).coerceAtLeast(0.6f)
        val large = baseLarge * scale
        val small = baseSmall * scale
        val gap = baseGap * scale
        val largeIcon = baseLargeIcon * scale
        val smallIcon = baseSmallIcon * scale
        val largeRadius = baseLargeRadius * scale
        val smallRadius = baseSmallRadius * scale

        // Play/Pause Morphing Animation (Circle paused -> Squircle playing, subtle press squish)
        val playInteraction = remember { MutableInteractionSource() }
        val isPlayPressed by playInteraction.collectIsPressedAsState()
        val playCorner by animateDpAsState(
            targetValue = when {
                isPlayPressed -> 24.dp
                isPlaying -> 28.dp
                else -> 44.dp
            },
            animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow),
            label = "playCornerMorph"
        )
        val playScale by animateFloatAsState(
            targetValue = if (isPlayPressed) 0.94f else 1f,
            animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMedium),
            label = "playScale"
        )

        // Previous Morphing
        val prevInteraction = remember { MutableInteractionSource() }
        val isPrevPressed by prevInteraction.collectIsPressedAsState()
        val prevCorner by animateDpAsState(
            targetValue = if (isPrevPressed) 12.dp * scale else largeRadius,
            animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow),
            label = "prevCorner"
        )
        val prevScale by animateFloatAsState(
            targetValue = if (isPrevPressed) 0.94f else 1f,
            animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMedium),
            label = "prevScale"
        )

        // Next Morphing
        val nextInteraction = remember { MutableInteractionSource() }
        val isNextPressed by nextInteraction.collectIsPressedAsState()
        val nextCorner by animateDpAsState(
            targetValue = if (isNextPressed) 12.dp * scale else largeRadius,
            animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow),
            label = "nextCorner"
        )
        val nextScale by animateFloatAsState(
            targetValue = if (isNextPressed) 0.94f else 1f,
            animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMedium),
            label = "nextScale"
        )

        // Shuffle Morphing
        val shuffleInteraction = remember { MutableInteractionSource() }
        val isShufflePressed by shuffleInteraction.collectIsPressedAsState()
        val shuffleCorner by animateDpAsState(
            targetValue = when {
                isShufflePressed -> 10.dp * scale
                shuffleModeEnabled -> 18.dp * scale
                else -> 14.dp * scale
            },
            animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow),
            label = "shuffleCorner"
        )
        val shuffleScale by animateFloatAsState(
            targetValue = if (isShufflePressed) 0.94f else 1f,
            animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMedium),
            label = "shuffleScale"
        )

        // Repeat Morphing
        val repeatInteraction = remember { MutableInteractionSource() }
        val isRepeatPressed by repeatInteraction.collectIsPressedAsState()
        val repeatCorner by animateDpAsState(
            targetValue = when {
                isRepeatPressed -> 10.dp * scale
                repeatMode != Player.REPEAT_MODE_OFF -> 18.dp * scale
                else -> 14.dp * scale
            },
            animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow),
            label = "repeatCorner"
        )
        val repeatScale by animateFloatAsState(
            targetValue = if (isRepeatPressed) 0.94f else 1f,
            animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMedium),
            label = "repeatScale"
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = {
                        playerConnection.toggleShuffle()
                    },
                    interactionSource = shuffleInteraction,
                    shape = RoundedCornerShape(shuffleCorner),
                    color = textBackgroundColor.copy(
                        alpha = if (shuffleModeEnabled) 0.2f else 0.08f
                    ),
                    modifier = Modifier
                        .scale(shuffleScale)
                        .size(small)
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.shuffle),
                            contentDescription = null,
                            tint = textBackgroundColor.copy(
                                alpha = if (shuffleModeEnabled) 1f else 0.6f
                            ),
                            modifier = Modifier.size(smallIcon)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(gap))

                Surface(
                    onClick = { playerConnection.seekToPrevious() },
                    enabled = canSkipPrevious,
                    interactionSource = prevInteraction,
                    shape = RoundedCornerShape(prevCorner),
                    color = textBackgroundColor.copy(alpha = 0.15f),
                    modifier = Modifier
                        .scale(prevScale)
                        .size(large)
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.skip_previous),
                            contentDescription = null,
                            tint = textBackgroundColor.copy(
                                alpha = if (canSkipPrevious) 1f else 0.4f
                            ),
                            modifier = Modifier.size(largeIcon)
                        )
                    }
                }
            }

            Surface(
                onClick = {
                    if (playbackState == STATE_ENDED) {
                        playerConnection.player.seekTo(0, 0)
                        playerConnection.player.playWhenReady = true
                    } else {
                        playerConnection.togglePlayPause()
                    }
                },
                interactionSource = playInteraction,
                shape = RoundedCornerShape(playCorner),
                color = textButtonColor,
                modifier = Modifier
                    .padding(horizontal = 20.dp)
                    .scale(playScale)
                    .size(88.dp)
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    if (isLoading) {
                        CircularWavyProgressIndicator(
                            modifier = Modifier.size(40.dp),
                            color = iconButtonColor,
                        )
                    } else {
                        Icon(
                            painter = painterResource(
                                when {
                                    playbackState == STATE_ENDED -> R.drawable.replay
                                    isPlaying -> R.drawable.pause
                                    else -> R.drawable.play
                                }
                            ),
                            contentDescription = null,
                            tint = iconButtonColor,
                            modifier = Modifier.size(44.dp)
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.Start,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = { playerConnection.seekToNext() },
                    enabled = canSkipNext,
                    interactionSource = nextInteraction,
                    shape = RoundedCornerShape(nextCorner),
                    color = textBackgroundColor.copy(alpha = 0.15f),
                    modifier = Modifier
                        .scale(nextScale)
                        .size(large)
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.skip_next),
                            contentDescription = null,
                            tint = textBackgroundColor.copy(
                                alpha = if (canSkipNext) 1f else 0.4f
                            ),
                            modifier = Modifier.size(largeIcon)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(gap))

                Surface(
                    onClick = { playerConnection.toggleReplayMode() },
                    interactionSource = repeatInteraction,
                    shape = RoundedCornerShape(repeatCorner),
                    color = textBackgroundColor.copy(
                        alpha = if (repeatMode != Player.REPEAT_MODE_OFF) 0.2f else 0.08f
                    ),
                    modifier = Modifier
                        .scale(repeatScale)
                        .size(small)
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(
                                when (repeatMode) {
                                    Player.REPEAT_MODE_ONE -> R.drawable.repeat_one
                                    else -> R.drawable.repeat
                                }
                            ),
                            contentDescription = null,
                            tint = textBackgroundColor.copy(
                                alpha = if (repeatMode == Player.REPEAT_MODE_OFF) 0.6f else 1f
                            ),
                            modifier = Modifier.size(smallIcon)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PlayerTopActionsV3(
    mediaMetadata: MediaMetadata,
    textBackgroundColor: Color,
    currentSongLiked: Boolean,
    context: Context,
    playerConnection: PlayerConnection,
    onMoreOptions: () -> Unit
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(12.dp))
                .clickable {
                    ShareUtils.shareSong(
                        context = context,
                        videoId = mediaMetadata.id,
                        title = mediaMetadata.title,
                        positionMs = if (playerConnection.isLivePlayback.value) 0L else playerConnection.player.currentPosition
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(R.drawable.share),
                contentDescription = null,
                tint = textBackgroundColor.copy(alpha = 0.7f),
                modifier = Modifier.size(20.dp)
            )
        }
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(12.dp))
                .clickable { playerConnection.toggleLike() },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(
                    if (currentSongLiked) R.drawable.favorite
                    else R.drawable.favorite_border
                ),
                contentDescription = null,
                tint = if (currentSongLiked)
                    adaptiveLikedHeartColor(textBackgroundColor.luminance() > 0.5f).copy(alpha = 0.9f)
                else textBackgroundColor.copy(alpha = 0.7f),
                modifier = Modifier.size(20.dp)
            )
        }
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(12.dp))
                .clickable { onMoreOptions() },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(R.drawable.more_horiz),
                contentDescription = null,
                tint = textBackgroundColor.copy(alpha = 0.7f),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
fun PlayerPlaybackControlsV3(
    playbackState: Int,
    isPlaying: Boolean,
    isLoading: Boolean,
    repeatMode: Int,
    canSkipPrevious: Boolean,
    canSkipNext: Boolean,
    textBackgroundColor: Color,
    textButtonColor: Color,
    iconButtonColor: Color,
    playerConnection: PlayerConnection,
    shuffleModeEnabled: Boolean
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = PlayerHorizontalPadding)
    ) {
        Row(
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable {
                        playerConnection.toggleShuffle()
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(R.drawable.shuffle),
                    contentDescription = null,
                    tint = textBackgroundColor.copy(
                        alpha = if (shuffleModeEnabled) 1f else 0.4f
                    ),
                    modifier = Modifier.size(22.dp)
                )
            }

            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(textBackgroundColor.copy(alpha = 0.08f))
                    .clickable(enabled = canSkipPrevious) {
                        playerConnection.seekToPrevious()
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(R.drawable.skip_previous),
                    contentDescription = null,
                    tint = textBackgroundColor.copy(alpha = if (canSkipPrevious) 0.9f else 0.4f),
                    modifier = Modifier.size(26.dp)
                )
            }

            Box(
                modifier = Modifier
                    .size(70.dp)
                    .clip(RoundedCornerShape(50))
                    .background(textButtonColor)
                    .clickable {
                        if (playbackState == STATE_ENDED) {
                            playerConnection.player.seekTo(0, 0)
                            playerConnection.player.playWhenReady = true
                        } else {
                            playerConnection.togglePlayPause()
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                if (isLoading) {
                    androidx.compose.material3.CircularProgressIndicator(
                        modifier = Modifier.size(32.dp),
                        color = iconButtonColor,
                        strokeWidth = 2.5.dp
                    )
                } else {
                    Icon(
                        painter = painterResource(
                            when {
                                playbackState == STATE_ENDED -> R.drawable.replay
                                isPlaying -> R.drawable.pause
                                else -> R.drawable.play
                            }
                        ),
                        contentDescription = null,
                        tint = iconButtonColor,
                        modifier = Modifier.size(34.dp)
                    )
                }
            }

            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(textBackgroundColor.copy(alpha = 0.08f))
                    .clickable(enabled = canSkipNext) {
                        playerConnection.seekToNext()
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(R.drawable.skip_next),
                    contentDescription = null,
                    tint = textBackgroundColor.copy(alpha = if (canSkipNext) 0.9f else 0.4f),
                    modifier = Modifier.size(26.dp)
                )
            }

            val v3RepeatInteraction = remember { MutableInteractionSource() }
            val v3RepeatPressed by v3RepeatInteraction.collectIsPressedAsState()
            val v3RepeatCorner by animateDpAsState(
                targetValue = if (v3RepeatPressed) 6.dp else 20.dp,
                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
                label = "v3RepeatCorner"
            )
            val v3RepeatScale by animateFloatAsState(
                targetValue = if (v3RepeatPressed) 0.88f else 1f,
                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
                label = "v3RepeatScale"
            )
            Box(
                modifier = Modifier
                    .scale(v3RepeatScale)
                    .size(40.dp)
                    .clip(RoundedCornerShape(v3RepeatCorner))
                    .clickable(
                        interactionSource = v3RepeatInteraction,
                        indication = null
                    ) { playerConnection.toggleReplayMode() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(
                        when (repeatMode) {
                            Player.REPEAT_MODE_OFF, Player.REPEAT_MODE_ALL -> R.drawable.repeat
                            Player.REPEAT_MODE_ONE -> R.drawable.repeat_one
                            else -> R.drawable.repeat
                        }
                    ),
                    contentDescription = null,
                    tint = textBackgroundColor.copy(
                        alpha = if (repeatMode == Player.REPEAT_MODE_OFF) 0.4f else 1f
                    ),
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PlayerV1Artwork(
    onOpenFullscreenLyrics: () -> Unit,
    modifier: Modifier = Modifier,
    isPlayerExpanded: Boolean = true,
    isLandscape: Boolean = false,
    onOpenFullscreenVideo: () -> Unit = {},
    onOpenVideoQuality: () -> Unit = {},
) {
    val playerConnection = LocalPlayerConnection.current ?: return
    val context = LocalContext.current

    val mediaMetadata by playerConnection.mediaMetadata.collectAsState()
    val error by playerConnection.error.collectAsState()
    val queueTitle by playerConnection.queueTitle.collectAsState()

    val swipeThumbnail by rememberPreference(SwipeThumbnailKey, true)
    val canSkipPrevious by playerConnection.canSkipPrevious.collectAsState()
    val canSkipNext by playerConnection.canSkipNext.collectAsState()

    val playerBackground by rememberEnumPreference(
        key = PlayerBackgroundStyleKey,
        defaultValue = PlayerBackgroundStyle.DEFAULT
    )

    val (coverResolution) = rememberEnumPreference(
        key = CoverResolutionKey,
        defaultValue = CoverResolution.RES_1080
    )

    val isAppleMusicStyle =
        playerBackground == PlayerBackgroundStyle.APPLE_MUSIC ||
            playerBackground == PlayerBackgroundStyle.IMMERSIVE_ARTWORK

    var thumbnailCornerRadius by remember { mutableStateOf(16f) }
    LaunchedEffect(Unit) {
        thumbnailCornerRadius = AppConfig.getThumbnailCornerRadius(context)
    }

    val textBackgroundColor = when (playerBackground) {
        PlayerBackgroundStyle.DEFAULT -> MaterialTheme.colorScheme.onBackground
        else -> Color.White
    }

    val showsVideo = rememberShowsMusicVideo(mediaMetadata)
    val enableAnimatedArtwork by rememberPreference(EnableAnimatedArtworkKey, true)
    val animatedArtworkUrl = rememberAnimatedArtworkUrl(
        mediaMetadata = mediaMetadata,
        enabled = enableAnimatedArtwork && !isAppleMusicStyle && !showsVideo
    )
    val isFullscreenVideoActive = LocalIsFullscreenVideoActive.current
    val videoAspect by MusicVideoEngine.aspect.collectAsState()
    val animatedVideoAspect by animateFloatAsState(
        targetValue = if (showsVideo) videoAspect.coerceAtLeast(0.5f) else 1f,
        animationSpec = tween(durationMillis = 300),
        label = "v1ArtworkVideoAspect",
    )
    var videoRendered by remember(mediaMetadata?.id) { mutableStateOf(false) }

    val currentMediaItem = playerConnection.player.currentMediaItem
    val currentMediaId = mediaMetadata?.id ?: currentMediaItem?.mediaId
    val currentArtworkUrl = mediaMetadata?.thumbnailUrl
        ?: currentMediaItem?.mediaMetadata?.artworkUri?.toString()
    val showVideoOverlay = currentMediaId != null && showsVideo

    var showSeekEffect by remember { mutableStateOf(false) }
    var seekDirection by remember { mutableStateOf("") }

    LaunchedEffect(showSeekEffect, seekDirection) {
        if (showSeekEffect) {
            delay(1000)
            showSeekEffect = false
        }
    }

    Box(modifier = modifier) {
        AnimatedVisibility(
            visible = error == null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(rememberAppSystemBarsInsets().only(WindowInsetsSides.Top))
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                val playingFrom = queueTitle
                val shouldShowPlayingFrom = !isAppleMusicStyle && !isLandscape && !playingFrom.isNullOrBlank()
                var playingFromReady by remember { mutableStateOf(false) }
                LaunchedEffect(Unit) {
                    playingFromReady = true
                }

                AnimatedVisibility(
                    visible = shouldShowPlayingFrom && playingFromReady,
                    enter = slideInVertically(
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        ),
                        initialOffsetY = { -it }
                    ) + expandVertically(
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        ),
                        expandFrom = Alignment.Top
                    ) + fadeIn(animationSpec = tween(220)),
                    exit = slideOutVertically(
                        animationSpec = tween(180),
                        targetOffsetY = { -it }
                    ) + shrinkVertically(
                        animationSpec = tween(180),
                        shrinkTowards = Alignment.Top
                    ) + fadeOut(animationSpec = tween(160)),
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(horizontal = 32.dp, vertical = 12.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.playing_from),
                            style = MaterialTheme.typography.titleMedium,
                            color = textBackgroundColor
                        )

                        Spacer(modifier = Modifier.height(4.dp))
                        AnimatedContent(
                            targetState = playingFrom.orEmpty(),
                            transitionSpec = {
                                (slideInVertically(tween(220)) { -it / 2 } + fadeIn(tween(220)))
                                    .togetherWith(slideOutVertically(tween(150)) { it / 2 } + fadeOut(tween(150)))
                            },
                            label = "v1PlayingFromTitleAnim",
                        ) { titleText ->
                            Text(
                                text = titleText,
                                style = MaterialTheme.typography.titleMedium,
                                color = textBackgroundColor.copy(alpha = 0.8f),
                                maxLines = 1,
                                modifier = Modifier.basicMarquee()
                            )
                        }
                    }
                }

                if (!shouldShowPlayingFrom && !isLandscape) {
                    Spacer(modifier = Modifier.height(8.dp))
                }

                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = if (isLandscape) Alignment.Center else BiasAlignment(0f, -0.35f)
                ) {
                    val horizontalInset = if (isLandscape) 16.dp else 20.dp
                    val size = minOf(maxWidth - horizontalInset * 2, maxHeight - 8.dp).coerceAtLeast(120.dp)
                    val videoMaxWidth = (maxWidth - if (isLandscape) 28.dp else 24.dp).coerceAtLeast(120.dp)
                    val containerMaxHeight = maxHeight

                    val boxModifier = if (showVideoOverlay) {
                        val clampedHeight = (videoMaxWidth / animatedVideoAspect)
                            .coerceAtMost(
                                if (isLandscape) (containerMaxHeight - 16.dp).coerceAtLeast(120.dp)
                                else (containerMaxHeight - 8.dp).coerceAtLeast(120.dp)
                            )
                        val clampedWidth = (clampedHeight * animatedVideoAspect).coerceAtMost(videoMaxWidth)
                        Modifier.width(clampedWidth).height(clampedHeight)
                    } else {
                        Modifier.size(size)
                    }

                    val isLivePlayback by playerConnection.isLivePlayback.collectAsState()
                    val isLiveDvrSeekable by playerConnection.isLiveDvrSeekable.collectAsState()
                    val canDoubleTapSeek = !isLivePlayback || isLiveDvrSeekable

                    if (isAppleMusicStyle && !showVideoOverlay) {
                        Box(
                            modifier = Modifier
                                .size(size)
                                .pointerInput(canDoubleTapSeek) {
                                    detectTapGestures(
                                        onTap = { onOpenFullscreenLyrics() },
                                        onDoubleTap = if (canDoubleTapSeek) {
                                            { offset ->
                                                if (offset.x < maxWidth.toPx() / 2) {
                                                    playerConnection.rewind()
                                                    seekDirection = "-${playerConnection.seekIncrementMs / 1000}s"
                                                    showSeekEffect = true
                                                } else {
                                                    playerConnection.fastForward()
                                                    seekDirection = "+${playerConnection.seekIncrementMs / 1000}s"
                                                    showSeekEffect = true
                                                }
                                            }
                                        } else null
                                    )
                                }
                                .SwipeGesture(
                                    enabled = swipeThumbnail && isPlayerExpanded && !playerConnection.isGuestPlaybackRestricted,
                                    onSwipeLeft = { if (canSkipNext) playerConnection.seekToNext() },
                                    onSwipeRight = { if (canSkipPrevious) playerConnection.seekToPrevious() }
                                )
                        )
                    } else {
                        Box(
                            modifier = boxModifier
                                .clip(RoundedCornerShape(thumbnailCornerRadius.dp))
                                .background(
                                    if (showVideoOverlay) Color.Black
                                    else MaterialTheme.colorScheme.surfaceVariant
                                )
                                .pointerInput(canDoubleTapSeek) {
                                    detectTapGestures(
                                        onTap = { onOpenFullscreenLyrics() },
                                        onDoubleTap = if (canDoubleTapSeek) {
                                            { offset ->
                                                if (offset.x < maxWidth.toPx() / 2) {
                                                    playerConnection.rewind()
                                                    seekDirection = "-${playerConnection.seekIncrementMs / 1000}s"
                                                    showSeekEffect = true
                                                } else {
                                                    playerConnection.fastForward()
                                                    seekDirection = "+${playerConnection.seekIncrementMs / 1000}s"
                                                    showSeekEffect = true
                                                }
                                            }
                                        } else null
                                    )
                                }
                                .SwipeGesture(
                                    enabled = swipeThumbnail && isPlayerExpanded && !playerConnection.isGuestPlaybackRestricted,
                                    onSwipeLeft = { if (canSkipNext) playerConnection.seekToNext() },
                                    onSwipeRight = { if (canSkipPrevious) playerConnection.seekToPrevious() }
                                )
                        ) {
                            if (isAppleMusicStyle && showVideoOverlay && !videoRendered) {
                                VideoLoadingBackdrop(
                                    modifier = Modifier.fillMaxSize(),
                                    videoId = currentMediaId,
                                )
                            } else if (!isAppleMusicStyle && !(showVideoOverlay && videoRendered)) {
                                SubcomposeAsyncImage(
                                    model = ImageRequest.Builder(LocalContext.current)
                                        .data(currentArtworkUrl?.resize(coverResolution.size, coverResolution.size))
                                        .memoryCachePolicy(CachePolicy.ENABLED)
                                        .diskCachePolicy(CachePolicy.ENABLED)
                                        .networkCachePolicy(CachePolicy.ENABLED)
                                        .crossfade(true)
                                        .build(),
                                    contentDescription = stringResource(R.string.cover_art),
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                    loading = {
                                        Box(
                                            modifier = Modifier.fillMaxSize(),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            CircularWavyProgressIndicator(
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                )
                                if (animatedArtworkUrl != null && !showVideoOverlay) {
                                    AnimatedArtworkVideo(
                                        videoUrl = animatedArtworkUrl,
                                        isActive = isPlayerExpanded && !isFullscreenVideoActive,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }

                            if (showVideoOverlay && currentMediaId != null) {
                                AndroidMusicVideo(
                                    videoId = currentMediaId,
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
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = error != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 16.dp)
                .windowInsetsPadding(rememberAppSystemBarsInsets().only(WindowInsetsSides.Top))
        ) {
            error?.let { err ->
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

        AnimatedVisibility(
            visible = showSeekEffect,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Text(
                text = seekDirection,
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .background(Color.Black.copy(alpha = 0.7f), RoundedCornerShape(8.dp))
                    .padding(8.dp)
            )
        }
    }
}

private val DarkBgLikedHeartColor = darkColorScheme().error
private val LightBgLikedHeartColor = lightColorScheme().error

@Composable
internal fun adaptiveLikedHeartColor(onDarkBackground: Boolean): Color {
    val appIsDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    return when {
        onDarkBackground == appIsDark -> MaterialTheme.colorScheme.error
        onDarkBackground -> DarkBgLikedHeartColor
        else -> LightBgLikedHeartColor
    }
}