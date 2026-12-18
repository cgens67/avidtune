package com.cgens67.avidtune.ui.player

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.cgens67.avidtune.R
import com.cgens67.avidtune.constants.PlayerBackgroundStyle
import com.cgens67.avidtune.local.isLocalMediaId
import com.cgens67.avidtune.local.localAlbumRoute
import com.cgens67.avidtune.models.MediaMetadata
import com.cgens67.avidtune.ui.component.BottomSheetState
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlin.math.roundToInt

@Composable
internal fun FadingMarqueeText(
    text: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    centered: Boolean = false,
    initialDelayMillis: Long = 2000L,
    gapWidth: Dp = 44.dp,
    velocity: Dp = 28.dp,
    fadeWidth: Dp = 20.dp,
) {
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()
    val textLayout = remember(text, style) {
        textMeasurer.measure(
            text = AnnotatedString(text),
            style = style,
            maxLines = 1,
            softWrap = false,
            constraints = Constraints(),
        )
    }

    BoxWithConstraints(
        modifier = modifier.clipToBounds(),
        contentAlignment = Alignment.CenterStart,
    ) {
        val textWidthPx = textLayout.size.width
        val containerWidthPx = constraints.maxWidth
        val isOverflowing = constraints.hasBoundedWidth && textWidthPx > containerWidthPx

        if (!isOverflowing) {
            Text(
                text = text,
                style = style,
                color = color,
                textAlign = if (centered) TextAlign.Center else TextAlign.Start,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Clip,
                modifier = if (centered) Modifier.fillMaxWidth() else Modifier,
            )
        } else {
            val gapPx = with(density) { gapWidth.toPx() }
            val velocityPxPerSec = with(density) { velocity.toPx() }.coerceAtLeast(1f)
            val fadeWidthPx = with(density) { fadeWidth.toPx() }
            val travelPx = textWidthPx + gapPx
            val offsetX = remember(text, travelPx) { Animatable(0f) }

            val showLeftFade by remember(offsetX) {
                derivedStateOf { offsetX.value < -1f }
            }
            val leftFadeAlpha by animateFloatAsState(
                targetValue = if (showLeftFade) 1f else 0f,
                animationSpec = tween(durationMillis = 220),
                label = "marqueeLeftFade",
            )

            LaunchedEffect(text, travelPx, velocityPxPerSec, initialDelayMillis) {
                offsetX.snapTo(0f)
                if (travelPx <= 0f) return@LaunchedEffect
                val durationMs = ((travelPx / velocityPxPerSec) * 1000f)
                    .roundToInt()
                    .coerceAtLeast(500)
                while (isActive) {
                    delay(initialDelayMillis)
                    offsetX.animateTo(
                        targetValue = -travelPx,
                        animationSpec = tween(
                            durationMillis = durationMs,
                            easing = LinearEasing,
                        ),
                    )
                    offsetX.snapTo(0f)
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        compositingStrategy = CompositingStrategy.Offscreen
                    }
                    .drawWithContent {
                        drawContent()
                        if (size.width <= 0f || size.height <= 0f) return@drawWithContent
                        val fadeRatio = (fadeWidthPx / size.width).coerceIn(0.01f, 0.4f)
                        val leftStopColor = Color.Black.copy(alpha = 1f - leftFadeAlpha)
                        drawRect(
                            brush = Brush.horizontalGradient(
                                0f to leftStopColor,
                                fadeRatio to Color.Black,
                                (1f - fadeRatio) to Color.Black,
                                1f to Color.Transparent,
                                startX = 0f,
                                endX = size.width,
                            ),
                            blendMode = BlendMode.DstIn,
                        )
                    },
            ) {
                Row(
                    modifier = Modifier
                        .wrapContentWidth(align = Alignment.Start, unbounded = true)
                        .offset { IntOffset(offsetX.value.roundToInt(), 0) },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = text,
                        style = style,
                        color = color,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Clip,
                    )
                    Spacer(modifier = Modifier.width(gapWidth))
                    Text(
                        text = text,
                        style = style,
                        color = color,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Clip,
                    )
                }
            }
        }
    }
}

@Composable
internal fun PlayingFromOriginCaption(
    originLabel: String,
    playerBackground: PlayerBackgroundStyle,
    isDarkTheme: Boolean,
    textAlign: TextAlign,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
) {
    val lightInk = playerBackground != PlayerBackgroundStyle.DEFAULT || isDarkTheme
    val textColor = if (lightInk) {
        Color.White.copy(alpha = 0.85f)
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    val textShadow = if (lightInk) {
        Shadow(
            color = Color.Black.copy(alpha = 0.45f),
            offset = Offset(0f, 1f),
            blurRadius = 4f
        )
    } else {
        Shadow.None
    }

    Text(
        text = "${stringResource(R.string.playing_from).trimEnd()} $originLabel",
        style = MaterialTheme.typography.labelSmall.copy(shadow = textShadow),
        fontWeight = FontWeight.Medium,
        color = textColor,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        textAlign = textAlign,
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(contentPadding)
    )
}

internal fun navigateFromOriginCaption(
    metadata: MediaMetadata?,
    queueTitle: String?,
    state: BottomSheetState,
    navController: NavController,
    onOpenQueue: () -> Unit,
) {
    val playingFromAlbum = queueTitle.isNullOrBlank() ||
        queueTitle.equals(metadata?.album?.title, ignoreCase = true)

    if (playingFromAlbum) {
        if (isLocalMediaId(metadata?.id)) {
            val localAlbumTitle = metadata?.album?.title?.takeIf { it.isNotBlank() }
            if (localAlbumTitle != null) {
                state.collapseSoft()
                navController.navigate(localAlbumRoute(localAlbumTitle))
                return
            }
        } else {
            val albumId = metadata?.album?.id?.takeIf { it.isNotBlank() }
            if (albumId != null) {
                state.collapseSoft()
                val dest = if (albumId.startsWith("MPSP")) {
                    "online_playlist/$albumId"
                } else {
                    "album/$albumId"
                }
                navController.navigate(dest)
                return
            }
        }
    }
    onOpenQueue()
}
