@file:OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalMaterial3Api::class)

package com.cgens67.avidtune.ui.player

import android.app.Activity
import android.content.Context
import android.content.res.Configuration
import android.media.AudioManager
import android.os.Build
import android.provider.Settings
import android.view.ViewTreeObserver
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateOffsetAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.BrightnessHigh
import androidx.compose.material.icons.rounded.BrightnessLow
import androidx.compose.material.icons.rounded.BrightnessMedium
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.ZoomOutMap
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import com.cgens67.avidtune.ui.component.LiveStatusBadge
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.toShape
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.C
import androidx.media3.common.Player
import com.cgens67.avidtune.LocalPlayerConnection
import com.cgens67.avidtune.R
import com.cgens67.avidtune.ui.component.PlayerSliderTrack
import com.cgens67.avidtune.utils.makeTimeString
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.roundToInt

private const val VIDEO_CONTROLS_IDLE_MS = 3_500L

private enum class VideoDragGestureMode {
    BRIGHTNESS,
    VOLUME,
}

@Composable
internal fun HideSystemBars(hidden: Boolean) {
    val view = LocalView.current
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(view, lifecycleOwner, hidden) {
        val window = (view.context as? Activity)?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        val prevBehavior = controller?.systemBarsBehavior
        val prevCutoutMode =
            if (window != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                window.attributes.layoutInDisplayCutoutMode
            } else {
                null
            }

        fun applyHidden() {
            if (controller == null || window == null) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val targetCutoutMode =
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
                    } else {
                        WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                    }
                if (window.attributes.layoutInDisplayCutoutMode != targetCutoutMode) {
                    val attrs = window.attributes
                    attrs.layoutInDisplayCutoutMode = targetCutoutMode
                    window.attributes = attrs
                }
            }
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.systemBars())
        }

        if (controller != null && window != null && hidden) {
            applyHidden()
        }

        val lifecycleObserver =
            if (hidden) {
                LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_RESUME) {
                        applyHidden()
                    }
                }.also { lifecycleOwner.lifecycle.addObserver(it) }
            } else {
                null
            }

        val focusListener =
            if (hidden) {
                ViewTreeObserver.OnWindowFocusChangeListener { hasFocus ->
                    if (hasFocus) {
                        applyHidden()
                    }
                }.also { view.viewTreeObserver.addOnWindowFocusChangeListener(it) }
            } else {
                null
            }

        onDispose {
            lifecycleObserver?.let { lifecycleOwner.lifecycle.removeObserver(it) }
            focusListener?.let {
                if (view.viewTreeObserver.isAlive) {
                    view.viewTreeObserver.removeOnWindowFocusChangeListener(it)
                }
            }
            if (controller != null && hidden) {
                controller.show(WindowInsetsCompat.Type.systemBars())
                if (prevBehavior != null) {
                    controller.systemBarsBehavior = prevBehavior
                }
                if (window != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && prevCutoutMode != null) {
                    if (window.attributes.layoutInDisplayCutoutMode != prevCutoutMode) {
                        val attrs = window.attributes
                        attrs.layoutInDisplayCutoutMode = prevCutoutMode
                        window.attributes = attrs
                    }
                }
            }
        }
    }
}

@Composable
private fun MorphingPillSurface(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    restingCorner: Dp = 24.dp,
    pressedCorner: Dp = 12.dp,
    containerColor: Color,
    contentColor: Color,
    border: BorderStroke? = null,
    pressedScale: Float = 0.93f,
    content: @Composable BoxScope.() -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "morphPillScale",
    )
    val corner by animateDpAsState(
        targetValue = if (isPressed && enabled) pressedCorner else restingCorner,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "morphPillCorner",
    )

    Surface(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(corner.coerceAtLeast(0.dp)),
        color = containerColor,
        contentColor = contentColor,
        border = border,
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .alpha(if (enabled) 1f else 0.4f),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.fillMaxSize(),
            content = content,
        )
    }
}

@Composable
private fun ExpressiveActionPill(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    startCorner: Dp = 28.dp,
    endCorner: Dp = 28.dp,
    pressedCorner: Dp = 12.dp,
    containerColor: Color,
    contentColor: Color,
    border: BorderStroke? = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
    content: @Composable BoxScope.() -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val animatedStart by animateDpAsState(
        targetValue = if (isPressed && enabled) pressedCorner else startCorner,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "expressiveStartCorner",
    )
    val animatedEnd by animateDpAsState(
        targetValue = if (isPressed && enabled) pressedCorner else endCorner,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "expressiveEndCorner",
    )
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.92f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "expressiveActionScale",
    )

    Surface(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(
            topStart = animatedStart,
            bottomStart = animatedStart,
            topEnd = animatedEnd,
            bottomEnd = animatedEnd,
        ),
        color = containerColor,
        contentColor = contentColor,
        border = border,
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .alpha(if (enabled) 1f else 0.38f),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.fillMaxSize(),
            content = content,
        )
    }
}

