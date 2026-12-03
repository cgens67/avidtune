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
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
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
import coil.imageLoader
import coil.request.ImageRequest
import com.cgens67.avidtune.LocalDatabase
import com.cgens67.avidtune.LocalDownloadUtil
import com.cgens67.avidtune.LocalPlayerConnection
import com.cgens67.avidtune.R
import com.cgens67.avidtune.constants.CoverResolutionKey
import com.cgens67.avidtune.constants.DarkModeKey
import com.cgens67.avidtune.constants.DisableBlurKey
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
import com.cgens67.avidtune.ui.component.BottomSheet
import com.cgens67.avidtune.ui.component.BottomSheetState
import com.cgens67.avidtune.ui.component.LocalMenuState
import com.cgens67.avidtune.ui.component.PlayerSliderTrack
import com.cgens67.avidtune.ui.component.SponsorBlockOverlay
import com.cgens67.avidtune.ui.component.rememberBottomSheetState
import com.cgens67.avidtune.ui.menu.PlayerMenu
import com.cgens67.avidtune.ui.screens.settings.DarkMode
import com.cgens67.avidtune.ui.screens.settings.PlayerTextAlignment
import com.cgens67.avidtune.ui.theme.PlayerColorExtractor
import com.cgens67.avidtune.utils.ShareUtils
import com.cgens67.avidtune.utils.makeTimeString
import com.cgens67.avidtune.utils.rememberEnumPreference
import com.cgens67.avidtune.utils.rememberPreference
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.saket.squiggles.SquigglySlider
import kotlin.math.roundToInt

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

    val currentSkipSegments by playerConnection.currentSkipSegments.collectAsState()
    val sponsorBlockEnabled by playerConnection.sponsorBlockEnabled.collectAsState()

    val playerTextAlignment by rememberEnumPreference(
        PlayerTextAlignmentKey,
        PlayerTextAlignment.CENTER
    )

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
    val mediaMetadata by playerConnection.mediaMetadata.collectAsState()
    val currentSong by playerConnection.currentSong.collectAsState(initial = null)
    val currentSongLiked = currentSong?.song?.liked == true
    val repeatMode by playerConnection.repeatMode.collectAsState()

    val canSkipPrevious by playerConnection.canSkipPrevious.collectAsState()
    val canSkipNext by playerConnection.canSkipNext.collectAsState()

    val sliderStyle by rememberEnumPreference(SliderStyleKey, SliderStyle.SQUIGGLY)

    var position by rememberSaveable(playbackState) {
        mutableLongStateOf(playerConnection.player.currentPosition)
    }
    var duration by rememberSaveable(playbackState) {
        mutableLongStateOf(playerConnection.player.duration)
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

    val surfaceColor = MaterialTheme.colorScheme.surface
    val fallbackColorArgb = surfaceColor.toArgb()

    LaunchedEffect(mediaMetadata, playerBackground, fallbackColorArgb) {
        if (useBlackBackground && playerBackground != PlayerBackgroundStyle.BLUR) {
            gradientColors = listOf(Color.Black, Color.Black)
            return@LaunchedEffect
        }
        if (useBlackBackground && playerBackground != PlayerBackgroundStyle.GRADIENT && playerBackground != PlayerBackgroundStyle.APPLE_MUSIC && playerBackground != PlayerBackgroundStyle.IMMERSIVE_ARTWORK) {
            gradientColors = listOf(Color.Black, Color.Black)
            return@LaunchedEffect
        } else if (playerBackground == PlayerBackgroundStyle.GRADIENT || playerBackground == PlayerBackgroundStyle.APPLE_MUSIC || playerBackground == PlayerBackgroundStyle.IMMERSIVE_ARTWORK || playerBackground == PlayerBackgroundStyle.LIVE_MESH) {
            val thumbUrl = mediaMetadata?.thumbnailUrl ?: return@LaunchedEffect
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
                                .size(128, 128)
                                .allowHardware(false)
                                .build(),
                        ).drawable as? BitmapDrawable
                }.getOrNull()

                result?.bitmap?.let { bitmap ->
                    val palette = Palette.from(bitmap)
                        .maximumColorCount(8)
                        .resizeBitmapArea(100 * 100)
                        .generate()

                    val extractedColors = PlayerColorExtractor.extractGradientColors(
                        palette = palette,
                        fallbackColor = fallbackColorArgb
                    )

                    PlayerColorExtractor.gradientCache.put(thumbUrl, extractedColors)

                    withContext(Dispatchers.Main) {
                        gradientColors = extractedColors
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
        AlertDialog(
            properties = DialogProperties(usePlatformDefaultWidth = false),
            onDismissRequest = { showDetailsDialog = false },
            containerColor = if (useBlackBackground) Color.Black else AlertDialogDefaults.containerColor,
            icon = {
                Icon(
                    painter = painterResource(R.drawable.info),
                    contentDescription = null,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = { showDetailsDialog = false },
                ) {
                    Text(stringResource(android.R.string.ok))
                }
            },
            text = {
                Column(
                    modifier = Modifier
                        .sizeIn(minWidth = 280.dp, maxWidth = 560.dp)
                        .verticalScroll(rememberScrollState()),
                ) {
                    listOf(
                        stringResource(R.string.song_title) to mediaMetadata?.title,
                        stringResource(R.string.song_artists) to mediaMetadata?.artists?.joinToString { it.name },
                        stringResource(R.string.media_id) to mediaMetadata?.id,
                        "Itag" to currentFormat?.itag?.toString(),
                        stringResource(R.string.mime_type) to currentFormat?.mimeType,
                        stringResource(R.string.codecs) to currentFormat?.codecs,
                        stringResource(R.string.bitrate) to currentFormat?.bitrate?.let { "${it / 1000} Kbps" },
                        stringResource(R.string.sample_rate) to currentFormat?.sampleRate?.let { "$it Hz" },
                        stringResource(R.string.loudness) to currentFormat?.loudnessDb?.let { "$it dB" },
                        stringResource(R.string.volume) to "${(playerConnection.service.playerVolume.value * 100).toInt()}%",
                        stringResource(R.string.file_size) to currentFormat?.contentLength?.let {
                            Formatter.formatShortFileSize(context, it)
                        },
                    ).forEach { (label, text) ->
                        val displayText = text ?: stringResource(R.string.unknown)
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                        )
                        Text(
                            text = displayText,
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = {
                                    clipboardManager.setText(AnnotatedString(displayText))
                                    Toast.makeText(context, R.string.copied, Toast.LENGTH_SHORT).show()
                                },
                            ),
                        )
                        Spacer(Modifier.height(8.dp))
                    }
                }
            },
        )
    }

    val queueSheetState = rememberBottomSheetState(
        dismissedBound = QueuePeekHeight + WindowInsets.systemBars.asPaddingValues().calculateBottomPadding(),
        expandedBound = state.expandedBound,
    )

    LaunchedEffect(playbackState, isPlaying) {
        if (playbackState == STATE_READY) {
            position = playerConnection.player.currentPosition
            duration = playerConnection.player.duration
            if (isPlaying) {
                while (isActive) {
                    delay(150L)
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
                            isSheetVisibleProvider = { !state.isCollapsed },
                        )
                        if (playerBackground != PlayerBackgroundStyle.APPLE_MUSIC && playerBackground != PlayerBackgroundStyle.IMMERSIVE_ARTWORK) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.Black.copy(alpha = if (useDarkTheme) 0.3f else 0.45f))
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
                            isSheetVisibleProvider = { !state.isCollapsed },
                        )
                        if (playerBackground != PlayerBackgroundStyle.APPLE_MUSIC && playerBackground != PlayerBackgroundStyle.IMMERSIVE_ARTWORK) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.Black.copy(alpha = if (useDarkTheme) 0.3f else 0.45f))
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
                        isSheetVisibleProvider = { !state.isCollapsed },
                    )
                    if (playerBackground != PlayerBackgroundStyle.APPLE_MUSIC && playerBackground != PlayerBackgroundStyle.IMMERSIVE_ARTWORK) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = if (useDarkTheme) 0.3f else 0.45f))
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
                        .windowInsetsPadding(WindowInsets.systemBars.only(WindowInsetsSides.Horizontal))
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

                        Thumbnail(
                            sliderPositionProvider = { sliderPosition },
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
                            .windowInsetsPadding(WindowInsets.systemBars.only(WindowInsetsSides.Top)),
                    ) {
                        (resolvedV1Metadata ?: mediaMetadata)?.let { currentMetadata ->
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
                                        navController = navController,
                                        state = state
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
                                                positionMs = position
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
                                sponsorBlockEnabled = sponsorBlockEnabled
                            )

                            Spacer(Modifier.height(4.dp))

                            PlayerTimeLabelV4(
                                sliderPosition = sliderPosition,
                                position = position,
                                duration = duration,
                                textBackgroundColor = TextBackgroundColor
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
                        .windowInsetsPadding(WindowInsets.systemBars.only(WindowInsetsSides.Horizontal))
                        .padding(bottom = queueSheetState.collapsedBound),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.weight(1f),
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.nestedScroll(state.preUpPostDownNestedScrollConnection)
                        ) {
                            Thumbnail(
                                sliderPositionProvider = { sliderPosition },
                                onOpenFullscreenLyrics = onOpenFullscreenLyrics,
                                isPlayerExpanded = state.isExpanded,
                                onOpenFullscreenVideo = onOpenFullscreenVideo,
                                onOpenVideoQuality = { showVideoQualitySheet = true }
                            )
                        }
                    }

                    (resolvedV1Metadata ?: mediaMetadata)?.let { currentMetadata ->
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
                                    navController = navController,
                                    state = state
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
                                            positionMs = position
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
                            sponsorBlockEnabled = sponsorBlockEnabled
                        )

                        Spacer(Modifier.height(4.dp))

                        PlayerTimeLabelV4(
                            sliderPosition = sliderPosition,
                            position = position,
                            duration = duration,
                            textBackgroundColor = TextBackgroundColor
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
                                    .data(thumbnailUrl)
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
                        MaterialTheme.colorScheme.primary,
                        MaterialTheme.colorScheme.surfaceContainer
                    )
                    val gradientColorStops = if (displayColors.size >= 3) {
                        arrayOf(
                            0.0f to displayColors[0],
                            0.5f to displayColors[1],
                            1.0f to displayColors[2]
                        )
                    } else {
                        arrayOf(
                            0.0f to displayColors[0],
                            0.6f to displayColors[0].copy(alpha = 0.7f),
                            1.0f to Color.Black
                        )
                    }
                    Box(
                        Modifier
                            .fillMaxSize()
                            .background(Brush.verticalGradient(colorStops = gradientColorStops))
                            .background(Color.Black.copy(alpha = 0.2f))
                    )
                }
            }
            PlayerBackgroundStyle.APPLE_MUSIC -> {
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
                                    .data(thumbnailUrl)
                                    .allowHardware(true)
                                    .build(),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                filterQuality = androidx.compose.ui.graphics.FilterQuality.High,
                                modifier = Modifier.fillMaxSize()
                            )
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
                val isBgAnimating by remember(isPlaying) {
                    derivedStateOf { isPlaying && isSheetVisibleProvider() }
                }
                val coverScale = if (isBgAnimating) {
                    val immersiveTransition = rememberInfiniteTransition(label = "immersiveArtworkScale")
                    val maxCoverScale = 1.035f
                    val animatedScale by immersiveTransition.animateFloat(
                        initialValue = 1.0f,
                        targetValue = maxCoverScale,
                        animationSpec = infiniteRepeatable(
                            animation = tween(durationMillis = 8000, easing = FastOutSlowInEasing),
                            repeatMode = RepeatMode.Reverse
                        ),
                        label = "coverScale"
                    )
                    animatedScale
                } else {
                    1.0f
                }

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
                                            .data(thumbnailUrl)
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
                                            .data(thumbnailUrl)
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
            PlayerBackgroundStyle.LIVE_MESH -> {
                AnimatedContent(
                    targetState = mediaMetadata?.thumbnailUrl,
                    transitionSpec = {
                        fadeIn(tween(300)) togetherWith fadeOut(tween(300))
                    },
                    label = "liveMeshBackground"
                ) { thumbnailUrl ->
                    if (thumbnailUrl != null) {
                        val anchorRotation: Float
                        val fastRotation: Float
                        val slowRotation: Float
                        val isBgAnimating by remember(isPlaying) {
                            derivedStateOf { isPlaying && isSheetVisibleProvider() }
                        }
                        if (isBgAnimating) {
                            val infiniteTransition = rememberInfiniteTransition(label = "mesh")
                            val a by infiniteTransition.animateFloat(
                                initialValue = 0f, targetValue = -360f,
                                animationSpec = infiniteRepeatable(tween(80000, easing = LinearEasing), RepeatMode.Restart),
                                label = "anchor"
                            )
                            val f by infiniteTransition.animateFloat(
                                initialValue = 0f, targetValue = 360f,
                                animationSpec = infiniteRepeatable(tween(40000, easing = LinearEasing), RepeatMode.Restart),
                                label = "fast"
                            )
                            val s by infiniteTransition.animateFloat(
                                initialValue = 0f, targetValue = 360f,
                                animationSpec = infiniteRepeatable(tween(60000, easing = LinearEasing), RepeatMode.Restart),
                                label = "slow"
                            )
                            anchorRotation = a
                            fastRotation = f
                            slowRotation = s
                        } else {
                            anchorRotation = 0f
                            fastRotation = 35f
                            slowRotation = 140f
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
) {
    val sponsorFractions = remember(currentSkipSegments, duration, sponsorBlockEnabled) {
        if (!sponsorBlockEnabled || duration <= 0L) emptyList()
        else currentSkipSegments.map { (startMs, endMs) ->
            (startMs.toFloat() / duration).coerceIn(0f, 1f) to (endMs.toFloat() / duration).coerceIn(0f, 1f)
        }
    }
    val currentProgressFrac = if (duration > 0) ((sliderPosition ?: position).toFloat() / duration).coerceIn(0f, 1f) else 0f

    when (sliderStyle) {
        SliderStyle.EXPANDING -> {
            val trackInteractionSource = remember { MutableInteractionSource() }
            val isTrackDragged by trackInteractionSource.collectIsDraggedAsState()
            val isTrackPressed by trackInteractionSource.collectIsPressedAsState()
            val isTrackActive = isTrackDragged || isTrackPressed

            val trackHeight by animateDpAsState(
                targetValue = if (isTrackActive) 12.dp else 6.dp,
                animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium),
                label = "trackScale"
            )

            Slider(
                value = (sliderPosition ?: position).toFloat(),
                valueRange = 0f..(if (duration == C.TIME_UNSET) 0f else duration.toFloat()),
                onValueChange = { onValueChange(it.toLong()) },
                onValueChangeFinished = onValueChangeFinished,
                interactionSource = trackInteractionSource,
                thumb = { Spacer(modifier = Modifier.size(0.dp)) },
                track = { sliderState ->
                    PlayerSliderTrack(
                        sliderState = sliderState,
                        trackHeight = trackHeight,
                        colors = SliderDefaults.colors(
                            activeTrackColor = textBackgroundColor,
                            inactiveTrackColor = textBackgroundColor.copy(alpha = 0.3f),
                            thumbColor = textBackgroundColor
                        ),
                        sponsorSegments = sponsorFractions
                    )
                },
                modifier = Modifier.padding(horizontal = PlayerHorizontalPadding),
            )
        }
        SliderStyle.DEFAULT -> {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = PlayerHorizontalPadding)
            ) {
                Slider(
                    value = (sliderPosition ?: position).toFloat(),
                    valueRange = 0f..(if (duration == C.TIME_UNSET) 0f else duration.toFloat()),
                    onValueChange = { onValueChange(it.toLong()) },
                    onValueChangeFinished = onValueChangeFinished,
                    colors = SliderDefaults.colors(
                        activeTrackColor = textBackgroundColor,
                        inactiveTrackColor = textBackgroundColor.copy(alpha = 0.3f),
                        thumbColor = textBackgroundColor
                    ),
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
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = PlayerHorizontalPadding)
            ) {
                SquigglySlider(
                    value = (sliderPosition ?: position).toFloat(),
                    valueRange = 0f..(if (duration == C.TIME_UNSET) 0f else duration.toFloat()),
                    onValueChange = { onValueChange(it.toLong()) },
                    onValueChangeFinished = onValueChangeFinished,
                    colors = SliderDefaults.colors(
                        activeTrackColor = textBackgroundColor,
                        inactiveTrackColor = textBackgroundColor.copy(alpha = 0.3f),
                        thumbColor = textBackgroundColor
                    ),
                    squigglesSpec = SquigglySlider.SquigglesSpec(
                        amplitude = if (isPlaying) (4.dp).coerceAtLeast(2.dp) else 0.dp,
                        strokeWidth = 3.dp,
                        wavelength = 36.dp,
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                SponsorBlockOverlay(
                    sponsorSegments = sponsorFractions,
                    activeProgress = currentProgressFrac,
                    trackHeight = 3.dp,
                    thumbOffset = 10.dp
                )
            }
        }
        SliderStyle.SLIM -> {
            Slider(
                value = (sliderPosition ?: position).toFloat(),
                valueRange = 0f..(if (duration == C.TIME_UNSET) 0f else duration.toFloat()),
                onValueChange = { onValueChange(it.toLong()) },
                onValueChangeFinished = onValueChangeFinished,
                thumb = { Spacer(modifier = Modifier.size(0.dp)) },
                track = { sliderState ->
                    PlayerSliderTrack(
                        sliderState = sliderState,
                        colors = SliderDefaults.colors(
                            activeTrackColor = textBackgroundColor,
                            inactiveTrackColor = textBackgroundColor.copy(alpha = 0.3f),
                            thumbColor = textBackgroundColor
                        ),
                        trackHeight = 3.dp,
                        sponsorSegments = sponsorFractions
                    )
                },
                modifier = Modifier.padding(horizontal = PlayerHorizontalPadding)
            )
        }
    }
}

@Composable
fun PlayerTimeLabelV4(
    sliderPosition: Long?,
    position: Long,
    duration: Long,
    textBackgroundColor: Color,
) {
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = PlayerHorizontalPadding + 4.dp),
    ) {
        Text(
            text = makeTimeString(sliderPosition ?: position),
            style = MaterialTheme.typography.labelMedium,
            color = textBackgroundColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )

        Text(
            text = if (duration != C.TIME_UNSET) makeTimeString(duration) else "",
            style = MaterialTheme.typography.labelMedium,
            color = textBackgroundColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class, androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun PlayerTitleSection(
    mediaMetadata: MediaMetadata,
    textBackgroundColor: Color,
    navController: NavController,
    state: BottomSheetState,
) {
    val clipboardManager = androidx.compose.ui.platform.LocalClipboardManager.current
    val context = LocalContext.current

    AnimatedContent(
        targetState = mediaMetadata.title,
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        label = "",
    ) { title ->
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            color = textBackgroundColor,
            modifier = Modifier
                .basicMarquee(iterations = 1, initialDelayMillis = 3000, velocity = 30.dp)
                .combinedClickable(
                    enabled = true,
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() },
                    onClick = {
                        if (mediaMetadata.album != null) {
                            state.collapseSoft()
                            navController.navigate("album/${mediaMetadata.album.id}")
                        }
                    },
                    onLongClick = {
                        clipboardManager.setText(AnnotatedString(title))
                        Toast.makeText(context, R.string.copied, Toast.LENGTH_SHORT).show()
                    }
                ),
        )
    }

    Spacer(Modifier.height(6.dp))

    val annotatedString = buildAnnotatedString {
        mediaMetadata.artists.forEachIndexed { index, artist ->
            val tag = "artist_${artist.id.orEmpty()}"
            pushStringAnnotation(tag = tag, annotation = artist.id.orEmpty())
            withStyle(SpanStyle(color = textBackgroundColor, fontSize = 16.sp)) {
                append(artist.name)
            }
            pop()
            if (index != mediaMetadata.artists.lastIndex) append(", ")
        }
    }

    val explicitTransitionState = remember { MutableTransitionState(mediaMetadata.explicit) }
    LaunchedEffect(mediaMetadata.explicit) {
        explicitTransitionState.targetState = mediaMetadata.explicit
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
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
                tint = textBackgroundColor,
                modifier = Modifier
                    .padding(end = 6.dp)
                    .size(18.dp)
            )
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .basicMarquee()
                .padding(end = 12.dp)
        ) {
            var layoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }
            var clickOffset by remember { mutableStateOf<Offset?>(null) }
            Text(
                text = annotatedString,
                style = MaterialTheme.typography.titleMedium.copy(color = textBackgroundColor),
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
                            if (tapPosition != null && layout != null) {
                                val offset = layout.getOffsetForPosition(tapPosition)
                                annotatedString.getStringAnnotations(offset, offset)
                                    .firstOrNull()
                                    ?.let { ann ->
                                        val artistId = ann.item
                                        if (artistId.isNotBlank()) {
                                            navController.navigate("artist/$artistId")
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
        Surface(
            onClick = onShare,
            shape = RoundedCornerShape(14.dp),
            color = textBackgroundColor.copy(alpha = 0.12f),
            modifier = Modifier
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

        Surface(
            onClick = onToggleLike,
            shape = RoundedCornerShape(14.dp),
            color = if (currentSongLiked)
                MaterialTheme.colorScheme.error.copy(alpha = 0.25f)
            else textBackgroundColor.copy(alpha = 0.12f),
            modifier = Modifier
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
                        MaterialTheme.colorScheme.error
                    else textBackgroundColor,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        Surface(
            onClick = onMoreOptions,
            shape = RoundedCornerShape(14.dp),
            color = textBackgroundColor.copy(alpha = 0.12f),
            modifier = Modifier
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
                    shape = RoundedCornerShape(smallRadius),
                    color = textBackgroundColor.copy(
                        alpha = if (shuffleModeEnabled) 0.2f else 0.08f
                    ),
                    modifier = Modifier.size(small)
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
                    shape = RoundedCornerShape(largeRadius),
                    color = textBackgroundColor.copy(alpha = 0.15f),
                    modifier = Modifier.size(large)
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
                shape = RoundedCornerShape(28.dp),
                color = textButtonColor,
                modifier = Modifier
                    .padding(horizontal = 20.dp)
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
                    shape = RoundedCornerShape(largeRadius),
                    color = textBackgroundColor.copy(alpha = 0.15f),
                    modifier = Modifier.size(large)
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
                    shape = RoundedCornerShape(smallRadius),
                    color = textBackgroundColor.copy(
                        alpha = if (repeatMode != Player.REPEAT_MODE_OFF) 0.2f else 0.08f
                    ),
                    modifier = Modifier.size(small)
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
                        positionMs = playerConnection.player.currentPosition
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
                    MaterialTheme.colorScheme.error.copy(alpha = 0.9f)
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

            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { playerConnection.toggleReplayMode() },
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