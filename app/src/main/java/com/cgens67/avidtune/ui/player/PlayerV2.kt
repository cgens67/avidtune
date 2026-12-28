@file:OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class,
    ExperimentalSharedTransitionApi::class,
    ExperimentalFoundationApi::class,
)

package com.cgens67.avidtune.ui.player

import android.content.res.Configuration
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderColors
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.navigation.NavController
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.cgens67.avidtune.LocalDatabase
import com.cgens67.avidtune.LocalPlayerConnection
import com.cgens67.avidtune.R
import com.cgens67.avidtune.constants.*
import com.cgens67.avidtune.db.entities.LyricsEntity
import com.cgens67.avidtune.db.entities.Song
import com.cgens67.avidtune.extensions.currentMetadata
import com.cgens67.avidtune.extensions.metadata
import com.cgens67.avidtune.extensions.togglePlayPause
import com.cgens67.avidtune.extensions.toggleRepeatMode
import com.cgens67.avidtune.models.MediaMetadata
import com.cgens67.avidtune.models.toMediaMetadata
import com.cgens67.avidtune.rememberAppSystemBarsInsets
import com.cgens67.avidtune.together.TogetherRole
import com.cgens67.avidtune.together.TogetherSessionState
import com.cgens67.avidtune.ui.component.*
import com.cgens67.avidtune.ui.menu.LyricsMenu
import com.cgens67.avidtune.ui.menu.PlayerMenu
import com.cgens67.avidtune.ui.menu.ShowMediaInfo
import com.cgens67.avidtune.ui.screens.CommentSheet
import com.cgens67.avidtune.ui.screens.settings.PlayerTextAlignment
import com.cgens67.avidtune.ui.utils.resize
import com.cgens67.avidtune.utils.makeTimeString
import com.cgens67.avidtune.utils.rememberEnumPreference
import com.cgens67.avidtune.utils.rememberPreference
import com.cgens67.innertube.YouTube
import com.cgens67.innertube.models.WatchEndpoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

enum class PlayerInternalState { COVER, LYRICS, QUEUE }

internal sealed interface CachedEpisodeHost {
    data object None : CachedEpisodeHost
    data class Found(val artist: MediaMetadata.Artist) : CachedEpisodeHost
}

internal val explicitStatusCache = ConcurrentHashMap<String, Boolean>()
internal val episodeHostCache = ConcurrentHashMap<String, CachedEpisodeHost>()

private const val V2_CHROME_ALPHA_DROP = 0.14f
private val V2VibrantChromeInk = Color(0xFF9E9E9E).copy(alpha = 1f - V2_CHROME_ALPHA_DROP)
private val V2BrightChromeInk = Color(0xFFAEAEAE)
private const val V2_VIBRANT_CHROME_FLOOR = 0.12f

private fun v2Ink(lightInk: Boolean, baseAlpha: Float = 1f): Color =
    (if (lightInk) Color.White else Color.Black).copy(alpha = baseAlpha.coerceIn(0f, 1f))

private fun Modifier.v2AdditiveChrome(enabled: Boolean): Modifier =
    if (!enabled) this else this.drawWithCache {
        val layer = obtainGraphicsLayer().apply { blendMode = BlendMode.Plus }
        onDrawWithContent {
            layer.record { this@onDrawWithContent.drawContent() }
            drawLayer(layer)
        }
    }

private fun Modifier.v2VibrantChrome(enabled: Boolean): Modifier =
    if (!enabled || Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
        v2AdditiveChrome(enabled)
    } else {
        drawWithCache {
            val floor = obtainGraphicsLayer().apply {
                blendMode = BlendMode.Plus
                alpha = V2_VIBRANT_CHROME_FLOOR // 0.12f
            }
            val dodge = obtainGraphicsLayer().apply {
                blendMode = BlendMode.ColorDodge
            }
            onDrawWithContent {
                floor.record { this@onDrawWithContent.drawContent() }
                dodge.record { this@onDrawWithContent.drawContent() }
                drawLayer(floor)
                drawLayer(dodge)
            }
        }
    }

@Composable
private fun PlayerV2CircleGlyph(
    painter: Painter,
    contentDescription: String,
    onClick: () -> Unit,
    lightInk: Boolean,
    useChrome: Boolean,
    immersiveArtwork: Boolean,
    modifier: Modifier = Modifier,
    visualSize: Dp = 36.dp,
    iconSize: Dp = 20.dp,
    tintOverride: Color? = null,
    containerOverride: Color? = null,
    enabled: Boolean = true,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.86f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "v2CircleGlyphScale",
    )
    val containerColor = containerOverride ?: when {
        immersiveArtwork -> Color.Black.copy(alpha = 0.28f)
        useChrome -> Color.White.copy(alpha = 0.14f)
        lightInk -> Color.White.copy(alpha = 0.12f)
        else -> MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.82f)
    }
    val glyphTint = tintOverride ?: v2Ink(lightInk, if (immersiveArtwork) 0.94f else 0.90f)
    val applyChrome = useChrome && tintOverride == null

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .size(visualSize)
                .clip(CircleShape)
                .background(containerColor)
                .indication(interactionSource, LocalIndication.current),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painter,
                contentDescription = contentDescription,
                tint = glyphTint,
                modifier = Modifier
                    .size(iconSize)
                    .v2VibrantChrome(enabled = applyChrome),
            )
        }
    }
}

private val BOTTOM_ACTION_SIZE = 44.dp
private val BOTTOM_ICON_SIZE = 24.dp
private val BOTTOM_ACTIVE_TILE_SIZE = 34.dp
private val BOTTOM_ACTIVE_TILE_CORNER = 7.dp
private val PILL_SEGMENT_WIDTH = 62.dp

@Composable
private fun PlayerV2BottomGlyph(
    painter: Painter,
    contentDescription: String,
    active: Boolean,
    onClick: () -> Unit,
    lightInk: Boolean,
    useChrome: Boolean,
    immersiveArtwork: Boolean,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.88f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "v2BottomGlyphScale",
    )
    val tileDodged = useChrome && lightInk && !immersiveArtwork
    val tileColor = when {
        tileDodged -> V2BrightChromeInk
        immersiveArtwork -> Color.White.copy(alpha = 0.88f)
        lightInk -> Color.White.copy(alpha = 0.65f)
        else -> MaterialTheme.colorScheme.primary
    }
    val applyInactiveChrome = useChrome && lightInk && !immersiveArtwork
    val inactiveTint = when {
        applyInactiveChrome -> V2BrightChromeInk
        immersiveArtwork -> Color.White.copy(alpha = 0.90f)
        lightInk -> Color.White.copy(alpha = 0.78f)
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(BOTTOM_ACTION_SIZE)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(BOTTOM_ACTION_SIZE)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .then(
                    if (active) {
                        (if (tileDodged) {
                            Modifier.v2VibrantChrome(true)
                        } else {
                            Modifier
                        })
                            .graphicsLayer {
                                compositingStrategy = CompositingStrategy.Offscreen
                            }
                            .drawWithContent {
                                drawContent()
                                val side = BOTTOM_ACTIVE_TILE_SIZE.toPx()
                                val corner = BOTTOM_ACTIVE_TILE_CORNER.toPx()
                                drawRoundRect(
                                    color = tileColor,
                                    topLeft = Offset((size.width - side) / 2f, (size.height - side) / 2f),
                                    size = Size(side, side),
                                    cornerRadius = CornerRadius(corner, corner),
                                    blendMode = BlendMode.SrcOut,
                                )
                            }
                    } else {
                        Modifier
                    }
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painter,
                contentDescription = contentDescription,
                tint = if (active) {
                    if (lightInk) Color.White else MaterialTheme.colorScheme.onPrimary
                } else {
                    inactiveTint
                },
                modifier = Modifier
                    .size(BOTTOM_ICON_SIZE)
                    .then(
                        if (!active) {
                            Modifier
                                .v2VibrantChrome(applyInactiveChrome)
                                .alpha(if (enabled) 1f else 0.38f)
                        } else {
                            Modifier
                        }
                    ),
            )
        }
    }
}

@Composable
private fun PlayerV2CapsulePill(
    lightInk: Boolean,
    immersiveArtwork: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    val pillTint = when {
        immersiveArtwork -> Color.Black.copy(alpha = 0.34f)
        lightInk -> Color.White.copy(alpha = 0.14f)
        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f)
    }
    val borderBrush = if (lightInk) {
        Brush.verticalGradient(
            0f to Color.White.copy(alpha = 0.32f),
            1f to Color.White.copy(alpha = 0.10f),
        )
    } else {
        Brush.verticalGradient(
            0f to MaterialTheme.colorScheme.outline.copy(alpha = 0.28f),
            1f to MaterialTheme.colorScheme.outline.copy(alpha = 0.12f),
        )
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .height(BOTTOM_ACTION_SIZE)
            .clip(CircleShape)
            .background(pillTint)
            .border(width = 1.dp, brush = borderBrush, shape = CircleShape)
            .animateContentSize(
                animationSpec = spring(
                    dampingRatio = 0.82f,
                    stiffness = Spring.StiffnessMediumLow,
                )
            ),
        content = content,
    )
}

@Composable
private fun PlayerV2PillDivider(
    lightInk: Boolean,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .width(1.dp)
            .fillMaxHeight()
            .background(
                if (lightInk) Color.White.copy(alpha = 0.20f)
                else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
            )
    )
}

@Composable
private fun PlayerV2PillSegment(
    painter: Painter,
    contentDescription: String,
    highlighted: Boolean,
    onClick: () -> Unit,
    lightInk: Boolean,
    useChrome: Boolean,
    immersiveArtwork: Boolean,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.90f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "v2PillSegmentScale",
    )
    val segmentFill = when {
        highlighted && immersiveArtwork -> Color.White.copy(alpha = 0.22f)
        highlighted && lightInk -> Color.White.copy(alpha = 0.16f)
        highlighted -> MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
        else -> Color.Transparent
    }
    val applyChrome = useChrome && lightInk && !immersiveArtwork && !highlighted
    val iconTint = when {
        applyChrome -> V2BrightChromeInk
        !highlighted && immersiveArtwork -> Color.White.copy(alpha = 0.88f)
        !highlighted && lightInk -> Color.White.copy(alpha = 0.78f)
        !highlighted -> MaterialTheme.colorScheme.onSurfaceVariant
        lightInk -> Color.White
        else -> MaterialTheme.colorScheme.primary
    }

    Box(
        modifier = modifier
            .width(PILL_SEGMENT_WIDTH)
            .height(BOTTOM_ACTION_SIZE)
            .background(segmentFill)
            .alpha(if (enabled) 1f else 0.38f)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painter,
            contentDescription = contentDescription,
            tint = iconTint,
            modifier = Modifier
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .size(22.dp)
                .then(if (applyChrome) Modifier.v2VibrantChrome(true) else Modifier),
        )
    }
}

@Composable
private fun PlayerV2BottomActionRow(
    mediaMetadata: MediaMetadata?,
    playerState: PlayerInternalState,
    onPlayerStateChange: (PlayerInternalState) -> Unit,
    showCommentsSheet: Boolean,
    onOpenComments: () -> Unit,
    repeatMode: Int,
    onToggleRepeat: () -> Unit,
    isListenTogetherGuest: Boolean,
    lightInk: Boolean,
    useChrome: Boolean,
    immersiveArtwork: Boolean,
    commentsTestTag: String,
    isLive: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val showComments = !mediaMetadata?.id.isNullOrBlank() &&
        !com.cgens67.avidtune.local.isLocalMediaId(mediaMetadata?.id)
    val isQueueActive = playerState == PlayerInternalState.QUEUE
    val isLyricsActive = playerState == PlayerInternalState.LYRICS
    val isRepeatActive = repeatMode != Player.REPEAT_MODE_OFF

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val centerWidth = if (showComments) PILL_SEGMENT_WIDTH * 2 + 1.dp else BOTTOM_ACTION_SIZE
        val edgeInset = ((maxWidth - BOTTOM_ACTION_SIZE * 2 - centerWidth) / 4).coerceAtLeast(0.dp)

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = edgeInset),
            contentAlignment = Alignment.Center,
        ) {
            // Left: Lyrics
            PlayerV2BottomGlyph(
                painter = painterResource(R.drawable.lyrics),
                contentDescription = stringResource(R.string.lyrics),
                active = isLyricsActive,
                onClick = {
                    onPlayerStateChange(if (isLyricsActive) PlayerInternalState.COVER else PlayerInternalState.LYRICS)
                },
                lightInk = lightInk,
                useChrome = useChrome,
                immersiveArtwork = immersiveArtwork,
                modifier = Modifier.align(Alignment.CenterStart),
            )

            // Center: [ Comments | Loop ] capsule pill (collapses to standalone Loop when local)
            val repeatPainter = painterResource(
                if (repeatMode == Player.REPEAT_MODE_ONE) R.drawable.repeat_one else R.drawable.repeat
            )
            val repeatDescription = stringResource(
                when (repeatMode) {
                    Player.REPEAT_MODE_ONE -> R.string.repeat_mode_one
                    Player.REPEAT_MODE_ALL -> R.string.repeat_mode_all
                    else -> R.string.repeat_mode_off
                }
            )
            if (showComments) {
                PlayerV2CapsulePill(
                    lightInk = lightInk,
                    immersiveArtwork = immersiveArtwork,
                ) {
                    PlayerV2PillSegment(
                        painter = painterResource(R.drawable.chat_msg),
                        contentDescription = stringResource(if (isLive) R.string.live_chat else R.string.comments),
                        highlighted = showCommentsSheet,
                        onClick = onOpenComments,
                        lightInk = lightInk,
                        useChrome = useChrome,
                        immersiveArtwork = immersiveArtwork,
                        modifier = Modifier.testTag(commentsTestTag),
                    )
                    PlayerV2PillDivider(lightInk = lightInk)
                    PlayerV2PillSegment(
                        painter = repeatPainter,
                        contentDescription = repeatDescription,
                        highlighted = isRepeatActive,
                        onClick = onToggleRepeat,
                        lightInk = lightInk,
                        useChrome = useChrome,
                        immersiveArtwork = immersiveArtwork,
                        enabled = !isListenTogetherGuest,
                    )
                }
            } else {
                PlayerV2BottomGlyph(
                    painter = repeatPainter,
                    contentDescription = repeatDescription,
                    active = isRepeatActive,
                    onClick = onToggleRepeat,
                    lightInk = lightInk,
                    useChrome = useChrome,
                    immersiveArtwork = immersiveArtwork,
                    enabled = !isListenTogetherGuest,
                )
            }

            // Right: Queue
            PlayerV2BottomGlyph(
                painter = painterResource(R.drawable.queue_music),
                contentDescription = stringResource(R.string.queue),
                active = isQueueActive,
                onClick = {
                    onPlayerStateChange(if (isQueueActive) PlayerInternalState.COVER else PlayerInternalState.QUEUE)
                },
                lightInk = lightInk,
                useChrome = useChrome,
                immersiveArtwork = immersiveArtwork,
                modifier = Modifier.align(Alignment.CenterEnd),
            )
        }
    }
}

private fun cleanPlayerArtists(
    artists: List<MediaMetadata.Artist>?,
    album: MediaMetadata.Album?
): List<MediaMetadata.Artist> {
    if (artists.isNullOrEmpty()) return emptyList()
    val albumId = album?.id?.takeIf { it.isNotBlank() }
    val albumTitle = album?.title?.trim()
    return artists.filter { artist ->
        if (com.cgens67.innertube.pages.PageHelper.isInvalidArtistToken(artist.name)) {
            return@filter false
        }
        val id = artist.id?.takeIf { it.isNotBlank() }
        if (id != null) {
            !id.startsWith("MPSP") &&
                !id.startsWith("MPREb_") &&
                id != albumId
        } else {
            artist.name.isNotBlank() &&
                (albumTitle == null || !artist.name.trim().equals(albumTitle, ignoreCase = true))
        }
    }
}

