package com.cgens67.avidtune.ui.component

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderColors
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SliderState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.cgens67.avidtune.R
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerSliderTrack(
    sliderState: SliderState,
    modifier: Modifier = Modifier,
    colors: SliderColors = SliderDefaults.colors(),
    trackHeight: Dp = 10.dp,
    sponsorSegments: List<Pair<Float, Float>> = emptyList(),
    sponsorColor: Color = Color(0xFF00E676).copy(alpha = 0.85f),
) {
    val inactiveTrackColor = colors.inactiveTrackColor
    val activeTrackColor = colors.activeTrackColor
    val inactiveTickColor = colors.inactiveTickColor
    val activeTickColor = colors.activeTickColor
    val valueRange = sliderState.trackRange
    Canvas(
        modifier
            .fillMaxWidth()
            .height(trackHeight)
    ) {
        drawTrack(
            stepsToTickFractions(sliderState.steps),
            0f,
            calcFraction(
                valueRange.start,
                valueRange.endInclusive,
                sliderState.value.coerceIn(valueRange.start, valueRange.endInclusive)
            ),
            inactiveTrackColor,
            activeTrackColor,
            inactiveTickColor,
            activeTickColor,
            trackHeight,
            sponsorSegments,
            sponsorColor
        )
    }
}

private fun DrawScope.drawTrack(
    tickFractions: FloatArray,
    activeRangeStart: Float,
    activeRangeEnd: Float,
    inactiveTrackColor: Color,
    activeTrackColor: Color,
    inactiveTickColor: Color,
    activeTickColor: Color,
    trackHeight: Dp = 2.dp,
    sponsorSegments: List<Pair<Float, Float>> = emptyList(),
    sponsorColor: Color = Color(0xFF00E676).copy(alpha = 0.85f),
) {
    val isRtl = layoutDirection == LayoutDirection.Rtl
    val sliderLeft = Offset(0f, center.y)
    val sliderRight = Offset(size.width, center.y)
    val sliderStart = if (isRtl) sliderRight else sliderLeft
    val sliderEnd = if (isRtl) sliderLeft else sliderRight
    val tickSize = 2.0.dp.toPx()
    val trackStrokeWidth = trackHeight.toPx()

    // 1. Inactive background track
    drawLine(
        inactiveTrackColor,
        sliderStart,
        sliderEnd,
        trackStrokeWidth,
        StrokeCap.Round
    )

    // 2. Sponsor segments on the track (underneath active track)
    if (sponsorSegments.isNotEmpty()) {
        for ((startFrac, endFrac) in sponsorSegments) {
            val clampedStart = startFrac.coerceIn(0f, 1f)
            val clampedEnd = endFrac.coerceIn(0f, 1f)
            if (clampedEnd >= clampedStart) {
                val segX1 = sliderStart.x + (sliderEnd.x - sliderStart.x) * clampedStart
                val segX2 = sliderStart.x + (sliderEnd.x - sliderStart.x) * clampedEnd
                val minSpan = trackStrokeWidth.coerceAtLeast(3.dp.toPx())
                val drawSegX2 = if (abs(segX2 - segX1) < minSpan) {
                    if (isRtl) segX1 - minSpan else segX1 + minSpan
                } else segX2

                drawLine(
                    color = sponsorColor,
                    start = Offset(segX1, center.y),
                    end = Offset(drawSegX2, center.y),
                    strokeWidth = trackStrokeWidth,
                    cap = StrokeCap.Round
                )
            }
        }
    }

    // 3. Active progress line (covers played portion so passed segments don't draw over the active bar)
    val sliderValueEnd = Offset(
        sliderStart.x + (sliderEnd.x - sliderStart.x) * activeRangeEnd,
        center.y
    )
    val sliderValueStart = Offset(
        sliderStart.x + (sliderEnd.x - sliderStart.x) * activeRangeStart,
        center.y
    )
    if (activeRangeEnd > activeRangeStart) {
        drawLine(
            activeTrackColor,
            sliderValueStart,
            sliderValueEnd,
            trackStrokeWidth,
            StrokeCap.Round
        )
    }

    for (tick in tickFractions) {
        val outsideFraction = tick > activeRangeEnd || tick < activeRangeStart
        drawCircle(
            color = if (outsideFraction) inactiveTickColor else activeTickColor,
            center = Offset(lerp(sliderStart, sliderEnd, tick).x, center.y),
            radius = tickSize / 2f
        )
    }
}