@Composable
internal fun FullscreenVideoPlayer(
    onExitFullscreen: () -> Unit,
    modifier: Modifier = Modifier,
    active: Boolean = true,
) {
    val playerConnection = LocalPlayerConnection.current ?: return
    val mediaMetadata by playerConnection.mediaMetadata.collectAsState()
    val isPlaying by playerConnection.isPlaying.collectAsState()
    val playbackState by playerConnection.playbackState.collectAsState()
    val canSkipPrevious by playerConnection.canSkipPrevious.collectAsState()
    val canSkipNext by playerConnection.canSkipNext.collectAsState()
    val currentSkipSegments by playerConnection.currentSkipSegments.collectAsState()
    val sponsorBlockEnabled by playerConnection.sponsorBlockEnabled.collectAsState()
    val error by playerConnection.error.collectAsState()

    val currentMetadata = mediaMetadata
    val showsVideo = rememberShowsMusicVideo(currentMetadata)

    LaunchedEffect(currentMetadata?.id, showsVideo) {
        if (currentMetadata == null || !showsVideo) {
            onExitFullscreen()
        }
    }

    if (currentMetadata == null) return

    BackHandler(enabled = active, onBack = onExitFullscreen)

    var rendered by remember(currentMetadata.id) { mutableStateOf(false) }
    val failedVideoIds by MusicVideoEngine.failedVideoIds.collectAsState()
    val isVideoFailed = currentMetadata.id in failedVideoIds && !rendered
    var controlsShown by remember { mutableStateOf(true) }
    var touches by remember { mutableIntStateOf(0) }
    var showQualitySheet by rememberSaveable { mutableStateOf(false) }
    var showSeekFeedback by remember { mutableStateOf(false) }
    var seekDirectionText by remember { mutableStateOf("") }
    var seekIsRewind by remember { mutableStateOf(false) }
    var seekFeedbackNonce by remember { mutableIntStateOf(0) }

    var zoomScale by remember(currentMetadata.id) { mutableFloatStateOf(1f) }
    var panOffset by remember(currentMetadata.id) { mutableStateOf(Offset.Zero) }
    val animatedZoomScale by animateFloatAsState(
        targetValue = zoomScale,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessHigh,
        ),
        label = "fullscreenVideoZoomScale",
    )
    val animatedPanOffset by animateOffsetAsState(
        targetValue = panOffset,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessHigh,
        ),
        label = "fullscreenVideoPanOffset",
    )

    val context = LocalContext.current
    val view = LocalView.current
    val audioManager = remember(context) {
        context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    }

    var activeGestureMode by remember { mutableStateOf<VideoDragGestureMode?>(null) }
    var gestureHudVisible by remember { mutableStateOf(false) }
    var gestureHudLevel by remember { mutableFloatStateOf(0.5f) }
    var gestureHudNonce by remember { mutableIntStateOf(0) }
    var isDraggingGesture by remember { mutableStateOf(false) }

    DisposableEffect(view, active) {
        val window = (view.context as? Activity)?.window
        val previousBrightness = window?.attributes?.screenBrightness
            ?: WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
        onDispose {
            if (window != null) {
                val attrs = window.attributes
                attrs.screenBrightness = previousBrightness
                window.attributes = attrs
            }
        }
    }

    LaunchedEffect(gestureHudVisible, gestureHudNonce, isDraggingGesture) {
        if (gestureHudVisible && !isDraggingGesture) {
            delay(1_000L)
            gestureHudVisible = false
        }
    }

    var position by remember(playbackState) { mutableLongStateOf(playerConnection.player.currentPosition.coerceAtLeast(0L)) }
    var duration by remember(playbackState) {
        val raw = playerConnection.player.duration
        mutableLongStateOf(if (raw == C.TIME_UNSET || raw < 0L) 0L else raw)
    }
    val isLivePlayback by playerConnection.isLivePlayback.collectAsState()
    val isLiveDvrSeekable by playerConnection.isLiveDvrSeekable.collectAsState()
    var sliderPosition by remember { mutableStateOf<Long?>(null) }

    LaunchedEffect(active, controlsShown, playbackState, isPlaying, sliderPosition == null) {
        if (sliderPosition == null) {
            val rawDuration = playerConnection.player.duration
            position = playerConnection.player.currentPosition.coerceAtLeast(0L)
            duration = if (rawDuration == C.TIME_UNSET || rawDuration < 0L) 0L else rawDuration
        }
        if (active && controlsShown && isPlaying && sliderPosition == null) {
            while (isActive) {
                delay(250L)
                val rawDuration = playerConnection.player.duration
                position = playerConnection.player.currentPosition.coerceAtLeast(0L)
                duration = if (rawDuration == C.TIME_UNSET || rawDuration < 0L) 0L else rawDuration
            }
        }
    }

    LaunchedEffect(controlsShown, isPlaying, touches, showQualitySheet, sliderPosition) {
        if (controlsShown && isPlaying && !showQualitySheet && sliderPosition == null) {
            delay(VIDEO_CONTROLS_IDLE_MS)
            controlsShown = false
        }
    }

    LaunchedEffect(showSeekFeedback, seekFeedbackNonce) {
        if (showSeekFeedback) {
            delay(800)
            showSeekFeedback = false
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .pointerInput(currentMetadata.id) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    var pastTouchSlop = false
                    var totalPan = Offset.Zero
                    do {
                        val event = awaitPointerEvent()
                        val canceled = event.changes.any { it.isConsumed }
                        if (!canceled) {
                            val pressedCount = event.changes.count { it.pressed }
                            if (pressedCount >= 2) {
                                val zoomChange = event.calculateZoom()
                                val panChange = event.calculatePan()
                                val newScale = (zoomScale * zoomChange).coerceIn(1f, 3.5f)
                                zoomScale = newScale
                                if (newScale <= 1.02f) {
                                    panOffset = Offset.Zero
                                } else {
                                    val maxX = (size.width * (newScale - 1f)) / 2f
                                    val maxY = (size.height * (newScale - 1f)) / 2f
                                    panOffset = Offset(
                                        x = (panOffset.x + panChange.x).coerceIn(-maxX, maxX),
                                        y = (panOffset.y + panChange.y).coerceIn(-maxY, maxY),
                                    )
                                }
                                event.changes.forEach { if (it.positionChanged()) it.consume() }
                                touches++
                                pastTouchSlop = true
                            } else if (zoomScale > 1.02f && pressedCount == 1) {
                                val panChange = event.calculatePan()
                                if (!pastTouchSlop) {
                                    totalPan += panChange
                                    if (totalPan.getDistance() > viewConfiguration.touchSlop) {
                                        pastTouchSlop = true
                                    }
                                }
                                if (pastTouchSlop) {
                                    val maxX = (size.width * (zoomScale - 1f)) / 2f
                                    val maxY = (size.height * (zoomScale - 1f)) / 2f
                                    panOffset = Offset(
                                        x = (panOffset.x + panChange.x).coerceIn(-maxX, maxX),
                                        y = (panOffset.y + panChange.y).coerceIn(-maxY, maxY),
                                    )
                                    event.changes.forEach { if (it.positionChanged()) it.consume() }
                                    touches++
                                }
                            }
                        }
                    } while (event.changes.any { it.pressed })
                    if (zoomScale <= 1.02f) {
                        zoomScale = 1f
                        panOffset = Offset.Zero
                    }
                }
            }
            .pointerInput(isLivePlayback, isLiveDvrSeekable) {
                detectTapGestures(
                    onTap = { controlsShown = !controlsShown },
                    onDoubleTap = { offset ->
                        if (!playerConnection.isGuestPlaybackRestricted && !isLivePlayback) {
                            val isLeft = offset.x < size.width / 2f
                            if (isLeft) {
                                playerConnection.rewind()
                                seekDirectionText = "-${playerConnection.seekIncrementMs / 1000}s"
                            } else {
                                playerConnection.fastForward()
                                seekDirectionText = "+${playerConnection.seekIncrementMs / 1000}s"
                            }
                            position = playerConnection.player.currentPosition.coerceAtLeast(0L)
                            seekIsRewind = isLeft
                            showSeekFeedback = true
                            seekFeedbackNonce++
                        }
                    }
                )
            }
            .pointerInput(audioManager, view) {
                var draggingMode: VideoDragGestureMode? = null
                var currentLevel = 0.5f
                var lastVolumeStep = -1

                detectVerticalDragGestures(
                    onDragStart = { startOffset ->
                        val edgeGuardPx = 32.dp.toPx()
                        if (startOffset.y < edgeGuardPx || startOffset.y > size.height - edgeGuardPx) {
                            draggingMode = null
                            return@detectVerticalDragGestures
                        }
                        val isLeft = startOffset.x < size.width / 2f
                        draggingMode = if (isLeft) {
                            val window = (view.context as? Activity)?.window
                            val winBrightness = window?.attributes?.screenBrightness
                                ?: WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                            currentLevel = if (winBrightness in 0f..1f) {
                                winBrightness.coerceIn(0.01f, 1f)
                            } else {
                                val systemBrightness = runCatching {
                                    Settings.System.getInt(
                                        context.contentResolver,
                                        Settings.System.SCREEN_BRIGHTNESS,
                                        128
                                    )
                                }.getOrDefault(128)
                                (systemBrightness / 255f).coerceIn(0.01f, 1f)
                            }
                            VideoDragGestureMode.BRIGHTNESS
                        } else {
                            val maxVolume = audioManager
                                .getStreamMaxVolume(AudioManager.STREAM_MUSIC)
                                .coerceAtLeast(1)
                            val curVolume = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
                            lastVolumeStep = curVolume
                            currentLevel = (curVolume.toFloat() / maxVolume).coerceIn(0f, 1f)
                            VideoDragGestureMode.VOLUME
                        }
                        isDraggingGesture = true
                        activeGestureMode = draggingMode
                        gestureHudLevel = currentLevel
                        gestureHudVisible = true
                        gestureHudNonce++
                    },
                    onVerticalDrag = { change, dragAmount ->
                        val mode = draggingMode ?: return@detectVerticalDragGestures
                        change.consume()
                        val dragRangePx = (size.height * 0.65f).coerceAtLeast(240f)
                        when (mode) {
                            VideoDragGestureMode.BRIGHTNESS -> {
                                currentLevel = (currentLevel - (dragAmount / dragRangePx)).coerceIn(0.01f, 1f)
                                val window = (view.context as? Activity)?.window
                                if (window != null) {
                                    val attrs = window.attributes
                                    attrs.screenBrightness = currentLevel
                                    window.attributes = attrs
                                }
                            }
                            VideoDragGestureMode.VOLUME -> {
                                currentLevel = (currentLevel - (dragAmount / dragRangePx)).coerceIn(0f, 1f)
                                val maxVolume = audioManager
                                    .getStreamMaxVolume(AudioManager.STREAM_MUSIC)
                                    .coerceAtLeast(1)
                                val targetVolume = (currentLevel * maxVolume).roundToInt().coerceIn(0, maxVolume)
                                if (targetVolume != lastVolumeStep) {
                                    lastVolumeStep = targetVolume
                                    audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, targetVolume, 0)
                                }
                            }
                        }
                        gestureHudLevel = currentLevel
                        gestureHudVisible = true
                        gestureHudNonce++
                    },
                    onDragEnd = {
                        draggingMode = null
                        isDraggingGesture = false
                        gestureHudNonce++
                    },
                    onDragCancel = {
                        draggingMode = null
                        isDraggingGesture = false
                        gestureHudNonce++
                    },
                )
            },
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clipToBounds(),
        ) {
            if (!rendered) {
                VideoLoadingBackdrop(
                    modifier = Modifier.fillMaxSize(),
                    videoId = currentMetadata.id,
                )
            }

            AndroidMusicVideo(
                videoId = currentMetadata.id,
                fit = true,
                onRenderedChanged = { rendered = it },
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = animatedZoomScale
                        scaleY = animatedZoomScale
                        translationX = animatedPanOffset.x
                        translationY = animatedPanOffset.y
                    },
                priority = 2,
                showErrorOverlay = !controlsShown,
                showLoadingOverlay = false,
                enablePinchZoom = false,
            )
        }

        AnimatedVisibility(
            visible = controlsShown,
            enter = fadeIn(tween(220)),
            exit = fadeOut(tween(280)),
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Black.copy(alpha = 0.72f),
                            0.28f to Color.Transparent,
                            0.58f to Color.Transparent,
                            1f to Color.Black.copy(alpha = 0.84f),
                        ),
                    )
                    .pointerInput(Unit) {
                        awaitPointerEventScope {
                            while (true) {
                                awaitPointerEvent(PointerEventPass.Initial)
                                touches++
                            }
                        }
                    }
                    .windowInsetsPadding(WindowInsets.displayCutout)
                    .windowInsetsPadding(com.cgens67.avidtune.rememberAppSystemBarsInsets().only(WindowInsetsSides.Bottom))
                    .padding(horizontal = 24.dp, vertical = 16.dp),
            ) {
                // Expressive Top Header & Floating Pill Action Cluster
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = currentMetadata.title,
                            color = Color.White,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.basicMarquee(),
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = currentMetadata.artists.joinToString { it.name },
                            color = Color.White.copy(alpha = 0.78f),
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    VideoCornerControls(
                        fullscreen = true,
                        onToggleFullscreen = onExitFullscreen,
                        onOpenQuality = { showQualitySheet = true },
                    )
                }

                // M3 Expressive Center Morphing Transport Controls or Error Banner
                if (error != null) {
                    Box(
                        Modifier
                            .align(Alignment.Center)
                            .widthIn(max = 460.dp)
                    ) {
                        PlaybackError(
                            error = error!!,
                            mediaId = currentMetadata.id,
                            retry = {
                                playerConnection.player.prepare()
                                playerConnection.player.play()
                            }
                        )
                    }
                } else {
                    BoxWithConstraints(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center,
                    ) {
                        val showSeekPair = maxWidth >= 380.dp && !playerConnection.isGuestPlaybackRestricted && !isLivePlayback
                        val heroInteraction = remember { MutableInteractionSource() }
                        val isHeroPressed by heroInteraction.collectIsPressedAsState()

                        val heroWidth by animateDpAsState(
                            targetValue = when {
                                isHeroPressed -> 86.dp
                                isPlaying -> 92.dp
                                else -> 78.dp
                            },
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMediumLow,
                            ),
                            label = "heroWidthMorph",
                        )
                        val heroCorner by animateDpAsState(
                            targetValue = when {
                                isHeroPressed -> 16.dp
                                isPlaying -> 24.dp
                                else -> 39.dp
                            },
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMediumLow,
                            ),
                            label = "heroCornerMorph",
                        )
                        val heroScale by animateFloatAsState(
                            targetValue = if (isHeroPressed) 0.93f else 1f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMedium,
                            ),
                            label = "heroScale",
                        )
                        val heroContainerColor by animateColorAsState(
                            targetValue = if (isPlaying) {
                                MaterialTheme.colorScheme.secondaryContainer
                            } else {
                                MaterialTheme.colorScheme.primaryContainer
                            },
                            animationSpec = tween(260),
                            label = "heroContainerColor",
                        )
                        val heroContentColor by animateColorAsState(
                            targetValue = if (isPlaying) {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            } else {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            },
                            animationSpec = tween(260),
                            label = "heroContentColor",
                        )

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (showSeekPair) {
                                // Connected Leading Group: [ Skip Previous | Rewind ]
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    ExpressiveActionPill(
                                        onClick = { playerConnection.seekToPrevious() },
                                        enabled = canSkipPrevious && !playerConnection.isGuestPlaybackRestricted,
                                        startCorner = 28.dp,
                                        endCorner = 10.dp,
                                        pressedCorner = 14.dp,
                                        containerColor = Color.White.copy(alpha = 0.16f),
                                        contentColor = Color.White,
                                        modifier = Modifier
                                            .size(width = 56.dp, height = 56.dp)
                                            .testTag("fullscreen_video_prev"),
                                    ) {
                                        Icon(
                                            painter = painterResource(R.drawable.skip_previous),
                                            contentDescription = null,
                                            modifier = Modifier.size(28.dp),
                                        )
                                    }

                                    ExpressiveActionPill(
                                        onClick = {
                                            playerConnection.rewind()
                                            position = playerConnection.player.currentPosition.coerceAtLeast(0L)
                                            seekDirectionText = "-${playerConnection.seekIncrementMs / 1000}s"
                                            seekIsRewind = true
                                            showSeekFeedback = true
                                            seekFeedbackNonce++
                                        },
                                        enabled = !playerConnection.isGuestPlaybackRestricted,
                                        startCorner = 10.dp,
                                        endCorner = 28.dp,
                                        pressedCorner = 14.dp,
                                        containerColor = Color.White.copy(alpha = 0.16f),
                                        contentColor = Color.White,
                                        modifier = Modifier
                                            .size(width = 52.dp, height = 56.dp)
                                            .testTag("fullscreen_video_rewind"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.FastRewind,
                                            contentDescription = null,
                                            modifier = Modifier.size(26.dp),
                                        )
                                    }
                                }
                            } else {
                                ExpressiveActionPill(
                                    onClick = { playerConnection.seekToPrevious() },
                                    enabled = canSkipPrevious && !playerConnection.isGuestPlaybackRestricted,
                                    startCorner = 28.dp,
                                    endCorner = 28.dp,
                                    pressedCorner = 14.dp,
                                    containerColor = Color.White.copy(alpha = 0.18f),
                                    contentColor = Color.White,
                                    modifier = Modifier
                                        .size(width = 60.dp, height = 56.dp)
                                        .testTag("fullscreen_video_prev"),
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.skip_previous),
                                        contentDescription = null,
                                        modifier = Modifier.size(30.dp),
                                    )
                                }
                            }

                            // Hero Play/Pause/Replay Shape-Morphing Pill
                            Surface(
                                onClick = {
                                    if (playbackState == Player.STATE_ENDED) {
                                        playerConnection.player.seekTo(0, 0)
                                        playerConnection.player.playWhenReady = true
                                    } else {
                                        playerConnection.togglePlayPause()
                                    }
                                },
                                enabled = !playerConnection.isGuestPlaybackRestricted,
                                interactionSource = heroInteraction,
                                shape = RoundedCornerShape(heroCorner),
                                color = heroContainerColor,
                                contentColor = heroContentColor,
                                shadowElevation = 8.dp,
                                modifier = Modifier
                                    .size(width = heroWidth, height = 78.dp)
                                    .graphicsLayer {
                                        scaleX = heroScale
                                        scaleY = heroScale
                                    }
                                    .testTag("fullscreen_video_play_pause"),
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                    if (playbackState == Player.STATE_BUFFERING) {
                                        CircularWavyProgressIndicator(
                                            color = heroContentColor,
                                            modifier = Modifier.size(36.dp),
                                        )
                                    } else {
                                        AnimatedContent(
                                            targetState = when {
                                                playbackState == Player.STATE_ENDED -> 2
                                                isPlaying -> 1
                                                else -> 0
                                            },
                                            transitionSpec = {
                                                (fadeIn(tween(180)) + scaleIn(initialScale = 0.72f)) togetherWith
                                                    (fadeOut(tween(140)) + scaleOut(targetScale = 0.72f))
                                            },
                                            label = "heroPlayPauseIcon",
                                        ) { mode ->
                                            Icon(
                                                painter = painterResource(
                                                    when (mode) {
                                                        2 -> R.drawable.replay
                                                        1 -> R.drawable.pause
                                                        else -> R.drawable.play
                                                    }
                                                ),
                                                contentDescription = stringResource(
                                                    if (isPlaying) R.string.media3_controls_pause_description else R.string.play
                                                ),
                                                modifier = Modifier.size(38.dp),
                                            )
                                        }
                                    }
                                }
                            }

                            if (showSeekPair) {
                                // Connected Trailing Group: [ Fast Forward | Skip Next ]
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    ExpressiveActionPill(
                                        onClick = {
                                            playerConnection.fastForward()
                                            position = playerConnection.player.currentPosition.coerceAtLeast(0L)
                                            seekDirectionText = "+${playerConnection.seekIncrementMs / 1000}s"
                                            seekIsRewind = false
                                            showSeekFeedback = true
                                            seekFeedbackNonce++
                                        },
                                        enabled = !playerConnection.isGuestPlaybackRestricted,
                                        startCorner = 28.dp,
                                        endCorner = 10.dp,
                                        pressedCorner = 14.dp,
                                        containerColor = Color.White.copy(alpha = 0.16f),
                                        contentColor = Color.White,
                                        modifier = Modifier
                                            .size(width = 52.dp, height = 56.dp)
                                            .testTag("fullscreen_video_forward"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.FastForward,
                                            contentDescription = null,
                                            modifier = Modifier.size(26.dp),
                                        )
                                    }

                                    ExpressiveActionPill(
                                        onClick = { playerConnection.seekToNext() },
                                        enabled = canSkipNext && !playerConnection.isGuestPlaybackRestricted,
                                        startCorner = 10.dp,
                                        endCorner = 28.dp,
                                        pressedCorner = 14.dp,
                                        containerColor = Color.White.copy(alpha = 0.16f),
                                        contentColor = Color.White,
                                        modifier = Modifier
                                            .size(width = 56.dp, height = 56.dp)
                                            .testTag("fullscreen_video_next"),
                                    ) {
                                        Icon(
                                            painter = painterResource(R.drawable.skip_next),
                                            contentDescription = null,
                                            modifier = Modifier.size(28.dp),
                                        )
                                    }
                                }
                            } else {
                                ExpressiveActionPill(
                                    onClick = { playerConnection.seekToNext() },
                                    enabled = canSkipNext && !playerConnection.isGuestPlaybackRestricted,
                                    startCorner = 28.dp,
                                    endCorner = 28.dp,
                                    pressedCorner = 14.dp,
                                    containerColor = Color.White.copy(alpha = 0.18f),
                                    contentColor = Color.White,
                                    modifier = Modifier
                                        .size(width = 60.dp, height = 56.dp)
                                        .testTag("fullscreen_video_next"),
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.skip_next),
                                        contentDescription = null,
                                        modifier = Modifier.size(30.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                // Bottom Expressive Expanding Track Scrubber & Tonal Timestamp Pills
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.Bottom,
                ) {
                    AnimatedVisibility(
                        visible = zoomScale > 1.02f,
                        enter = fadeIn(tween(180)) + scaleIn(
                            initialScale = 0.85f,
                            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                        ),
                        exit = fadeOut(tween(160)) + scaleOut(targetScale = 0.85f),
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .padding(bottom = 10.dp),
                    ) {
                        val zoomInteraction = remember { MutableInteractionSource() }
                        val isZoomPressed by zoomInteraction.collectIsPressedAsState()
                        val zoomCorner by animateDpAsState(
                            targetValue = if (isZoomPressed) 10.dp else 24.dp,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMedium,
                            ),
                            label = "zoomResetCorner",
                        )
                        val zoomBtnScale by animateFloatAsState(
                            targetValue = if (isZoomPressed) 0.93f else 1f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMedium,
                            ),
                            label = "zoomResetScale",
                        )
                        val zoomLabel = String.format(
                            Locale.US,
                            "%.1fx • %s",
                            zoomScale,
                            stringResource(R.string.video_zoom_reset),
                        )
                        Surface(
                            onClick = {
                                zoomScale = 1f
                                panOffset = Offset.Zero
                            },
                            interactionSource = zoomInteraction,
                            shape = RoundedCornerShape(zoomCorner),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.92f),
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .graphicsLayer {
                                    scaleX = zoomBtnScale
                                    scaleY = zoomBtnScale
                                }
                                .testTag("fullscreen_video_zoom_reset"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ZoomOutMap,
                                    contentDescription = stringResource(R.string.video_zoom_reset),
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = zoomLabel,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }

                    if (isVideoFailed) {
                        val retryInteraction = remember { MutableInteractionSource() }
                        val isRetryPressed by retryInteraction.collectIsPressedAsState()
                        val retryCorner by animateDpAsState(
                            targetValue = if (isRetryPressed) 10.dp else 22.dp,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMedium,
                            ),
                            label = "retryMorphCorner",
                        )
                        Surface(
                            onClick = { MusicVideoEngine.retry(currentMetadata.id) },
                            interactionSource = retryInteraction,
                            shape = RoundedCornerShape(retryCorner),
                            color = MaterialTheme.colorScheme.errorContainer,
                            contentColor = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier
                                .align(Alignment.CenterHorizontally)
                                .padding(bottom = 12.dp)
                                .height(48.dp)
                                .testTag("fullscreen_video_retry"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 18.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.replay),
                                    contentDescription = stringResource(R.string.action_retry),
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = stringResource(R.string.action_retry),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }

                    val isUnboundedLive = isLivePlayback
                    val maxRange = if (duration <= 0L) 0f else duration.toFloat()
                    val displayPos = (sliderPosition ?: position).toFloat().coerceIn(0f, if (maxRange > 0f) maxRange else 1f)
                    val sponsorFractions = remember(currentSkipSegments, duration, sponsorBlockEnabled, isLivePlayback) {
                        if (isLivePlayback || !sponsorBlockEnabled || duration <= 0L) emptyList()
                        else currentSkipSegments.map { (startMs, endMs) ->
                            (startMs.toFloat() / duration).coerceIn(0f, 1f) to (endMs.toFloat() / duration).coerceIn(0f, 1f)
                        }
                    }

                    if (isUnboundedLive) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            LinearWavyProgressIndicator(
                                modifier = Modifier.fillMaxWidth(),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                trackColor = Color.White.copy(alpha = 0.28f),
                            )
                        }
                    } else {
                        val trackInteraction = remember { MutableInteractionSource() }
                        val isTrackDragged by trackInteraction.collectIsDraggedAsState()
                        val isTrackPressed by trackInteraction.collectIsPressedAsState()
                        val isTrackActive = isTrackDragged || isTrackPressed

                        val trackHeight by animateDpAsState(
                            targetValue = if (isTrackActive) 12.dp else 6.dp,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMedium,
                            ),
                            label = "videoTrackHeight",
                        )

                        val thumbWidth by animateDpAsState(
                            targetValue = if (isTrackActive) 6.dp else 4.dp,
                            animationSpec = spring(stiffness = Spring.StiffnessMedium),
                            label = "videoThumbWidth",
                        )
                        val thumbHeight by animateDpAsState(
                            targetValue = if (isTrackActive) 26.dp else 20.dp,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMedium,
                            ),
                            label = "videoThumbHeight",
                        )

                        val videoSliderState = com.cgens67.avidtune.ui.component.rememberSyncedSliderState(
                            value = displayPos,
                            valueRange = 0f..maxRange,
                        )
                        Slider(
                            state = videoSliderState,
                            enabled = !playerConnection.isGuestPlaybackRestricted && maxRange > 0f,
                            onValueChange = { newValue ->
                                videoSliderState.value = newValue
                                sliderPosition = newValue.toLong()
                            },
                            onValueChangeFinished = {
                                sliderPosition?.let { pos ->
                                    playerConnection.seekTo(pos)
                                    position = pos
                                }
                                sliderPosition = null
                            },
                            interactionSource = trackInteraction,
                            thumb = {
                                Box(
                                    modifier = Modifier
                                        .padding(horizontal = 2.dp)
                                        .size(width = thumbWidth, height = thumbHeight)
                                        .background(
                                            color = MaterialTheme.colorScheme.primaryContainer,
                                            shape = CircleShape,
                                        )
                                )
                            },
                            track = { sliderState ->
                                PlayerSliderTrack(
                                    sliderState = sliderState,
                                    trackHeight = trackHeight,
                                    colors = SliderDefaults.colors(
                                        activeTrackColor = Color.White,
                                        inactiveTrackColor = Color.White.copy(alpha = 0.28f),
                                        thumbColor = MaterialTheme.colorScheme.primaryContainer,
                                    ),
                                    sponsorSegments = sponsorFractions,
                                )
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
                        ) {
                            Text(
                                text = if (isLivePlayback) {
                                    stringResource(R.string.streaming_live)
                                } else {
                                    makeTimeString(sliderPosition ?: position)
                                },
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFeatureSettings = "tnum",
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }

                        if (isLivePlayback) {
                            LiveStatusBadge(
                                isPlaying = isPlaying,
                                contentColor = MaterialTheme.colorScheme.primaryContainer,
                                onClick = { playerConnection.seekToLiveEdge() },
                            )
                        } else if (duration > 0L) {
                            Surface(
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
                            ) {
                                Text(
                                    text = makeTimeString(duration),
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFeatureSettings = "tnum",
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                    color = Color.White.copy(alpha = 0.9f),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = showSeekFeedback,
            enter = fadeIn(tween(150)) + scaleIn(
                initialScale = 0.85f,
                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
            ),
            exit = fadeOut(tween(220)) + scaleOut(targetScale = 0.88f),
            modifier = Modifier
                .align(if (seekIsRewind) Alignment.CenterStart else Alignment.CenterEnd)
                .windowInsetsPadding(WindowInsets.displayCutout)
                .padding(horizontal = 48.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.72f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
                shadowElevation = 8.dp,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                ) {
                    Icon(
                        imageVector = if (seekIsRewind) Icons.Rounded.FastRewind else Icons.Rounded.FastForward,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = seekDirectionText,
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFeatureSettings = "tnum",
                            fontWeight = FontWeight.Bold,
                        ),
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = gestureHudVisible && activeGestureMode != null,
            enter = fadeIn(tween(150)) + scaleIn(
                initialScale = 0.86f,
                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
            ),
            exit = fadeOut(tween(220)) + scaleOut(targetScale = 0.90f),
            modifier = Modifier
                .align(Alignment.Center)
                .windowInsetsPadding(WindowInsets.displayCutout),
        ) {
            val mode = activeGestureMode ?: VideoDragGestureMode.VOLUME
            val animatedProgress by animateFloatAsState(
                targetValue = gestureHudLevel.coerceIn(0f, 1f),
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessHigh,
                ),
                label = "videoGestureHudProgress",
            )
            val pct = (gestureHudLevel.coerceIn(0f, 1f) * 100f).roundToInt()
            val hudIcon = when (mode) {
                VideoDragGestureMode.BRIGHTNESS -> when {
                    pct >= 66 -> Icons.Rounded.BrightnessHigh
                    pct >= 33 -> Icons.Rounded.BrightnessMedium
                    else -> Icons.Rounded.BrightnessLow
                }
                VideoDragGestureMode.VOLUME -> when {
                    pct == 0 -> Icons.AutoMirrored.Rounded.VolumeOff
                    pct < 50 -> Icons.AutoMirrored.Rounded.VolumeDown
                    else -> Icons.AutoMirrored.Rounded.VolumeUp
                }
            }
            val hudLabel = stringResource(
                if (mode == VideoDragGestureMode.BRIGHTNESS) R.string.brightness else R.string.volume
            )

            Surface(
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.78f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.20f)),
                shadowElevation = 10.dp,
                modifier = Modifier.testTag("fullscreen_video_gesture_hud"),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                ) {
                    Icon(
                        imageVector = hudIcon,
                        contentDescription = hudLabel,
                        tint = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(22.dp),
                    )
                    Column(
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = hudLabel,
                            color = Color.White.copy(alpha = 0.85f),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Box(
                            modifier = Modifier
                                .width(116.dp)
                                .height(8.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.22f)),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(animatedProgress.coerceAtLeast(0.02f))
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                            )
                        }
                    }
                    Text(
                        text = "$pct%",
                        color = Color.White,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFeatureSettings = "tnum",
                            fontWeight = FontWeight.Bold,
                        ),
                        modifier = Modifier.widthIn(min = 38.dp),
                    )
                }
            }
        }
    }

    if (showQualitySheet) {
        VideoQualitySheet(onDismiss = { showQualitySheet = false })
    }
}

