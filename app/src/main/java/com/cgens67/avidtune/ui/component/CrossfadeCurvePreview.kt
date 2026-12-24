package com.cgens67.avidtune.ui.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cgens67.avidtune.R
import com.cgens67.avidtune.constants.CrossfadeCurve
import com.cgens67.avidtune.constants.CrossfadeCustomCurve
import java.util.Locale
import kotlin.math.hypot
import kotlin.math.roundToInt

/**
 * Live preview and interactive cubic-Bézier editor for a [CrossfadeCurve].
 *
 * When [curve] is [CrossfadeCurve.CUSTOM] and [onCustomCurveChange] is provided,
 * users can drag P1/P2 control points directly on the graph to shape outgoing
 * and incoming volume ramps independently or mirrored in time.
 */
@Composable
fun CrossfadeCurvePreview(
    curve: CrossfadeCurve,
    durationSeconds: Float,
    modifier: Modifier = Modifier,
    customCurve: CrossfadeCustomCurve = CrossfadeCustomCurve.DEFAULT,
    onCustomCurveChange: ((CrossfadeCustomCurve) -> Unit)? = null,
    onCustomizeClick: (() -> Unit)? = null,
) {
    val isEditable = curve == CrossfadeCurve.CUSTOM && onCustomCurveChange != null

    val outgoingColor = MaterialTheme.colorScheme.tertiary
    val incomingColor = MaterialTheme.colorScheme.primary
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val surfaceColor = MaterialTheme.colorScheme.surface

    val textMeasurer = rememberTextMeasurer()
    val labelStyle = MaterialTheme.typography.labelSmall.copy(color = labelColor, fontSize = 9.sp)
    val handleTextStyle = MaterialTheme.typography.labelSmall.copy(
        color = surfaceColor,
        fontSize = 8.sp,
        fontWeight = FontWeight.Bold,
    )
    val legendStyle = MaterialTheme.typography.labelSmall

    val outgoingLabel = stringResource(R.string.crossfade_curve_preview_outgoing)
    val incomingLabel = stringResource(R.string.crossfade_curve_preview_incoming)
    val curveName = when (curve) {
        CrossfadeCurve.EQUAL_POWER -> stringResource(R.string.crossfade_curve_entry_equal_power)
        CrossfadeCurve.EASE_OUT_QUAD -> stringResource(R.string.crossfade_curve_entry_ease_out_quad)
        CrossfadeCurve.EASE_OUT_CUBIC -> stringResource(R.string.crossfade_curve_entry_ease_out_cubic)
        CrossfadeCurve.SMOOTHSTEP -> stringResource(R.string.crossfade_curve_entry_smoothstep)
        CrossfadeCurve.CUSTOM -> stringResource(R.string.crossfade_curve_entry_custom)
    }

    var draftCurve by remember { mutableStateOf(customCurve) }
    var pendingCommitCurve by remember { mutableStateOf<CrossfadeCustomCurve?>(null) }
    var editingOutgoing by remember { mutableStateOf(true) }
    var mirrorLinked by remember { mutableStateOf(true) }
    var activeHandle by remember { mutableIntStateOf(-1) } // 0 = P1, 1 = P2

    // Avoid overwriting draftCurve with a stale pre-commit value from DataStore before persistence echoes back.
    LaunchedEffect(customCurve, activeHandle) {
        if (activeHandle != -1) return@LaunchedEffect
        val pending = pendingCommitCurve
        if (pending != null) {
            if (customCurve == pending) {
                pendingCommitCurve = null
            }
            return@LaunchedEffect
        }
        draftCurve = customCurve
    }

    DisposableEffect(Unit) {
        onDispose { activeHandle = -1 }
    }

    val latestDraft by rememberUpdatedState(draftCurve)
    val latestOnChange by rememberUpdatedState(onCustomCurveChange)
    val latestEditingOutgoing by rememberUpdatedState(editingOutgoing)
    val latestMirrorLinked by rememberUpdatedState(mirrorLinked)

    val displayedCurve = if (isEditable) draftCurve else customCurve

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
            .padding(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                LegendDot(outgoingColor)
                Spacer(Modifier.width(4.dp))
                Text(text = outgoingLabel, style = legendStyle, color = labelColor)
                Spacer(Modifier.width(12.dp))
                LegendDot(incomingColor)
                Spacer(Modifier.width(4.dp))
                Text(text = incomingLabel, style = legendStyle, color = labelColor)
            }
            if (!isEditable && onCustomizeClick != null) {
                TextButton(
                    onClick = onCustomizeClick,
                    modifier = Modifier.testTag("crossfade_customize_curve_button"),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.edit),
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.crossfade_curve_customize),
                        style = legendStyle,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            } else {
                Text(
                    text = curveName,
                    style = legendStyle,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }

        Spacer(Modifier.height(6.dp))

        val graphModifier = if (isEditable) {
            Modifier
                .fillMaxWidth()
                .height(184.dp)
                .testTag("crossfade_custom_curve_canvas")
                .pointerInput(Unit) {
                    val padLPx = 28.dp.toPx()
                    val padRPx = 12.dp.toPx()
                    val padTPx = 12.dp.toPx()
                    val padBPx = 20.dp.toPx()
                    val hitRadiusPx = 36.dp.toPx()

                    fun toNorm(pos: Offset): Pair<Float, Float> {
                        val gW = (size.width - padLPx - padRPx).coerceAtLeast(1f)
                        val gH = (size.height - padTPx - padBPx).coerceAtLeast(1f)
                        val nx = ((pos.x - padLPx) / gW).coerceIn(0f, 1f)
                        val ny = (1f - ((pos.y - padTPx) / gH)).coerceIn(0f, 1f)
                        return nx to ny
                    }

                    fun toScreen(nx: Float, ny: Float): Offset {
                        val gW = (size.width - padLPx - padRPx).coerceAtLeast(1f)
                        val gH = (size.height - padTPx - padBPx).coerceAtLeast(1f)
                        return Offset(
                            x = padLPx + nx.coerceIn(0f, 1f) * gW,
                            y = padTPx + (1f - ny.coerceIn(0f, 1f)) * gH,
                        )
                    }

                    fun computeUpdated(
                        base: CrossfadeCustomCurve,
                        editOut: Boolean,
                        mirror: Boolean,
                        handle: Int,
                        nx: Float,
                        ny: Float,
                    ): CrossfadeCustomCurve = if (editOut) {
                        val x1 = if (handle == 0) nx else base.outX1
                        val y1 = if (handle == 0) ny else base.outY1
                        val x2 = if (handle == 1) nx else base.outX2
                        val y2 = if (handle == 1) ny else base.outY2
                        if (mirror) base.withMirroredFromOutgoing(x1, y1, x2, y2)
                        else base.withOutgoing(x1, y1, x2, y2)
                    } else {
                        val x1 = if (handle == 0) nx else base.inX1
                        val y1 = if (handle == 0) ny else base.inY1
                        val x2 = if (handle == 1) nx else base.inX2
                        val y2 = if (handle == 1) ny else base.inY2
                        if (mirror) base.withMirroredFromIncoming(x1, y1, x2, y2)
                        else base.withIncoming(x1, y1, x2, y2)
                    }

                    awaitEachGesture {
                        val down = awaitFirstDown(
                            requireUnconsumed = false,
                            pass = PointerEventPass.Initial,
                        )
                        val editOut = latestEditingOutgoing
                        val mirror = latestMirrorLinked
                        // Keep a synchronous gesture-local curve so rapid events never read stale recomposition state.
                        var workingCurve = latestDraft
                        val p1 = if (editOut) {
                            toScreen(workingCurve.outX1, workingCurve.outY1)
                        } else {
                            toScreen(workingCurve.inX1, workingCurve.inY1)
                        }
                        val p2 = if (editOut) {
                            toScreen(workingCurve.outX2, workingCurve.outY2)
                        } else {
                            toScreen(workingCurve.inX2, workingCurve.inY2)
                        }
                        val d1 = hypot(down.position.x - p1.x, down.position.y - p1.y)
                        val d2 = hypot(down.position.x - p2.x, down.position.y - p2.y)
                        val picked = when {
                            d1 <= hitRadiusPx && d1 <= d2 -> 0
                            d2 <= hitRadiusPx -> 1
                            else -> -1
                        }
                        if (picked == -1) return@awaitEachGesture

                        // Preserve initial grab offset so tapping slightly off-center never snaps/twitches the handle.
                        val handlePos = if (picked == 0) p1 else p2
                        val grabOffset = handlePos - down.position
                        val pointerId = down.id
                        var didChange = false
                        activeHandle = picked
                        pendingCommitCurve = null
                        down.consume()
                        try {
                            while (true) {
                                val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                                if (event.type == PointerEventType.Release || event.changes.none { it.pressed }) {
                                    event.changes.firstOrNull { it.id == pointerId }?.let { up ->
                                        if (up.positionChanged()) {
                                            val (nx, ny) = toNorm(up.position + grabOffset)
                                            val updated = computeUpdated(workingCurve, editOut, mirror, picked, nx, ny)
                                            if (updated != workingCurve) {
                                                workingCurve = updated
                                                draftCurve = updated
                                                didChange = true
                                            }
                                        }
                                        up.consume()
                                    }
                                    break
                                }
                                val change = event.changes.firstOrNull { it.id == pointerId }
                                if (change == null || !change.pressed || change.changedToUpIgnoreConsumed()) {
                                    change?.consume()
                                    break
                                }
                                if (change.positionChanged()) {
                                    val (nx, ny) = toNorm(change.position + grabOffset)
                                    val updated = computeUpdated(workingCurve, editOut, mirror, picked, nx, ny)
                                    if (updated != workingCurve) {
                                        workingCurve = updated
                                        draftCurve = updated
                                        didChange = true
                                    }
                                }
                                change.consume()
                            }
                        } finally {
                            activeHandle = -1
                            if (didChange) {
                                pendingCommitCurve = workingCurve
                                latestOnChange?.invoke(workingCurve)
                            }
                        }
                    }
                }
        } else {
            Modifier
                .fillMaxWidth()
                .height(120.dp)
        }

        Canvas(modifier = graphModifier) {
            val padL = 28.dp.toPx()
            val padR = if (isEditable) 12.dp.toPx() else 4.dp.toPx()
            val padT = if (isEditable) 12.dp.toPx() else 6.dp.toPx()
            val padB = if (isEditable) 20.dp.toPx() else 16.dp.toPx()
            val gW = (size.width - padL - padR).coerceAtLeast(1f)
            val gH = (size.height - padT - padB).coerceAtLeast(1f)

            for (i in 0..4) {
                val y = padT + gH * i / 4f
                drawLine(
                    color = gridColor,
                    start = Offset(padL, y),
                    end = Offset(size.width - padR, y),
                    strokeWidth = 1f,
                )
                val pct = 100 - i * 25
                drawText(
                    textMeasurer = textMeasurer,
                    text = "$pct%",
                    style = labelStyle,
                    topLeft = Offset(0f, (y - 6.dp.toPx()).coerceAtLeast(0f)),
                )
            }

            for (i in 0..4) {
                val x = padL + gW * i / 4f
                val seconds = durationSeconds * i / 4f
                val label = when {
                    seconds <= 0f -> "0s"
                    seconds % 1f == 0f -> "${seconds.toInt()}s"
                    else -> String.format(Locale.US, "%.1fs", seconds)
                }
                val measured = textMeasurer.measure(label, labelStyle)
                val textX = (x - measured.size.width / 2f)
                    .coerceIn(0f, size.width - measured.size.width)
                drawText(
                    textLayoutResult = measured,
                    topLeft = Offset(textX, size.height - padB + 4.dp.toPx()),
                )
            }

            val outPath = Path()
            val inPath = Path()
            val steps = 64
            for (i in 0..steps) {
                val t = i / steps.toFloat()
                val x = padL + t * gW
                val outY = padT + (1f - curve.fadeOut(t, displayedCurve)) * gH
                val inY = padT + (1f - curve.fadeIn(t, displayedCurve)) * gH
                if (i == 0) {
                    outPath.moveTo(x, outY)
                    inPath.moveTo(x, inY)
                } else {
                    outPath.lineTo(x, outY)
                    inPath.lineTo(x, inY)
                }
            }

            val inactiveAlpha = if (isEditable) 0.45f else 1f
            drawPath(
                path = outPath,
                color = outgoingColor.copy(alpha = if (!isEditable || editingOutgoing) 1f else inactiveAlpha),
                style = Stroke(
                    width = if (isEditable && editingOutgoing) 3.dp.toPx() else 2.25.dp.toPx(),
                    cap = StrokeCap.Round,
                ),
            )
            drawPath(
                path = inPath,
                color = incomingColor.copy(alpha = if (!isEditable || !editingOutgoing) 1f else inactiveAlpha),
                style = Stroke(
                    width = if (isEditable && !editingOutgoing) 3.dp.toPx() else 2.25.dp.toPx(),
                    cap = StrokeCap.Round,
                ),
            )

            if (isEditable) {
                val activeColor = if (editingOutgoing) outgoingColor else incomingColor
                val dashEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
                val anchor0 = Offset(padL, padT + (if (editingOutgoing) 0f else gH))
                val anchor1 = Offset(padL + gW, padT + (if (editingOutgoing) gH else 0f))
                val p1 = if (editingOutgoing) {
                    Offset(padL + displayedCurve.outX1 * gW, padT + (1f - displayedCurve.outY1) * gH)
                } else {
                    Offset(padL + displayedCurve.inX1 * gW, padT + (1f - displayedCurve.inY1) * gH)
                }
                val p2 = if (editingOutgoing) {
                    Offset(padL + displayedCurve.outX2 * gW, padT + (1f - displayedCurve.outY2) * gH)
                } else {
                    Offset(padL + displayedCurve.inX2 * gW, padT + (1f - displayedCurve.inY2) * gH)
                }

                drawLine(
                    color = activeColor.copy(alpha = 0.55f),
                    start = anchor0,
                    end = p1,
                    strokeWidth = 1.5.dp.toPx(),
                    pathEffect = dashEffect,
                )
                drawLine(
                    color = activeColor.copy(alpha = 0.55f),
                    start = anchor1,
                    end = p2,
                    strokeWidth = 1.5.dp.toPx(),
                    pathEffect = dashEffect,
                )

                listOf(p1 to "1", p2 to "2").forEachIndexed { idx, (pt, num) ->
                    val isDragging = activeHandle == idx
                    if (isDragging) {
                        drawCircle(
                            color = activeColor.copy(alpha = 0.25f),
                            radius = 18.dp.toPx(),
                            center = pt,
                        )
                    }
                    drawCircle(
                        color = surfaceColor,
                        radius = 11.dp.toPx(),
                        center = pt,
                    )
                    drawCircle(
                        color = activeColor,
                        radius = 9.dp.toPx(),
                        center = pt,
                    )
                    val measured = textMeasurer.measure(num, handleTextStyle)
                    drawText(
                        textLayoutResult = measured,
                        topLeft = Offset(
                            pt.x - measured.size.width / 2f,
                            pt.y - measured.size.height / 2f,
                        ),
                    )
                }
            }
        }

        if (isEditable) {
            Spacer(Modifier.height(8.dp))

            val activeAccent = if (editingOutgoing) outgoingColor else incomingColor
            val px1 = ((if (editingOutgoing) displayedCurve.outX1 else displayedCurve.inX1) * 100f).roundToInt()
            val py1 = ((if (editingOutgoing) displayedCurve.outY1 else displayedCurve.inY1) * 100f).roundToInt()
            val px2 = ((if (editingOutgoing) displayedCurve.outX2 else displayedCurve.inX2) * 100f).roundToInt()
            val py2 = ((if (editingOutgoing) displayedCurve.outY2 else displayedCurve.inY2) * 100f).roundToInt()

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = editingOutgoing,
                    onClick = { editingOutgoing = true },
                    label = { Text(outgoingLabel, style = legendStyle) },
                    leadingIcon = { LegendDot(outgoingColor) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = outgoingColor.copy(alpha = 0.16f),
                    ),
                    modifier = Modifier.testTag("crossfade_edit_outgoing_chip"),
                )
                FilterChip(
                    selected = !editingOutgoing,
                    onClick = { editingOutgoing = false },
                    label = { Text(incomingLabel, style = legendStyle) },
                    leadingIcon = { LegendDot(incomingColor) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = incomingColor.copy(alpha = 0.16f),
                    ),
                    modifier = Modifier.testTag("crossfade_edit_incoming_chip"),
                )
                FilterChip(
                    selected = mirrorLinked,
                    onClick = { mirrorLinked = !mirrorLinked },
                    label = { Text(stringResource(R.string.crossfade_curve_mirror), style = legendStyle) },
                    leadingIcon = {
                        Icon(
                            painter = painterResource(R.drawable.link),
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                    },
                    modifier = Modifier.testTag("crossfade_mirror_chip"),
                )
                IconButton(
                    onClick = {
                        val reset = CrossfadeCustomCurve.DEFAULT
                        pendingCommitCurve = reset
                        draftCurve = reset
                        onCustomCurveChange?.invoke(reset)
                    },
                    modifier = Modifier.testTag("crossfade_reset_curve_button"),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.replay),
                        contentDescription = stringResource(R.string.reset),
                        tint = labelColor,
                    )
                }
            }

            Spacer(Modifier.height(4.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = stringResource(R.string.crossfade_curve_drag_hint),
                    style = labelStyle.copy(fontSize = 11.sp),
                    color = labelColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CoordinatePill(
                        label = "P1 ($px1%, $py1%)",
                        accentColor = activeAccent,
                        isActive = activeHandle == 0,
                    )
                    CoordinatePill(
                        label = "P2 ($px2%, $py2%)",
                        accentColor = activeAccent,
                        isActive = activeHandle == 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun CoordinatePill(
    label: String,
    accentColor: Color,
    isActive: Boolean,
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = accentColor.copy(alpha = if (isActive) 0.22f else 0.12f),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 11.sp,
                fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                fontFeatureSettings = "tnum",
            ),
            color = accentColor,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
        )
    }
}

@Composable
private fun LegendDot(color: Color) {
    Box(
        modifier = Modifier
            .size(8.dp)
            .clip(CircleShape)
            .background(color),
    )
}