@Composable
internal fun rememberResolvedPlayerMetadata(
    rawMediaMetadata: MediaMetadata?,
    currentSong: Song?,
): MediaMetadata? {
    val currentSongMetadata = currentSong?.toMediaMetadata()
    val currentMediaId = rawMediaMetadata?.id ?: currentSongMetadata?.id
    val resolvedAlbum = rawMediaMetadata?.album ?: currentSongMetadata?.album
    val currentAlbumId = resolvedAlbum?.id
    val currentAlbumTitle = resolvedAlbum?.title

    var fetchedExplicit by remember(currentMediaId) {
        mutableStateOf(currentMediaId?.let { explicitStatusCache[it] })
    }
    var resolvedEpisodeHost by remember(currentMediaId) {
        mutableStateOf((currentMediaId?.let { episodeHostCache[it] } as? CachedEpisodeHost.Found)?.artist)
    }

    LaunchedEffect(currentMediaId, currentAlbumId, rawMediaMetadata?.explicit, currentSongMetadata?.explicit) {
        val id = currentMediaId ?: return@LaunchedEffect
        if (id.isBlank() || com.cgens67.avidtune.local.isLocalMediaId(id)) {
            fetchedExplicit = rawMediaMetadata?.explicit == true || currentSongMetadata?.explicit == true
            return@LaunchedEffect
        }
        if (rawMediaMetadata?.explicit == true || currentSongMetadata?.explicit == true) {
            explicitStatusCache[id] = true
            fetchedExplicit = true
            return@LaunchedEffect
        }
        explicitStatusCache[id]?.let { cached ->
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
            explicitStatusCache[id] = resolvedExplicit
            fetchedExplicit = resolvedExplicit
        }
    }

    val rawCleanedArtists = remember(rawMediaMetadata?.artists, resolvedAlbum) {
        cleanPlayerArtists(rawMediaMetadata?.artists, resolvedAlbum)
    }
    val songCleanedArtists = remember(currentSongMetadata?.artists, resolvedAlbum) {
        cleanPlayerArtists(currentSongMetadata?.artists, resolvedAlbum)
    }

    val showHostFallback = remember(currentAlbumId, currentAlbumTitle) {
        if (currentAlbumId?.startsWith("MPSP") != true) null
        else currentAlbumTitle?.let { title ->
            val parts = title.split(Regex("\\s*[|–—]\\s*|\\s+-\\s+"))
            if (parts.size >= 2) {
                val candidate = parts.last().trim()
                if (candidate.isNotEmpty() && !candidate.equals(title.trim(), ignoreCase = true)) {
                    MediaMetadata.Artist(id = null, name = candidate)
                } else null
            } else null
        }
    }

    LaunchedEffect(currentMediaId, currentAlbumId, currentAlbumTitle, rawCleanedArtists, songCleanedArtists) {
        val id = currentMediaId ?: return@LaunchedEffect
        if (id.isBlank() || com.cgens67.avidtune.local.isLocalMediaId(id)) {
            resolvedEpisodeHost = null
            return@LaunchedEffect
        }
        val isPodcastEpisode = currentAlbumId?.startsWith("MPSP") == true
        val hasValidArtists = rawCleanedArtists.any { !it.id.isNullOrBlank() && !it.id.startsWith("LA") } ||
            songCleanedArtists.any { !it.id.isNullOrBlank() && !it.id.startsWith("LA") }
        val needsHostLookup = isPodcastEpisode || (rawCleanedArtists.isEmpty() && songCleanedArtists.isEmpty())
        if (!needsHostLookup || hasValidArtists) {
            resolvedEpisodeHost = null
            return@LaunchedEffect
        }
        episodeHostCache[id]?.let { cached ->
            resolvedEpisodeHost = (cached as? CachedEpisodeHost.Found)?.artist
            return@LaunchedEffect
        }
        val host = withContext(Dispatchers.IO) {
            val info = YouTube.getMediaInfo(id).getOrNull()
            val authorId = info?.authorId?.takeIf {
                it.isNotBlank() &&
                    !it.startsWith("MPSP") &&
                    !it.startsWith("MPREb_") &&
                    it != currentAlbumId
            }
            var authorName = info?.author?.trim()?.takeIf {
                it.isNotEmpty() &&
                    (currentAlbumTitle == null || !it.equals(currentAlbumTitle.trim(), ignoreCase = true))
            }
            if (authorName == null && isPodcastEpisode && currentAlbumTitle != null) {
                val parts = currentAlbumTitle.split(Regex("\\s*[|–—]\\s*|\\s+-\\s+"))
                if (parts.size >= 2) {
                    val candidate = parts.last().trim()
                    if (candidate.isNotEmpty() && !candidate.equals(currentAlbumTitle.trim(), ignoreCase = true)) {
                        authorName = candidate
                    }
                }
            }
            if (authorName == null) {
                authorName = info?.author?.trim()?.takeIf { it.isNotEmpty() }
            }
            if (authorName != null) {
                MediaMetadata.Artist(id = authorId, name = authorName)
            } else {
                null
            }
        }
        episodeHostCache[id] = if (host != null) CachedEpisodeHost.Found(host) else CachedEpisodeHost.None
        resolvedEpisodeHost = host
    }

    return remember(currentSongMetadata, rawMediaMetadata, currentSong, fetchedExplicit, resolvedEpisodeHost, showHostFallback, rawCleanedArtists, songCleanedArtists) {
        val base = currentSongMetadata ?: rawMediaMetadata
        val isExplicit = rawMediaMetadata?.explicit == true ||
                currentSongMetadata?.explicit == true ||
                fetchedExplicit == true ||
                currentSong?.song?.title?.contains("explicit", ignoreCase = true) == true ||
                rawMediaMetadata?.title?.contains("explicit", ignoreCase = true) == true

        val dbCleanArtists = cleanPlayerArtists(currentSong?.artists?.map { MediaMetadata.Artist(id = it.id, name = it.name) }, resolvedAlbum)
        val candidateArtists = when {
            rawCleanedArtists.isNotEmpty() -> rawCleanedArtists
            songCleanedArtists.isNotEmpty() -> songCleanedArtists
            else -> emptyList()
        }

        val artists = candidateArtists.mapIndexed { index, artist ->
            if (artist.id != null && !artist.id.startsWith("LA")) artist
            else {
                val fromRaw = rawCleanedArtists.getOrNull(index)?.takeIf { !it.id.isNullOrBlank() }
                val fromSong = (songCleanedArtists.ifEmpty { dbCleanArtists })
                    .find { it.name.equals(artist.name, ignoreCase = true) }
                when {
                    fromRaw?.id != null && !fromRaw.id.startsWith("LA") -> artist.copy(id = fromRaw.id)
                    fromSong?.id != null && !fromSong.id.startsWith("LA") -> artist.copy(id = fromSong.id)
                    fromRaw?.id != null -> artist.copy(id = fromRaw.id)
                    fromSong?.id != null -> artist.copy(id = fromSong.id)
                    else -> artist
                }
            }
        }.ifEmpty {
            listOfNotNull(resolvedEpisodeHost ?: showHostFallback)
        }

        base?.copy(
            explicit = isExplicit,
            artists = artists,
            isVideo = rawMediaMetadata?.isVideo ?: (base?.isVideo ?: false),
            setVideoId = rawMediaMetadata?.setVideoId ?: base?.setVideoId
        )
    }
}

fun Modifier.customSoftShadow(
    elevation: Dp,
    cornerRadius: Dp = 12.dp,
    enabled: Boolean = true
): Modifier = if (enabled && elevation > 0.dp) {
    this.shadow(
        elevation = elevation,
        shape = RoundedCornerShape(cornerRadius),
        clip = false,
        ambientColor = Color.Black.copy(alpha = 0.25f),
        spotColor = Color.Black.copy(alpha = 0.35f)
    )
} else this

@Composable
fun Modifier.SwipeGesture(
    enabled: Boolean = true,
    onSwipeLeft: () -> Unit = {},
    onSwipeRight: () -> Unit = {}
): Modifier {
    val currentOnSwipeLeft by rememberUpdatedState(onSwipeLeft)
    val currentOnSwipeRight by rememberUpdatedState(onSwipeRight)
    return if (!enabled) this else this.pointerInput(enabled) {
        var totalDrag = 0f
        detectHorizontalDragGestures(
            onDragStart = { totalDrag = 0f },
            onHorizontalDrag = { _, dragAmount ->
                totalDrag += dragAmount
            },
            onDragEnd = {
                if (totalDrag > 80f) {
                    currentOnSwipeRight()
                } else if (totalDrag < -80f) {
                    currentOnSwipeLeft()
                }
            },
            onDragCancel = { totalDrag = 0f }
        )
    }
}

object PlayerSliderColors {
    @Composable
    fun getSliderColors(
        activeColor: Color,
        playerBackground: PlayerBackgroundStyle,
        useDarkTheme: Boolean
    ): SliderColors = SliderDefaults.colors(
        activeTrackColor = activeColor,
        inactiveTrackColor = activeColor.copy(alpha = 0.25f),
        thumbColor = activeColor
    )
}