@Composable
internal fun VideoLoadingBackdrop(
    modifier: Modifier = Modifier,
    videoId: String? = null,
) {
    val failedIds by MusicVideoEngine.failedVideoIds.collectAsState()
    val isFailed = if (videoId != null) videoId in failedIds else failedIds.isNotEmpty()
    Box(modifier.background(Color.Black), contentAlignment = Alignment.Center) {
        if (!isFailed) {
            CircularWavyProgressIndicator(
                color = Color.White,
                modifier = Modifier.size(40.dp),
            )
        }
    }
}

@Composable
internal fun VideoCornerControls(
    fullscreen: Boolean,
    onToggleFullscreen: () -> Unit,
    onOpenQuality: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val pillHeight = if (fullscreen) 48.dp else 36.dp
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(if (fullscreen) 8.dp else 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        VideoQualityBox(
            onClick = onOpenQuality,
            fullscreen = fullscreen,
            pillHeight = pillHeight,
        )

        MorphingPillSurface(
            onClick = onToggleFullscreen,
            restingCorner = pillHeight / 2,
            pressedCorner = if (fullscreen) 12.dp else 9.dp,
            containerColor = if (fullscreen) Color.White.copy(alpha = 0.16f) else Color.Black.copy(alpha = 0.56f),
            contentColor = Color.White,
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
            modifier = Modifier
                .size(pillHeight)
                .testTag(if (fullscreen) "fullscreen_video_exit" else "inline_video_fullscreen"),
        ) {
            AnimatedContent(
                targetState = fullscreen,
                transitionSpec = {
                    (fadeIn(tween(180)) + scaleIn(initialScale = 0.78f)) togetherWith
                        (fadeOut(tween(140)) + scaleOut(targetScale = 0.78f))
                },
                label = "fullscreenToggleIcon",
            ) { isFull ->
                Icon(
                    imageVector = if (isFull) Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen,
                    contentDescription = stringResource(R.string.toggle_fullscreen),
                    tint = Color.White,
                    modifier = Modifier.size(if (isFull) 24.dp else 20.dp),
                )
            }
        }
    }
}