private fun stepsToTickFractions(steps: Int): FloatArray {
    return if (steps == 0) floatArrayOf() else FloatArray(steps + 2) { it.toFloat() / (steps + 1) }
}

private fun calcFraction(a: Float, b: Float, pos: Float) =
    (if (b - a == 0f) 0f else (pos - a) / (b - a)).coerceIn(0f, 1f)

@Composable
fun SponsorBlockOverlay(
    sponsorSegments: List<Pair<Float, Float>>,
    activeProgress: Float = 0f,
    trackHeight: Dp = 4.dp,
    thumbOffset: Dp = 10.dp,
    color: Color = Color(0xFF00E676).copy(alpha = 0.85f),
    modifier: Modifier = Modifier
) {
    if (sponsorSegments.isEmpty()) return
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(trackHeight)
            .padding(horizontal = thumbOffset)
    ) {
        val isRtl = layoutDirection == LayoutDirection.Rtl
        val sliderStart = if (isRtl) Offset(size.width, center.y) else Offset(0f, center.y)
        val sliderEnd = if (isRtl) Offset(0f, center.y) else Offset(size.width, center.y)
        val progressClamped = activeProgress.coerceIn(0f, 1f)

        for ((startFrac, endFrac) in sponsorSegments) {
            val clampedStart = startFrac.coerceIn(0f, 1f)
            val clampedEnd = endFrac.coerceIn(0f, 1f)
            val effectiveStart = maxOf(clampedStart, progressClamped)
            if (clampedEnd > effectiveStart) {
                val segX1 = sliderStart.x + (sliderEnd.x - sliderStart.x) * effectiveStart
                val segX2 = sliderStart.x + (sliderEnd.x - sliderStart.x) * clampedEnd
                val minSpan = trackHeight.toPx().coerceAtLeast(3.dp.toPx())
                val drawSegX2 = if (abs(segX2 - segX1) < minSpan) {
                    if (isRtl) segX1 - minSpan else segX1 + minSpan
                } else segX2

                drawLine(
                    color = color,
                    start = Offset(segX1, center.y),
                    end = Offset(drawSegX2, center.y),
                    strokeWidth = trackHeight.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DefaultExpressivePlayerSlider(
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    onValueChangeFinished: (() -> Unit)? = null,
    enabled: Boolean = true,
    colors: SliderColors = SliderDefaults.colors(),
    sponsorSegments: List<Pair<Float, Float>> = emptyList(),
    trackHeight: Dp = 16.dp,
    thumbHeight: Dp = 44.dp,
    thumbGap: Dp = 6.dp,
    insideCornerRadius: Dp = 2.dp,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
) {
    val safeEnd = valueRange.endInclusive.coerceAtLeast(valueRange.start)
    val safeRange = valueRange.start..safeEnd
    val clampedValue = value.coerceIn(safeRange.start, safeRange.endInclusive)

    val isDragged by interactionSource.collectIsDraggedAsState()
    val isPressed by interactionSource.collectIsPressedAsState()
    val isInteracting = enabled && (isDragged || isPressed)

    val animatedThumbWidth by animateDpAsState(
        targetValue = if (isInteracting) 2.dp else 4.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "defaultThumbWidth"
    )

    val activeColor = if (enabled) colors.activeTrackColor else colors.disabledActiveTrackColor
    val inactiveColor = if (enabled) colors.inactiveTrackColor else colors.disabledInactiveTrackColor
    val thumbColor = if (enabled) colors.thumbColor else colors.disabledThumbColor

    // Pick refined emerald tones tuned to whether the active track is dark ink (light UI) or light ink (dark UI)
    val isLightSurface = activeColor.luminance() < 0.5f
    val sponsorTintColor = if (isLightSurface) {
        Color(0xFF059669).copy(alpha = 0.22f)
    } else {
        Color(0xFF34D399).copy(alpha = 0.22f)
    }
    val sponsorStripeColor = if (isLightSurface) {
        Color(0xFF047857).copy(alpha = 0.52f)
    } else {
        Color(0xFF6EE7B7).copy(alpha = 0.48f)
    }
    val sponsorEdgeColor = if (isLightSurface) {
        Color(0xFF059669).copy(alpha = 0.90f)
    } else {
        Color(0xFF34D399).copy(alpha = 0.88f)
    }
    val playedStripeColor = if (isLightSurface) {
        Color(0xFF34D399).copy(alpha = 0.28f)
    } else {
        Color(0xFF059669).copy(alpha = 0.24f)
    }
    val playedEdgeColor = if (isLightSurface) {
        Color(0xFF34D399).copy(alpha = 0.58f)
    } else {
        Color(0xFF059669).copy(alpha = 0.50f)
    }

    val sliderState = rememberSyncedSliderState(
        value = clampedValue,
        valueRange = safeRange,
    )
    val activePath = remember { Path() }
    val inactivePath = remember { Path() }

    Slider(
        state = sliderState,
        onValueChange = { newValue ->
            sliderState.value = newValue
            onValueChange(newValue)
        },
        onValueChangeFinished = onValueChangeFinished,
        enabled = enabled,
        interactionSource = interactionSource,
        colors = colors,
        modifier = modifier,
        thumb = {
            Box(
                modifier = Modifier.size(width = animatedThumbWidth, height = thumbHeight),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(width = animatedThumbWidth, height = thumbHeight)
                        .background(thumbColor, CircleShape)
                )
            }
        },
        track = { currentSliderState ->
            val fraction = calcFraction(
                safeRange.start,
                safeRange.endInclusive,
                currentSliderState.value.coerceIn(safeRange.start, safeRange.endInclusive)
            )
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(trackHeight)
            ) {
                val isRtl = layoutDirection == LayoutDirection.Rtl
                val trackH = size.height
                val outerR = CornerRadius(trackH / 2f, trackH / 2f)
                val innerR = CornerRadius(insideCornerRadius.toPx().coerceAtMost(trackH / 2f), insideCornerRadius.toPx().coerceAtMost(trackH / 2f))
                val thumbHalfPx = animatedThumbWidth.toPx() / 2f
                val gapFromCenterPx = thumbHalfPx + thumbGap.toPx()

                val minThumbCenter = thumbHalfPx
                val maxThumbCenter = (size.width - thumbHalfPx).coerceAtLeast(minThumbCenter)
                val activeCenterX = if (isRtl) {
                    maxThumbCenter - (maxThumbCenter - minThumbCenter) * fraction
                } else {
                    minThumbCenter + (maxThumbCenter - minThumbCenter) * fraction
                }

                val stripeStrokePx = 1.6.dp.toPx()
                val stripeSpacingPx = 5.5.dp.toPx()
                val edgeStrokePx = 1.5.dp.toPx()
                val minSegmentSpanPx = 5.dp.toPx()

                fun DrawScope.drawSegmentHatch(
                    segLeft: Float,
                    segRight: Float,
                    fillColor: Color?,
                    stripeColor: Color,
                    edgeColor: Color,
                    drawStartEdge: Boolean = true,
                    drawEndEdge: Boolean = true,
                ) {
                    if (segRight <= segLeft) return
                    if (fillColor != null) {
                        drawRect(
                            color = fillColor,
                            topLeft = Offset(segLeft, 0f),
                            size = androidx.compose.ui.geometry.Size(segRight - segLeft, trackH)
                        )
                    }
                    clipRect(left = segLeft, top = 0f, right = segRight, bottom = trackH) {
                        // Slant forward in reading direction
                        val slant = trackH * 0.72f
                        var x = segLeft - slant - stripeSpacingPx
                        while (x < segRight + slant + stripeSpacingPx) {
                            val startX = if (isRtl) x + slant else x
                            val endX = if (isRtl) x else x + slant
                            drawLine(
                                color = stripeColor,
                                start = Offset(startX, trackH + 1f),
                                end = Offset(endX, -1f),
                                strokeWidth = stripeStrokePx,
                                cap = StrokeCap.Butt
                            )
                            x += stripeSpacingPx
                        }
                    }
                    // Crisp start & end hairline dividers framing true skip-zone boundaries
                    val leftEdgeX = (segLeft + edgeStrokePx / 2f).coerceIn(0f, size.width)
                    val rightEdgeX = (segRight - edgeStrokePx / 2f).coerceIn(0f, size.width)
                    if (drawStartEdge) {
                        drawLine(
                            color = edgeColor,
                            start = Offset(leftEdgeX, 0f),
                            end = Offset(leftEdgeX, trackH),
                            strokeWidth = edgeStrokePx,
                        )
                    }
                    if (drawEndEdge && segRight - segLeft > edgeStrokePx * 2.5f) {
                        drawLine(
                            color = edgeColor,
                            start = Offset(rightEdgeX, 0f),
                            end = Offset(rightEdgeX, trackH),
                            strokeWidth = edgeStrokePx,
                        )
                    }
                }

                // Compute unplayed & played pixel bounds with M3 Expressive thumb gap
                val activeLeft = if (isRtl) (activeCenterX + gapFromCenterPx) else 0f
                val activeRight = if (isRtl) size.width else (activeCenterX - gapFromCenterPx)
                val inactiveLeft = if (isRtl) 0f else (activeCenterX + gapFromCenterPx)
                val inactiveRight = if (isRtl) (activeCenterX - gapFromCenterPx) else size.width

                // Precompute normalized segment spans across the full track width
                val segBounds = sponsorSegments.mapNotNull { (startFrac, endFrac) ->
                    val s = startFrac.coerceIn(0f, 1f)
                    val e = endFrac.coerceIn(0f, 1f)
                    if (e < s) return@mapNotNull null
                    val rawA = if (isRtl) size.width * (1f - e) else size.width * s
                    val rawB = if (isRtl) size.width * (1f - s) else size.width * e
                    val segSpan = rawB - rawA
                    if (segSpan < minSegmentSpanPx) {
                        val mid = (rawA + rawB) / 2f
                        val half = minSegmentSpanPx / 2f
                        val cl = (mid - half).coerceAtLeast(0f)
                        val cr = (cl + minSegmentSpanPx).coerceAtMost(size.width)
                        cl to cr
                    } else {
                        rawA to rawB
                    }
                }

                // 1. Inactive (unplayed) capsule track with embedded SponsorBlock hatched zones
                if (inactiveRight - inactiveLeft > 1f) {
                    val hasActiveTrack = activeRight - activeLeft > 1f
                    val inLeftR = if (isRtl || !hasActiveTrack) outerR else innerR
                    val inRightR = if (!isRtl || !hasActiveTrack) outerR else innerR
                    inactivePath.reset()
                    inactivePath.addRoundRect(
                        RoundRect(
                            left = inactiveLeft,
                            top = 0f,
                            right = inactiveRight,
                            bottom = trackH,
                            topLeftCornerRadius = inLeftR,
                            bottomLeftCornerRadius = inLeftR,
                            topRightCornerRadius = inRightR,
                            bottomRightCornerRadius = inRightR,
                        )
                    )
                    clipPath(inactivePath) {
                        drawRect(
                            color = inactiveColor,
                            topLeft = Offset(inactiveLeft, 0f),
                            size = androidx.compose.ui.geometry.Size(inactiveRight - inactiveLeft, trackH)
                        )
                        for ((segL, segR) in segBounds) {
                            val cl = segL.coerceAtLeast(inactiveLeft)
                            val cr = segR.coerceAtMost(inactiveRight)
                            if (cr > cl) {
                                drawSegmentHatch(
                                    segLeft = cl,
                                    segRight = cr,
                                    fillColor = sponsorTintColor,
                                    stripeColor = sponsorStripeColor,
                                    edgeColor = sponsorEdgeColor,
                                    drawStartEdge = segL >= inactiveLeft - 0.5f,
                                    drawEndEdge = segR <= inactiveRight + 0.5f,
                                )
                            }
                        }
                    }

                    // M3 Expressive trailing stop indicator dot
                    val stopRadiusPx = 2.dp.toPx()
                    val stopInsetPx = 8.dp.toPx()
                    val stopCenterX = if (isRtl) stopInsetPx else size.width - stopInsetPx
                    val hasSpaceForStop = if (isRtl) {
                        inactiveRight > stopCenterX + stopRadiusPx * 2f
                    } else {
                        inactiveLeft < stopCenterX - stopRadiusPx * 2f
                    }
                    if (hasSpaceForStop) {
                        drawCircle(
                            color = activeColor,
                            radius = stopRadiusPx,
                            center = Offset(stopCenterX, center.y)
                        )
                    }
                }

                // 2. Active (played) capsule track with subtly recessed passed SponsorBlock markers
                if (activeRight - activeLeft > 1f) {
                    val hasInactiveTrack = inactiveRight - inactiveLeft > 1f
                    val actLeftR = if (!isRtl || !hasInactiveTrack) outerR else innerR
                    val actRightR = if (isRtl || !hasInactiveTrack) outerR else innerR
                    activePath.reset()
                    activePath.addRoundRect(
                        RoundRect(
                            left = activeLeft,
                            top = 0f,
                            right = activeRight,
                            bottom = trackH,
                            topLeftCornerRadius = actLeftR,
                            bottomLeftCornerRadius = actLeftR,
                            topRightCornerRadius = actRightR,
                            bottomRightCornerRadius = actRightR,
                        )
                    )
                    clipPath(activePath) {
                        drawRect(
                            color = activeColor,
                            topLeft = Offset(activeLeft, 0f),
                            size = androidx.compose.ui.geometry.Size(activeRight - activeLeft, trackH)
                        )
                        for ((segL, segR) in segBounds) {
                            val cl = segL.coerceAtLeast(activeLeft)
                            val cr = segR.coerceAtMost(activeRight)
                            if (cr > cl) {
                                drawSegmentHatch(
                                    segLeft = cl,
                                    segRight = cr,
                                    fillColor = null,
                                    stripeColor = playedStripeColor,
                                    edgeColor = playedEdgeColor,
                                    drawStartEdge = segL >= activeLeft - 0.5f,
                                    drawEndEdge = segR <= activeRight + 0.5f,
                                )
                            }
                        }
                    }
                }
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WavyPlayerSlider(
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    onValueChangeFinished: (() -> Unit)? = null,
    enabled: Boolean = true,
    isPlaying: Boolean = true,
    colors: SliderColors = SliderDefaults.colors(),
    sponsorSegments: List<Pair<Float, Float>> = emptyList(),
    sponsorColor: Color = Color(0xFF00E676).copy(alpha = 0.85f),
    trackThickness: Dp = 6.dp,
    wavelength: Dp = 38.dp,
    amplitude: Dp = 3.5.dp,
    thumbHeight: Dp = 22.dp,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
) {
    val safeEnd = valueRange.endInclusive.coerceAtLeast(valueRange.start)
    val safeRange = valueRange.start..safeEnd
    val clampedValue = value.coerceIn(safeRange.start, safeRange.endInclusive)

    var phaseRad by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(isPlaying) {
        if (!isPlaying) return@LaunchedEffect
        var lastNanos = 0L
        val twoPi = (2.0 * PI).toFloat()
        val angularVelocity = twoPi / 1.85f
        while (true) {
            withFrameNanos { frameNanos ->
                if (lastNanos != 0L) {
                    val dt = ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    phaseRad = (phaseRad + dt * angularVelocity) % twoPi
                }
                lastNanos = frameNanos
            }
        }
    }

    val animatedAmplitude by animateDpAsState(
        targetValue = if (isPlaying) amplitude else 0.dp,
        animationSpec = tween(durationMillis = 260),
        label = "wavyAmplitude"
    )

    val isDragged by interactionSource.collectIsDraggedAsState()
    val isPressed by interactionSource.collectIsPressedAsState()
    val isInteracting = enabled && (isDragged || isPressed)

    val thumbWidth by animateDpAsState(
        targetValue = if (isInteracting) 6.dp else 4.dp,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "wavyThumbWidth"
    )
    val currentThumbHeight by animateDpAsState(
        targetValue = if (isInteracting) thumbHeight + 4.dp else thumbHeight,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "wavyThumbHeight"
    )

    val activeColor = if (enabled) colors.activeTrackColor else colors.disabledActiveTrackColor
    val inactiveColor = if (enabled) colors.inactiveTrackColor else colors.disabledInactiveTrackColor
    val thumbColor = if (enabled) colors.thumbColor else colors.disabledThumbColor
    val wavePath = remember { Path() }

    val sliderState = rememberSyncedSliderState(
        value = clampedValue,
        valueRange = safeRange,
    )
    Slider(
        state = sliderState,
        onValueChange = { newValue ->
            sliderState.value = newValue
            onValueChange(newValue)
        },
        onValueChangeFinished = onValueChangeFinished,
        enabled = enabled,
        interactionSource = interactionSource,
        colors = colors,
        modifier = modifier,
        thumb = {
            Box(
                modifier = Modifier.size(width = thumbWidth, height = currentThumbHeight),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(width = thumbWidth, height = currentThumbHeight)
                        .background(thumbColor, CircleShape)
                )
            }
        },
        track = { sliderState ->
            val fraction = calcFraction(
                safeRange.start,
                safeRange.endInclusive,
                sliderState.value.coerceIn(safeRange.start, safeRange.endInclusive)
            )
            val trackCanvasHeight = maxOf(trackThickness + amplitude * 2.5f, 16.dp)
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(trackCanvasHeight)
            ) {
                val isRtl = layoutDirection == LayoutDirection.Rtl
                val strokePx = trackThickness.toPx()
                val halfStrokePx = strokePx / 2f
                val maxAmpPx = ((size.height - strokePx) / 2f).coerceAtLeast(0f)
                val ampPx = animatedAmplitude.toPx().coerceAtMost(maxAmpPx)
                val waveLenPx = wavelength.toPx().coerceAtLeast(8f)
                val thumbGapPx = (thumbWidth.toPx() / 2f + 4.dp.toPx())

                val trackMinX = halfStrokePx
                val trackMaxX = (size.width - halfStrokePx).coerceAtLeast(trackMinX)
                val spanWidth = (trackMaxX - trackMinX).coerceAtLeast(0f)
                val activeCenterX = if (isRtl) {
                    trackMaxX - spanWidth * fraction
                } else {
                    trackMinX + spanWidth * fraction
                }

                // 1. Inactive thick rounded bar (starts cleanly past thumb gap)
                val inactiveStartX = if (isRtl) trackMinX else (activeCenterX + thumbGapPx)
                val inactiveEndX = if (isRtl) (activeCenterX - thumbGapPx) else trackMaxX
                if (inactiveEndX > inactiveStartX) {
                    drawLine(
                        color = inactiveColor,
                        start = Offset(inactiveStartX, center.y),
                        end = Offset(inactiveEndX, center.y),
                        strokeWidth = strokePx,
                        cap = StrokeCap.Round
                    )
                }

                // 2. SponsorBlock segments on unplayed track
                if (sponsorSegments.isNotEmpty() && spanWidth > 0f) {
                    for ((startFrac, endFrac) in sponsorSegments) {
                        val clampedStart = startFrac.coerceIn(0f, 1f)
                        val clampedEnd = endFrac.coerceIn(0f, 1f)
                        val effectiveStart = maxOf(clampedStart, fraction)
                        if (clampedEnd > effectiveStart) {
                            val rawX1 = if (isRtl) trackMaxX - spanWidth * clampedEnd else trackMinX + spanWidth * effectiveStart
                            val rawX2 = if (isRtl) trackMaxX - spanWidth * effectiveStart else trackMinX + spanWidth * clampedEnd
                            val segStartX = rawX1.coerceIn(inactiveStartX, inactiveEndX)
                            val segEndX = rawX2.coerceIn(inactiveStartX, inactiveEndX)
                            if (segEndX > segStartX) {
                                drawLine(
                                    color = sponsorColor,
                                    start = Offset(segStartX, center.y),
                                    end = Offset(segEndX, center.y),
                                    strokeWidth = strokePx,
                                    cap = StrokeCap.Round
                                )
                            }
                        }
                    }
                }

                // 3. Thick rounded active wavy line (from track start to thumb gap)
                val activeStartX = if (isRtl) trackMaxX else trackMinX
                val activeStopX = if (isRtl) (activeCenterX + thumbGapPx) else (activeCenterX - thumbGapPx)
                val activeLen = if (isRtl) (activeStartX - activeStopX) else (activeStopX - activeStartX)

                if (activeLen > 0.5f) {
                    if (ampPx <= 0.35f) {
                        drawLine(
                            color = activeColor,
                            start = Offset(activeStartX, center.y),
                            end = Offset(activeStopX, center.y),
                            strokeWidth = strokePx,
                            cap = StrokeCap.Round
                        )
                    } else {
                        wavePath.reset()
                        val twoPi = (2.0 * PI).toFloat()
                        val stepPx = 2.dp.toPx().coerceIn(2f, 6f)
                        val taperPx = 8.dp.toPx().coerceAtLeast(1f)
                        var dist = 0f
                        val steps = (activeLen / stepPx).toInt().coerceAtLeast(1)

                        for (i in 0..steps) {
                            dist = if (i == steps) activeLen else (i * stepPx)
                            val x = if (isRtl) activeStartX - dist else activeStartX + dist
                            val headTaper = (dist / taperPx).coerceIn(0f, 1f)
                            val tailTaper = ((activeLen - dist) / taperPx).coerceIn(0f, 1f)
                            val envelope = minOf(headTaper, tailTaper)
                            val yOffset = sin(twoPi * dist / waveLenPx - phaseRad) * ampPx * envelope
                            val y = center.y + yOffset
                            if (i == 0) {
                                wavePath.moveTo(x, y)
                            } else {
                                wavePath.lineTo(x, y)
                            }
                        }

                        drawPath(
                            path = wavePath,
                            color = activeColor,
                            style = Stroke(
                                width = strokePx,
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        )
                    }
                }
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SlimPlayerSlider(
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    onValueChangeFinished: (() -> Unit)? = null,
    enabled: Boolean = true,
    colors: SliderColors = SliderDefaults.colors(),
    sponsorSegments: List<Pair<Float, Float>> = emptyList(),
    sponsorColor: Color = Color(0xFF00E676).copy(alpha = 0.85f),
    trackThickness: Dp = 3.5.dp,
    activeTrackThickness: Dp = 5.dp,
    thumbHeight: Dp = 18.dp,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
) {
    val safeEnd = valueRange.endInclusive.coerceAtLeast(valueRange.start)
    val safeRange = valueRange.start..safeEnd
    val clampedValue = value.coerceIn(safeRange.start, safeRange.endInclusive)

    val isDragged by interactionSource.collectIsDraggedAsState()
    val isPressed by interactionSource.collectIsPressedAsState()
    val isInteracting = enabled && (isDragged || isPressed)

    val animatedTrackThickness by animateDpAsState(
        targetValue = if (isInteracting) activeTrackThickness else trackThickness,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "slimTrackThickness"
    )
    val animatedThumbWidth by animateDpAsState(
        targetValue = if (isInteracting) 5.dp else 3.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "slimThumbWidth"
    )
    val animatedThumbHeight by animateDpAsState(
        targetValue = if (isInteracting) thumbHeight + 5.dp else thumbHeight,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "slimThumbHeight"
    )

    val activeColor = if (enabled) colors.activeTrackColor else colors.disabledActiveTrackColor
    val inactiveColor = if (enabled) colors.inactiveTrackColor else colors.disabledInactiveTrackColor
    val thumbColor = if (enabled) colors.thumbColor else colors.disabledThumbColor

    val slimSliderState = rememberSyncedSliderState(
        value = clampedValue,
        valueRange = safeRange,
    )
    Slider(
        state = slimSliderState,
        onValueChange = { newValue ->
            slimSliderState.value = newValue
            onValueChange(newValue)
        },
        onValueChangeFinished = onValueChangeFinished,
        enabled = enabled,
        interactionSource = interactionSource,
        colors = colors,
        modifier = modifier,
        thumb = {
            Box(
                modifier = Modifier.size(width = animatedThumbWidth, height = animatedThumbHeight),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(width = animatedThumbWidth, height = animatedThumbHeight)
                        .background(thumbColor, CircleShape)
                )
            }
        },
        track = { sliderState ->
            val fraction = calcFraction(
                safeRange.start,
                safeRange.endInclusive,
                sliderState.value.coerceIn(safeRange.start, safeRange.endInclusive)
            )
            val canvasHeight = maxOf(activeTrackThickness + 8.dp, 14.dp)
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(canvasHeight)
            ) {
                val isRtl = layoutDirection == LayoutDirection.Rtl
                val strokePx = animatedTrackThickness.toPx()
                val halfStrokePx = strokePx / 2f
                val thumbGapPx = animatedThumbWidth.toPx() / 2f + 4.dp.toPx()

                val trackMinX = halfStrokePx
                val trackMaxX = (size.width - halfStrokePx).coerceAtLeast(trackMinX)
                val spanWidth = (trackMaxX - trackMinX).coerceAtLeast(0f)
                val activeCenterX = if (isRtl) {
                    trackMaxX - spanWidth * fraction
                } else {
                    trackMinX + spanWidth * fraction
                }

                // 1. Inactive slim capsule track (cleanly separated from handle by M3 Expressive gap)
                val inactiveStartX = if (isRtl) trackMinX else (activeCenterX + thumbGapPx)
                val inactiveEndX = if (isRtl) (activeCenterX - thumbGapPx) else trackMaxX
                if (inactiveEndX > inactiveStartX) {
                    drawLine(
                        color = inactiveColor,
                        start = Offset(inactiveStartX, center.y),
                        end = Offset(inactiveEndX, center.y),
                        strokeWidth = strokePx,
                        cap = StrokeCap.Round
                    )
                }

                // 2. SponsorBlock segments on unplayed track
                if (sponsorSegments.isNotEmpty() && spanWidth > 0f && inactiveEndX > inactiveStartX) {
                    for ((startFrac, endFrac) in sponsorSegments) {
                        val clampedStart = startFrac.coerceIn(0f, 1f)
                        val clampedEnd = endFrac.coerceIn(0f, 1f)
                        val effectiveStart = maxOf(clampedStart, fraction)
                        if (clampedEnd > effectiveStart) {
                            val rawX1 = if (isRtl) trackMaxX - spanWidth * clampedEnd else trackMinX + spanWidth * effectiveStart
                            val rawX2 = if (isRtl) trackMaxX - spanWidth * effectiveStart else trackMinX + spanWidth * clampedEnd
                            val segStartX = rawX1.coerceIn(inactiveStartX, inactiveEndX)
                            val segEndX = rawX2.coerceIn(inactiveStartX, inactiveEndX)
                            if (segEndX > segStartX) {
                                drawLine(
                                    color = sponsorColor,
                                    start = Offset(segStartX, center.y),
                                    end = Offset(segEndX, center.y),
                                    strokeWidth = strokePx,
                                    cap = StrokeCap.Round
                                )
                            }
                        }
                    }
                }

                // 3. Active slim capsule track
                val activeStartX = if (isRtl) trackMaxX else trackMinX
                val activeStopX = if (isRtl) (activeCenterX + thumbGapPx) else (activeCenterX - thumbGapPx)
                val activeLen = if (isRtl) (activeStartX - activeStopX) else (activeStopX - activeStartX)
                if (activeLen > 0.5f) {
                    drawLine(
                        color = activeColor,
                        start = Offset(activeStartX, center.y),
                        end = Offset(activeStopX, center.y),
                        strokeWidth = strokePx,
                        cap = StrokeCap.Round
                    )
                }

                // 4. M3 Expressive trailing end-stop dot on inactive track
                val endDotOffset = if (isRtl) trackMinX else trackMaxX
                val hasSpaceForStopDot = if (isRtl) {
                    activeCenterX - thumbGapPx > endDotOffset + strokePx
                } else {
                    activeCenterX + thumbGapPx < endDotOffset - strokePx
                }
                if (hasSpaceForStopDot) {
                    drawCircle(
                        color = activeColor.copy(alpha = 0.7f),
                        radius = (strokePx * 0.42f).coerceIn(1.2.dp.toPx(), 2.dp.toPx()),
                        center = Offset(endDotOffset, center.y)
                    )
                }
            }
        }
    )
}

@Composable
fun LiveStatusBadge(
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    containerColor: Color = contentColor.copy(alpha = 0.12f),
    dotColor: Color = MaterialTheme.colorScheme.error,
    compact: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    val liveLabel = stringResource(R.string.live_badge)
    val jumpToLiveDescription = stringResource(R.string.jump_to_live)
    val indicatorColor = if (isPlaying) dotColor else contentColor.copy(alpha = 0.42f)
    val labelColor = if (isPlaying) contentColor else contentColor.copy(alpha = 0.72f)

    if (compact) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = modifier
                .testTag("live_status_badge")
                .semantics { contentDescription = liveLabel },
        ) {
            Box(
                modifier = Modifier
                    .size(5.dp)
                    .background(color = indicatorColor, shape = CircleShape)
            )
            Text(
                text = liveLabel,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = labelColor,
                maxLines = 1,
            )
        }
        return
    }

    val tagContent: @Composable () -> Unit = {
        Surface(
            shape = RoundedCornerShape(4.dp),
            color = containerColor,
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .background(color = indicatorColor, shape = CircleShape)
                )
                Text(
                    text = liveLabel,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = labelColor,
                    maxLines = 1,
                )
            }
        }
    }

    if (onClick != null) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = modifier
                .testTag("live_status_badge")
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onClick)
                .semantics {
                    role = Role.Button
                    contentDescription = jumpToLiveDescription
                },
        ) {
            tagContent()
        }
    } else {
        Box(
            contentAlignment = Alignment.Center,
            modifier = modifier
                .testTag("live_status_badge")
                .semantics { contentDescription = liveLabel },
        ) {
            tagContent()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun rememberSyncedSliderState(
    value: Float,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
): SliderState {
    val safeEnd = valueRange.endInclusive.coerceAtLeast(valueRange.start)
    val safeRange = valueRange.start..safeEnd
    val clamped = value.coerceIn(safeRange.start, safeRange.endInclusive)
    val state = remember(safeRange, steps) {
        SliderState(value = clamped, steps = steps, trackRange = safeRange)
    }
    LaunchedEffect(clamped, state) {
        if (!state.isDragging) {
            state.value = clamped
        }
    }
    return state
}
