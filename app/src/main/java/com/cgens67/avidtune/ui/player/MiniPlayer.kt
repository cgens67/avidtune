@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.cgens67.avidtune.ui.player

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.Spring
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
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import com.cgens67.avidtune.rememberAppSystemBarsInsets
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.cgens67.avidtune.LocalPlayerConnection
import com.cgens67.avidtune.R
import com.cgens67.avidtune.constants.DarkModeKey
import com.cgens67.avidtune.constants.MiniPlayerHeight
import com.cgens67.avidtune.constants.MiniPlayerStyle
import com.cgens67.avidtune.constants.MiniPlayerStyleKey
import com.cgens67.avidtune.constants.PlayerBackgroundStyle
import com.cgens67.avidtune.constants.PlayerBackgroundStyleKey
import com.cgens67.avidtune.constants.PureBlackKey
import com.cgens67.avidtune.constants.SwipeThumbnailKey
import com.cgens67.avidtune.constants.ThumbnailCornerRadius
import com.cgens67.avidtune.extensions.currentMetadata
import com.cgens67.avidtune.extensions.metadata
import com.cgens67.avidtune.models.MediaMetadata
import com.cgens67.avidtune.models.toMediaMetadata
import com.cgens67.avidtune.playback.PlayerConnection
import com.cgens67.avidtune.ui.component.LiveStatusBadge
import com.cgens67.avidtune.ui.screens.settings.DarkMode
import com.cgens67.avidtune.utils.makeTimeString
import com.cgens67.avidtune.utils.rememberEnumPreference
import com.cgens67.avidtune.utils.rememberPreference
import com.cgens67.innertube.YouTube
import com.cgens67.innertube.models.WatchEndpoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.absoluteValue
import kotlin.math.roundToInt

private val miniPlayerExplicitStatusCache = ConcurrentHashMap<String, Boolean>()

@Composable
private fun MiniPlayerExplicitIcon(
    isExplicit: Boolean,
    mediaId: String?,
    tint: Color,
    modifier: Modifier = Modifier
) {
    val explicitTransitionState = remember(mediaId) {
        MutableTransitionState(false)
    }

    LaunchedEffect(isExplicit, mediaId) {
        explicitTransitionState.targetState = isExplicit
    }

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
            tint = tint,
            modifier = modifier
        )
    }
}