private fun MusicVideoQualityUi.selected(): Int? =
    if (held == null || held !in heights) activeHeight else held

@Composable
private fun VideoQualityBox(
    onClick: () -> Unit,
    fullscreen: Boolean = false,
    pillHeight: Dp = 36.dp,
) {
    val quality by MusicVideoEngine.quality.collectAsState()
    if (quality.heights.size < 2) return
    val label = quality.selected()?.let(::videoQualityLabel)
        ?: stringResource(R.string.video_quality_auto)

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val corner by animateDpAsState(
        targetValue = if (isPressed) (if (fullscreen) 12.dp else 8.dp) else (pillHeight / 2),
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "qualityPillCorner",
    )
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.93f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "qualityPillScale",
    )

    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(corner),
        color = if (fullscreen) Color.White.copy(alpha = 0.16f) else Color.Black.copy(alpha = 0.56f),
        contentColor = Color.White,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
        modifier = Modifier
            .height(pillHeight)
            .widthIn(min = pillHeight)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .testTag(if (fullscreen) "fullscreen_video_quality" else "inline_video_quality"),
    ) {
        Box(
            modifier = Modifier
                .height(pillHeight)
                .padding(horizontal = if (fullscreen) 12.dp else 10.dp),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (fullscreen) 6.dp else 4.dp),
            ) {
                if (fullscreen) {
                    Icon(
                        imageVector = Icons.Rounded.HighQuality,
                        contentDescription = stringResource(R.string.video_quality),
                        tint = Color.White.copy(alpha = 0.9f),
                        modifier = Modifier.size(18.dp),
                    )
                }
                AnimatedContent(
                    targetState = label,
                    transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(180)) },
                    label = "videoQualityLabel",
                ) { text ->
                    Text(
                        text = text,
                        color = Color.White,
                        fontSize = if (fullscreen) 12.sp else 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.4.sp,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
internal fun VideoQualitySheet(onDismiss: () -> Unit) {
    val quality by MusicVideoEngine.quality.collectAsState()
    val selected = quality.selected()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val nestedScrollConnection = remember {
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset = Offset(0f, available.y)
        }
    }
    val scope = rememberCoroutineScope()
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    val maxSheetHeight = (configuration.screenHeightDp * if (isLandscape) 0.78f else 0.75f).dp

    val dismissWithAnimation: () -> Unit = {
        scope.launch { sheetState.hide() }.invokeOnCompletion { onDismiss() }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = maxSheetHeight)
                .windowInsetsPadding(com.cgens67.avidtune.rememberAppSystemBarsInsets().only(WindowInsetsSides.Bottom))
                .padding(horizontal = 20.dp)
                .padding(bottom = if (isLandscape) 16.dp else 24.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = if (isLandscape) 12.dp else 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(R.string.video_quality),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )

                selected?.let { activeHeight ->
                    val badgeLabel = if (activeHeight >= 720) {
                        "${videoQualityLabel(activeHeight)} • ${activeHeight}p"
                    } else {
                        "${activeHeight}p"
                    }
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                    ) {
                        AnimatedContent(
                            targetState = badgeLabel,
                            transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(150)) },
                            label = "sheetActiveQuality",
                        ) { badge ->
                            Text(
                                text = badge,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .nestedScroll(nestedScrollConnection)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                QualityRow(
                    name = stringResource(R.string.video_quality_auto),
                    detail = if (quality.held == null) {
                        selected?.let { if (it >= 720) "${videoQualityLabel(it)} • ${it}p" else "${it}p" }
                    } else {
                        null
                    },
                    active = quality.held == null,
                    compact = isLandscape,
                    modifier = Modifier.testTag("video_quality_auto"),
                ) {
                    MusicVideoEngine.setQuality(null)
                    dismissWithAnimation()
                }

                if (isLandscape) {
                    quality.heights.chunked(2).forEach { rowHeights ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            rowHeights.forEach { height ->
                                QualityRow(
                                    name = videoQualityLabel(height),
                                    detail = if (height >= 720) "${height}p" else null,
                                    active = quality.held != null && selected == height,
                                    compact = true,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("video_quality_option_${height}"),
                                ) {
                                    MusicVideoEngine.setQuality(height)
                                    dismissWithAnimation()
                                }
                            }
                            if (rowHeights.size == 1) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                } else {
                    quality.heights.forEach { height ->
                        QualityRow(
                            name = videoQualityLabel(height),
                            detail = if (height >= 720) "${height}p" else null,
                            active = quality.held != null && selected == height,
                            compact = false,
                            modifier = Modifier.testTag("video_quality_option_${height}"),
                        ) {
                            MusicVideoEngine.setQuality(height)
                            dismissWithAnimation()
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QualityRow(
    name: String,
    detail: String?,
    active: Boolean,
    compact: Boolean = false,
    modifier: Modifier = Modifier,
    onSelect: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val cornerRadius by animateDpAsState(
        targetValue = when {
            isPressed -> 10.dp
            active -> 28.dp
            else -> 16.dp
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "qualityRowCorner",
    )
    val scale by animateFloatAsState(
        targetValue = if (isPressed && !active) 0.97f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "qualityRowScale",
    )
    val containerColor by animateColorAsState(
        targetValue = if (active) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        },
        animationSpec = tween(200),
        label = "qualityRowContainer",
    )
    val contentColor by animateColorAsState(
        targetValue = if (active) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onSurface
        },
        animationSpec = tween(200),
        label = "qualityRowContent",
    )

    Surface(
        onClick = onSelect,
        enabled = !active,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(cornerRadius),
        color = containerColor,
        contentColor = contentColor,
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = if (compact) 12.dp else 15.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = name,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                ),
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (detail != null) {
                Text(
                    text = detail,
                    style = MaterialTheme.typography.labelLarge,
                    color = contentColor.copy(alpha = if (active) 0.85f else 0.7f),
                    maxLines = 1,
                    modifier = Modifier.padding(start = 8.dp),
                )
            }
            if (active) {
                Spacer(Modifier.width(10.dp))
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(28.dp)
                        .background(
                            color = MaterialTheme.colorScheme.primary,
                            shape = MaterialShapes.Cookie4Sided.toShape(),
                        ),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }
}