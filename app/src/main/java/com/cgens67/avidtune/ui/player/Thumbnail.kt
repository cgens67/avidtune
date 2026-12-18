package com.cgens67.avidtune.ui.player

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.snapping.SnapLayoutInfoProvider
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.fastForEach
import androidx.media3.common.C
import androidx.media3.common.Player
import coil.compose.SubcomposeAsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.cgens67.avidtune.LocalPlayerConnection
import com.cgens67.avidtune.R
import com.cgens67.avidtune.constants.*
import com.cgens67.avidtune.rememberAppSystemBarsInsets
import com.cgens67.avidtune.ui.component.AppConfig
import com.cgens67.avidtune.ui.utils.resize
import com.cgens67.avidtune.utils.rememberEnumPreference
import com.cgens67.avidtune.utils.rememberPreference
import kotlinx.coroutines.delay
import kotlin.math.abs

@Deprecated(
    message = "Thumbnail is deprecated in favor of modular Player artwork implementations like ArtworkWithGestureBox.",
    level = DeprecationLevel.WARNING
)
@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun Thumbnail(
    sliderPositionProvider: () -> Long?,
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
    val isLivePlayback by playerConnection.isLivePlayback.collectAsState()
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

    val isAppleMusicStyle = playerBackground == PlayerBackgroundStyle.APPLE_MUSIC || playerBackground == PlayerBackgroundStyle.IMMERSIVE_ARTWORK

    var thumbnailCornerRadius by remember { mutableStateOf(16f) }
    LaunchedEffect(Unit) {
        thumbnailCornerRadius = AppConfig.getThumbnailCornerRadius(context)
    }

    val textBackgroundColor = when (playerBackground) {
        PlayerBackgroundStyle.DEFAULT -> MaterialTheme.colorScheme.onBackground
        else -> Color.White
    }

    val showsVideo = rememberShowsMusicVideo(mediaMetadata)
    val videoAspect by MusicVideoEngine.aspect.collectAsState()
    val animatedVideoAspect by animateFloatAsState(
        targetValue = if (showsVideo) videoAspect.coerceAtLeast(0.5f) else 1f,
        animationSpec = tween(durationMillis = 300),
        label = "thumbnailVideoAspect",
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
                        modifier = Modifier.padding(horizontal = 32.dp, vertical = 16.dp)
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
                            label = "playingFromTitleAnim",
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
                    Spacer(modifier = Modifier.height(24.dp))
                }
                BoxWithConstraints(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    val size = minOf(maxWidth - (if (isLandscape) 16.dp else PlayerHorizontalPadding) * 2, maxHeight - 8.dp).coerceAtLeast(120.dp)
                    val videoMaxWidth = (maxWidth - if (isLandscape) 32.dp else 24.dp).coerceAtLeast(120.dp)
                    val containerMaxHeight = maxHeight

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(isLivePlayback) {
                                detectTapGestures(
                                    onTap = { onOpenFullscreenLyrics() },
                                    onDoubleTap = if (!isLivePlayback) {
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
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        val boxModifier = if (showVideoOverlay) {
                            val clampedHeight = (videoMaxWidth / animatedVideoAspect).coerceAtMost(if (isLandscape) (containerMaxHeight - 16.dp).coerceAtLeast(120.dp) else containerMaxHeight)
                            val clampedWidth = (clampedHeight * animatedVideoAspect).coerceAtMost(videoMaxWidth)
                            Modifier.width(clampedWidth).height(clampedHeight)
                        } else {
                            Modifier.size(size)
                        }

                        if (isAppleMusicStyle && !showVideoOverlay) {
                            Box(modifier = Modifier.size(size))
                        } else {
                            Box(
                                modifier = boxModifier
                                    .clip(RoundedCornerShape(thumbnailCornerRadius.dp))
                                    .background(
                                        if (showVideoOverlay) Color.Black
                                        else MaterialTheme.colorScheme.surfaceVariant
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
                                        contentDescription = null,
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

@ExperimentalFoundationApi
fun SnapLayoutInfoProvider(
    lazyGridState: LazyGridState,
    positionInLayout: (layoutSize: Float, itemSize: Float) -> Float,
): SnapLayoutInfoProvider = object : SnapLayoutInfoProvider {

    private val layoutInfo: LazyGridLayoutInfo
        get() = lazyGridState.layoutInfo

    override fun calculateApproachOffset(velocity: Float, decayOffset: Float) = 0f

    override fun calculateSnapOffset(velocity: Float): Float {
        val bounds = calculateBounds()
        return if (abs(bounds.start) < abs(bounds.endInclusive)) bounds.start else bounds.endInclusive
    }

    private fun calculateBounds(): ClosedFloatingPointRange<Float> {
        var lower = Float.NEGATIVE_INFINITY
        var upper = Float.POSITIVE_INFINITY

        layoutInfo.visibleItemsInfo.fastForEach { item ->
            val offset = calculateDistanceToDesiredSnapPosition(layoutInfo, item, positionInLayout)
            if (offset <= 0 && offset > lower) lower = offset
            if (offset >= 0 && offset < upper) upper = offset
        }
        return lower..upper
    }
}

fun calculateDistanceToDesiredSnapPosition(
    layoutInfo: LazyGridLayoutInfo,
    item: LazyGridItemInfo,
    positionInLayout: (layoutSize: Float, itemSize: Float) -> Float,
): Float {
    val containerSize =
        layoutInfo.singleAxisViewportSize - layoutInfo.beforeContentPadding - layoutInfo.afterContentPadding
    return item.offset.x - positionInLayout(containerSize.toFloat(), item.size.width.toFloat())
}

private val LazyGridLayoutInfo.singleAxisViewportSize: Int
    get() = if (orientation == Orientation.Vertical) viewportSize.height else viewportSize.width