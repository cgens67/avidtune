package com.cgens67.avidtune.ui.player

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.cgens67.avidtune.R
import com.cgens67.avidtune.ui.component.SafeSwipeToDismissBoxState
import kotlin.math.abs

@Composable
fun QueueSwipeRemoveBackground(
    dismissBoxState: SafeSwipeToDismissBoxState,
    thresholdFraction: Float = 0.42f,
    enableHapticFeedback: Boolean = true,
    isCustomBackground: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current

    val rawOffset = dismissBoxState.offset
    val offsetPx = if (rawOffset.isNaN()) 0f else rawOffset
    val absOffsetPx = abs(offsetPx)
    val isFromStart = offsetPx > 0f
    val isArmed = dismissBoxState.targetValue != SwipeToDismissBoxValue.Settled

    var wasArmed by remember { mutableStateOf(false) }
    LaunchedEffect(isArmed) {
        if (isArmed && !wasArmed && absOffsetPx > 1f && enableHapticFeedback) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
        wasArmed = isArmed
    }

    BoxWithConstraints(
        modifier = modifier.fillMaxSize()
    ) {
        val fullWidthPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val thresholdPx = (fullWidthPx * thresholdFraction).coerceAtLeast(1f)
        val dragProgress = (absOffsetPx / thresholdPx).coerceIn(0f, 1f)

        val horizontalInsetPx = with(density) { 8.dp.toPx() }
        val maxInnerWidthDp = with(density) { (fullWidthPx - horizontalInsetPx * 2f).coerceAtLeast(0f).toDp() }
        val revealedDp = with(density) { absOffsetPx.toDp() }.coerceIn(0.dp, maxInnerWidthDp)
        val pillWidthDp = (revealedDp - 4.dp).coerceAtLeast(0.dp)

        if (pillWidthDp > 1.dp) {
            val pillShape = remember { RoundedCornerShape(18.dp) }
            val containerColor by animateColorAsState(
                targetValue = when {
                    isArmed -> MaterialTheme.colorScheme.error
                    isCustomBackground -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.9f)
                    else -> MaterialTheme.colorScheme.errorContainer
                },
                animationSpec = tween(durationMillis = 180),
                label = "queueSwipeContainerColor",
            )
            val borderColor by animateColorAsState(
                targetValue = if (isArmed) Color.Transparent else MaterialTheme.colorScheme.error.copy(alpha = 0.45f),
                animationSpec = tween(durationMillis = 180),
                label = "queueSwipeBorderColor",
            )
            val contentColor by animateColorAsState(
                targetValue = if (isArmed) MaterialTheme.colorScheme.onError else MaterialTheme.colorScheme.onErrorContainer,
                animationSpec = tween(durationMillis = 180),
                label = "queueSwipeContentColor",
            )
            val ringColor by animateColorAsState(
                targetValue = if (isArmed) {
                    MaterialTheme.colorScheme.onError.copy(alpha = 0.9f)
                } else {
                    MaterialTheme.colorScheme.error
                },
                animationSpec = tween(durationMillis = 180),
                label = "queueSwipeRingColor",
            )
            val badgeScale by animateFloatAsState(
                targetValue = if (isArmed) 1.1f else (0.76f + 0.24f * dragProgress),
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium,
                ),
                label = "queueSwipeBadgeScale",
            )
            val showLabel = pillWidthDp >= 112.dp
            val labelAlpha by animateFloatAsState(
                targetValue = if (showLabel) 1f else 0f,
                animationSpec = tween(durationMillis = 150),
                label = "queueSwipeLabelAlpha",
            )
            val revealAlpha = ((absOffsetPx - with(density) { 8.dp.toPx() }) / with(density) { 24.dp.toPx() })
                .coerceIn(0f, 1f)

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .align(if (isFromStart) Alignment.CenterStart else Alignment.CenterEnd)
                        .fillMaxHeight()
                        .width(pillWidthDp)
                        .alpha(revealAlpha)
                        .clip(pillShape)
                        .background(containerColor)
                        .border(width = 1.dp, color = borderColor, shape = pillShape),
                    contentAlignment = if (isFromStart) Alignment.CenterStart else Alignment.CenterEnd,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        val iconBadge: @Composable () -> Unit = {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .scale(badgeScale),
                                contentAlignment = Alignment.Center,
                            ) {
                                val trackColor = contentColor.copy(alpha = 0.16f)
                                val badgeFill = if (isArmed) {
                                    MaterialTheme.colorScheme.onError.copy(alpha = 0.16f)
                                } else {
                                    Color.Transparent
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(CircleShape)
                                        .background(badgeFill)
                                )
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val strokeWidthPx = 2.dp.toPx()
                                    drawArc(
                                        color = trackColor,
                                        startAngle = 0f,
                                        sweepAngle = 360f,
                                        useCenter = false,
                                        style = Stroke(width = strokeWidthPx, cap = StrokeCap.Round),
                                    )
                                    drawArc(
                                        color = ringColor,
                                        startAngle = -90f,
                                        sweepAngle = 360f * dragProgress,
                                        useCenter = false,
                                        style = Stroke(width = strokeWidthPx, cap = StrokeCap.Round),
                                    )
                                }
                                Icon(
                                    painter = painterResource(R.drawable.delete),
                                    contentDescription = stringResource(R.string.together_remove),
                                    tint = contentColor,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }

                        val removeLabel: @Composable () -> Unit = {
                            if (labelAlpha > 0.01f) {
                                Text(
                                    text = stringResource(R.string.together_remove),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = contentColor,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.alpha(labelAlpha),
                                )
                            }
                        }

                        if (isFromStart) {
                            iconBadge()
                            removeLabel()
                        } else {
                            removeLabel()
                            iconBadge()
                        }
                    }
                }
            }
        }
    }
}