@Composable
fun MiniPlayer(
    position: Long,
    duration: Long,
    modifier: Modifier = Modifier,
) {
    val pureBlack by rememberPreference(PureBlackKey, defaultValue = false)
    val miniPlayerStyle by rememberEnumPreference(MiniPlayerStyleKey, MiniPlayerStyle.DEFAULT)

    val playerConnection = LocalPlayerConnection.current ?: return
    val layoutDirection = LocalLayoutDirection.current
    val coroutineScope = rememberCoroutineScope()
    val swipeSensitivity = 0.73f
    val swipeThumbnail by rememberPreference(SwipeThumbnailKey, true)

    val playerBackground by rememberEnumPreference(
        key = PlayerBackgroundStyleKey,
        defaultValue = PlayerBackgroundStyle.DEFAULT
    )
    val mediaMetadata by playerConnection.mediaMetadata.collectAsState()
    val isPlaying by playerConnection.isPlaying.collectAsState()
    val isLive by playerConnection.isLivePlayback.collectAsState()
    val currentSong by playerConnection.currentSong.collectAsState(initial = null)
    val rawMediaMetadata = mediaMetadata ?: playerConnection.player.currentMediaItem?.metadata ?: playerConnection.player.currentMetadata
    val currentSongMetadata = currentSong?.toMediaMetadata()
    val currentMediaId = rawMediaMetadata?.id ?: currentSongMetadata?.id
    val currentAlbumId = rawMediaMetadata?.album?.id ?: currentSongMetadata?.album?.id

    var fetchedExplicit by remember(currentMediaId) {
        mutableStateOf(currentMediaId?.let { miniPlayerExplicitStatusCache[it] })
    }

    LaunchedEffect(currentMediaId, currentAlbumId, rawMediaMetadata?.explicit, currentSongMetadata?.explicit) {
        val id = currentMediaId ?: return@LaunchedEffect
        if (id.isBlank() || com.cgens67.avidtune.local.isLocalMediaId(id)) {
            fetchedExplicit = rawMediaMetadata?.explicit == true || currentSongMetadata?.explicit == true
            return@LaunchedEffect
        }
        if (rawMediaMetadata?.explicit == true || currentSongMetadata?.explicit == true) {
            miniPlayerExplicitStatusCache[id] = true
            fetchedExplicit = true
            return@LaunchedEffect
        }
        miniPlayerExplicitStatusCache[id]?.let { cached ->
            fetchedExplicit = cached
            return@LaunchedEffect
        }

        val resolvedExplicit = withContext(Dispatchers.IO) {
            val queueResult = YouTube.queue(listOf(id)).getOrNull()
                ?.firstOrNull { it.id == id }
            if (queueResult?.explicit == true) {
                return@withContext true
            }

            val fromAlbum = currentAlbumId?.takeIf {
                it.isNotBlank() && !com.cgens67.avidtune.local.isLocalMediaId(it)
            }?.let { albumId ->
                YouTube.album(albumId).getOrNull()?.songs?.find { it.id == id }?.explicit
            }
            if (fromAlbum == true) {
                return@withContext true
            }

            if (queueResult == null) {
                val fromNext = YouTube.next(WatchEndpoint(videoId = id)).getOrNull()
                    ?.items?.firstOrNull { it.id == id }?.explicit
                if (fromNext != null) {
                    return@withContext fromNext
                }
            }

            if (queueResult != null || fromAlbum != null) false else null
        }

        if (resolvedExplicit != null) {
            miniPlayerExplicitStatusCache[id] = resolvedExplicit
            fetchedExplicit = resolvedExplicit
        }
    }

    val isExplicit = rawMediaMetadata?.explicit == true ||
        currentSongMetadata?.explicit == true ||
        fetchedExplicit == true ||
        currentSong?.song?.title?.contains("explicit", ignoreCase = true) == true ||
        rawMediaMetadata?.title?.contains("explicit", ignoreCase = true) == true

    SwipeableMiniPlayerBox(
        modifier = modifier,
        swipeSensitivity = swipeSensitivity,
        swipeThumbnail = swipeThumbnail,
        playerConnection = playerConnection,
        layoutDirection = layoutDirection,
        coroutineScope = coroutineScope,
        pureBlack = pureBlack,
        useLegacyBackground = false
    ) { offsetX ->
        when (miniPlayerStyle) {
            MiniPlayerStyle.APPLE -> {
                AppleMiniPlayerContent(
                    offsetX = offsetX,
                    position = position,
                    duration = duration,
                    playerConnection = playerConnection,
                    pureBlack = pureBlack,
                    playerBackground = playerBackground,
                    isLiveMesh = playerBackground == PlayerBackgroundStyle.LIVE_MESH,
                    isExplicit = isExplicit,
                    isLive = isLive,
                )
            }
            MiniPlayerStyle.MODERN -> {
                ModernMiniPlayerContent(
                    offsetX = offsetX,
                    position = position,
                    duration = duration,
                    playerConnection = playerConnection,
                    pureBlack = pureBlack,
                    playerBackground = playerBackground,
                    isLiveMesh = playerBackground == PlayerBackgroundStyle.LIVE_MESH,
                    isExplicit = isExplicit,
                    isLive = isLive,
                )
            }
            MiniPlayerStyle.VINYL_DISC -> {
                VinylMiniPlayerContent(
                    offsetX = offsetX,
                    position = position,
                    duration = duration,
                    playerConnection = playerConnection,
                    pureBlack = pureBlack,
                    isLiveMesh = playerBackground == PlayerBackgroundStyle.LIVE_MESH,
                    isExplicit = isExplicit,
                    isLive = isLive,
                )
            }
            MiniPlayerStyle.DOCKED_BAR -> {
                DockedBarMiniPlayerContent(
                    offsetX = offsetX,
                    position = position,
                    duration = duration,
                    playerConnection = playerConnection,
                    pureBlack = pureBlack,
                    isLiveMesh = playerBackground == PlayerBackgroundStyle.LIVE_MESH,
                    isExplicit = isExplicit,
                    isLive = isLive,
                )
            }
            MiniPlayerStyle.COMPACT_CAPSULE -> {
                CompactCapsuleMiniPlayerContent(
                    offsetX = offsetX,
                    position = position,
                    duration = duration,
                    playerConnection = playerConnection,
                    pureBlack = pureBlack,
                    isLiveMesh = playerBackground == PlayerBackgroundStyle.LIVE_MESH,
                    isExplicit = isExplicit,
                    isLive = isLive,
                )
            }
            else -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                        .offset { IntOffset(offsetX.roundToInt(), 0) }
                        .clip(RoundedCornerShape(32.dp))
                        .background(
                            color = if (playerBackground == PlayerBackgroundStyle.LIVE_MESH) Color.Black else MaterialTheme.colorScheme.surfaceContainer
                        )
                ) {
                    if (playerBackground == PlayerBackgroundStyle.LIVE_MESH && mediaMetadata?.thumbnailUrl != null) {
                        val rotation = if (isPlaying) {
                            val infiniteTransition = rememberInfiniteTransition(label = "mini_mesh")
                            val animatedRot by infiniteTransition.animateFloat(
                                initialValue = 0f,
                                targetValue = 360f,
                                animationSpec = infiniteRepeatable(tween(60000, easing = LinearEasing)),
                                label = "mini_mesh_rot"
                            )
                            animatedRot
                        } else {
                            0f
                        }
                        val saturationMatrix = remember { ColorMatrix().apply { setToSaturation(1.6f) } }

                        Box(modifier = Modifier.fillMaxSize().graphicsLayer { scaleX = 1.5f; scaleY = 1.5f }) {
                            AsyncImage(
                                model = ImageRequest.Builder(LocalContext.current)
                                    .data(mediaMetadata?.thumbnailUrl)
                                    .size(64, 64)
                                    .allowHardware(true)
                                    .build(),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                colorFilter = ColorFilter.colorMatrix(saturationMatrix),
                                modifier = Modifier
                                    .fillMaxSize()
                                    .blur(40.dp)
                                    .graphicsLayer { rotationZ = rotation }
                            )
                            Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.3f)))
                        }
                    }

                    NewMiniPlayerContent(
                        pureBlack = pureBlack,
                        position = position,
                        duration = duration,
                        playerConnection = playerConnection,
                        isLiveMesh = playerBackground == PlayerBackgroundStyle.LIVE_MESH,
                        isExplicit = isExplicit,
                        isLive = isLive,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ModernMiniPlayerContent(
    offsetX: Float,
    position: Long,
    duration: Long,
    playerConnection: PlayerConnection,
    pureBlack: Boolean,
    playerBackground: PlayerBackgroundStyle,
    isLiveMesh: Boolean,
    isExplicit: Boolean = false,
    isLive: Boolean = false,
) {
    val mediaMetadata by playerConnection.mediaMetadata.collectAsState()
    val currentSong by playerConnection.currentSong.collectAsState(initial = null)
    val resolvedMetadata = rememberResolvedPlayerMetadata(rawMediaMetadata = mediaMetadata, currentSong = currentSong)
    val displayMetadata = resolvedMetadata ?: mediaMetadata
    val isPlaying by playerConnection.isPlaying.collectAsState()
    val playbackState by playerConnection.playbackState.collectAsState()
    val canSkipPrevious by playerConnection.canSkipPrevious.collectAsState()
    val canSkipNext by playerConnection.canSkipNext.collectAsState()
    val error by playerConnection.error.collectAsState()

    val isSystemInDarkTheme = isSystemInDarkTheme()
    val darkTheme by rememberEnumPreference(DarkModeKey, defaultValue = DarkMode.AUTO)
    val useDarkTheme = remember(darkTheme, isSystemInDarkTheme) {
        if (darkTheme == DarkMode.AUTO) isSystemInDarkTheme else darkTheme == DarkMode.ON
    }

    val backgroundColor = if (pureBlack && useDarkTheme) Color.Black else MaterialTheme.colorScheme.surfaceContainerHigh

    val primaryColor = if (isLiveMesh) Color.White else MaterialTheme.colorScheme.primary
    val outlineColor = if (isLiveMesh) Color.White.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outline
    val onSurfaceColor = if (isLiveMesh) Color.White else MaterialTheme.colorScheme.onSurface
    val errorColor = MaterialTheme.colorScheme.error

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp)
            .height(64.dp)
            .offset { IntOffset(offsetX.roundToInt(), 0) }
            .clip(RoundedCornerShape(32.dp))
            .background(color = backgroundColor)
    ) {
        if (isLiveMesh && mediaMetadata?.thumbnailUrl != null) {
            val rotation = if (isPlaying) {
                val infiniteTransition = rememberInfiniteTransition(label = "mini_mesh")
                val animatedRot by infiniteTransition.animateFloat(
                    initialValue = 0f,
                    targetValue = 360f,
                    animationSpec = infiniteRepeatable(tween(60000, easing = LinearEasing)),
                    label = "mini_mesh_rot"
                )
                animatedRot
            } else {
                0f
            }
            val saturationMatrix = remember { ColorMatrix().apply { setToSaturation(1.6f) } }

            Box(modifier = Modifier.fillMaxSize().graphicsLayer { scaleX = 1.5f; scaleY = 1.5f }) {
                AsyncImage(
                    model = ImageRequest.Builder(LocalContext.current)
                        .data(mediaMetadata?.thumbnailUrl)
                        .size(64, 64)
                        .allowHardware(true)
                        .build(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    colorFilter = ColorFilter.colorMatrix(saturationMatrix),
                    modifier = Modifier
                        .fillMaxSize()
                        .blur(40.dp)
                        .graphicsLayer { rotationZ = rotation }
                )
                Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.3f)))
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxSize().padding(horizontal = 6.dp, vertical = 6.dp),
        ) {
            // Artwork
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(color = outlineColor.copy(alpha = 0.2f))
            ) {
                displayMetadata?.let { metadata ->
                    AsyncImage(
                        model = metadata.thumbnailUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            // Info
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center
            ) {
                displayMetadata?.let { metadata ->
                    Text(
                        text = metadata.title,
                        color = onSurfaceColor,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.basicMarquee(iterations = 1, initialDelayMillis = 3000, velocity = 30.dp),
                    )
                    Row(
                        horizontalArrangement = Arrangement.Start,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (isLive) {
                            LiveStatusBadge(
                                isPlaying = isPlaying,
                                contentColor = onSurfaceColor.copy(alpha = 0.9f),
                                compact = true,
                                modifier = Modifier.padding(end = 6.dp)
                            )
                        }
                        MiniPlayerExplicitIcon(
                            isExplicit = isExplicit || metadata.explicit,
                            mediaId = metadata.id,
                            tint = onSurfaceColor.copy(alpha = 0.7f),
                            modifier = Modifier
                                .padding(end = 4.dp)
                                .size(14.dp)
                        )
                        if (metadata.artists.any { it.name.isNotBlank() }) {
                            Text(
                                text = metadata.artists.joinToString { it.name },
                                color = onSurfaceColor.copy(alpha = 0.7f),
                                fontSize = 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .weight(1f, fill = false)
                                    .basicMarquee(iterations = 1, initialDelayMillis = 3000, velocity = 30.dp),
                            )
                        }
                    }

                    AnimatedVisibility(visible = error != null, enter = fadeIn(), exit = fadeOut()) {
                        Text(
                            text = stringResource(R.string.error_unknown),
                            color = errorColor,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Play/Pause Button
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(if (isLiveMesh) Color.White.copy(0.2f) else MaterialTheme.colorScheme.primaryContainer)
                    .clickable {
                        if (playbackState == Player.STATE_ENDED) {
                            playerConnection.player.seekTo(0, 0)
                            playerConnection.player.playWhenReady = true
                        } else {
                            playerConnection.togglePlayPause()
                        }
                    }
            ) {
                if (!isLive) {
                    androidx.compose.material3.CircularProgressIndicator(
                        progress = {
                            if (duration > 0L) (position.toFloat() / duration).coerceIn(0f, 1f) else 0f
                        },
                        modifier = Modifier.fillMaxSize(),
                        color = primaryColor,
                        trackColor = outlineColor.copy(alpha = 0.2f),
                        strokeWidth = 2.dp
                    )
                } else {
                    androidx.compose.material3.CircularProgressIndicator(
                        modifier = Modifier.fillMaxSize(),
                        color = primaryColor,
                        trackColor = outlineColor.copy(alpha = 0.2f),
                        strokeWidth = 2.dp
                    )
                }
                Icon(
                    painter = painterResource(
                        when {
                            playbackState == Player.STATE_ENDED -> R.drawable.replay
                            isPlaying -> R.drawable.pause
                            else -> R.drawable.play
                        }
                    ),
                    contentDescription = null,
                    tint = if (isLiveMesh) Color.White else MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(24.dp)
                )
            }

            Spacer(modifier = Modifier.width(6.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AppleMiniPlayerContent(
    offsetX: Float,
    position: Long,
    duration: Long,
    playerConnection: PlayerConnection,
    pureBlack: Boolean,
    playerBackground: PlayerBackgroundStyle,
    isLiveMesh: Boolean,
    isExplicit: Boolean = false,
    isLive: Boolean = false,
) {
    val mediaMetadata by playerConnection.mediaMetadata.collectAsState()
    val currentSong by playerConnection.currentSong.collectAsState(initial = null)
    val resolvedMetadata = rememberResolvedPlayerMetadata(rawMediaMetadata = mediaMetadata, currentSong = currentSong)
    val displayMetadata = resolvedMetadata ?: mediaMetadata
    val isPlaying by playerConnection.isPlaying.collectAsState()
    val playbackState by playerConnection.playbackState.collectAsState()
    val canSkipNext by playerConnection.canSkipNext.collectAsState()
    val error by playerConnection.error.collectAsState()

    val isSystemInDarkTheme = isSystemInDarkTheme()
    val darkTheme by rememberEnumPreference(DarkModeKey, defaultValue = DarkMode.AUTO)
    val useDarkTheme = remember(darkTheme, isSystemInDarkTheme) {
        if (darkTheme == DarkMode.AUTO) isSystemInDarkTheme else darkTheme == DarkMode.ON
    }

    val backgroundColor = if (pureBlack && useDarkTheme) Color.Black else MaterialTheme.colorScheme.surfaceContainer

    val primaryColor = if (isLiveMesh) Color.White else MaterialTheme.colorScheme.primary
    val outlineColor = if (isLiveMesh) Color.White.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outline
    val onSurfaceColor = if (isLiveMesh) Color.White else MaterialTheme.colorScheme.onSurface
    val errorColor = MaterialTheme.colorScheme.error

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(64.dp)
            .offset { IntOffset(offsetX.roundToInt(), 0) }
            .clip(RoundedCornerShape(8.dp))
            .background(color = backgroundColor)
    ) {
        if (isLiveMesh && mediaMetadata?.thumbnailUrl != null) {
            val rotation = if (isPlaying) {
                val infiniteTransition = rememberInfiniteTransition(label = "mini_mesh")
                val animatedRot by infiniteTransition.animateFloat(
                    initialValue = 0f,
                    targetValue = 360f,
                    animationSpec = infiniteRepeatable(tween(60000, easing = LinearEasing)),
                    label = "mini_mesh_rot"
                )
                animatedRot
            } else {
                0f
            }
            val saturationMatrix = remember { ColorMatrix().apply { setToSaturation(1.6f) } }

            Box(modifier = Modifier.fillMaxSize().graphicsLayer { scaleX = 1.5f; scaleY = 1.5f }) {
                AsyncImage(
                    model = ImageRequest.Builder(LocalContext.current)
                        .data(mediaMetadata?.thumbnailUrl)
                        .size(64, 64)
                        .allowHardware(true)
                        .build(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    colorFilter = ColorFilter.colorMatrix(saturationMatrix),
                    modifier = Modifier
                        .fillMaxSize()
                        .blur(40.dp)
                        .graphicsLayer { rotationZ = rotation }
                )
                Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.3f)))
            }
        }

        // Bottom Progress Bar
        if (!isLive) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .align(Alignment.BottomCenter)
                    .drawWithContent {
                        val progress = if (duration > 0L) (position.toFloat() / duration).coerceIn(0f, 1f) else 0f
                        val trackColor = outlineColor.copy(alpha = 0.2f)
                        drawRect(trackColor)
                        drawRect(primaryColor, size = Size(size.width * progress, size.height))
                    }
            )
        } else {
            androidx.compose.material3.LinearProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .align(Alignment.BottomCenter),
                color = primaryColor,
                trackColor = outlineColor.copy(alpha = 0.2f),
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp, vertical = 5.dp),
        ) {
            // Cookie 4-Sided Thumbnail
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(54.dp)
                    .clip(MaterialShapes.Cookie4Sided.toShape())
                    .background(color = outlineColor.copy(alpha = 0.2f))
            ) {
                displayMetadata?.let { metadata ->
                    AsyncImage(
                        model = metadata.thumbnailUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            // Song info - title and artist
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center
            ) {
                displayMetadata?.let { metadata ->
                    Text(
                        text = metadata.title,
                        color = onSurfaceColor,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.basicMarquee(iterations = 1, initialDelayMillis = 3000, velocity = 30.dp),
                    )
                    Row(
                        horizontalArrangement = Arrangement.Start,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (isLive) {
                            LiveStatusBadge(
                                isPlaying = isPlaying,
                                contentColor = onSurfaceColor.copy(alpha = 0.9f),
                                compact = true,
                                modifier = Modifier.padding(end = 6.dp)
                            )
                        }
                        MiniPlayerExplicitIcon(
                            isExplicit = isExplicit || metadata.explicit,
                            mediaId = metadata.id,
                            tint = onSurfaceColor.copy(alpha = 0.7f),
                            modifier = Modifier
                                .padding(end = 4.dp)
                                .size(14.dp)
                        )
                        if (metadata.artists.any { it.name.isNotBlank() }) {
                            Text(
                                text = metadata.artists.joinToString { it.name },
                                color = onSurfaceColor.copy(alpha = 0.7f),
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .weight(1f, fill = false)
                                    .basicMarquee(iterations = 1, initialDelayMillis = 3000, velocity = 30.dp),
                            )
                        }
                    }

                    AnimatedVisibility(visible = error != null, enter = fadeIn(), exit = fadeOut()) {
                        Text(
                            text = stringResource(R.string.error_unknown),
                            color = errorColor,
                            fontSize = 10.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Play/Pause Button
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .clickable {
                        if (playbackState == Player.STATE_ENDED) {
                            playerConnection.player.seekTo(0, 0)
                            playerConnection.player.playWhenReady = true
                        } else {
                            playerConnection.togglePlayPause()
                        }
                    }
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
                    tint = onSurfaceColor,
                    modifier = Modifier.size(28.dp)
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Next Button
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .clickable(enabled = canSkipNext) {
                        playerConnection.seekToNext()
                    }
            ) {
                Icon(
                    painter = painterResource(R.drawable.skip_next),
                    contentDescription = null,
                    tint = if (canSkipNext) onSurfaceColor else onSurfaceColor.copy(alpha = 0.3f),
                    modifier = Modifier.size(28.dp)
                )
            }
        }
    }
}

@Composable
private fun MiniPlayerLiveMeshLayer(
    thumbnailUrl: String?,
    isPlaying: Boolean,
) {
    if (thumbnailUrl == null) return
    val rotation = if (isPlaying) {
        val infiniteTransition = rememberInfiniteTransition(label = "mini_mesh_shared")
        val animatedRot by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(tween(60000, easing = LinearEasing)),
            label = "mini_mesh_shared_rot"
        )
        animatedRot
    } else {
        0f
    }
    val saturationMatrix = remember { ColorMatrix().apply { setToSaturation(1.6f) } }

    Box(modifier = Modifier.fillMaxSize().graphicsLayer { scaleX = 1.5f; scaleY = 1.5f }) {
        AsyncImage(
            model = ImageRequest.Builder(LocalContext.current)
                .data(thumbnailUrl)
                .size(64, 64)
                .allowHardware(true)
                .build(),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            colorFilter = ColorFilter.colorMatrix(saturationMatrix),
            modifier = Modifier
                .fillMaxSize()
                .blur(40.dp)
                .graphicsLayer { rotationZ = rotation }
        )
        Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.32f)))
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun VinylMiniPlayerContent(
    offsetX: Float,
    position: Long,
    duration: Long,
    playerConnection: PlayerConnection,
    pureBlack: Boolean,
    isLiveMesh: Boolean,
    isExplicit: Boolean = false,
    isLive: Boolean = false,
) {
    val mediaMetadata by playerConnection.mediaMetadata.collectAsState()
    val currentSong by playerConnection.currentSong.collectAsState(initial = null)
    val resolvedMetadata = rememberResolvedPlayerMetadata(rawMediaMetadata = mediaMetadata, currentSong = currentSong)
    val displayMetadata = resolvedMetadata ?: mediaMetadata
    val isPlaying by playerConnection.isPlaying.collectAsState()
    val playbackState by playerConnection.playbackState.collectAsState()
    val canSkipNext by playerConnection.canSkipNext.collectAsState()
    val error by playerConnection.error.collectAsState()

    val isSystemInDarkTheme = isSystemInDarkTheme()
    val darkTheme by rememberEnumPreference(DarkModeKey, defaultValue = DarkMode.AUTO)
    val useDarkTheme = remember(darkTheme, isSystemInDarkTheme) {
        if (darkTheme == DarkMode.AUTO) isSystemInDarkTheme else darkTheme == DarkMode.ON
    }

    val backgroundColor = when {
        isLiveMesh -> Color.Black
        pureBlack && useDarkTheme -> Color.Black
        else -> MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val primaryColor = if (isLiveMesh) Color.White else MaterialTheme.colorScheme.primary
    val onSurfaceColor = if (isLiveMesh) Color.White else MaterialTheme.colorScheme.onSurface
    val secondaryColor = if (isLiveMesh) Color.White.copy(alpha = 0.72f) else MaterialTheme.colorScheme.onSurfaceVariant
    val borderColor = if (isLiveMesh) Color.White.copy(alpha = 0.16f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
    val progress = when {
        isLive -> 0f
        duration > 0L -> (position.toFloat() / duration).coerceIn(0f, 1f)
        else -> 0f
    }

    val vinylAngle = remember { Animatable(0f) }
    LaunchedEffect(isPlaying) {
        if (isPlaying) {
            while (true) {
                val startAngle = vinylAngle.value % 360f
                vinylAngle.snapTo(startAngle)
                vinylAngle.animateTo(
                    targetValue = startAngle + 360f,
                    animationSpec = tween(durationMillis = 7000, easing = LinearEasing)
                )
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(64.dp)
            .offset { IntOffset(offsetX.roundToInt(), 0) }
            .clip(RoundedCornerShape(20.dp))
            .background(backgroundColor)
            .border(1.dp, borderColor, RoundedCornerShape(20.dp))
    ) {
        if (isLiveMesh) {
            MiniPlayerLiveMeshLayer(displayMetadata?.thumbnailUrl, isPlaying)
        }

        // Thin bottom progress accent
        if (!isLive) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp)
                    .align(Alignment.BottomCenter)
                    .drawWithContent {
                        drawRect(onSurfaceColor.copy(alpha = 0.12f))
                        drawRect(primaryColor, size = Size(size.width * progress, size.height))
                    }
            )
        } else {
            androidx.compose.material3.LinearProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp)
                    .align(Alignment.BottomCenter),
                color = primaryColor,
                trackColor = onSurfaceColor.copy(alpha = 0.12f),
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp)
        ) {
            // Spinning Vinyl Disc with album art label
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(48.dp)
                    .graphicsLayer { rotationZ = vinylAngle.value }
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawCircle(color = Color(0xFF17171A))
                    drawCircle(
                        color = Color.White.copy(alpha = 0.14f),
                        radius = size.minDimension * 0.44f,
                        style = Stroke(width = 1.dp.toPx())
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.09f),
                        radius = size.minDimension * 0.36f,
                        style = Stroke(width = 0.8.dp.toPx())
                    )
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    if (displayMetadata?.thumbnailUrl != null) {
                        AsyncImage(
                            model = displayMetadata.thumbnailUrl,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(
                            painter = painterResource(R.drawable.music_note),
                            contentDescription = null,
                            tint = secondaryColor,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(backgroundColor)
                    )
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center
            ) {
                displayMetadata?.let { metadata ->
                    Text(
                        text = metadata.title,
                        color = onSurfaceColor,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.basicMarquee(iterations = 1, initialDelayMillis = 2500, velocity = 30.dp)
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (isLive) {
                            LiveStatusBadge(
                                isPlaying = isPlaying,
                                contentColor = onSurfaceColor.copy(alpha = 0.9f),
                                compact = true,
                                modifier = Modifier.padding(end = 6.dp)
                            )
                        }
                        MiniPlayerExplicitIcon(
                            isExplicit = isExplicit || metadata.explicit,
                            mediaId = metadata.id,
                            tint = secondaryColor,
                            modifier = Modifier.padding(end = 4.dp).size(13.dp)
                        )
                        if (metadata.artists.any { it.name.isNotBlank() }) {
                            Text(
                                text = metadata.artists.joinToString { it.name },
                                color = secondaryColor,
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .weight(1f, fill = false)
                                    .basicMarquee(iterations = 1, initialDelayMillis = 2500, velocity = 30.dp)
                            )
                        }
                    }
                    AnimatedVisibility(visible = error != null, enter = fadeIn(), exit = fadeOut()) {
                        Text(
                            text = stringResource(R.string.error_unknown),
                            color = MaterialTheme.colorScheme.error,
                            fontSize = 10.sp,
                            maxLines = 1
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(6.dp))

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(primaryColor.copy(alpha = 0.16f))
                    .clickable {
                        if (playbackState == Player.STATE_ENDED) {
                            playerConnection.player.seekTo(0, 0)
                            playerConnection.player.playWhenReady = true
                        } else {
                            playerConnection.togglePlayPause()
                        }
                    }
            ) {
                if (!isLive) {
                    CircularWavyProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.fillMaxSize(),
                        color = primaryColor,
                        trackColor = Color.Transparent,
                    )
                } else {
                    CircularWavyProgressIndicator(
                        modifier = Modifier.fillMaxSize(),
                        color = primaryColor,
                        trackColor = Color.Transparent,
                    )
                }
                Icon(
                    painter = painterResource(
                        when {
                            playbackState == Player.STATE_ENDED -> R.drawable.replay
                            isPlaying -> R.drawable.pause
                            else -> R.drawable.play
                        }
                    ),
                    contentDescription = stringResource(
                        if (playbackState == Player.STATE_ENDED || !isPlaying) R.string.play_action else R.string.pause_action
                    ),
                    tint = primaryColor,
                    modifier = Modifier.size(20.dp)
                )
            }

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(38.dp)
                    .clip(CircleShape)
                    .clickable(enabled = canSkipNext) { playerConnection.seekToNext() }
            ) {
                Icon(
                    painter = painterResource(R.drawable.skip_next),
                    contentDescription = null,
                    tint = if (canSkipNext) onSurfaceColor else onSurfaceColor.copy(alpha = 0.35f),
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
fun DockedBarMiniPlayerContent(
    offsetX: Float,
    position: Long,
    duration: Long,
    playerConnection: PlayerConnection,
    pureBlack: Boolean,
    isLiveMesh: Boolean,
    isExplicit: Boolean = false,
    isLive: Boolean = false,
) {
    val mediaMetadata by playerConnection.mediaMetadata.collectAsState()
    val currentSong by playerConnection.currentSong.collectAsState(initial = null)
    val resolvedMetadata = rememberResolvedPlayerMetadata(rawMediaMetadata = mediaMetadata, currentSong = currentSong)
    val displayMetadata = resolvedMetadata ?: mediaMetadata
    val isPlaying by playerConnection.isPlaying.collectAsState()
    val playbackState by playerConnection.playbackState.collectAsState()
    val canSkipPrevious by playerConnection.canSkipPrevious.collectAsState()
    val canSkipNext by playerConnection.canSkipNext.collectAsState()

    val isSystemInDarkTheme = isSystemInDarkTheme()
    val darkTheme by rememberEnumPreference(DarkModeKey, defaultValue = DarkMode.AUTO)
    val useDarkTheme = remember(darkTheme, isSystemInDarkTheme) {
        if (darkTheme == DarkMode.AUTO) isSystemInDarkTheme else darkTheme == DarkMode.ON
    }

    val barShape = RoundedCornerShape(12.dp)
    val backgroundColor = when {
        isLiveMesh -> Color.Black
        pureBlack && useDarkTheme -> Color.Black
        else -> MaterialTheme.colorScheme.surfaceContainerLow
    }
    val primaryColor = if (isLiveMesh) Color.White else MaterialTheme.colorScheme.primary
    val onSurfaceColor = if (isLiveMesh) Color.White else MaterialTheme.colorScheme.onSurface
    val secondaryColor = if (isLiveMesh) Color.White.copy(alpha = 0.7f) else MaterialTheme.colorScheme.onSurfaceVariant
    val progress = when {
        isLive -> 0f
        duration > 0L -> (position.toFloat() / duration).coerceIn(0f, 1f)
        else -> 0f
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(64.dp)
            .offset { IntOffset(offsetX.roundToInt(), 0) }
            .clip(barShape)
            .background(backgroundColor)
            .border(1.dp, onSurfaceColor.copy(alpha = 0.08f), barShape)
    ) {
        if (isLiveMesh) {
            MiniPlayerLiveMeshLayer(displayMetadata?.thumbnailUrl, isPlaying)
        }

        // Top linear progress bar
        if (!isLive) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .align(Alignment.TopCenter)
                    .drawWithContent {
                        drawRect(onSurfaceColor.copy(alpha = 0.1f))
                        drawRect(primaryColor, size = Size(size.width * progress, size.height))
                    }
            )
        } else {
            androidx.compose.material3.LinearProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .align(Alignment.TopCenter),
                color = primaryColor,
                trackColor = onSurfaceColor.copy(alpha = 0.1f),
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 10.dp, end = 8.dp, top = 3.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                if (displayMetadata?.thumbnailUrl != null) {
                    AsyncImage(
                        model = displayMetadata.thumbnailUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        painter = painterResource(R.drawable.music_note),
                        contentDescription = null,
                        tint = secondaryColor,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center
            ) {
                displayMetadata?.let { metadata ->
                    Text(
                        text = metadata.title,
                        color = onSurfaceColor,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.basicMarquee(iterations = 1, initialDelayMillis = 2500, velocity = 30.dp)
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (isLive) {
                            LiveStatusBadge(
                                isPlaying = isPlaying,
                                contentColor = onSurfaceColor.copy(alpha = 0.9f),
                                compact = true,
                                modifier = Modifier.padding(end = 6.dp)
                            )
                        }
                        MiniPlayerExplicitIcon(
                            isExplicit = isExplicit || metadata.explicit,
                            mediaId = metadata.id,
                            tint = secondaryColor,
                            modifier = Modifier.padding(end = 4.dp).size(13.dp)
                        )
                        val artistText = metadata.artists.joinToString { it.name }.takeIf { it.isNotBlank() }
                        val timeText = if (!isLive && duration > 0L) {
                            "${makeTimeString(position)} / ${makeTimeString(duration)}"
                        } else null
                        val subtitle = listOfNotNull(artistText, timeText).joinToString(" • ")
                        if (subtitle.isNotBlank()) {
                            Text(
                                text = subtitle,
                                color = secondaryColor,
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .weight(1f, fill = false)
                                    .basicMarquee(iterations = 1, initialDelayMillis = 2500, velocity = 30.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.width(6.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(36.dp)
                        .clip(CircleShape)
                        .clickable(enabled = canSkipPrevious) { playerConnection.seekToPrevious() }
                ) {
                    Icon(
                        painter = painterResource(R.drawable.skip_previous),
                        contentDescription = null,
                        tint = if (canSkipPrevious) onSurfaceColor else onSurfaceColor.copy(alpha = 0.35f),
                        modifier = Modifier.size(20.dp)
                    )
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .width(44.dp)
                        .height(36.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (isLiveMesh) Color.White.copy(alpha = 0.22f)
                            else MaterialTheme.colorScheme.primaryContainer
                        )
                        .clickable {
                            if (playbackState == Player.STATE_ENDED) {
                                playerConnection.player.seekTo(0, 0)
                                playerConnection.player.playWhenReady = true
                            } else {
                                playerConnection.togglePlayPause()
                            }
                        }
                ) {
                    Icon(
                        painter = painterResource(
                            when {
                                playbackState == Player.STATE_ENDED -> R.drawable.replay
                                isPlaying -> R.drawable.pause
                                else -> R.drawable.play
                            }
                        ),
                        contentDescription = stringResource(
                            if (playbackState == Player.STATE_ENDED || !isPlaying) R.string.play_action else R.string.pause_action
                        ),
                        tint = if (isLiveMesh) Color.White else MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(36.dp)
                        .clip(CircleShape)
                        .clickable(enabled = canSkipNext) { playerConnection.seekToNext() }
                ) {
                    Icon(
                        painter = painterResource(R.drawable.skip_next),
                        contentDescription = null,
                        tint = if (canSkipNext) onSurfaceColor else onSurfaceColor.copy(alpha = 0.35f),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun CompactCapsuleMiniPlayerContent(
    offsetX: Float,
    position: Long,
    duration: Long,
    playerConnection: PlayerConnection,
    pureBlack: Boolean,
    isLiveMesh: Boolean,
    isExplicit: Boolean = false,
    isLive: Boolean = false,
) {
    val mediaMetadata by playerConnection.mediaMetadata.collectAsState()
    val currentSong by playerConnection.currentSong.collectAsState(initial = null)
    val resolvedMetadata = rememberResolvedPlayerMetadata(rawMediaMetadata = mediaMetadata, currentSong = currentSong)
    val displayMetadata = resolvedMetadata ?: mediaMetadata
    val isPlaying by playerConnection.isPlaying.collectAsState()
    val playbackState by playerConnection.playbackState.collectAsState()
    val canSkipNext by playerConnection.canSkipNext.collectAsState()

    val isSystemInDarkTheme = isSystemInDarkTheme()
    val darkTheme by rememberEnumPreference(DarkModeKey, defaultValue = DarkMode.AUTO)
    val useDarkTheme = remember(darkTheme, isSystemInDarkTheme) {
        if (darkTheme == DarkMode.AUTO) isSystemInDarkTheme else darkTheme == DarkMode.ON
    }

    val backgroundColor = when {
        isLiveMesh -> Color.Black
        pureBlack && useDarkTheme -> Color.Black
        else -> MaterialTheme.colorScheme.surfaceContainerHighest
    }
    val primaryColor = if (isLiveMesh) Color.White else MaterialTheme.colorScheme.primary
    val onPrimaryColor = if (isLiveMesh) Color.Black else MaterialTheme.colorScheme.onPrimary
    val onSurfaceColor = if (isLiveMesh) Color.White else MaterialTheme.colorScheme.onSurface
    val secondaryColor = if (isLiveMesh) Color.White.copy(alpha = 0.72f) else MaterialTheme.colorScheme.onSurfaceVariant
    val progress = when {
        isLive -> 0f
        duration > 0L -> (position.toFloat() / duration).coerceIn(0f, 1f)
        else -> 0f
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(64.dp)
            .offset { IntOffset(offsetX.roundToInt(), 0) }
            .clip(CircleShape)
            .background(backgroundColor)
            .border(1.dp, onSurfaceColor.copy(alpha = 0.1f), CircleShape)
            .drawWithContent {
                drawContent()
                if (progress > 0f) {
                    drawRect(
                        color = primaryColor.copy(alpha = 0.09f),
                        size = Size(size.width * progress, size.height)
                    )
                }
            }
    ) {
        if (isLiveMesh) {
            MiniPlayerLiveMeshLayer(displayMetadata?.thumbnailUrl, isPlaying)
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                if (displayMetadata?.thumbnailUrl != null) {
                    AsyncImage(
                        model = displayMetadata.thumbnailUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        painter = painterResource(R.drawable.music_note),
                        contentDescription = null,
                        tint = secondaryColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center
            ) {
                displayMetadata?.let { metadata ->
                    Text(
                        text = metadata.title,
                        color = onSurfaceColor,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.basicMarquee(iterations = 1, initialDelayMillis = 2500, velocity = 30.dp)
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (isLive) {
                            LiveStatusBadge(
                                isPlaying = isPlaying,
                                contentColor = onSurfaceColor.copy(alpha = 0.9f),
                                compact = true,
                                modifier = Modifier.padding(end = 6.dp)
                            )
                        }
                        MiniPlayerExplicitIcon(
                            isExplicit = isExplicit || metadata.explicit,
                            mediaId = metadata.id,
                            tint = secondaryColor,
                            modifier = Modifier.padding(end = 4.dp).size(13.dp)
                        )
                        if (metadata.artists.any { it.name.isNotBlank() }) {
                            Text(
                                text = metadata.artists.joinToString { it.name },
                                color = secondaryColor,
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .weight(1f, fill = false)
                                    .basicMarquee(iterations = 1, initialDelayMillis = 2500, velocity = 30.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(primaryColor)
                    .clickable {
                        if (playbackState == Player.STATE_ENDED) {
                            playerConnection.player.seekTo(0, 0)
                            playerConnection.player.playWhenReady = true
                        } else {
                            playerConnection.togglePlayPause()
                        }
                    }
            ) {
                Icon(
                    painter = painterResource(
                        when {
                            playbackState == Player.STATE_ENDED -> R.drawable.replay
                            isPlaying -> R.drawable.pause
                            else -> R.drawable.play
                        }
                    ),
                    contentDescription = stringResource(
                        if (playbackState == Player.STATE_ENDED || !isPlaying) R.string.play_action else R.string.pause_action
                    ),
                    tint = onPrimaryColor,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.width(2.dp))

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(36.dp)
                    .clip(CircleShape)
                    .clickable(enabled = canSkipNext) { playerConnection.seekToNext() }
            ) {
                Icon(
                    painter = painterResource(R.drawable.skip_next),
                    contentDescription = null,
                    tint = if (canSkipNext) onSurfaceColor else onSurfaceColor.copy(alpha = 0.35f),
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
fun SwipeableMiniPlayerBox(
    modifier: Modifier = Modifier,
    swipeSensitivity: Float,
    swipeThumbnail: Boolean,
    playerConnection: PlayerConnection,
    layoutDirection: LayoutDirection,
    coroutineScope: CoroutineScope,
    pureBlack: Boolean = false,
    useLegacyBackground: Boolean = false,
    content: @Composable (Float) -> Unit
) {
    val offsetXAnimatable = remember { Animatable(0f) }
    var dragStartTime by remember { mutableStateOf(0L) }
    var totalDragDistance by remember { mutableFloatStateOf(0f) }

    val animationSpec = spring<Float>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessLow
    )

    fun calculateAutoSwipeThreshold(swipeSensitivity: Float): Int {
        return (600 / (1f + kotlin.math.exp(-(-11.44748 * swipeSensitivity + 9.04945)))).roundToInt()
    }
    val autoSwipeThreshold = calculateAutoSwipeThreshold(swipeSensitivity)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(MiniPlayerHeight)
            .windowInsetsPadding(rememberAppSystemBarsInsets().only(WindowInsetsSides.Horizontal))
            .let { baseModifier ->
                if (useLegacyBackground) {
                    baseModifier.background(
                        if (pureBlack) Color.Black
                        else MaterialTheme.colorScheme.surfaceContainer
                    )
                } else {
                    baseModifier.padding(horizontal = 12.dp)
                }
            }
            .let { baseModifier ->
                if (swipeThumbnail) {
                    baseModifier.pointerInput(Unit) {
                        detectHorizontalDragGestures(
                            onDragStart = {
                                dragStartTime = System.currentTimeMillis()
                                totalDragDistance = 0f
                            },
                            onDragCancel = {
                                coroutineScope.launch {
                                    offsetXAnimatable.animateTo(
                                        targetValue = 0f,
                                        animationSpec = animationSpec
                                    )
                                }
                            },
                            onHorizontalDrag = { _, dragAmount ->
                                val adjustedDragAmount =
                                    if (layoutDirection == LayoutDirection.Rtl) -dragAmount else dragAmount
                                val canSkipPrevious = playerConnection.player.previousMediaItemIndex != -1
                                val canSkipNext = playerConnection.player.nextMediaItemIndex != -1
                                val allowLeft = adjustedDragAmount < 0 && canSkipNext
                                val allowRight = adjustedDragAmount > 0 && canSkipPrevious
                                if (allowLeft || allowRight) {
                                    totalDragDistance += kotlin.math.abs(adjustedDragAmount)
                                    coroutineScope.launch {
                                        offsetXAnimatable.snapTo(offsetXAnimatable.value + adjustedDragAmount)
                                    }
                                }
                            },
                            onDragEnd = {
                                val dragDuration = System.currentTimeMillis() - dragStartTime
                                val velocity = if (dragDuration > 0) totalDragDistance / dragDuration else 0f
                                val currentOffset = offsetXAnimatable.value

                                val minDistanceThreshold = 50f
                                val velocityThreshold = (swipeSensitivity * -8.25f) + 8.5f

                                val shouldChangeSong = (
                                    kotlin.math.abs(currentOffset) > minDistanceThreshold &&
                                    velocity > velocityThreshold
                                ) || (kotlin.math.abs(currentOffset) > autoSwipeThreshold)

                                if (shouldChangeSong) {
                                    val isRightSwipe = currentOffset > 0
                                    val canSkipPrevious = playerConnection.player.previousMediaItemIndex != -1
                                    val canSkipNext = playerConnection.player.nextMediaItemIndex != -1

                                    if (isRightSwipe && canSkipPrevious) {
                                        playerConnection.seekToPrevious()
                                    } else if (!isRightSwipe && canSkipNext) {
                                        playerConnection.seekToNext()
                                    }
                                }

                                coroutineScope.launch {
                                    offsetXAnimatable.animateTo(
                                        targetValue = 0f,
                                        animationSpec = animationSpec
                                    )
                                }
                            }
                        )
                    }
                } else {
                    baseModifier
                }
            }
    ) {
        content(offsetXAnimatable.value)

        // Visual indicator
        if (offsetXAnimatable.value.absoluteValue > 50f) {
            Box(
                modifier = Modifier
                    .align(if (offsetXAnimatable.value > 0) Alignment.CenterStart else Alignment.CenterEnd)
                    .padding(horizontal = 16.dp)
            ) {
                Icon(
                    painter = painterResource(
                        if (offsetXAnimatable.value > 0) R.drawable.skip_previous else R.drawable.skip_next
                    ),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary.copy(
                        alpha = (offsetXAnimatable.value.absoluteValue / autoSwipeThreshold).coerceIn(0f, 1f)
                    ),
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

@Composable
fun RowScope.MiniPlayerInfo(
    mediaMetadata: MediaMetadata,
    isExplicit: Boolean = mediaMetadata.explicit,
    primaryTextColor: Color = MaterialTheme.colorScheme.onSurface,
    secondaryTextColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    isLive: Boolean = false,
    isPlaying: Boolean = true,
) {
    Column(
        modifier = Modifier
            .weight(1f)
            .padding(horizontal = 12.dp),
        verticalArrangement = Arrangement.Center
    ) {
        AnimatedContent(
            targetState = mediaMetadata.title,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "title"
        ) { title ->
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = primaryTextColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.basicMarquee()
            )
        }

        Row(
            horizontalArrangement = Arrangement.Start,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (isLive) {
                LiveStatusBadge(
                    isPlaying = isPlaying,
                    contentColor = primaryTextColor.copy(alpha = 0.9f),
                    compact = true,
                    modifier = Modifier.padding(end = 6.dp)
                )
            }
            MiniPlayerExplicitIcon(
                isExplicit = isExplicit,
                mediaId = mediaMetadata.id,
                tint = secondaryTextColor,
                modifier = Modifier
                    .padding(end = 4.dp)
                    .size(14.dp)
            )
            AnimatedContent(
                targetState = mediaMetadata.artists,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "artist",
                modifier = Modifier.weight(1f, fill = false)
            ) { artists ->
                Text(
                    text = artists.joinToString { it.name },
                    style = MaterialTheme.typography.bodySmall,
                    color = secondaryTextColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.basicMarquee()
                )
            }
        }
    }
}

@Composable
private fun MiniPlayerArtwork(
    mediaMetadata: MediaMetadata?,
    position: Long,
    duration: Long,
    isLoading: Boolean,
    modifier: Modifier = Modifier,
    isLiveMesh: Boolean = false,
    isLive: Boolean = false,
) {
    val progressColor = if (isLiveMesh) Color.White else MaterialTheme.colorScheme.primary
    val progressTrackColor = if (isLiveMesh) Color.White.copy(alpha = 0.2f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.18f)
    val imageBorderColor = if (isLiveMesh) Color.White.copy(alpha = 0.2f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.size(47.dp)
    ) {
        if (isLoading || isLive) {
            CircularWavyProgressIndicator(
                modifier = Modifier.fillMaxSize(),
                color = progressColor,
                trackColor = progressTrackColor
            )
        } else {
            CircularWavyProgressIndicator(
                progress = {
                    if (duration > 0L) (position.toFloat() / duration).coerceIn(0f, 1f) else 0f
                },
                modifier = Modifier.fillMaxSize(),
                color = progressColor,
                trackColor = progressTrackColor
            )
        }

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(37.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .border(
                    width = 1.dp,
                    color = imageBorderColor,
                    shape = CircleShape
                )
        ) {
            val thumbnailUrl = mediaMetadata?.thumbnailUrl
            if (thumbnailUrl != null) {
                AsyncImage(
                    model = thumbnailUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Image(
                    painter = painterResource(R.drawable.music_note),
                    contentDescription = null,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
private fun MiniPlayerTransportButton(
    iconResId: Int,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isPrimary: Boolean = false,
    iconColor: Color = MaterialTheme.colorScheme.onSurface,
    disabledIconColor: Color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
    containerColorPrimary: Color = MaterialTheme.colorScheme.surface,
    borderColorEnabled: Color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
    borderColorDisabled: Color = MaterialTheme.colorScheme.outline.copy(alpha = 0.12f)
) {
    val containerColor =
        if (isPrimary) containerColorPrimary else Color.Transparent
    val borderColor =
        if (enabled) borderColorEnabled
        else borderColorDisabled
    val iconTint =
        if (enabled) iconColor
        else disabledIconColor

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .then(modifier)
            .size(if (isPrimary) 40.dp else 36.dp)
            .clip(CircleShape)
            .background(containerColor)
            .border(width = 1.dp, color = borderColor, shape = CircleShape)
            .clickable(enabled = enabled, onClick = onClick)
    ) {
        Icon(
            painter = painterResource(iconResId),
            contentDescription = contentDescription,
            tint = iconTint,
            modifier = Modifier.size(if (isPrimary) 22.dp else 18.dp)
        )
    }
}

@Composable
private fun MiniPlayerTransportControls(
    isPlaying: Boolean,
    playbackState: Int,
    isLoading: Boolean,
    canSkipPrevious: Boolean,
    canSkipNext: Boolean,
    playerConnection: PlayerConnection,
    iconColor: Color = MaterialTheme.colorScheme.onSurface,
    disabledIconColor: Color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
    containerColorPrimary: Color = MaterialTheme.colorScheme.surface,
    borderColorEnabled: Color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
    borderColorDisabled: Color = MaterialTheme.colorScheme.outline.copy(alpha = 0.12f)
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        MiniPlayerTransportButton(
            iconResId = R.drawable.skip_previous,
            contentDescription = null,
            onClick = { playerConnection.seekToPrevious() },
            enabled = canSkipPrevious,
            iconColor = iconColor,
            disabledIconColor = disabledIconColor,
            containerColorPrimary = containerColorPrimary,
            borderColorEnabled = borderColorEnabled,
            borderColorDisabled = borderColorDisabled
        )

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(40.dp)
        ) {
            MiniPlayerTransportButton(
                iconResId = when {
                    playbackState == Player.STATE_ENDED -> R.drawable.replay
                    isPlaying -> R.drawable.pause
                    else -> R.drawable.play
                },
                contentDescription = stringResource(
                    if (playbackState == Player.STATE_ENDED || !isPlaying) R.string.play_action else R.string.pause_action
                ),
                onClick = {
                    if (playbackState == Player.STATE_ENDED) {
                        playerConnection.player.seekTo(0, 0)
                        playerConnection.player.playWhenReady = true
                    } else {
                        playerConnection.togglePlayPause()
                    }
                },
                isPrimary = true,
                iconColor = iconColor,
                disabledIconColor = disabledIconColor,
                containerColorPrimary = containerColorPrimary,
                borderColorEnabled = borderColorEnabled,
                borderColorDisabled = borderColorDisabled
            )
        }

        MiniPlayerTransportButton(
            iconResId = R.drawable.skip_next,
            contentDescription = null,
            onClick = { playerConnection.seekToNext() },
            enabled = canSkipNext,
            iconColor = iconColor,
            disabledIconColor = disabledIconColor,
            containerColorPrimary = containerColorPrimary,
            borderColorEnabled = borderColorEnabled,
            borderColorDisabled = borderColorDisabled
        )
    }
}

@Composable
fun NewMiniPlayerContent(
    pureBlack: Boolean,
    position: Long,
    duration: Long,
    playerConnection: PlayerConnection,
    isLiveMesh: Boolean = false,
    isExplicit: Boolean = false,
    isLive: Boolean = false,
) {
    val isPlaying by playerConnection.isPlaying.collectAsState()
    val playbackState by playerConnection.playbackState.collectAsState()
    val mediaMetadata by playerConnection.mediaMetadata.collectAsState()
    val currentSong by playerConnection.currentSong.collectAsState(initial = null)
    val resolvedMetadata = rememberResolvedPlayerMetadata(rawMediaMetadata = mediaMetadata, currentSong = currentSong)
    val displayMetadata = resolvedMetadata ?: mediaMetadata
    val canSkipPrevious by playerConnection.canSkipPrevious.collectAsState()
    val canSkipNext by playerConnection.canSkipNext.collectAsState()

    val isLoading = playbackState == Player.STATE_BUFFERING

    val primaryTextColor = if (isLiveMesh) Color.White else MaterialTheme.colorScheme.onSurface
    val secondaryTextColor = if (isLiveMesh) Color.White.copy(alpha = 0.7f) else MaterialTheme.colorScheme.onSurfaceVariant
    val iconColor = if (isLiveMesh) Color.White else MaterialTheme.colorScheme.onSurface
    val disabledIconColor = if (isLiveMesh) Color.White.copy(alpha = 0.38f) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
    val containerColorPrimary = if (isLiveMesh) Color.White.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surface
    val borderColorEnabled = if (isLiveMesh) Color.White.copy(alpha = 0.3f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
    val borderColorDisabled = if (isLiveMesh) Color.White.copy(alpha = 0.12f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.12f)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 8.dp, vertical = 8.dp),
    ) {
        MiniPlayerArtwork(
            mediaMetadata = displayMetadata,
            position = position,
            duration = duration,
            isLoading = isLoading,
            isLiveMesh = isLiveMesh,
            isLive = isLive,
        )

        Spacer(modifier = Modifier.width(5.dp))

        displayMetadata?.let {
            MiniPlayerInfo(
                mediaMetadata = it,
                isExplicit = isExplicit || it.explicit,
                primaryTextColor = primaryTextColor,
                secondaryTextColor = secondaryTextColor,
                isLive = isLive,
                isPlaying = isPlaying,
            )
        } ?: Spacer(Modifier.weight(1f))

        Spacer(modifier = Modifier.width(12.dp))

        MiniPlayerTransportControls(
            isPlaying = isPlaying,
            playbackState = playbackState,
            isLoading = isLoading,
            canSkipPrevious = canSkipPrevious,
            canSkipNext = canSkipNext,
            playerConnection = playerConnection,
            iconColor = iconColor,
            disabledIconColor = disabledIconColor,
            containerColorPrimary = containerColorPrimary,
            borderColorEnabled = borderColorEnabled,
            borderColorDisabled = borderColorDisabled
        )
    }
}

@Composable
fun MiniMediaInfo(
    mediaMetadata: MediaMetadata,
    error: PlaybackException?,
    modifier: Modifier = Modifier,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier,
    ) {
        Box(modifier = Modifier.padding(6.dp)) {
            AsyncImage(
                model = mediaMetadata.thumbnailUrl,
                contentDescription = null,
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(ThumbnailCornerRadius)),
            )
            androidx.compose.animation.AnimatedVisibility(
                visible = error != null,
                enter = fadeIn(),
                exit = fadeOut(),
            ) {
                Box(
                    Modifier
                        .size(48.dp)
                        .background(
                            color = Color.Black.copy(alpha = 0.6f),
                            shape = RoundedCornerShape(ThumbnailCornerRadius),
                        ),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.info),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.align(Alignment.Center),
                    )
                }
            }
        }
    }
}