@Composable
fun PlayerV2Slider(
    sliderStyle: SliderStyle,
    currentPos: Long,
    duration: Long,
    isPlaying: Boolean,
    isListenTogetherGuest: Boolean,
    adaptivePrimary: Color,
    playerBackground: PlayerBackgroundStyle,
    useDarkTheme: Boolean,
    onValueChange: (Long) -> Unit,
    onSeekTo: (Long) -> Unit,
    currentSkipSegments: List<Pair<Long, Long>> = emptyList(),
    sponsorBlockEnabled: Boolean = false,
    isLive: Boolean = false,
    isSeekable: Boolean = true,
    modifier: Modifier = Modifier
) {
    var scrubbedValue by remember { mutableStateOf<Float?>(null) }
    val hasValidDuration = duration != C.TIME_UNSET && duration > 0L
    val isUnboundedLive = isLive
    if (isUnboundedLive) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(32.dp),
            contentAlignment = Alignment.Center
        ) {
            LinearWavyProgressIndicator(
                modifier = Modifier.fillMaxWidth(),
                color = adaptivePrimary,
                trackColor = adaptivePrimary.copy(alpha = 0.25f),
            )
        }
        return
    }
    val maxRange = if (!hasValidDuration) 0f else duration.toFloat()
    val displayValue = (scrubbedValue ?: currentPos.toFloat()).coerceIn(0f, if (maxRange > 0f) maxRange else 1f)
    val canDrag = !isListenTogetherGuest && hasValidDuration

    val sponsorFractions = remember(currentSkipSegments, duration, sponsorBlockEnabled, isLive) {
        if (isLive || !sponsorBlockEnabled || !hasValidDuration) emptyList()
        else currentSkipSegments.map { (startMs, endMs) ->
            (startMs.toFloat() / duration).coerceIn(0f, 1f) to (endMs.toFloat() / duration).coerceIn(0f, 1f)
        }
    }
    val currentProgressFrac = when {
        isUnboundedLive -> 1f
        maxRange > 0f -> (displayValue / maxRange).coerceIn(0f, 1f)
        else -> 0f
    }
    val primarySliderColors = SliderDefaults.colors(
        activeTrackColor = adaptivePrimary,
        inactiveTrackColor = adaptivePrimary.copy(alpha = 0.25f),
        thumbColor = adaptivePrimary,
        disabledActiveTrackColor = adaptivePrimary,
        disabledInactiveTrackColor = adaptivePrimary.copy(alpha = 0.25f),
        disabledThumbColor = adaptivePrimary,
    )

    com.cgens67.avidtune.ui.component.AbLoopSliderContainer(
        durationMs = duration,
        isLive = isLive,
        enabled = canDrag,
        horizontalPadding = 0.dp,
        trackInset = when (sliderStyle) {
            SliderStyle.EXPANDING -> 4.dp
            SliderStyle.DEFAULT -> 2.dp
            else -> 10.dp
        },
        accentColor = adaptivePrimary,
        modifier = modifier.fillMaxWidth(),
    ) { _ ->
        when (sliderStyle) {
            SliderStyle.EXPANDING -> {
                val trackInteractionSource = remember { MutableInteractionSource() }
                val isTrackDragged by trackInteractionSource.collectIsDraggedAsState()
                val isTrackPressed by trackInteractionSource.collectIsPressedAsState()
                val isTrackActive = canDrag && (isTrackDragged || isTrackPressed)

                val trackHeight by animateDpAsState(
                    targetValue = if (isTrackActive) 12.dp else 6.dp,
                    animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium),
                    label = "trackScale"
                )
                val expandingBaseColors = PlayerSliderColors.getSliderColors(
                    activeColor = adaptivePrimary.copy(alpha = 0.8f),
                    playerBackground = playerBackground,
                    useDarkTheme = useDarkTheme
                )
                val expandingColors = SliderDefaults.colors(
                    activeTrackColor = expandingBaseColors.activeTrackColor,
                    inactiveTrackColor = expandingBaseColors.inactiveTrackColor,
                    thumbColor = expandingBaseColors.thumbColor,
                    disabledActiveTrackColor = expandingBaseColors.activeTrackColor,
                    disabledInactiveTrackColor = expandingBaseColors.inactiveTrackColor,
                    disabledThumbColor = expandingBaseColors.thumbColor,
                )

                val expandingSliderState = com.cgens67.avidtune.ui.component.rememberSyncedSliderState(
                    value = displayValue,
                    valueRange = 0f..maxRange,
                )
                Slider(
                    state = expandingSliderState,
                    onValueChange = { value ->
                        if (canDrag) {
                            expandingSliderState.value = value
                            scrubbedValue = value
                            onValueChange(value.toLong())
                        }
                    },
                    onValueChangeFinished = {
                        if (canDrag) {
                            val targetPos = scrubbedValue?.toLong()
                            if (targetPos != null) {
                                onSeekTo(targetPos)
                            }
                            scrubbedValue = null
                        }
                    },
                    enabled = canDrag,
                    interactionSource = trackInteractionSource,
                    colors = expandingColors,
                    thumb = { Spacer(modifier = Modifier.size(0.dp)) },
                    track = { sliderState ->
                        PlayerSliderTrack(
                            sliderState = sliderState,
                            trackHeight = trackHeight,
                            colors = expandingColors,
                            sponsorSegments = sponsorFractions
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
            SliderStyle.DEFAULT -> {
                DefaultExpressivePlayerSlider(
                    value = displayValue,
                    valueRange = 0f..maxRange,
                    onValueChange = { value ->
                        if (canDrag) {
                            scrubbedValue = value
                            onValueChange(value.toLong())
                        }
                    },
                    onValueChangeFinished = {
                        if (canDrag) {
                            val targetPos = scrubbedValue?.toLong()
                            if (targetPos != null) {
                                onSeekTo(targetPos)
                            }
                            scrubbedValue = null
                        }
                    },
                    enabled = canDrag,
                    colors = primarySliderColors,
                    sponsorSegments = sponsorFractions,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            SliderStyle.SQUIGGLY -> {
                WavyPlayerSlider(
                    value = displayValue,
                    valueRange = 0f..maxRange,
                    onValueChange = { value ->
                        if (canDrag) {
                            scrubbedValue = value
                            onValueChange(value.toLong())
                        }
                    },
                    onValueChangeFinished = {
                        if (canDrag) {
                            val targetPos = scrubbedValue?.toLong()
                            if (targetPos != null) {
                                onSeekTo(targetPos)
                            }
                            scrubbedValue = null
                        }
                    },
                    enabled = canDrag,
                    isPlaying = isPlaying && !LocalIsFullscreenVideoActive.current,
                    colors = primarySliderColors,
                    sponsorSegments = sponsorFractions,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            SliderStyle.SLIM -> {
                SlimPlayerSlider(
                    value = displayValue,
                    valueRange = 0f..maxRange,
                    onValueChange = { value ->
                        if (canDrag) {
                            scrubbedValue = value
                            onValueChange(value.toLong())
                        }
                    },
                    onValueChangeFinished = {
                        if (canDrag) {
                            val targetPos = scrubbedValue?.toLong()
                            if (targetPos != null) {
                                onSeekTo(targetPos)
                            }
                            scrubbedValue = null
                        }
                    },
                    enabled = canDrag,
                    colors = primarySliderColors,
                    sponsorSegments = sponsorFractions,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
fun PlayerV2ArtistDisplay(
    artists: List<MediaMetadata.Artist>,
    isExplicit: Boolean,
    textStyle: TextStyle,
    color: Color,
    state: BottomSheetState,
    navController: NavController,
    onShowArtistChooser: (List<MediaMetadata.Artist>) -> Unit,
    modifier: Modifier = Modifier,
    mediaId: String? = null,
    iconSize: Dp = 16.dp,
    centered: Boolean = false,
    marqueeVelocity: Dp = 30.dp,
    marqueeInitialDelay: Int = 2000
) {
    val coroutineScope = rememberCoroutineScope()
    val database = LocalDatabase.current

    val explicitTransitionState = remember(mediaId) {
        MutableTransitionState(false)
    }

    LaunchedEffect(isExplicit, mediaId) {
        explicitTransitionState.targetState = isExplicit
    }

    val linkStyles = remember(color) {
        val spanStyle = SpanStyle(
            color = color,
            textDecoration = TextDecoration.None
        )
        TextLinkStyles(
            style = spanStyle,
            focusedStyle = spanStyle,
            hoveredStyle = spanStyle,
            pressedStyle = spanStyle
        )
    }

    val annotatedArtistString = remember(artists, linkStyles) {
        buildAnnotatedString {
            artists.forEachIndexed { index, artist ->
                val link = LinkAnnotation.Clickable(
                    tag = artist.id ?: artist.name,
                    styles = linkStyles
                ) {
                    if (com.cgens67.avidtune.local.isLocalMediaId(mediaId)) {
                        if (artist.name.isNotBlank()) {
                            state.collapseSoft()
                            navController.navigate(com.cgens67.avidtune.local.localArtistRoute(artist.name))
                        }
                    } else {
                        coroutineScope.launch {
                            val targetId = artist.id?.takeIf { it.isNotBlank() } ?: withContext(Dispatchers.IO) {
                                database.artistByName(artist.name)?.id
                            }
                            if (!targetId.isNullOrBlank()) {
                                state.collapseSoft()
                                val dest = when {
                                    targetId.startsWith("MPSP") -> "online_playlist/$targetId"
                                    targetId.startsWith("MPREb_") -> "album/$targetId"
                                    else -> "artist/$targetId"
                                }
                                navController.navigate(dest)
                            } else if (artists.size > 1) {
                                onShowArtistChooser(artists)
                            } else {
                                state.collapseSoft()
                                navController.navigate("search/${artist.name}")
                            }
                        }
                    }
                }
                withLink(link) {
                    append(artist.name)
                }
                if (index != artists.lastIndex) {
                    append(", ")
                }
            }
        }
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = if (centered) Arrangement.Center else Arrangement.Start,
        modifier = modifier
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {
                    if (artists.size > 1) {
                        onShowArtistChooser(artists)
                    } else if (artists.size == 1) {
                        val single = artists.first()
                        if (com.cgens67.avidtune.local.isLocalMediaId(mediaId)) {
                            if (single.name.isNotBlank()) {
                                state.collapseSoft()
                                navController.navigate(com.cgens67.avidtune.local.localArtistRoute(single.name))
                            }
                        } else {
                            coroutineScope.launch {
                                val targetId = single.id?.takeIf { it.isNotBlank() } ?: withContext(Dispatchers.IO) {
                                    database.artistByName(single.name)?.id
                                }
                                if (!targetId.isNullOrBlank()) {
                                    state.collapseSoft()
                                    val dest = when {
                                        targetId.startsWith("MPSP") -> "online_playlist/$targetId"
                                        targetId.startsWith("MPREb_") -> "album/$targetId"
                                        else -> "artist/$targetId"
                                    }
                                    navController.navigate(dest)
                                } else {
                                    state.collapseSoft()
                                    navController.navigate("search/${single.name}")
                                }
                            }
                        }
                    }
                }
            )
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
                tint = color,
                modifier = Modifier
                    .padding(end = 6.dp)
                    .size(iconSize)
            )
        }

        if (artists.isEmpty()) {
            Text(
                text = stringResource(R.string.unknown),
                style = textStyle,
                color = color,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        } else {
            Text(
                text = annotatedArtistString,
                style = textStyle.copy(color = color),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f, fill = false)
                    .basicMarquee(iterations = 1, initialDelayMillis = marqueeInitialDelay, velocity = marqueeVelocity)
            )
        }
    }
}

@Composable
fun PlayerV2(
    state: BottomSheetState,
    navController: NavController,
    onOpenFullscreenVideo: () -> Unit = {},
    onOpenVideoQuality: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val database = LocalDatabase.current
    val coroutineScope = rememberCoroutineScope()
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    val playerConnection = LocalPlayerConnection.current ?: return
    val mediaMetadata by playerConnection.mediaMetadata.collectAsState()
    val isPlaying by playerConnection.isPlaying.collectAsState()
    val isLivePlayback by playerConnection.isLivePlayback.collectAsState()
    val isLiveDvrSeekable by playerConnection.isLiveDvrSeekable.collectAsState()
    val currentSong by playerConnection.currentSong.collectAsState(initial = null)
    val currentLyrics by playerConnection.currentLyrics.collectAsState(initial = null)
    val menuState = LocalMenuState.current
    val bottomSheetPageState = LocalBottomSheetPageState.current
    var playerState by remember { mutableStateOf(PlayerInternalState.COVER) }

    val currentSkipSegments by playerConnection.currentSkipSegments.collectAsState()
    val sponsorBlockEnabled by playerConnection.sponsorBlockEnabled.collectAsState()

    val togetherSessionState by playerConnection.service.togetherSessionState.collectAsState()
    val isListenTogetherGuest = (togetherSessionState as? TogetherSessionState.Joined)?.role is TogetherRole.Guest
    val isMuted by playerConnection.isMuted.collectAsState()
    val canSkipPrevious by playerConnection.canSkipPrevious.collectAsState()
    val canSkipNext by playerConnection.canSkipNext.collectAsState()
    val playerVolume by playerConnection.service.playerVolume.collectAsState()

    var showArtistChooserDialog by rememberSaveable { mutableStateOf(false) }
    var artistsForChooser by remember { mutableStateOf<List<MediaMetadata.Artist>>(emptyList()) }
    val onShowArtistChooser: (List<MediaMetadata.Artist>) -> Unit = { list ->
        artistsForChooser = list
        showArtistChooserDialog = true
    }

    val rawMediaMetadata = mediaMetadata ?: playerConnection.player.currentMediaItem?.metadata ?: playerConnection.player.currentMetadata
    val currentMediaId = rawMediaMetadata?.id ?: currentSong?.song?.id
    val resolvedMetadata = rememberResolvedPlayerMetadata(rawMediaMetadata = rawMediaMetadata, currentSong = currentSong)
    val displayMetadata = resolvedMetadata ?: rawMediaMetadata ?: mediaMetadata

    BackHandler(enabled = playerState != PlayerInternalState.COVER) {
        playerState = PlayerInternalState.COVER
    }

    var showCommentsSheet by rememberSaveable { mutableStateOf(false) }
    if (showCommentsSheet && !currentMediaId.isNullOrBlank()) {
        CommentSheet(
            videoId = currentMediaId,
            isLive = isLivePlayback,
            onDismiss = { showCommentsSheet = false },
            onNavigateToLogin = {
                state.collapseSoft()
                navController.navigate("login")
            }
        )
    }

    var controlsVisible by remember { mutableStateOf(true) }

    LaunchedEffect(playerState) {
        if (playerState != PlayerInternalState.LYRICS) {
            controlsVisible = true
        }
    }

    var position by remember { mutableLongStateOf(0L) }
    var duration by remember { mutableLongStateOf(0L) }
    var sliderPosition by remember { mutableStateOf<Long?>(null) }

    val minimalPlayerDesign by rememberPreference(MinimalPlayerDesignKey, defaultValue = false)
    val enableLyricsRomanization by rememberPreference(EnableLyricsRomanizationKey, defaultValue = false)
    var isRomanizedV2 by rememberSaveable(resolvedMetadata?.id, enableLyricsRomanization) {
        mutableStateOf(enableLyricsRomanization)
    }
    var isLyricsTranslatedV2 by remember(resolvedMetadata?.id) {
        mutableStateOf(false)
    }
    var translateTriggerV2 by remember {
        mutableIntStateOf(0)
    }

    val playerBackground by rememberEnumPreference(
        key = PlayerBackgroundStyleKey,
        defaultValue = PlayerBackgroundStyle.DEFAULT
    )

    var thumbnailCornerRadius by remember { mutableFloatStateOf(16f) }
    LaunchedEffect(Unit) {
        thumbnailCornerRadius = AppConfig.getThumbnailCornerRadius(context)
    }

    val (coverResolution) = rememberEnumPreference(
        key = CoverResolutionKey,
        defaultValue = CoverResolution.RES_1080
    )

    val sliderStyle by rememberEnumPreference<SliderStyle>(
        key = SliderStyleKey,
        defaultValue = SliderStyle.DEFAULT
    )

    val showPlayerThumbnailShadow by rememberPreference(ShowPlayerThumbnailShadowKey, defaultValue = false)
    val playerThumbnailShadowElevation by rememberPreference(PlayerThumbnailShadowElevationKey, defaultValue = 8f)
    val hidePlayerThumbnail by rememberPreference(HidePlayerThumbnailKey, false)
    val swipeThumbnail by rememberPreference(SwipeThumbnailKey, true)
    val playerTextAlignment by rememberEnumPreference(
        key = PlayerTextAlignmentKey,
        defaultValue = PlayerTextAlignment.SIDED
    )
    val playerButtonsStyle by rememberEnumPreference(
        key = PlayerButtonsStyleKey,
        defaultValue = PlayerButtonsStyle.DEFAULT
    )

    val isFullscreenVideoActive = LocalIsFullscreenVideoActive.current
    LaunchedEffect(
        isPlaying,
        isFullscreenVideoActive,
        state.isCollapsed,
        controlsVisible,
        playerState,
        sliderPosition == null
    ) {
        if (sliderPosition == null) {
            val rawDuration = playerConnection.player.duration
            position = playerConnection.player.currentPosition.coerceAtLeast(0L)
            duration = if (rawDuration == C.TIME_UNSET || rawDuration < 0) 0L else rawDuration
        }
        val shouldPoll = isPlaying &&
            !state.isCollapsed &&
            !isFullscreenVideoActive &&
            (controlsVisible || playerState == PlayerInternalState.LYRICS)
        if (shouldPoll) {
            while (isActive) {
                delay(250L)
                if (sliderPosition == null) {
                    val rawDuration = playerConnection.player.duration
                    position = playerConnection.player.currentPosition.coerceAtLeast(0L)
                    duration = if (rawDuration == C.TIME_UNSET || rawDuration < 0) 0L else rawDuration
                }
            }
        }
    }

    LaunchedEffect(resolvedMetadata?.id) {
        val rawDuration = playerConnection.player.duration
        position = playerConnection.player.currentPosition.coerceAtLeast(0L)
        duration = if (rawDuration == C.TIME_UNSET || rawDuration < 0) 0L else rawDuration
    }

    DisposableEffect(playerConnection) {
        fun syncProgress() {
            if (sliderPosition == null) {
                val rawDuration = playerConnection.player.duration
                position = playerConnection.player.currentPosition.coerceAtLeast(0L)
                duration = if (rawDuration == C.TIME_UNSET || rawDuration < 0) 0L else rawDuration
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
        playerConnection.player.addListener(listener)
        onDispose {
            playerConnection.player.removeListener(listener)
        }
    }

    val adaptivePrimary by animateColorAsState(
        targetValue = when (playerBackground) {
            PlayerBackgroundStyle.DEFAULT -> MaterialTheme.colorScheme.onSurface
            PlayerBackgroundStyle.BLUR,
            PlayerBackgroundStyle.GRADIENT,
            PlayerBackgroundStyle.APPLE_MUSIC,
            PlayerBackgroundStyle.IMMERSIVE_ARTWORK,
            PlayerBackgroundStyle.LIVE_MESH -> Color.White
        },
        label = "adaptivePrimary"
    )
    val adaptiveSecondary by animateColorAsState(
        targetValue = when (playerBackground) {
            PlayerBackgroundStyle.DEFAULT -> MaterialTheme.colorScheme.onSurfaceVariant
            PlayerBackgroundStyle.BLUR,
            PlayerBackgroundStyle.GRADIENT,
            PlayerBackgroundStyle.APPLE_MUSIC,
            PlayerBackgroundStyle.IMMERSIVE_ARTWORK,
            PlayerBackgroundStyle.LIVE_MESH -> Color.White.copy(alpha = 0.7f)
        },
        label = "adaptiveSecondary"
    )
    val adaptiveSurface by animateColorAsState(
        targetValue = when (playerBackground) {
            PlayerBackgroundStyle.DEFAULT -> MaterialTheme.colorScheme.surfaceVariant
            PlayerBackgroundStyle.BLUR,
            PlayerBackgroundStyle.GRADIENT,
            PlayerBackgroundStyle.APPLE_MUSIC,
            PlayerBackgroundStyle.IMMERSIVE_ARTWORK,
            PlayerBackgroundStyle.LIVE_MESH -> Color.White.copy(alpha = 0.2f)
        },
        label = "adaptiveSurface"
    )

    val isDefaultBg = playerBackground == PlayerBackgroundStyle.DEFAULT
    val isDarkTheme = MaterialTheme.colorScheme.surface.luminance() < 0.5f

    val targetButtonAccentColor = when (playerButtonsStyle) {
        PlayerButtonsStyle.DEFAULT -> adaptivePrimary
        PlayerButtonsStyle.PRIMARY -> when {
            isDefaultBg -> MaterialTheme.colorScheme.secondary
            isDarkTheme -> MaterialTheme.colorScheme.secondary
            else -> MaterialTheme.colorScheme.secondaryContainer
        }
        PlayerButtonsStyle.TERTIARY -> when {
            isDefaultBg -> MaterialTheme.colorScheme.tertiary
            isDarkTheme -> MaterialTheme.colorScheme.tertiary
            else -> MaterialTheme.colorScheme.tertiaryContainer
        }
    }
    val targetButtonContainerColor = when (playerButtonsStyle) {
        PlayerButtonsStyle.DEFAULT -> adaptivePrimary.copy(alpha = 0.15f)
        PlayerButtonsStyle.PRIMARY -> when {
            isDefaultBg -> MaterialTheme.colorScheme.secondary
            isDarkTheme -> MaterialTheme.colorScheme.secondary
            else -> MaterialTheme.colorScheme.secondaryContainer
        }
        PlayerButtonsStyle.TERTIARY -> when {
            isDefaultBg -> MaterialTheme.colorScheme.tertiary
            isDarkTheme -> MaterialTheme.colorScheme.tertiary
            else -> MaterialTheme.colorScheme.tertiaryContainer
        }
    }
    val targetButtonContentColor = when (playerButtonsStyle) {
        PlayerButtonsStyle.DEFAULT -> adaptivePrimary
        PlayerButtonsStyle.PRIMARY -> when {
            isDefaultBg -> MaterialTheme.colorScheme.onSecondary
            isDarkTheme -> MaterialTheme.colorScheme.onSecondary
            else -> MaterialTheme.colorScheme.onSecondaryContainer
        }
        PlayerButtonsStyle.TERTIARY -> when {
            isDefaultBg -> MaterialTheme.colorScheme.onTertiary
            isDarkTheme -> MaterialTheme.colorScheme.onTertiary
            else -> MaterialTheme.colorScheme.onTertiaryContainer
        }
    }
    val targetPillBgColor = when (playerButtonsStyle) {
        PlayerButtonsStyle.DEFAULT -> adaptivePrimary.copy(alpha = 0.1f)
        PlayerButtonsStyle.PRIMARY -> if (isDefaultBg) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            Color.White.copy(alpha = 0.14f)
        }
        PlayerButtonsStyle.TERTIARY -> if (isDefaultBg) {
            MaterialTheme.colorScheme.tertiaryContainer
        } else {
            Color.White.copy(alpha = 0.14f)
        }
    }
    val targetPillContentColor = when (playerButtonsStyle) {
        PlayerButtonsStyle.DEFAULT -> adaptivePrimary
        PlayerButtonsStyle.PRIMARY -> if (isDefaultBg) {
            MaterialTheme.colorScheme.onSecondaryContainer
        } else {
            targetButtonAccentColor
        }
        PlayerButtonsStyle.TERTIARY -> if (isDefaultBg) {
            MaterialTheme.colorScheme.onTertiaryContainer
        } else {
            targetButtonAccentColor
        }
    }

    val buttonAccentColor by animateColorAsState(
        targetValue = targetButtonAccentColor,
        label = "buttonAccentColor"
    )
    val buttonContainerColor by animateColorAsState(
        targetValue = targetButtonContainerColor,
        label = "buttonContainerColor"
    )
    val buttonContentColor by animateColorAsState(
        targetValue = targetButtonContentColor,
        label = "buttonContentColor"
    )
    val secondaryButtonColor by animateColorAsState(
        targetValue = adaptiveSecondary,
        label = "secondaryButtonColor"
    )
    val tonalPillBgColor by animateColorAsState(
        targetValue = targetPillBgColor,
        label = "tonalPillBgColor"
    )
    val tonalPillContentColor by animateColorAsState(
        targetValue = targetPillContentColor,
        label = "tonalPillContentColor"
    )

    val queueTitle by playerConnection.queueTitle.collectAsState()
    val originLabel = remember(queueTitle, displayMetadata?.album?.title) {
        queueTitle?.takeIf { it.isNotBlank() }
            ?: displayMetadata?.album?.title?.takeIf { it.isNotBlank() }
    }

    val v2Preferences = remember(
        sliderStyle,
        playerBackground,
        isDarkTheme,
        thumbnailCornerRadius,
        coverResolution,
        showPlayerThumbnailShadow,
        playerThumbnailShadowElevation,
        hidePlayerThumbnail,
        minimalPlayerDesign,
        swipeThumbnail,
        playerTextAlignment,
        sponsorBlockEnabled
    ) {
        PlayerV2Preferences(
            sliderStyle = sliderStyle,
            playerBackground = playerBackground,
            isDarkTheme = isDarkTheme,
            thumbnailCornerRadius = thumbnailCornerRadius,
            coverResolution = coverResolution,
            showPlayerThumbnailShadow = showPlayerThumbnailShadow,
            playerThumbnailShadowElevation = playerThumbnailShadowElevation,
            hidePlayerThumbnail = hidePlayerThumbnail,
            minimalPlayerDesign = minimalPlayerDesign,
            swipeThumbnail = swipeThumbnail,
            playerTextAlignment = playerTextAlignment,
            sponsorBlockEnabled = sponsorBlockEnabled,
        )
    }

    val v2Colors = remember(
        adaptivePrimary,
        adaptiveSecondary,
        adaptiveSurface,
        playerButtonsStyle,
        buttonAccentColor,
        buttonContainerColor,
        buttonContentColor,
        secondaryButtonColor,
        tonalPillBgColor,
        tonalPillContentColor
    ) {
        PlayerV2Colors(
            adaptivePrimary = adaptivePrimary,
            adaptiveSecondary = adaptiveSecondary,
            adaptiveSurface = adaptiveSurface,
            playerButtonsStyle = playerButtonsStyle,
            buttonAccentColor = buttonAccentColor,
            buttonContainerColor = buttonContainerColor,
            buttonContentColor = buttonContentColor,
            secondaryButtonColor = secondaryButtonColor,
            tonalPillBgColor = tonalPillBgColor,
            tonalPillContentColor = tonalPillContentColor,
        )
    }

    val v2VideoActions = remember(
        isLivePlayback,
        isLiveDvrSeekable,
        showCommentsSheet
    ) {
        PlayerV2VideoActions(
            isLive = isLivePlayback,
            isLiveDvrSeekable = isLiveDvrSeekable,
            onSeekToLiveEdge = playerConnection::seekToLiveEdge,
            onOpenFullscreenVideo = onOpenFullscreenVideo,
            onOpenVideoQuality = onOpenVideoQuality,
            showCommentsSheet = showCommentsSheet,
            onOpenComments = { showCommentsSheet = true },
        )
    }

    val v2LandscapeLyricsState = PlayerV2LyricsState(
        currentLyrics = currentLyrics,
        showRomanized = isRomanizedV2,
        translateTrigger = translateTriggerV2,
        onTranslatedStateChange = { isLyricsTranslatedV2 = it },
    )

    val v2PortraitLyricsState = PlayerV2LyricsState(
        currentLyrics = currentLyrics,
        showRomanized = isRomanizedV2,
        onToggleRomanized = { isRomanizedV2 = !isRomanizedV2 },
        isLyricsTranslated = isLyricsTranslatedV2,
        translateTrigger = translateTriggerV2,
        onTranslateClick = { translateTriggerV2++ },
        onTranslatedStateChange = { isLyricsTranslatedV2 = it },
    )

    val v2PlaybackState = PlayerV2PlaybackState(
        isPlaying = isPlaying,
        position = position,
        duration = duration,
        sliderPosition = sliderPosition,
        onSliderPositionChange = { sliderPosition = it },
        onSeekTo = { pos ->
            playerConnection.player.seekTo(pos)
            position = pos
            sliderPosition = null
        },
        playerState = playerState,
        onPlayerStateChange = { playerState = it },
        controlsVisible = controlsVisible,
        onToggleControlsVisible = { controlsVisible = !controlsVisible },
        onShowArtistChooser = onShowArtistChooser,
        canSkipPrevious = canSkipPrevious,
        canSkipNext = canSkipNext,
        isListenTogetherGuest = isListenTogetherGuest,
        isMuted = isMuted,
        playerVolume = playerVolume,
        originLabel = originLabel,
        queueTitle = queueTitle,
        currentSkipSegments = currentSkipSegments,
    )

    if (isLandscape) {
        PlayerV2Landscape(
            state = state,
            navController = navController,
            mediaMetadata = displayMetadata,
            currentSong = currentSong,
            playback = v2PlaybackState,
            preferences = v2Preferences,
            colors = v2Colors,
            lyricsState = v2LandscapeLyricsState,
            videoActions = v2VideoActions,
            modifier = modifier
        )
    } else {
        PlayerV2Portrait(
            state = state,
            navController = navController,
            mediaMetadata = displayMetadata,
            currentSong = currentSong,
            playback = v2PlaybackState,
            preferences = v2Preferences,
            colors = v2Colors,
            lyricsState = v2PortraitLyricsState,
            videoActions = v2VideoActions,
            modifier = modifier
        )
    }

    if (showArtistChooserDialog && artistsForChooser.isNotEmpty()) {
        ListDialog(
            onDismiss = { showArtistChooserDialog = false },
        ) {
            item {
                Text(
                    text = stringResource(R.string.artists),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp)
                )
            }
            items(
                items = artistsForChooser,
                key = { it.id ?: it.name }
            ) { artist ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(ListItemHeight)
                        .clickable {
                            showArtistChooserDialog = false
                            state.collapseSoft()
                            if (com.cgens67.avidtune.local.isLocalMediaId(mediaMetadata?.id)) {
                                if (artist.name.isNotBlank()) {
                                    navController.navigate(com.cgens67.avidtune.local.localArtistRoute(artist.name))
                                }
                            } else {
                                coroutineScope.launch {
                                    val targetId = artist.id?.takeIf { it.isNotBlank() } ?: withContext(Dispatchers.IO) {
                                        database.artistByName(artist.name)?.id
                                    }
                                    if (!targetId.isNullOrBlank()) {
                                        val dest = when {
                                            targetId.startsWith("MPSP") -> "online_playlist/$targetId"
                                            targetId.startsWith("MPREb_") -> "album/$targetId"
                                            else -> "artist/$targetId"
                                        }
                                        navController.navigate(dest)
                                    } else {
                                        navController.navigate("search/${artist.name}")
                                    }
                                }
                            }
                        }
                        .padding(horizontal = 24.dp),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.artist),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    Text(
                        text = artist.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

private data class PlayerV2Colors(
    val adaptivePrimary: Color,
    val adaptiveSecondary: Color,
    val adaptiveSurface: Color,
    val playerButtonsStyle: PlayerButtonsStyle = PlayerButtonsStyle.DEFAULT,
    val buttonAccentColor: Color = adaptivePrimary,
    val buttonContainerColor: Color = adaptivePrimary.copy(alpha = 0.15f),
    val buttonContentColor: Color = adaptivePrimary,
    val secondaryButtonColor: Color = adaptiveSecondary,
    val tonalPillBgColor: Color = adaptivePrimary.copy(alpha = 0.1f),
    val tonalPillContentColor: Color = adaptivePrimary,
)

private data class PlayerV2Preferences(
    val sliderStyle: SliderStyle,
    val playerBackground: PlayerBackgroundStyle,
    val isDarkTheme: Boolean,
    val thumbnailCornerRadius: Float,
    val coverResolution: CoverResolution,
    val showPlayerThumbnailShadow: Boolean,
    val playerThumbnailShadowElevation: Float,
    val hidePlayerThumbnail: Boolean,
    val minimalPlayerDesign: Boolean,
    val swipeThumbnail: Boolean = true,
    val playerTextAlignment: PlayerTextAlignment = PlayerTextAlignment.SIDED,
    val sponsorBlockEnabled: Boolean = false,
)

private data class PlayerV2LyricsState(
    val currentLyrics: LyricsEntity? = null,
    val showRomanized: Boolean = false,
    val onToggleRomanized: () -> Unit = {},
    val isLyricsTranslated: Boolean = false,
    val translateTrigger: Int = 0,
    val onTranslateClick: () -> Unit = {},
    val onTranslatedStateChange: (Boolean) -> Unit = {},
)

private data class PlayerV2VideoActions(
    val isLive: Boolean = false,
    val isLiveDvrSeekable: Boolean = false,
    val onSeekToLiveEdge: () -> Unit = {},
    val onOpenFullscreenVideo: () -> Unit = {},
    val onOpenVideoQuality: () -> Unit = {},
    val showCommentsSheet: Boolean = false,
    val onOpenComments: () -> Unit = {},
)

private data class PlayerV2PlaybackState(
    val isPlaying: Boolean,
    val position: Long,
    val duration: Long,
    val sliderPosition: Long?,
    val onSliderPositionChange: (Long) -> Unit,
    val onSeekTo: (Long) -> Unit,
    val playerState: PlayerInternalState,
    val onPlayerStateChange: (PlayerInternalState) -> Unit,
    val controlsVisible: Boolean,
    val onToggleControlsVisible: () -> Unit,
    val onShowArtistChooser: (List<MediaMetadata.Artist>) -> Unit,
    val canSkipPrevious: Boolean,
    val canSkipNext: Boolean,
    val isListenTogetherGuest: Boolean,
    val isMuted: Boolean,
    val playerVolume: Float,
    val originLabel: String?,
    val queueTitle: String?,
    val currentSkipSegments: List<Pair<Long, Long>>,
)

@Composable
private fun PlayerV2ExpressiveTonalButton(
    painter: Painter,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    active: Boolean = false,
    visualWidth: Dp = 40.dp,
    visualHeight: Dp = 40.dp,
    iconSize: Dp = 20.dp,
    activeContainerColor: Color = Color.White.copy(alpha = 0.92f),
    activeContentColor: Color = Color(0xFF141218),
    inactiveContainerColor: Color = Color(0xFF101014).copy(alpha = 0.44f),
    inactiveContentColor: Color = Color.White.copy(alpha = 0.94f),
    tintOverride: Color? = null,
    testTag: String? = null,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.90f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "v2ExprTonalScale",
    )
    val cornerRadius by animateDpAsState(
        targetValue = when {
            isPressed -> 12.dp
            active -> 14.dp
            else -> visualHeight / 2
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "v2ExprTonalCorner",
    )
    val containerColor by animateColorAsState(
        targetValue = if (active) activeContainerColor else inactiveContainerColor,
        animationSpec = tween(180),
        label = "v2ExprTonalBg",
    )
    val contentColor = tintOverride ?: if (active) activeContentColor else inactiveContentColor
    val effectiveAlpha = if (enabled) 1f else 0.38f

    Box(
        modifier = modifier
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .minimumInteractiveComponentSize()
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        val shape = RoundedCornerShape(cornerRadius)
        Box(
            modifier = Modifier
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    alpha = effectiveAlpha
                }
                .size(width = visualWidth, height = visualHeight)
                .clip(shape)
                .background(containerColor)
                .border(
                    width = 1.dp,
                    color = if (active) Color.Transparent else Color.White.copy(alpha = 0.14f),
                    shape = shape,
                )
                .indication(interactionSource, LocalIndication.current),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painter,
                contentDescription = contentDescription,
                tint = contentColor,
                modifier = Modifier.size(iconSize),
            )
        }
    }
}

@Composable
private fun PlayerV2ExpressiveMorphPlayButton(
    isPlaying: Boolean,
    isListenTogetherGuest: Boolean,
    isMuted: Boolean,
    onClick: () -> Unit,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
    width: Dp = 66.dp,
    height: Dp = 54.dp,
    iconSize: Dp = 28.dp,
    testTag: String = "player_v2_play_pause_button",
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.92f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "v2ExprPlayScale",
    )
    val cornerRadius by animateDpAsState(
        targetValue = when {
            isPressed -> 12.dp
            isPlaying -> 18.dp
            else -> height / 2
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "v2ExprPlayCorner",
    )
    val shape = RoundedCornerShape(cornerRadius)

    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = shape,
        color = containerColor,
        shadowElevation = 6.dp,
        modifier = modifier
            .testTag(testTag)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .size(width = width, height = height),
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
            AnimatedContent(
                targetState = if (isListenTogetherGuest) {
                    if (isMuted) R.drawable.volume_off else R.drawable.volume_up
                } else {
                    if (isPlaying) R.drawable.pause else R.drawable.play
                },
                transitionSpec = {
                    (fadeIn(tween(160)) + scaleIn(initialScale = 0.72f, animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy)))
                        .togetherWith(fadeOut(tween(110)) + scaleOut(targetScale = 0.72f))
                },
                label = "v2ExprPlayIcon",
            ) { iconRes ->
                Icon(
                    painter = painterResource(iconRes),
                    contentDescription = if (isListenTogetherGuest) {
                        stringResource(R.string.volume)
                    } else {
                        stringResource(if (isPlaying) R.string.media3_controls_pause_description else R.string.play)
                    },
                    tint = contentColor,
                    modifier = Modifier.size(iconSize),
                )
            }
        }
    }
}

@Composable
private fun PlayerV2ExpressiveModePill(
    currentState: PlayerInternalState,
    onSelect: (PlayerInternalState) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = CircleShape,
        color = Color(0xFF101014).copy(alpha = 0.46f),
        modifier = modifier
            .heightIn(min = 48.dp)
            .border(1.dp, Color.White.copy(alpha = 0.14f), CircleShape),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            listOf(
                Triple(PlayerInternalState.LYRICS, R.drawable.lyrics, R.string.lyrics),
                Triple(PlayerInternalState.QUEUE, R.drawable.queue_music, R.string.queue),
            ).forEach { (mode, iconRes, labelRes) ->
                val selected = currentState == mode
                val bgColor by animateColorAsState(
                    targetValue = if (selected) Color.White.copy(alpha = 0.94f) else Color.Transparent,
                    animationSpec = tween(180),
                    label = "v2ModePillBg",
                )
                val fgColor by animateColorAsState(
                    targetValue = if (selected) Color(0xFF141218) else Color.White.copy(alpha = 0.88f),
                    animationSpec = tween(180),
                    label = "v2ModePillFg",
                )
                val interactionSource = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .testTag(if (mode == PlayerInternalState.LYRICS) "player_v2_mode_lyrics" else "player_v2_mode_queue")
                        .minimumInteractiveComponentSize()
                        .height(40.dp)
                        .clip(CircleShape)
                        .background(bgColor)
                        .clickable(
                            interactionSource = interactionSource,
                            indication = LocalIndication.current,
                            role = Role.Tab,
                            onClick = { onSelect(mode) },
                        )
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(iconRes),
                        contentDescription = stringResource(labelRes),
                        tint = fgColor,
                        modifier = Modifier.size(19.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun PlayerV2Landscape(
    state: BottomSheetState,
    navController: NavController,
    mediaMetadata: MediaMetadata?,
    currentSong: Song?,
    playback: PlayerV2PlaybackState,
    preferences: PlayerV2Preferences,
    colors: PlayerV2Colors,
    lyricsState: PlayerV2LyricsState,
    videoActions: PlayerV2VideoActions,
    modifier: Modifier = Modifier
) {
    val playerConnection = LocalPlayerConnection.current ?: return
    with(playback) {
    with(preferences) {
    with(colors) {
    with(lyricsState) {
    with(videoActions) {
    val menuState = LocalMenuState.current
    val bottomSheetPageState = LocalBottomSheetPageState.current
    val coverRadius = thumbnailCornerRadius.dp
    val lightInk = playerBackground != PlayerBackgroundStyle.DEFAULT || isDarkTheme
    val useChrome = playerBackground != PlayerBackgroundStyle.DEFAULT && playerBackground != PlayerBackgroundStyle.IMMERSIVE_ARTWORK
    val immersiveArtwork = playerBackground == PlayerBackgroundStyle.IMMERSIVE_ARTWORK
    val isAppleMusicBg = playerBackground == PlayerBackgroundStyle.APPLE_MUSIC || playerBackground == PlayerBackgroundStyle.IMMERSIVE_ARTWORK
    val showsVideo = rememberShowsMusicVideo(mediaMetadata)
    val enableAnimatedArtwork by rememberPreference(EnableAnimatedArtworkKey, true)
    val animatedArtworkUrl = rememberAnimatedArtworkUrl(
        mediaMetadata = mediaMetadata,
        enabled = enableAnimatedArtwork && !isAppleMusicBg && !hidePlayerThumbnail && !showsVideo
    )
    val isFullscreenVideoActive = LocalIsFullscreenVideoActive.current
    var videoRendered by remember(mediaMetadata?.id) { mutableStateOf(false) }

    val isLiked = currentSong?.song?.liked == true
    val currentPos = sliderPosition ?: position

    val shuffleModeEnabled by playerConnection.shuffleModeEnabled.collectAsState()
    val repeatMode by playerConnection.repeatMode.collectAsState()
    val error by playerConnection.error.collectAsState()
    var showSeekFeedback by remember { mutableStateOf(false) }
    var seekDirectionText by remember { mutableStateOf("") }
    var seekFeedbackNonce by remember { mutableIntStateOf(0) }

    val expressivePlayContainer = if (isAppleMusicBg && playerButtonsStyle == PlayerButtonsStyle.DEFAULT) {
        Color.White.copy(alpha = 0.95f)
    } else {
        buttonContainerColor
    }
    val expressivePlayContent = if (isAppleMusicBg && playerButtonsStyle == PlayerButtonsStyle.DEFAULT) {
        Color(0xFF141218)
    } else {
        buttonContentColor
    }

    LaunchedEffect(showSeekFeedback, seekFeedbackNonce) {
        if (showSeekFeedback) {
            delay(800)
            showSeekFeedback = false
        }
    }

    val openPlayerMenu: () -> Unit = {
        menuState.show {
            PlayerMenu(
                mediaMetadata = mediaMetadata,
                navController = navController,
                playerBottomSheetState = state,
                onShowDetailsDialog = {
                    mediaMetadata?.id?.let {
                        bottomSheetPageState.show {
                            ShowMediaInfo(it) {
                                bottomSheetPageState.dismiss()
                            }
                        }
                    }
                },
                onDismiss = menuState::dismiss
            )
        }
    }

    val isOverlayPanelOpen = playerState != PlayerInternalState.COVER
    val leftScrimAlpha by animateFloatAsState(
        targetValue = when {
            !isAppleMusicBg -> 0f
            isOverlayPanelOpen -> 0.62f
            else -> 0.08f
        },
        animationSpec = tween(320, easing = FastOutSlowInEasing),
        label = "v2LandscapeLeftScrim",
    )
    val rightScrimAlpha by animateFloatAsState(
        targetValue = when {
            !isAppleMusicBg -> 0f
            isOverlayPanelOpen -> 0.36f
            else -> 0.56f
        },
        animationSpec = tween(320, easing = FastOutSlowInEasing),
        label = "v2LandscapeRightScrim",
    )

    Box(modifier = modifier.fillMaxSize()) {
        if (isAppleMusicBg) {
            // Directional protective scrim ensures high contrast over bright album covers in both COVER and LYRICS/QUEUE modes.
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            0.0f to Color.Black.copy(alpha = leftScrimAlpha),
                            0.48f to Color.Black.copy(alpha = (leftScrimAlpha + rightScrimAlpha) * 0.5f),
                            1.0f to Color.Black.copy(alpha = rightScrimAlpha),
                        )
                    )
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color.Black.copy(alpha = if (isOverlayPanelOpen) 0.28f else 0.16f),
                            0.5f to Color.Transparent,
                            1.0f to Color.Black.copy(alpha = if (isOverlayPanelOpen) 0.38f else 0.26f),
                        )
                    )
            )
        }

        AnimatedContent(
            targetState = playerState,
            transitionSpec = {
                when {
                    initialState == PlayerInternalState.COVER && (targetState == PlayerInternalState.LYRICS || targetState == PlayerInternalState.QUEUE) -> {
                        (fadeIn(tween(380, easing = FastOutSlowInEasing)) + slideInHorizontally(tween(380, easing = FastOutSlowInEasing)) { it / 6 })
                            .togetherWith(
                                fadeOut(tween(240, easing = FastOutSlowInEasing)) + slideOutHorizontally(tween(240, easing = FastOutSlowInEasing)) { -it / 6 }
                            )
                    }
                    (initialState == PlayerInternalState.LYRICS || initialState == PlayerInternalState.QUEUE) && targetState == PlayerInternalState.COVER -> {
                        (fadeIn(tween(380, easing = FastOutSlowInEasing)) + slideInHorizontally(tween(380, easing = FastOutSlowInEasing)) { -it / 6 })
                            .togetherWith(
                                fadeOut(tween(240, easing = FastOutSlowInEasing)) + slideOutHorizontally(tween(240, easing = FastOutSlowInEasing)) { it / 6 }
                            )
                    }
                    else -> {
                        (fadeIn(tween(320, easing = FastOutSlowInEasing)) + scaleIn(initialScale = 0.96f, animationSpec = tween(320, easing = FastOutSlowInEasing)))
                            .togetherWith(
                                fadeOut(tween(180, easing = FastOutSlowInEasing)) + scaleOut(targetScale = 0.96f, animationSpec = tween(180, easing = FastOutSlowInEasing))
                            )
                    }
                }
            },
            label = "landscapeStateAnimation",
            modifier = Modifier.fillMaxSize()
        ) { currentUiState ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(rememberAppSystemBarsInsets())
                    .padding(
                        horizontal = if (isAppleMusicBg) 20.dp else 20.dp,
                        vertical = if (isAppleMusicBg) 10.dp else 8.dp
                    ),
                horizontalArrangement = Arrangement.spacedBy(if (isAppleMusicBg) 20.dp else 20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (currentUiState == PlayerInternalState.COVER) {
                    BoxWithConstraints(
                        modifier = Modifier
                            .weight(0.95f)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.Center
                    ) {
                        val videoAspect by MusicVideoEngine.aspect.collectAsState()
                        val animatedAspect by animateFloatAsState(
                            targetValue = if (showsVideo) videoAspect.coerceAtLeast(0.5f) else 1f,
                            animationSpec = tween(durationMillis = 300),
                            label = "v2LandscapeAspect"
                        )
                        val maxBoxHeight = maxHeight * (if (minimalPlayerDesign) 0.92f else 0.88f)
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
                            Box(
                                modifier = Modifier
                                    .size(width = boxW, height = boxH)
                                    .customSoftShadow(
                                        elevation = playerThumbnailShadowElevation.dp,
                                        cornerRadius = coverRadius,
                                        enabled = showPlayerThumbnailShadow && !isAppleMusicBg
                                    )
                                    .background(
                                        if (showsVideo) Color.Black
                                        else if (isAppleMusicBg) Color.Transparent
                                        else adaptiveSurface,
                                        RoundedCornerShape(coverRadius)
                                    )
                                    .clip(RoundedCornerShape(coverRadius))
                                    .pointerInput(isAppleMusicBg, showsVideo, isListenTogetherGuest) {
                                        detectTapGestures(
                                            onTap = if (isAppleMusicBg && !showsVideo) {
                                                { onPlayerStateChange(PlayerInternalState.LYRICS) }
                                            } else null,
                                            onDoubleTap = if (!isListenTogetherGuest && (!isLive || isLiveDvrSeekable)) {
                                                { offset ->
                                                    if (offset.x < size.width / 2f) {
                                                        playerConnection.rewind()
                                                        seekDirectionText = "-${playerConnection.seekIncrementMs / 1000}s"
                                                    } else {
                                                        playerConnection.fastForward()
                                                        seekDirectionText = "+${playerConnection.seekIncrementMs / 1000}s"
                                                    }
                                                    showSeekFeedback = true
                                                    seekFeedbackNonce++
                                                }
                                            } else null
                                        )
                                    }
                                    .SwipeGesture(
                                        enabled = swipeThumbnail && !state.isCollapsed && !isListenTogetherGuest,
                                        onSwipeLeft = { if (canSkipNext) playerConnection.seekToNext() },
                                        onSwipeRight = { if (canSkipPrevious) playerConnection.seekToPrevious() }
                                    )
                            ) {
                                if (isAppleMusicBg && showsVideo && !videoRendered) {
                                    VideoLoadingBackdrop(
                                        modifier = Modifier.fillMaxSize(),
                                        videoId = mediaMetadata?.id,
                                    )
                                } else if (isAppleMusicBg) {
                                } else if (hidePlayerThumbnail) {
                                    Box(
                                        modifier = Modifier.fillMaxSize(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            painter = painterResource(R.drawable.avidtune_monochrome),
                                            contentDescription = null,
                                            modifier = Modifier.size(72.dp),
                                            tint = adaptivePrimary.copy(alpha = 0.5f)
                                        )
                                    }
                                } else {
                                    AsyncImage(
                                        model = ImageRequest.Builder(LocalContext.current)
                                            .data(mediaMetadata?.thumbnailUrl?.resize(coverResolution.size, coverResolution.size))
                                            .memoryCachePolicy(CachePolicy.ENABLED)
                                            .diskCachePolicy(CachePolicy.ENABLED)
                                            .networkCachePolicy(CachePolicy.ENABLED)
                                            .crossfade(true)
                                            .build(),
                                        contentDescription = stringResource(R.string.cover_art),
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = ContentScale.Crop
                                    )
                                    if (animatedArtworkUrl != null && !showsVideo) {
                                        AnimatedArtworkVideo(
                                            videoUrl = animatedArtworkUrl,
                                            isActive = !state.isCollapsed && playerState == PlayerInternalState.COVER && !isFullscreenVideoActive,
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
                                        showLoadingOverlay = !isAppleMusicBg,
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

                                androidx.compose.animation.AnimatedVisibility(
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
                            .weight(1.05f)
                            .fillMaxHeight()
                            .padding(vertical = if (minimalPlayerDesign) 2.dp else 4.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (isAppleMusicBg) {
                                PlayerV2ExpressiveTonalButton(
                                    painter = painterResource(R.drawable.expand_more),
                                    contentDescription = stringResource(R.string.back),
                                    onClick = { state.collapseSoft() },
                                    visualWidth = 40.dp,
                                    visualHeight = 40.dp,
                                    iconSize = 22.dp,
                                    testTag = "player_v2_collapse_button",
                                )
                            } else {
                                IconButton(
                                    onClick = { state.collapseSoft() },
                                    modifier = Modifier.testTag("player_v2_collapse_button")
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.expand_more),
                                        contentDescription = stringResource(R.string.back),
                                        tint = buttonAccentColor
                                    )
                                }
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(if (isAppleMusicBg) 6.dp else 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (isAppleMusicBg) {
                                    PlayerV2ExpressiveTonalButton(
                                        painter = painterResource(if (isLiked) R.drawable.favorite else R.drawable.favorite_border),
                                        contentDescription = if (isLiked) stringResource(R.string.remove_from_library) else stringResource(R.string.add_to_library),
                                        onClick = playerConnection::toggleLike,
                                        active = false,
                                        visualWidth = 40.dp,
                                        visualHeight = 40.dp,
                                        iconSize = 20.dp,
                                        tintOverride = if (isLiked) adaptiveLikedHeartColor(true) else Color.White.copy(alpha = 0.94f),
                                        testTag = "player_v2_like_button",
                                    )
                                    PlayerV2ExpressiveTonalButton(
                                        painter = painterResource(R.drawable.more_horiz),
                                        contentDescription = stringResource(R.string.more_options),
                                        onClick = openPlayerMenu,
                                        visualWidth = 40.dp,
                                        visualHeight = 40.dp,
                                        iconSize = 20.dp,
                                        testTag = "player_v2_more_button",
                                    )
                                } else {
                                    PlayerV2CircleGlyph(
                                        painter = painterResource(if (isLiked) R.drawable.favorite else R.drawable.favorite_border),
                                        contentDescription = if (isLiked) stringResource(R.string.remove_from_library) else stringResource(R.string.add_to_library),
                                        onClick = playerConnection::toggleLike,
                                        lightInk = lightInk,
                                        useChrome = useChrome,
                                        immersiveArtwork = immersiveArtwork,
                                        visualSize = if (minimalPlayerDesign) 32.dp else 36.dp,
                                        iconSize = if (minimalPlayerDesign) 18.dp else 20.dp,
                                        tintOverride = if (isLiked) adaptiveLikedHeartColor(lightInk) else null,
                                    )

                                    PlayerV2CircleGlyph(
                                        painter = painterResource(R.drawable.more_horiz),
                                        contentDescription = stringResource(R.string.more_options),
                                        onClick = openPlayerMenu,
                                        lightInk = lightInk,
                                        useChrome = useChrome,
                                        immersiveArtwork = immersiveArtwork,
                                        visualSize = if (minimalPlayerDesign) 32.dp else 36.dp,
                                        iconSize = if (minimalPlayerDesign) 18.dp else 20.dp,
                                    )
                                }
                            }
                        }

                        val titleShadow = if (isAppleMusicBg) {
                            Shadow(
                                color = Color.Black.copy(alpha = 0.52f),
                                offset = Offset(0f, 1.5f),
                                blurRadius = 8f,
                            )
                        } else {
                            Shadow.None
                        }
                        val artistShadow = if (isAppleMusicBg) {
                            Shadow(
                                color = Color.Black.copy(alpha = 0.45f),
                                offset = Offset(0f, 1f),
                                blurRadius = 6f,
                            )
                        } else {
                            Shadow.None
                        }

                        val isTextCentered = playerTextAlignment == PlayerTextAlignment.CENTER
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = if (isTextCentered) Alignment.CenterHorizontally else Alignment.Start
                        ) {
                            playback.originLabel?.takeIf { it.isNotBlank() }?.let { caption ->
                                PlayingFromOriginCaption(
                                    originLabel = caption,
                                    playerBackground = playerBackground,
                                    isDarkTheme = isDarkTheme,
                                    textAlign = if (isTextCentered) TextAlign.Center else TextAlign.Start,
                                    onClick = {
                                        navigateFromOriginCaption(
                                            metadata = mediaMetadata,
                                            queueTitle = queueTitle,
                                            state = state,
                                            navController = navController,
                                            onOpenQueue = {
                                                onPlayerStateChange(
                                                    if (playerState == PlayerInternalState.QUEUE) PlayerInternalState.COVER
                                                    else PlayerInternalState.QUEUE
                                                )
                                            }
                                        )
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    contentPadding = PaddingValues(vertical = 2.dp),
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .v2AdditiveChrome(enabled = useChrome && lightInk && !immersiveArtwork && !isAppleMusicBg),
                                horizontalAlignment = if (isTextCentered) Alignment.CenterHorizontally else Alignment.Start
                            ) {
                                FadingMarqueeText(
                                    text = mediaMetadata?.title ?: stringResource(R.string.unknown),
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = if (isAppleMusicBg) 22.sp else 21.sp,
                                        lineHeight = if (isAppleMusicBg) 28.sp else 26.sp,
                                        letterSpacing = (-0.25).sp,
                                        shadow = titleShadow,
                                    ),
                                    color = if (lightInk) Color.White else MaterialTheme.colorScheme.onSurface,
                                    centered = isTextCentered,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable {
                                            if (com.cgens67.avidtune.local.isLocalMediaId(mediaMetadata?.id)) {
                                                val localAlbumTitle = mediaMetadata?.album?.title?.takeIf { it.isNotBlank() }
                                                if (localAlbumTitle != null) {
                                                    state.collapseSoft()
                                                    navController.navigate(com.cgens67.avidtune.local.localAlbumRoute(localAlbumTitle))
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
                                Spacer(modifier = Modifier.height(2.dp))
                                PlayerV2ArtistDisplay(
                                    artists = mediaMetadata?.artists.orEmpty(),
                                    isExplicit = mediaMetadata?.explicit == true,
                                    textStyle = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 16.sp,
                                        lineHeight = 20.sp,
                                        shadow = artistShadow,
                                    ),
                                    color = if (isAppleMusicBg) Color.White.copy(alpha = 0.86f) else if (lightInk) Color.White.copy(alpha = 0.68f) else MaterialTheme.colorScheme.onSurfaceVariant,
                                    state = state,
                                    navController = navController,
                                    onShowArtistChooser = onShowArtistChooser,
                                    mediaId = mediaMetadata?.id,
                                    iconSize = 15.dp,
                                    centered = isTextCentered,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }

                        Column(modifier = Modifier.fillMaxWidth()) {
                            PlayerV2Slider(
                                sliderStyle = sliderStyle,
                                currentPos = currentPos,
                                duration = duration,
                                isPlaying = isPlaying,
                                isListenTogetherGuest = isListenTogetherGuest,
                                adaptivePrimary = if (isAppleMusicBg) Color.White else adaptivePrimary,
                                playerBackground = playerBackground,
                                useDarkTheme = isSystemInDarkTheme(),
                                onValueChange = onSliderPositionChange,
                                onSeekTo = onSeekTo,
                                currentSkipSegments = currentSkipSegments,
                                sponsorBlockEnabled = sponsorBlockEnabled,
                                isLive = isLive,
                                isSeekable = !isLive || isLiveDvrSeekable,
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = if (isLive) {
                                        stringResource(R.string.streaming_live)
                                    } else {
                                        makeTimeString(currentPos)
                                    },
                                    color = if (isAppleMusicBg) Color.White.copy(alpha = 0.86f) else adaptiveSecondary,
                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                    fontWeight = FontWeight.Bold
                                )
                                if (isLive) {
                                    LiveStatusBadge(
                                        isPlaying = isPlaying,
                                        contentColor = adaptivePrimary,
                                        onClick = onSeekToLiveEdge,
                                    )
                                } else {
                                    Text(
                                        text = "-" + makeTimeString(maxOf(0L, duration - currentPos)),
                                        color = if (isAppleMusicBg) Color.White.copy(alpha = 0.86f) else adaptiveSecondary,
                                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        if (isAppleMusicBg) {
                            Surface(
                                shape = RoundedCornerShape(30.dp),
                                color = Color(0xFF101014).copy(alpha = 0.42f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(30.dp)),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceEvenly,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    IconButton(
                                        onClick = { playerConnection.player.shuffleModeEnabled = !shuffleModeEnabled },
                                        enabled = !isListenTogetherGuest,
                                        modifier = Modifier.testTag("player_v2_shuffle_button"),
                                    ) {
                                        Icon(
                                            painter = painterResource(R.drawable.shuffle),
                                            contentDescription = stringResource(R.string.shuffle),
                                            tint = if (shuffleModeEnabled) Color.White else Color.White.copy(alpha = 0.6f),
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    PlayerV2ExpressiveTonalButton(
                                        painter = painterResource(R.drawable.skip_previous),
                                        contentDescription = stringResource(R.string.previous_action),
                                        onClick = {
                                            if (!isListenTogetherGuest && canSkipPrevious) {
                                                playerConnection.seekToPrevious()
                                            }
                                        },
                                        enabled = !isListenTogetherGuest && canSkipPrevious,
                                        visualWidth = 44.dp,
                                        visualHeight = 44.dp,
                                        iconSize = 24.dp,
                                        inactiveContainerColor = Color.White.copy(alpha = 0.12f),
                                        testTag = "player_v2_prev_button",
                                    )
                                    PlayerV2ExpressiveMorphPlayButton(
                                        isPlaying = isPlaying,
                                        isListenTogetherGuest = isListenTogetherGuest,
                                        isMuted = isMuted,
                                        onClick = {
                                            if (isListenTogetherGuest) playerConnection.toggleMute()
                                            else playerConnection.togglePlayPause()
                                        },
                                        containerColor = expressivePlayContainer,
                                        contentColor = expressivePlayContent,
                                        width = if (minimalPlayerDesign) 62.dp else 70.dp,
                                        height = if (minimalPlayerDesign) 50.dp else 56.dp,
                                        iconSize = if (minimalPlayerDesign) 26.dp else 30.dp,
                                    )
                                    PlayerV2ExpressiveTonalButton(
                                        painter = painterResource(R.drawable.skip_next),
                                        contentDescription = stringResource(R.string.next_action),
                                        onClick = {
                                            if (!isListenTogetherGuest && canSkipNext) {
                                                playerConnection.seekToNext()
                                            }
                                        },
                                        enabled = !isListenTogetherGuest && canSkipNext,
                                        visualWidth = 44.dp,
                                        visualHeight = 44.dp,
                                        iconSize = 24.dp,
                                        inactiveContainerColor = Color.White.copy(alpha = 0.12f),
                                        testTag = "player_v2_next_button",
                                    )
                                    IconButton(
                                        onClick = { playerConnection.player.toggleRepeatMode() },
                                        enabled = !isListenTogetherGuest,
                                        modifier = Modifier.testTag("player_v2_repeat_button"),
                                    ) {
                                        Icon(
                                            painter = painterResource(
                                                when (repeatMode) {
                                                    Player.REPEAT_MODE_ONE -> R.drawable.repeat_one
                                                    else -> R.drawable.repeat
                                                }
                                            ),
                                            contentDescription = stringResource(
                                                when (repeatMode) {
                                                    Player.REPEAT_MODE_ONE -> R.string.repeat_mode_one
                                                    Player.REPEAT_MODE_ALL -> R.string.repeat_mode_all
                                                    else -> R.string.repeat_mode_off
                                                }
                                            ),
                                            tint = if (repeatMode != Player.REPEAT_MODE_OFF) Color.White else Color.White.copy(alpha = 0.6f),
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = { playerConnection.player.shuffleModeEnabled = !shuffleModeEnabled },
                                    enabled = !isListenTogetherGuest,
                                    modifier = Modifier.size(if (minimalPlayerDesign) 32.dp else 36.dp)
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.shuffle),
                                        contentDescription = stringResource(R.string.shuffle),
                                        tint = if (shuffleModeEnabled) buttonAccentColor else secondaryButtonColor.copy(alpha = 0.8f),
                                        modifier = Modifier.size(if (minimalPlayerDesign) 18.dp else 20.dp)
                                    )
                                }

                                IconButton(
                                    onClick = {
                                        if (!isListenTogetherGuest && canSkipPrevious) {
                                            playerConnection.seekToPrevious()
                                        }
                                    },
                                    enabled = !isListenTogetherGuest && canSkipPrevious,
                                    modifier = Modifier.size(if (minimalPlayerDesign) 38.dp else 44.dp)
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.skip_previous),
                                        contentDescription = null,
                                        tint = if (canSkipPrevious) buttonAccentColor else buttonAccentColor.copy(alpha = 0.35f),
                                        modifier = Modifier.size(if (minimalPlayerDesign) 24.dp else 28.dp)
                                    )
                                }

                                Surface(
                                    onClick = {
                                        if (isListenTogetherGuest) {
                                            playerConnection.toggleMute()
                                        } else {
                                            playerConnection.togglePlayPause()
                                        }
                                    },
                                    shape = CircleShape,
                                    color = buttonContainerColor,
                                    modifier = Modifier.size(if (minimalPlayerDesign) 50.dp else 56.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                        if (isListenTogetherGuest) {
                                            Icon(
                                                painter = painterResource(if (isMuted) R.drawable.volume_off else R.drawable.volume_up),
                                                contentDescription = stringResource(R.string.volume),
                                                modifier = Modifier.size(if (minimalPlayerDesign) 24.dp else 28.dp),
                                                tint = buttonContentColor
                                            )
                                        } else {
                                            Icon(
                                                painter = painterResource(if (isPlaying) R.drawable.pause else R.drawable.play),
                                                contentDescription = stringResource(if (isPlaying) R.string.media3_controls_pause_description else R.string.play),
                                                modifier = Modifier.size(if (minimalPlayerDesign) 28.dp else 32.dp),
                                                tint = buttonContentColor
                                            )
                                        }
                                    }
                                }

                                IconButton(
                                    onClick = {
                                        if (!isListenTogetherGuest && canSkipNext) {
                                            playerConnection.seekToNext()
                                        }
                                    },
                                    enabled = !isListenTogetherGuest && canSkipNext,
                                    modifier = Modifier.size(if (minimalPlayerDesign) 38.dp else 44.dp)
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.skip_next),
                                        contentDescription = null,
                                        tint = if (canSkipNext) buttonAccentColor else buttonAccentColor.copy(alpha = 0.35f),
                                        modifier = Modifier.size(if (minimalPlayerDesign) 24.dp else 28.dp)
                                    )
                                }

                                IconButton(
                                    onClick = { playerConnection.player.toggleRepeatMode() },
                                    enabled = !isListenTogetherGuest,
                                    modifier = Modifier.size(if (minimalPlayerDesign) 32.dp else 36.dp)
                                ) {
                                    Icon(
                                        painter = painterResource(
                                            when (repeatMode) {
                                                Player.REPEAT_MODE_ONE -> R.drawable.repeat_one
                                                else -> R.drawable.repeat
                                            }
                                        ),
                                        contentDescription = null,
                                        tint = if (repeatMode != Player.REPEAT_MODE_OFF) buttonAccentColor else secondaryButtonColor.copy(alpha = 0.8f),
                                        modifier = Modifier.size(if (minimalPlayerDesign) 18.dp else 20.dp)
                                    )
                                }
                            }
                        }

                        if (!minimalPlayerDesign) {
                            var volumeSliderPosition by remember { mutableStateOf<Float?>(null) }
                            val currentEffectiveVolume = volumeSliderPosition ?: (if (isMuted) 0f else playerVolume)

                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    painter = painterResource(if (isMuted) R.drawable.volume_off else R.drawable.volume_mute),
                                    contentDescription = stringResource(R.string.volume_down),
                                    tint = if (isAppleMusicBg) Color.White.copy(alpha = 0.85f) else adaptiveSecondary,
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clickable {
                                            volumeSliderPosition = null
                                            playerConnection.toggleMute()
                                        }
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                val compactVolSliderState = com.cgens67.avidtune.ui.component.rememberSyncedSliderState(
                                    value = currentEffectiveVolume.coerceIn(0f, 1f),
                                    valueRange = 0f..1f,
                                )
                                Slider(
                                    state = compactVolSliderState,
                                    onValueChange = { newValue ->
                                        compactVolSliderState.value = newValue
                                        volumeSliderPosition = newValue
                                        playerConnection.setVolume(newValue)
                                    },
                                    onValueChangeFinished = { volumeSliderPosition = null },
                                    thumb = { Spacer(modifier = Modifier.size(0.dp)) },
                                    track = { sliderState ->
                                        PlayerSliderTrack(
                                            sliderState = sliderState,
                                            trackHeight = 4.dp,
                                            colors = PlayerSliderColors.getSliderColors(
                                                activeColor = (if (isAppleMusicBg) Color.White else adaptivePrimary).copy(alpha = 0.85f),
                                                playerBackground = playerBackground,
                                                useDarkTheme = isSystemInDarkTheme()
                                            )
                                        )
                                    },
                                    modifier = Modifier.weight(1f).height(20.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Icon(
                                    painter = painterResource(R.drawable.volume_up),
                                    contentDescription = stringResource(R.string.volume_up),
                                    tint = if (isAppleMusicBg) Color.White.copy(alpha = 0.85f) else adaptiveSecondary,
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clickable {
                                            volumeSliderPosition = null
                                            playerConnection.setVolume(1f)
                                        }
                                )
                            }
                        }

                        PlayerV2BottomActionRow(
                            mediaMetadata = mediaMetadata,
                            playerState = playerState,
                            onPlayerStateChange = onPlayerStateChange,
                            showCommentsSheet = showCommentsSheet,
                            onOpenComments = onOpenComments,
                            repeatMode = repeatMode,
                            onToggleRepeat = { playerConnection.player.toggleRepeatMode() },
                            isListenTogetherGuest = isListenTogetherGuest,
                            lightInk = lightInk,
                            useChrome = useChrome,
                            immersiveArtwork = immersiveArtwork || isAppleMusicBg,
                            commentsTestTag = "player_v2_comments_button_landscape",
                            isLive = isLive,
                            modifier = Modifier.padding(vertical = if (minimalPlayerDesign) 2.dp else 4.dp),
                        )
                    }
                } else if (isAppleMusicBg) {
                    // Material Design 3 Expressive split layout for IMMERSIVE_ARTWORK / APPLE_MUSIC in landscape
                    Column(
                        modifier = Modifier
                            .weight(if (minimalPlayerDesign) 0.84f else 0.88f)
                            .fillMaxHeight()
                            .padding(vertical = 2.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Top bar: Collapse + Connected [Lyrics | Queue] pill + Repeat
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            PlayerV2ExpressiveTonalButton(
                                painter = painterResource(R.drawable.expand_more),
                                contentDescription = stringResource(R.string.back),
                                onClick = { onPlayerStateChange(PlayerInternalState.COVER) },
                                visualWidth = 40.dp,
                                visualHeight = 40.dp,
                                iconSize = 22.dp,
                                testTag = "player_v2_back_to_cover",
                            )

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                PlayerV2ExpressiveModePill(
                                    currentState = currentUiState,
                                    onSelect = onPlayerStateChange,
                                )
                                PlayerV2ExpressiveTonalButton(
                                    painter = painterResource(
                                        when (repeatMode) {
                                            Player.REPEAT_MODE_ONE -> R.drawable.repeat_one
                                            else -> R.drawable.repeat
                                        }
                                    ),
                                    contentDescription = stringResource(
                                        when (repeatMode) {
                                            Player.REPEAT_MODE_ONE -> R.string.repeat_mode_one
                                            Player.REPEAT_MODE_ALL -> R.string.repeat_mode_all
                                            else -> R.string.repeat_mode_off
                                        }
                                    ),
                                    onClick = { playerConnection.player.toggleRepeatMode() },
                                    enabled = !isListenTogetherGuest,
                                    active = repeatMode != Player.REPEAT_MODE_OFF,
                                    visualWidth = 40.dp,
                                    visualHeight = 40.dp,
                                    iconSize = 19.dp,
                                    testTag = "player_v2_landscape_repeat",
                                )
                            }
                        }

                        // Sculpted Now Playing metadata card with compact anchored artwork
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = Color(0xFF101014).copy(alpha = 0.46f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(24.dp)),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(52.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(Color.White.copy(alpha = 0.12f))
                                        .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(14.dp))
                                        .clickable { onPlayerStateChange(PlayerInternalState.COVER) },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    AsyncImage(
                                        model = mediaMetadata?.thumbnailUrl?.resize(coverResolution.size, coverResolution.size),
                                        contentDescription = stringResource(R.string.cover_art),
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = ContentScale.Crop,
                                    )
                                }

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = mediaMetadata?.title ?: stringResource(R.string.unknown),
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = (-0.2).sp,
                                        ),
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.basicMarquee(),
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    PlayerV2ArtistDisplay(
                                        artists = mediaMetadata?.artists.orEmpty(),
                                        isExplicit = mediaMetadata?.explicit == true,
                                        textStyle = MaterialTheme.typography.bodySmall.copy(
                                            fontWeight = FontWeight.Medium,
                                        ),
                                        color = Color.White.copy(alpha = 0.80f),
                                        state = state,
                                        navController = navController,
                                        onShowArtistChooser = onShowArtistChooser,
                                        mediaId = mediaMetadata?.id,
                                        iconSize = 14.dp,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }

                                IconButton(
                                    onClick = playerConnection::toggleLike,
                                    modifier = Modifier.testTag("player_v2_landscape_like"),
                                ) {
                                    Icon(
                                        painter = painterResource(if (isLiked) R.drawable.favorite else R.drawable.favorite_border),
                                        contentDescription = if (isLiked) stringResource(R.string.remove_from_library) else stringResource(R.string.add_to_library),
                                        tint = if (isLiked) adaptiveLikedHeartColor(true) else Color.White.copy(alpha = 0.9f),
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                            }
                        }

                        // Scrubber + crisp tabular timestamps
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp)
                        ) {
                            PlayerV2Slider(
                                sliderStyle = sliderStyle,
                                currentPos = currentPos,
                                duration = duration,
                                isPlaying = isPlaying,
                                isListenTogetherGuest = isListenTogetherGuest,
                                adaptivePrimary = Color.White,
                                playerBackground = playerBackground,
                                useDarkTheme = true,
                                onValueChange = onSliderPositionChange,
                                onSeekTo = onSeekTo,
                                currentSkipSegments = currentSkipSegments,
                                sponsorBlockEnabled = sponsorBlockEnabled,
                                isLive = isLive,
                                isSeekable = !isLive || isLiveDvrSeekable,
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = if (isLive) {
                                        stringResource(R.string.streaming_live)
                                    } else {
                                        makeTimeString(currentPos)
                                    },
                                    color = Color.White.copy(alpha = 0.88f),
                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                    fontWeight = FontWeight.SemiBold,
                                )
                                if (isLive) {
                                    LiveStatusBadge(
                                        isPlaying = isPlaying,
                                        contentColor = Color.White,
                                        onClick = onSeekToLiveEdge,
                                    )
                                } else {
                                    Text(
                                        text = "-" + makeTimeString(maxOf(0L, duration - currentPos)),
                                        color = Color.White.copy(alpha = 0.88f),
                                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                            }
                        }

                        // Sculpted M3 Expressive transport dock
                        Surface(
                            shape = RoundedCornerShape(30.dp),
                            color = Color(0xFF101014).copy(alpha = 0.46f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(30.dp)),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 6.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                IconButton(
                                    onClick = { playerConnection.player.shuffleModeEnabled = !shuffleModeEnabled },
                                    enabled = !isListenTogetherGuest,
                                    modifier = Modifier.testTag("player_v2_landscape_shuffle"),
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.shuffle),
                                        contentDescription = stringResource(R.string.shuffle),
                                        tint = if (shuffleModeEnabled) Color.White else Color.White.copy(alpha = 0.56f),
                                        modifier = Modifier.size(20.dp),
                                    )
                                }

                                PlayerV2ExpressiveTonalButton(
                                    painter = painterResource(R.drawable.skip_previous),
                                    contentDescription = stringResource(R.string.previous_action),
                                    onClick = {
                                        if (!isListenTogetherGuest && canSkipPrevious) {
                                            playerConnection.seekToPrevious()
                                        }
                                    },
                                    enabled = !isListenTogetherGuest && canSkipPrevious,
                                    visualWidth = 42.dp,
                                    visualHeight = 42.dp,
                                    iconSize = 23.dp,
                                    inactiveContainerColor = Color.White.copy(alpha = 0.12f),
                                    testTag = "player_v2_landscape_prev",
                                )

                                PlayerV2ExpressiveMorphPlayButton(
                                    isPlaying = isPlaying,
                                    isListenTogetherGuest = isListenTogetherGuest,
                                    isMuted = isMuted,
                                    onClick = {
                                        if (isListenTogetherGuest) playerConnection.toggleMute()
                                        else playerConnection.togglePlayPause()
                                    },
                                    containerColor = expressivePlayContainer,
                                    contentColor = expressivePlayContent,
                                    width = 64.dp,
                                    height = 52.dp,
                                    iconSize = 27.dp,
                                    testTag = "player_v2_landscape_play_pause",
                                )

                                PlayerV2ExpressiveTonalButton(
                                    painter = painterResource(R.drawable.skip_next),
                                    contentDescription = stringResource(R.string.next_action),
                                    onClick = {
                                        if (!isListenTogetherGuest && canSkipNext) {
                                            playerConnection.seekToNext()
                                        }
                                    },
                                    enabled = !isListenTogetherGuest && canSkipNext,
                                    visualWidth = 42.dp,
                                    visualHeight = 42.dp,
                                    iconSize = 23.dp,
                                    inactiveContainerColor = Color.White.copy(alpha = 0.12f),
                                    testTag = "player_v2_landscape_next",
                                )

                                IconButton(
                                    onClick = openPlayerMenu,
                                    modifier = Modifier.testTag("player_v2_landscape_more"),
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.more_horiz),
                                        contentDescription = stringResource(R.string.more_options),
                                        tint = Color.White.copy(alpha = 0.86f),
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                        }
                    }

                    // Sculpted M3 Expressive Lyrics / Queue glass container
                    val panelShape = RoundedCornerShape(28.dp)
                    Box(
                        modifier = Modifier
                            .weight(if (minimalPlayerDesign) 1.16f else 1.12f)
                            .fillMaxHeight()
                            .clip(panelShape)
                            .background(
                                Brush.verticalGradient(
                                    0.0f to Color(0xFF0E0E12).copy(alpha = 0.56f),
                                    0.5f to Color(0xFF0E0E12).copy(alpha = 0.66f),
                                    1.0f to Color(0xFF0E0E12).copy(alpha = 0.58f),
                                )
                            )
                            .border(1.dp, Color.White.copy(alpha = 0.14f), panelShape)
                    ) {
                        if (currentUiState == PlayerInternalState.LYRICS) {
                            LyricsV2(
                                mediaMetadata = mediaMetadata,
                                showLyrics = true,
                                positionProvider = { sliderPosition ?: playerConnection.player.currentPosition },
                                textColor = Color.White,
                                showRomanized = showRomanized,
                                translateTrigger = translateTrigger,
                                onTranslatedStateChange = onTranslatedStateChange,
                                isCompactLandscape = true,
                            )
                        } else if (currentUiState == PlayerInternalState.QUEUE) {
                            QueueV2(
                                navController = navController,
                                playerBottomSheetState = state,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .weight(if (minimalPlayerDesign) 0.8f else 0.85f)
                            .fillMaxHeight()
                            .padding(vertical = 4.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = { onPlayerStateChange(PlayerInternalState.COVER) },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.expand_more),
                                    contentDescription = stringResource(R.string.back),
                                    tint = buttonAccentColor
                                )
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                IconButton(
                                    onClick = { playerConnection.player.toggleRepeatMode() },
                                    enabled = !isListenTogetherGuest,
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(
                                        painter = painterResource(
                                            when (repeatMode) {
                                                Player.REPEAT_MODE_ONE -> R.drawable.repeat_one
                                                else -> R.drawable.repeat
                                            }
                                        ),
                                        contentDescription = null,
                                        tint = if (repeatMode != Player.REPEAT_MODE_OFF) buttonAccentColor else secondaryButtonColor.copy(alpha = 0.85f)
                                    )
                                }

                                IconButton(
                                    onClick = {
                                        onPlayerStateChange(
                                            if (currentUiState == PlayerInternalState.LYRICS) PlayerInternalState.QUEUE
                                            else PlayerInternalState.LYRICS
                                        )
                                    },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(
                                        painter = painterResource(
                                            if (currentUiState == PlayerInternalState.LYRICS) R.drawable.queue_music else R.drawable.lyrics
                                        ),
                                        contentDescription = null,
                                        tint = buttonAccentColor
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(if (minimalPlayerDesign) 60.dp else 70.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(adaptiveSurface)
                                    .clickable { onPlayerStateChange(PlayerInternalState.COVER) }
                            ) {
                                AsyncImage(
                                    model = mediaMetadata?.thumbnailUrl?.resize(coverResolution.size, coverResolution.size),
                                    contentDescription = null,
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = mediaMetadata?.title ?: stringResource(R.string.unknown),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = adaptivePrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.basicMarquee()
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                PlayerV2ArtistDisplay(
                                    artists = mediaMetadata?.artists.orEmpty(),
                                    isExplicit = mediaMetadata?.explicit == true,
                                    textStyle = MaterialTheme.typography.bodySmall,
                                    color = adaptiveSecondary,
                                    state = state,
                                    navController = navController,
                                    onShowArtistChooser = onShowArtistChooser,
                                    mediaId = mediaMetadata?.id,
                                    iconSize = 14.dp,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            IconButton(
                                onClick = playerConnection::toggleLike,
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    painter = painterResource(if (isLiked) R.drawable.favorite else R.drawable.favorite_border),
                                    contentDescription = null,
                                    tint = if (isLiked) adaptiveLikedHeartColor(lightInk) else buttonAccentColor,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        Column(modifier = Modifier.fillMaxWidth()) {
                            PlayerV2Slider(
                                sliderStyle = sliderStyle,
                                currentPos = currentPos,
                                duration = duration,
                                isPlaying = isPlaying,
                                isListenTogetherGuest = isListenTogetherGuest,
                                adaptivePrimary = adaptivePrimary,
                                playerBackground = playerBackground,
                                useDarkTheme = isSystemInDarkTheme(),
                                onValueChange = onSliderPositionChange,
                                onSeekTo = onSeekTo,
                                currentSkipSegments = currentSkipSegments,
                                sponsorBlockEnabled = sponsorBlockEnabled,
                                isLive = isLive,
                                isSeekable = !isLive || isLiveDvrSeekable,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = if (isLive) {
                                        stringResource(R.string.streaming_live)
                                    } else {
                                        makeTimeString(currentPos)
                                    },
                                    color = adaptiveSecondary,
                                    style = MaterialTheme.typography.labelSmall
                                )
                                if (isLive) {
                                    LiveStatusBadge(
                                        isPlaying = isPlaying,
                                        contentColor = adaptivePrimary,
                                        onClick = onSeekToLiveEdge,
                                    )
                                } else {
                                    Text(
                                        text = "-" + makeTimeString(maxOf(0L, duration - currentPos)),
                                        color = adaptiveSecondary,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = {
                                    if (!isListenTogetherGuest && canSkipPrevious) {
                                        playerConnection.seekToPrevious()
                                    }
                                },
                                enabled = !isListenTogetherGuest && canSkipPrevious,
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.skip_previous),
                                    contentDescription = null,
                                    tint = if (canSkipPrevious) buttonAccentColor else buttonAccentColor.copy(alpha = 0.35f),
                                    modifier = Modifier.size(22.dp)
                                )
                            }

                            Surface(
                                onClick = {
                                    if (isListenTogetherGuest) playerConnection.toggleMute()
                                    else playerConnection.togglePlayPause()
                                },
                                shape = CircleShape,
                                color = buttonContainerColor,
                                modifier = Modifier.size(48.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                    Icon(
                                        painter = painterResource(
                                            if (isListenTogetherGuest) {
                                                if (isMuted) R.drawable.volume_off else R.drawable.volume_up
                                            } else {
                                                if (isPlaying) R.drawable.pause else R.drawable.play
                                            }
                                        ),
                                        contentDescription = null,
                                        tint = buttonContentColor,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                            }

                            IconButton(
                                onClick = {
                                    if (!isListenTogetherGuest && canSkipNext) {
                                        playerConnection.seekToNext()
                                    }
                                },
                                enabled = !isListenTogetherGuest && canSkipNext,
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.skip_next),
                                    contentDescription = null,
                                    tint = if (canSkipNext) buttonAccentColor else buttonAccentColor.copy(alpha = 0.35f),
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(if (minimalPlayerDesign) 1.2f else 1.15f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(20.dp))
                            .background(adaptiveSurface.copy(alpha = 0.12f))
                    ) {
                        if (currentUiState == PlayerInternalState.LYRICS) {
                            LyricsV2(
                                mediaMetadata = mediaMetadata,
                                showLyrics = true,
                                positionProvider = { sliderPosition ?: playerConnection.player.currentPosition },
                                textColor = adaptivePrimary,
                                showRomanized = showRomanized,
                                translateTrigger = translateTrigger,
                                onTranslatedStateChange = onTranslatedStateChange,
                                isCompactLandscape = true,
                            )
                        } else if (currentUiState == PlayerInternalState.QUEUE) {
                            QueueV2(
                                navController = navController,
                                playerBottomSheetState = state,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }
            }
        }
    }
    }
    }
    }
    }
    }
}

@Composable
private fun PlayerV2Portrait(
    state: BottomSheetState,
    navController: NavController,
    mediaMetadata: MediaMetadata?,
    currentSong: Song?,
    playback: PlayerV2PlaybackState,
    preferences: PlayerV2Preferences,
    colors: PlayerV2Colors,
    lyricsState: PlayerV2LyricsState,
    videoActions: PlayerV2VideoActions,
    modifier: Modifier = Modifier
) {
    val playerConnection = LocalPlayerConnection.current ?: return
    with(playback) {
    with(preferences) {
    with(colors) {
    with(lyricsState) {
    with(videoActions) {
    val menuState = LocalMenuState.current
    val bottomSheetPageState = LocalBottomSheetPageState.current
    val currentPos = sliderPosition ?: position

    val isLiked = currentSong?.song?.liked == true
    val coverRadius = thumbnailCornerRadius.dp
    val lightInk = playerBackground != PlayerBackgroundStyle.DEFAULT || isDarkTheme
    val useChrome = playerBackground != PlayerBackgroundStyle.DEFAULT && playerBackground != PlayerBackgroundStyle.IMMERSIVE_ARTWORK
    val immersiveArtwork = playerBackground == PlayerBackgroundStyle.IMMERSIVE_ARTWORK
    val isAppleMusicBg = playerBackground == PlayerBackgroundStyle.APPLE_MUSIC || playerBackground == PlayerBackgroundStyle.IMMERSIVE_ARTWORK
    val showsVideo = rememberShowsMusicVideo(mediaMetadata)
    val enableAnimatedArtwork by rememberPreference(EnableAnimatedArtworkKey, true)
    val animatedArtworkUrl = rememberAnimatedArtworkUrl(
        mediaMetadata = mediaMetadata,
        enabled = enableAnimatedArtwork && !isAppleMusicBg && !hidePlayerThumbnail && !showsVideo
    )
    val isFullscreenVideoActive = LocalIsFullscreenVideoActive.current
    var videoRendered by remember(mediaMetadata?.id) { mutableStateOf(false) }
    val error by playerConnection.error.collectAsState()
    var showSeekFeedback by remember { mutableStateOf(false) }
    var seekDirectionText by remember { mutableStateOf("") }
    var seekFeedbackNonce by remember { mutableIntStateOf(0) }

    LaunchedEffect(showSeekFeedback, seekFeedbackNonce) {
        if (showSeekFeedback) {
            delay(800)
            showSeekFeedback = false
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(androidx.compose.ui.input.pointer.PointerEventPass.Initial)
                        if (event.changes.any { it.pressed }) {
                            if (playerState == PlayerInternalState.COVER) {
                                if (!controlsVisible) onToggleControlsVisible()
                            }
                        }
                    }
                }
            }
    ) {
        val overlayAlpha by animateFloatAsState(
            targetValue = if (
                (playerBackground == PlayerBackgroundStyle.APPLE_MUSIC || playerBackground == PlayerBackgroundStyle.IMMERSIVE_ARTWORK) &&
                (playerState == PlayerInternalState.LYRICS || playerState == PlayerInternalState.QUEUE)
            ) {
                0.75f
            } else {
                0f
            },
            animationSpec = tween(400, easing = FastOutSlowInEasing),
            label = "playerV2ScrimAlpha"
        )

        if (overlayAlpha > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = overlayAlpha))
            )
        }

        val appSystemBars = rememberAppSystemBarsInsets().asPaddingValues()
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = appSystemBars.calculateTopPadding())
                .padding(bottom = appSystemBars.calculateBottomPadding())
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp, bottom = 4.dp),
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
                playback.originLabel?.takeIf { it.isNotBlank() }?.let { caption ->
                    Spacer(modifier = Modifier.height(6.dp))
                    PlayingFromOriginCaption(
                        originLabel = caption,
                        playerBackground = playerBackground,
                        isDarkTheme = isDarkTheme,
                        textAlign = TextAlign.Center,
                        onClick = {
                            navigateFromOriginCaption(
                                metadata = mediaMetadata,
                                queueTitle = queueTitle,
                                state = state,
                                navController = navController,
                                onOpenQueue = {
                                    onPlayerStateChange(
                                        if (playerState == PlayerInternalState.QUEUE) PlayerInternalState.COVER
                                        else PlayerInternalState.QUEUE
                                    )
                                }
                            )
                        },
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 2.dp),
                    )
                }
            }

            SharedTransitionLayout(
                modifier = Modifier.weight(1f)
            ) {
                AnimatedContent(
                    targetState = playerState,
                    transitionSpec = {
                        (fadeIn(animationSpec = tween(350, easing = FastOutSlowInEasing)) togetherWith
                         fadeOut(animationSpec = tween(250, easing = FastOutSlowInEasing)))
                            .apply { targetContentZIndex = 1f }
                    },
                    modifier = Modifier.fillMaxSize(),
                    label = "InternalWindow"
                ) { targetState ->
                    if (targetState == PlayerInternalState.COVER) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 24.dp)
                        ) {
                            val videoAspect by MusicVideoEngine.aspect.collectAsState()
                            val animatedAspect by animateFloatAsState(
                                targetValue = if (showsVideo) videoAspect.coerceAtLeast(1f) else 1f,
                                animationSpec = tween(durationMillis = 300),
                                label = "v2PortraitAspect"
                            )

                            BoxWithConstraints(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                contentAlignment = Alignment.Center
                            ) {
                                val (boxW, boxH) = if (showsVideo) {
                                    if (maxWidth / animatedAspect <= maxHeight) {
                                        maxWidth to (maxWidth / animatedAspect)
                                    } else {
                                        (maxHeight * animatedAspect) to maxHeight
                                    }
                                } else {
                                    val square = minOf(maxWidth, maxHeight)
                                    square to square
                                }

                                androidx.compose.animation.AnimatedVisibility(
                                    visible = error == null,
                                    enter = fadeIn(),
                                    exit = fadeOut(),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .sharedElement(
                                                rememberSharedContentState(key = "coverArt"),
                                                animatedVisibilityScope = this@AnimatedContent,
                                                boundsTransform = BoundsTransform { _, _ ->
                                                    tween(durationMillis = 500, easing = FastOutSlowInEasing)
                                                }
                                            )
                                            .size(width = boxW, height = boxH)
                                            .customSoftShadow(
                                                elevation = playerThumbnailShadowElevation.dp,
                                                cornerRadius = coverRadius,
                                                enabled = showPlayerThumbnailShadow && !isAppleMusicBg
                                            )
                                            .background(
                                                if (showsVideo) Color.Black
                                                else if (isAppleMusicBg) Color.Transparent
                                                else adaptiveSurface,
                                                RoundedCornerShape(coverRadius)
                                            )
                                            .clip(RoundedCornerShape(coverRadius))
                                            .pointerInput(isAppleMusicBg, showsVideo, isListenTogetherGuest, isLive, isLiveDvrSeekable) {
                                                detectTapGestures(
                                                    onTap = if (isAppleMusicBg && !showsVideo) {
                                                        { onPlayerStateChange(PlayerInternalState.LYRICS) }
                                                    } else null,
                                                    onDoubleTap = if (!isListenTogetherGuest && (!isLive || isLiveDvrSeekable)) {
                                                        { offset ->
                                                            if (offset.x < size.width / 2f) {
                                                                playerConnection.rewind()
                                                                seekDirectionText = "-${playerConnection.seekIncrementMs / 1000}s"
                                                            } else {
                                                                playerConnection.fastForward()
                                                                seekDirectionText = "+${playerConnection.seekIncrementMs / 1000}s"
                                                            }
                                                            showSeekFeedback = true
                                                            seekFeedbackNonce++
                                                        }
                                                    } else null
                                                )
                                            }
                                            .SwipeGesture(
                                                enabled = swipeThumbnail && !state.isCollapsed && !isListenTogetherGuest,
                                                onSwipeLeft = { if (canSkipNext) playerConnection.seekToNext() },
                                                onSwipeRight = { if (canSkipPrevious) playerConnection.seekToPrevious() }
                                            )
                                    ) {
                                        if (isAppleMusicBg && showsVideo && !videoRendered) {
                                            VideoLoadingBackdrop(
                                                modifier = Modifier.fillMaxSize(),
                                                videoId = mediaMetadata?.id,
                                            )
                                        } else if (isAppleMusicBg) {
                                        } else if (hidePlayerThumbnail) {
                                            Box(
                                                modifier = Modifier.fillMaxSize(),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    painter = painterResource(R.drawable.avidtune_monochrome),
                                                    contentDescription = null,
                                                    modifier = Modifier.size(72.dp),
                                                    tint = adaptivePrimary.copy(alpha = 0.5f)
                                                )
                                            }
                                        } else {
                                            AsyncImage(
                                                model = ImageRequest.Builder(LocalContext.current)
                                                    .data(mediaMetadata?.thumbnailUrl?.resize(coverResolution.size, coverResolution.size))
                                                    .memoryCachePolicy(CachePolicy.ENABLED)
                                                    .diskCachePolicy(CachePolicy.ENABLED)
                                                    .networkCachePolicy(CachePolicy.ENABLED)
                                                    .crossfade(true)
                                                    .build(),
                                                contentDescription = stringResource(R.string.cover_art),
                                                modifier = Modifier.fillMaxSize(),
                                                contentScale = ContentScale.Crop
                                            )
                                            if (animatedArtworkUrl != null && !showsVideo) {
                                                AnimatedArtworkVideo(
                                                    videoUrl = animatedArtworkUrl,
                                                    isActive = !state.isCollapsed && playerState == PlayerInternalState.COVER && !isFullscreenVideoActive,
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
                                                showLoadingOverlay = !isAppleMusicBg,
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

                                        androidx.compose.animation.AnimatedVisibility(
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

                            Spacer(modifier = Modifier.height(8.dp))

                            val titleShadow = if (immersiveArtwork) {
                                Shadow(
                                    color = Color.Black.copy(alpha = 0.45f),
                                    offset = Offset(0f, 1.5f),
                                    blurRadius = 6f,
                                )
                            } else {
                                Shadow.None
                            }
                            val artistShadow = if (immersiveArtwork) {
                                Shadow(
                                    color = Color.Black.copy(alpha = 0.40f),
                                    offset = Offset(0f, 1f),
                                    blurRadius = 4f,
                                )
                            } else {
                                Shadow.None
                            }

                            val isTextCentered = playerTextAlignment == PlayerTextAlignment.CENTER
                            val portraitTitleAndArtist: @Composable (Modifier) -> Unit = { colModifier ->
                                Column(
                                    modifier = colModifier
                                        .v2AdditiveChrome(enabled = useChrome && lightInk && !immersiveArtwork),
                                    horizontalAlignment = if (isTextCentered) Alignment.CenterHorizontally else Alignment.Start
                                ) {
                                    FadingMarqueeText(
                                        text = mediaMetadata?.title ?: stringResource(R.string.unknown),
                                        style = MaterialTheme.typography.titleLarge.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 21.sp,
                                            lineHeight = 26.sp,
                                            shadow = titleShadow,
                                        ),
                                        color = if (lightInk) Color.White else MaterialTheme.colorScheme.onSurface,
                                        centered = isTextCentered,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .sharedBounds(
                                                rememberSharedContentState(key = "title"),
                                                animatedVisibilityScope = this@AnimatedContent,
                                                boundsTransform = BoundsTransform { _, _ ->
                                                    tween(durationMillis = 500, easing = FastOutSlowInEasing)
                                                }
                                            )
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable {
                                                if (com.cgens67.avidtune.local.isLocalMediaId(mediaMetadata?.id)) {
                                                    val localAlbumTitle = mediaMetadata?.album?.title?.takeIf { it.isNotBlank() }
                                                    if (localAlbumTitle != null) {
                                                        state.collapseSoft()
                                                        navController.navigate(com.cgens67.avidtune.local.localAlbumRoute(localAlbumTitle))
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
                                    Spacer(modifier = Modifier.height(2.dp))
                                    PlayerV2ArtistDisplay(
                                        artists = mediaMetadata?.artists.orEmpty(),
                                        isExplicit = mediaMetadata?.explicit == true,
                                        textStyle = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.Medium,
                                            fontSize = 16.sp,
                                            lineHeight = 20.sp,
                                            shadow = artistShadow,
                                        ),
                                        color = if (immersiveArtwork) Color.White.copy(alpha = 0.84f) else if (lightInk) Color.White.copy(alpha = 0.68f) else MaterialTheme.colorScheme.onSurfaceVariant,
                                        state = state,
                                        navController = navController,
                                        onShowArtistChooser = onShowArtistChooser,
                                        mediaId = mediaMetadata?.id,
                                        iconSize = 15.dp,
                                        centered = isTextCentered,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .sharedBounds(
                                                rememberSharedContentState(key = "artist"),
                                                animatedVisibilityScope = this@AnimatedContent,
                                                boundsTransform = BoundsTransform { _, _ ->
                                                    tween(durationMillis = 500, easing = FastOutSlowInEasing)
                                                }
                                            )
                                    )
                                }
                            }
                            val portraitActionButtons: @Composable () -> Unit = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(if (isTextCentered) 8.dp else 2.dp),
                                    modifier = Modifier.sharedBounds(
                                        rememberSharedContentState(key = "actionButtons"),
                                        animatedVisibilityScope = this@AnimatedContent,
                                        boundsTransform = BoundsTransform { _, _ ->
                                            tween(durationMillis = 500, easing = FastOutSlowInEasing)
                                        }
                                    )
                                ) {
                                    PlayerV2CircleGlyph(
                                        painter = painterResource(if (isLiked) R.drawable.favorite else R.drawable.favorite_border),
                                        contentDescription = if (isLiked) stringResource(R.string.remove_from_library) else stringResource(R.string.add_to_library),
                                        onClick = playerConnection::toggleLike,
                                        lightInk = lightInk,
                                        useChrome = useChrome,
                                        immersiveArtwork = immersiveArtwork,
                                        visualSize = if (minimalPlayerDesign) 36.dp else 40.dp,
                                        iconSize = if (minimalPlayerDesign) 20.dp else 22.dp,
                                        tintOverride = if (isLiked) adaptiveLikedHeartColor(lightInk) else null,
                                    )

                                    PlayerV2CircleGlyph(
                                        painter = painterResource(R.drawable.more_horiz),
                                        contentDescription = stringResource(R.string.more_options),
                                        onClick = {
                                            menuState.show {
                                                PlayerMenu(
                                                    mediaMetadata = mediaMetadata,
                                                    navController = navController,
                                                    playerBottomSheetState = state,
                                                    onShowDetailsDialog = {
                                                        mediaMetadata?.id?.let {
                                                            bottomSheetPageState.show {
                                                                ShowMediaInfo(it) {
                                                                    bottomSheetPageState.dismiss()
                                                                }
                                                            }
                                                        }
                                                    },
                                                    onDismiss = menuState::dismiss
                                                )
                                            }
                                        },
                                        lightInk = lightInk,
                                        useChrome = useChrome,
                                        immersiveArtwork = immersiveArtwork,
                                        visualSize = if (minimalPlayerDesign) 36.dp else 40.dp,
                                        iconSize = if (minimalPlayerDesign) 20.dp else 22.dp,
                                    )
                                }
                            }

                            if (isTextCentered) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    portraitTitleAndArtist(Modifier.fillMaxWidth())
                                    Spacer(modifier = Modifier.height(10.dp))
                                    portraitActionButtons()
                                }
                            } else {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    portraitTitleAndArtist(Modifier.weight(1f))
                                    portraitActionButtons()
                                }
                            }
                        }
                    } else if (targetState == PlayerInternalState.LYRICS || targetState == PlayerInternalState.QUEUE) {
                        Column(modifier = Modifier.fillMaxSize()) {
                            val miniRadius = (thumbnailCornerRadius / 2f).coerceAtLeast(4f).dp
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (!isAppleMusicBg) {
                                    Box(
                                        modifier = Modifier
                                            .sharedElement(
                                                rememberSharedContentState(key = "coverArt"),
                                                animatedVisibilityScope = this@AnimatedContent,
                                                zIndexInOverlay = 1f,
                                                boundsTransform = BoundsTransform { _, _ ->
                                                    tween(durationMillis = 500, easing = FastOutSlowInEasing)
                                                }
                                            )
                                            .size(64.dp)
                                            .customSoftShadow(
                                                elevation = playerThumbnailShadowElevation.dp / 2f,
                                                cornerRadius = miniRadius,
                                                enabled = showPlayerThumbnailShadow
                                            )
                                            .background(adaptiveSurface, RoundedCornerShape(miniRadius))
                                            .clip(RoundedCornerShape(miniRadius))
                                            .clickable { onPlayerStateChange(PlayerInternalState.COVER) }
                                    ) {
                                        if (hidePlayerThumbnail) {
                                            Box(
                                                modifier = Modifier.fillMaxSize(),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    painter = painterResource(R.drawable.avidtune_monochrome),
                                                    contentDescription = null,
                                                    modifier = Modifier.size(32.dp),
                                                    tint = adaptivePrimary.copy(alpha = 0.5f)
                                                )
                                            }
                                        } else {
                                            AsyncImage(
                                                model = ImageRequest.Builder(LocalContext.current)
                                                    .data(mediaMetadata?.thumbnailUrl?.resize(coverResolution.size, coverResolution.size))
                                                    .memoryCachePolicy(CachePolicy.ENABLED)
                                                    .diskCachePolicy(CachePolicy.ENABLED)
                                                    .networkCachePolicy(CachePolicy.ENABLED)
                                                    .crossfade(true)
                                                    .build(),
                                                contentDescription = stringResource(R.string.cover_art),
                                                modifier = Modifier.fillMaxSize(),
                                                contentScale = ContentScale.Crop
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(16.dp))
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = mediaMetadata?.title ?: stringResource(R.string.unknown),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = adaptivePrimary,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.sharedBounds(
                                            rememberSharedContentState(key = "title"),
                                            animatedVisibilityScope = this@AnimatedContent,
                                            enter = fadeIn(tween(400)),
                                            exit = fadeOut(tween(300))
                                        )
                                    )
                                    PlayerV2ArtistDisplay(
                                        artists = mediaMetadata?.artists.orEmpty(),
                                        isExplicit = mediaMetadata?.explicit == true,
                                        textStyle = MaterialTheme.typography.titleSmall,
                                        color = adaptiveSecondary,
                                        state = state,
                                        navController = navController,
                                        onShowArtistChooser = onShowArtistChooser,
                                        mediaId = mediaMetadata?.id,
                                        iconSize = 14.dp,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .sharedBounds(
                                                rememberSharedContentState(key = "artist"),
                                                animatedVisibilityScope = this@AnimatedContent,
                                                enter = fadeIn(tween(400)),
                                                exit = fadeOut(tween(300))
                                            )
                                    )
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.sharedBounds(
                                        rememberSharedContentState(key = "actionButtons"),
                                        animatedVisibilityScope = this@AnimatedContent,
                                        enter = fadeIn(tween(400)),
                                        exit = fadeOut(tween(300))
                                    )
                                ) {
                                    IconButton(onClick = playerConnection::toggleLike) {
                                        Icon(
                                            painter = painterResource(if (isLiked) R.drawable.favorite else R.drawable.favorite_border),
                                            contentDescription = if (isLiked) stringResource(R.string.remove_from_library) else stringResource(R.string.add_to_library),
                                            tint = if (isLiked) adaptiveLikedHeartColor(lightInk) else buttonAccentColor,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }

                                    IconButton(
                                        onClick = {
                                            if (targetState == PlayerInternalState.QUEUE) {
                                                menuState.show {
                                                    PlayerMenu(
                                                        mediaMetadata = mediaMetadata,
                                                        navController = navController,
                                                        playerBottomSheetState = state,
                                                        isQueueTrigger = true,
                                                        onShowDetailsDialog = {
                                                            mediaMetadata?.id?.let {
                                                                bottomSheetPageState.show {
                                                                    ShowMediaInfo(it) {
                                                                        bottomSheetPageState.dismiss()
                                                                    }
                                                                }
                                                            }
                                                        },
                                                        onDismiss = menuState::dismiss
                                                    )
                                                }
                                            } else {
                                                menuState.show {
                                                    LyricsMenu(
                                                        lyricsEntity = currentLyrics,
                                                        mediaMetadata = mediaMetadata!!,
                                                        onDismiss = menuState::dismiss,
                                                        isTranslated = isLyricsTranslated,
                                                        onTranslateClick = onTranslateClick,
                                                        isRomanized = showRomanized,
                                                        onRomanizeClick = onToggleRomanized,
                                                        navController = navController
                                                    )
                                                }
                                            }
                                        }
                                    ) {
                                        Icon(
                                            painter = painterResource(R.drawable.more_vert),
                                            contentDescription = stringResource(R.string.more_options),
                                            tint = buttonAccentColor,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .animateEnterExit(
                                        enter = fadeIn(tween(350, easing = FastOutSlowInEasing)),
                                        exit = fadeOut(animationSpec = tween(250, easing = FastOutSlowInEasing))
                                    )
                            ) {
                                if (targetState == PlayerInternalState.LYRICS) {
                                    Box(modifier = Modifier.fillMaxSize()) {
                                        LyricsV2(
                                            mediaMetadata = mediaMetadata,
                                            showLyrics = true,
                                            positionProvider = { sliderPosition ?: playerConnection.player.currentPosition },
                                            textColor = adaptivePrimary,
                                            showRomanized = showRomanized,
                                            translateTrigger = translateTrigger,
                                            onTranslatedStateChange = onTranslatedStateChange,
                                        )

                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.BottomEnd)
                                                .padding(16.dp)
                                                .size(40.dp)
                                                .clip(CircleShape)
                                                .background(buttonContainerColor)
                                                .clickable { onToggleControlsVisible() },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                painter = painterResource(if (controlsVisible) R.drawable.expand_more else R.drawable.expand_less),
                                                contentDescription = stringResource(R.string.toggle_fullscreen),
                                                tint = buttonContentColor,
                                                modifier = Modifier.size(24.dp)
                                            )
                                        }
                                    }
                                } else {
                                    QueueV2(
                                        navController = navController,
                                        playerBottomSheetState = state,
                                        modifier = Modifier.fillMaxSize(),
                                        onControlsVisibilityChange = { _ -> }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = controlsVisible,
                enter = fadeIn(animationSpec = tween(400, easing = FastOutSlowInEasing)) +
                        slideInVertically(animationSpec = tween(400, easing = FastOutSlowInEasing)) { it } +
                        expandVertically(animationSpec = tween(400, easing = FastOutSlowInEasing)),
                exit = fadeOut(animationSpec = tween(300, easing = FastOutSlowInEasing)) +
                       slideOutVertically(animationSpec = tween(300, easing = FastOutSlowInEasing)) { it } +
                       shrinkVertically(animationSpec = tween(300, easing = FastOutSlowInEasing))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {}
                        )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp)
                    ) {
                        PlayerV2Slider(
                            sliderStyle = sliderStyle,
                            currentPos = currentPos,
                            duration = duration,
                            isPlaying = isPlaying,
                            isListenTogetherGuest = isListenTogetherGuest,
                            adaptivePrimary = adaptivePrimary,
                            playerBackground = playerBackground,
                            useDarkTheme = isSystemInDarkTheme(),
                            onValueChange = onSliderPositionChange,
                            onSeekTo = onSeekTo,
                            currentSkipSegments = currentSkipSegments,
                            sponsorBlockEnabled = sponsorBlockEnabled,
                            isLive = isLive,
                            isSeekable = !isLive || isLiveDvrSeekable,
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = if (isLive) {
                                    stringResource(R.string.streaming_live)
                                } else {
                                    makeTimeString(currentPos)
                                },
                                color = adaptiveSecondary,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                            if (isLive) {
                                LiveStatusBadge(
                                    isPlaying = isPlaying,
                                    contentColor = adaptivePrimary,
                                    onClick = onSeekToLiveEdge,
                                )
                            } else {
                                Text(
                                    text = "-" + makeTimeString(maxOf(0L, duration - currentPos)),
                                    color = adaptiveSecondary,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(if (minimalPlayerDesign) 10.dp else 16.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (minimalPlayerDesign) {
                                IconButton(
                                    onClick = {
                                        if (!isListenTogetherGuest && canSkipPrevious) {
                                            playerConnection.seekToPrevious()
                                        }
                                    },
                                    enabled = !isListenTogetherGuest && canSkipPrevious,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .alpha(if (isListenTogetherGuest || !canSkipPrevious) 0.4f else 1f)
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.skip_previous),
                                        contentDescription = null,
                                        tint = buttonAccentColor,
                                        modifier = Modifier.size(32.dp)
                                    )
                                }

                                Surface(
                                    onClick = {
                                        if (isListenTogetherGuest) {
                                            playerConnection.toggleMute()
                                        } else {
                                            playerConnection.togglePlayPause()
                                        }
                                    },
                                    shape = CircleShape,
                                    color = buttonContainerColor,
                                    modifier = Modifier.size(68.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                        if (isListenTogetherGuest) {
                                            Icon(
                                                painter = painterResource(if (isMuted) R.drawable.volume_off else R.drawable.volume_up),
                                                contentDescription = stringResource(R.string.volume),
                                                modifier = Modifier.size(36.dp),
                                                tint = buttonContentColor
                                            )
                                        } else {
                                            Icon(
                                                painter = painterResource(if (isPlaying) R.drawable.pause else R.drawable.play),
                                                contentDescription = stringResource(if (isPlaying) R.string.media3_controls_pause_description else R.string.play),
                                                modifier = Modifier.size(38.dp),
                                                tint = buttonContentColor
                                            )
                                        }
                                    }
                                }

                                IconButton(
                                    onClick = {
                                        if (!isListenTogetherGuest && canSkipNext) {
                                            playerConnection.seekToNext()
                                        }
                                    },
                                    enabled = !isListenTogetherGuest && canSkipNext,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .alpha(if (isListenTogetherGuest || !canSkipNext) 0.4f else 1f)
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.skip_next),
                                        contentDescription = null,
                                        tint = buttonAccentColor,
                                        modifier = Modifier.size(32.dp)
                                    )
                                }
                            } else {
                                IconButton(
                                    onClick = {
                                        if (!isListenTogetherGuest && canSkipPrevious) {
                                            playerConnection.seekToPrevious()
                                        }
                                    },
                                    enabled = !isListenTogetherGuest && canSkipPrevious,
                                    modifier = Modifier
                                        .size(64.dp)
                                        .alpha(if (isListenTogetherGuest || !canSkipPrevious) 0.4f else 1f)
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.skip_previous),
                                        contentDescription = null,
                                        tint = buttonAccentColor,
                                        modifier = Modifier.size(48.dp)
                                    )
                                }

                                if (playerButtonsStyle == PlayerButtonsStyle.DEFAULT) {
                                    IconButton(
                                        onClick = {
                                            if (isListenTogetherGuest) {
                                                playerConnection.toggleMute()
                                            } else {
                                                playerConnection.togglePlayPause()
                                            }
                                        },
                                        modifier = Modifier.size(88.dp)
                                    ) {
                                        if (isListenTogetherGuest) {
                                            Icon(
                                                painter = painterResource(if (isMuted) R.drawable.volume_off else R.drawable.volume_up),
                                                contentDescription = stringResource(R.string.volume),
                                                modifier = Modifier.size(64.dp),
                                                tint = adaptivePrimary
                                            )
                                        } else {
                                            Icon(
                                                painter = painterResource(if (isPlaying) R.drawable.pause else R.drawable.play),
                                                contentDescription = stringResource(if (isPlaying) R.string.media3_controls_pause_description else R.string.play),
                                                modifier = Modifier.size(80.dp),
                                                tint = adaptivePrimary
                                            )
                                        }
                                    }
                                } else {
                                    Surface(
                                        onClick = {
                                            if (isListenTogetherGuest) {
                                                playerConnection.toggleMute()
                                            } else {
                                                playerConnection.togglePlayPause()
                                            }
                                        },
                                        shape = CircleShape,
                                        color = buttonContainerColor,
                                        modifier = Modifier.size(80.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                            if (isListenTogetherGuest) {
                                                Icon(
                                                    painter = painterResource(if (isMuted) R.drawable.volume_off else R.drawable.volume_up),
                                                    contentDescription = stringResource(R.string.volume),
                                                    modifier = Modifier.size(40.dp),
                                                    tint = buttonContentColor
                                                )
                                            } else {
                                                Icon(
                                                    painter = painterResource(if (isPlaying) R.drawable.pause else R.drawable.play),
                                                    contentDescription = stringResource(if (isPlaying) R.string.media3_controls_pause_description else R.string.play),
                                                    modifier = Modifier.size(44.dp),
                                                    tint = buttonContentColor
                                                )
                                            }
                                        }
                                    }
                                }

                                IconButton(
                                    onClick = {
                                        if (!isListenTogetherGuest && canSkipNext) {
                                            playerConnection.seekToNext()
                                        }
                                    },
                                    enabled = !isListenTogetherGuest && canSkipNext,
                                    modifier = Modifier
                                        .size(64.dp)
                                        .alpha(if (isListenTogetherGuest || !canSkipNext) 0.4f else 1f)
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.skip_next),
                                        contentDescription = null,
                                        tint = buttonAccentColor,
                                        modifier = Modifier.size(48.dp)
                                    )
                                }
                            }
                        }

                        if (!minimalPlayerDesign) {
                            Spacer(modifier = Modifier.height(18.dp))

                            var volumeSliderPosition by remember { mutableStateOf<Float?>(null) }
                            val currentEffectiveVolume = volumeSliderPosition ?: (if (isMuted) 0f else playerVolume)
                            val volumeInteractionSource = remember { MutableInteractionSource() }
                            val isVolDragged by volumeInteractionSource.collectIsDraggedAsState()
                            val isVolPressed by volumeInteractionSource.collectIsPressedAsState()
                            val isVolActive = isVolDragged || isVolPressed

                            val volHeight by animateDpAsState(
                                targetValue = if (isVolActive) 12.dp else 6.dp,
                                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
                                label = "volHeight"
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    painter = painterResource(if (isMuted) R.drawable.volume_off else R.drawable.volume_mute),
                                    contentDescription = stringResource(R.string.volume_down),
                                    tint = adaptiveSecondary,
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clickable {
                                            volumeSliderPosition = null
                                            playerConnection.toggleMute()
                                        }
                                )
                                Spacer(modifier = Modifier.width(16.dp))

                                val volSliderState = com.cgens67.avidtune.ui.component.rememberSyncedSliderState(
                                    value = currentEffectiveVolume.coerceIn(0f, 1f),
                                    valueRange = 0f..1f,
                                )
                                Slider(
                                    state = volSliderState,
                                    onValueChange = { newValue ->
                                        volSliderState.value = newValue
                                        volumeSliderPosition = newValue
                                        playerConnection.setVolume(newValue)
                                    },
                                    onValueChangeFinished = {
                                        volumeSliderPosition = null
                                    },
                                    interactionSource = volumeInteractionSource,
                                    thumb = { Spacer(modifier = Modifier.size(0.dp)) },
                                    track = { sliderState ->
                                        PlayerSliderTrack(
                                            sliderState = sliderState,
                                            trackHeight = volHeight,
                                            colors = PlayerSliderColors.getSliderColors(
                                                activeColor = adaptivePrimary.copy(alpha = 0.8f),
                                                playerBackground = playerBackground,
                                                useDarkTheme = isSystemInDarkTheme()
                                            )
                                        )
                                    },
                                    modifier = Modifier.weight(1f).height(24.dp)
                                )
                                Spacer(modifier = Modifier.width(16.dp))
                                Icon(
                                    painter = painterResource(R.drawable.volume_up),
                                    contentDescription = stringResource(R.string.volume_up),
                                    tint = adaptiveSecondary,
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clickable {
                                            volumeSliderPosition = null
                                            playerConnection.setVolume(1f)
                                        }
                                )
                            }
                        }
                    }

                    val repeatMode by playerConnection.repeatMode.collectAsState()
                    PlayerV2BottomActionRow(
                        mediaMetadata = mediaMetadata,
                        playerState = playerState,
                        onPlayerStateChange = onPlayerStateChange,
                        showCommentsSheet = showCommentsSheet,
                        onOpenComments = onOpenComments,
                        repeatMode = repeatMode,
                        onToggleRepeat = { playerConnection.player.toggleRepeatMode() },
                        isListenTogetherGuest = isListenTogetherGuest,
                        lightInk = lightInk,
                        useChrome = useChrome,
                        immersiveArtwork = immersiveArtwork,
                        commentsTestTag = "player_v2_comments_button",
                        isLive = isLive,
                        modifier = Modifier.padding(vertical = if (minimalPlayerDesign) 12.dp else 16.dp),
                    )
                }
            }
        }
    }
    }
    }
    }
    }
    }
}
