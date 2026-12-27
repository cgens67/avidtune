@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package com.cgens67.avidtune.ui.component

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.C
import com.cgens67.avidtune.LocalPlayerConnection
import com.cgens67.avidtune.R
import com.cgens67.avidtune.playback.AbLoopState
import com.cgens67.avidtune.utils.makeTimeString
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.abs
import kotlin.math.roundToInt

private const val MIN_LOOP_GAP_MS = 500L

@Composable
fun formatAbLoopSummary(loopState: AbLoopState): String = when {
    loopState.isActive -> stringResource(
        R.string.ab_loop_active_range,
        makeTimeString(loopState.startMs ?: 0L),
        makeTimeString(loopState.endMs ?: 0L),
    )
    loopState.startMs != null -> stringResource(R.string.ab_loop_only_a, makeTimeString(loopState.startMs))
    loopState.endMs != null -> stringResource(R.string.ab_loop_only_b, makeTimeString(loopState.endMs))
    else -> stringResource(R.string.ab_loop_off)
}

@Composable
fun AbLoopSliderContainer(
    durationMs: Long,
    isLive: Boolean,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    horizontalPadding: Dp = 0.dp,
    trackInset: Dp = 10.dp,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    useInitialPassLongPress: Boolean = true,
    onLongPressMsState: ((Long) -> Unit)? = null,
    content: @Composable BoxScope.(onLongPressFraction: (Float) -> Unit) -> Unit,
) {
    val playerConnection = LocalPlayerConnection.current
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current

    val abLoopEnabled = playerConnection?.abLoopEnabled?.collectAsState()?.value ?: false
    val rawLoopState = playerConnection?.abLoopState?.collectAsState()?.value ?: AbLoopState()
    val currentMediaId = playerConnection?.mediaMetadata?.collectAsState()?.value?.id

    val activeLoop = remember(rawLoopState, currentMediaId, abLoopEnabled) {
        if (abLoopEnabled && (rawLoopState.mediaId == null || rawLoopState.mediaId == currentMediaId)) {
            rawLoopState
        } else {
            AbLoopState()
        }
    }

    val hasValidDuration = durationMs != C.TIME_UNSET && durationMs > 0L
    val canSetLoop = playerConnection != null && abLoopEnabled && !isLive && enabled && hasValidDuration
    var promptPositionMs by remember { mutableStateOf<Long?>(null) }

    val triggerPrompt: (Long) -> Unit = { posMs ->
        val clamped = posMs.coerceIn(0L, durationMs.coerceAtLeast(1L))
        if (onLongPressMsState != null) {
            onLongPressMsState(clamped)
        } else {
            promptPositionMs = clamped
        }
    }
    val currentTriggerPrompt by rememberUpdatedState(triggerPrompt)
    val currentCanSetLoop by rememberUpdatedState(canSetLoop)
    val currentDurationMs by rememberUpdatedState(durationMs)
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current

    Box(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (useInitialPassLongPress && canSetLoop) {
                    Modifier.pointerInput(horizontalPadding, trackInset, layoutDirection) {
                        val padPx = with(density) { (horizontalPadding + trackInset).toPx() }
                        val touchSlop = viewConfiguration.touchSlop
                        val longPressTimeout = viewConfiguration.longPressTimeoutMillis
                        val isRtl = layoutDirection == LayoutDirection.Rtl

                        awaitEachGesture {
                            val down = awaitFirstDown(
                                requireUnconsumed = false,
                                pass = PointerEventPass.Initial,
                            )
                            if (!currentCanSetLoop) return@awaitEachGesture
                            val dur = currentDurationMs
                            if (dur <= 0L) return@awaitEachGesture

                            val downPos = down.position
                            val usableW = (size.width - padPx * 2f).coerceAtLeast(1f)
                            val rawFrac = ((downPos.x - padPx) / usableW).coerceIn(0f, 1f)
                            val frac = if (isRtl) 1f - rawFrac else rawFrac

                            val cancelledBeforeTimeout = withTimeoutOrNull(longPressTimeout) {
                                while (true) {
                                    val event = awaitPointerEvent(PointerEventPass.Initial)
                                    val change = event.changes.firstOrNull { it.id == down.id } ?: return@withTimeoutOrNull true
                                    if (!change.pressed) return@withTimeoutOrNull true
                                    if ((change.position - downPos).getDistance() > touchSlop) {
                                        return@withTimeoutOrNull true
                                    }
                                }
                                @Suppress("UNREACHABLE_CODE")
                                false
                            } ?: false

                            if (!cancelledBeforeTimeout) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                currentTriggerPrompt((frac * dur).toLong())
                                // Consume events until release so the underlying slider does not seek.
                                while (true) {
                                    val event = awaitPointerEvent(PointerEventPass.Initial)
                                    event.changes.forEach { it.consume() }
                                    if (event.changes.none { it.pressed }) break
                                }
                            }
                        }
                    }
                } else {
                    Modifier
                }
            ),
        contentAlignment = Alignment.Center,
    ) {
        content { frac ->
            if (currentCanSetLoop && currentDurationMs > 0L) {
                currentTriggerPrompt((frac.coerceIn(0f, 1f) * currentDurationMs).toLong())
            }
        }

        if (abLoopEnabled && !isLive && hasValidDuration && activeLoop.hasAnyPoint) {
            AbLoopMarkersOverlay(
                loopState = activeLoop,
                durationMs = durationMs,
                horizontalPadding = horizontalPadding,
                trackInset = trackInset,
                accentColor = accentColor,
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.Center),
            )
        }
    }

    val heldPos = promptPositionMs
    if (heldPos != null && playerConnection != null && abLoopEnabled) {
        AbLoopHoldPromptDialog(
            targetPositionMs = heldPos,
            loopState = activeLoop,
            onSetA = {
                val other = activeLoop.endMs
                if (other != null && abs(other - heldPos) < MIN_LOOP_GAP_MS) {
                    Toast.makeText(context, R.string.ab_loop_too_close, Toast.LENGTH_SHORT).show()
                } else {
                    playerConnection.setAbLoopStart(heldPos)
                    Toast.makeText(
                        context,
                        context.getString(R.string.ab_loop_a_set_toast, makeTimeString(heldPos)),
                        Toast.LENGTH_SHORT,
                    ).show()
                }
                promptPositionMs = null
            },
            onSetB = {
                val other = activeLoop.startMs
                if (other != null && abs(other - heldPos) < MIN_LOOP_GAP_MS) {
                    Toast.makeText(context, R.string.ab_loop_too_close, Toast.LENGTH_SHORT).show()
                } else {
                    playerConnection.setAbLoopEnd(heldPos)
                    Toast.makeText(
                        context,
                        context.getString(R.string.ab_loop_b_set_toast, makeTimeString(heldPos)),
                        Toast.LENGTH_SHORT,
                    ).show()
                }
                promptPositionMs = null
            },
            onClear = {
                playerConnection.clearAbLoop()
                Toast.makeText(context, R.string.ab_loop_cleared_toast, Toast.LENGTH_SHORT).show()
                promptPositionMs = null
            },
            onDismiss = { promptPositionMs = null },
        )
    }
}

@Composable
private fun AbLoopMarkersOverlay(
    loopState: AbLoopState,
    durationMs: Long,
    horizontalPadding: Dp,
    trackInset: Dp,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    val safeDuration = durationMs.coerceAtLeast(1L).toFloat()
    val startFrac = loopState.startMs?.let { (it / safeDuration).coerceIn(0f, 1f) }
    val endFrac = loopState.endMs?.let { (it / safeDuration).coerceIn(0f, 1f) }
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val markerBg = MaterialTheme.colorScheme.primaryContainer
    val markerFg = MaterialTheme.colorScheme.onPrimaryContainer

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(44.dp)
            .padding(horizontal = horizontalPadding + trackInset),
    ) {
        val density = LocalDensity.current
        val trackWidthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
        val badgeWidthPx = with(density) { 16.dp.toPx() }
        val tickWidthPx = with(density) { 2.dp.toPx() }
        val bandHeightDp = 4.dp

        fun fracToX(frac: Float): Float =
            if (isRtl) trackWidthPx * (1f - frac) else trackWidthPx * frac

        if (startFrac != null && endFrac != null && endFrac > startFrac) {
            val x1 = fracToX(startFrac)
            val x2 = fracToX(endFrac)
            val leftPx = minOf(x1, x2)
            val widthPx = (abs(x2 - x1)).coerceAtLeast(2f)
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .offset { IntOffset(leftPx.roundToInt(), 0) }
                    .width(with(density) { widthPx.toDp() })
                    .height(bandHeightDp)
                    .background(accentColor.copy(alpha = 0.55f), CircleShape),
            )
        }

        if (startFrac != null) {
            val x = fracToX(startFrac)
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .offset { IntOffset((x - tickWidthPx / 2f).roundToInt(), 0) }
                    .size(width = 2.dp, height = 18.dp)
                    .background(markerBg, CircleShape),
            )
            Surface(
                shape = RoundedCornerShape(4.dp),
                color = markerBg,
                shadowElevation = 1.dp,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .offset {
                        val badgeX = (x - badgeWidthPx / 2f).coerceIn(0f, (trackWidthPx - badgeWidthPx).coerceAtLeast(0f))
                        IntOffset(badgeX.roundToInt(), 0)
                    },
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(width = 16.dp, height = 13.dp),
                ) {
                    Text(
                        text = "A",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 9.sp,
                            lineHeight = 9.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = markerFg,
                    )
                }
            }
        }

        if (endFrac != null) {
            val x = fracToX(endFrac)
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .offset { IntOffset((x - tickWidthPx / 2f).roundToInt(), 0) }
                    .size(width = 2.dp, height = 18.dp)
                    .background(markerBg, CircleShape),
            )
            Surface(
                shape = RoundedCornerShape(4.dp),
                color = markerBg,
                shadowElevation = 1.dp,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .offset {
                        val badgeX = (x - badgeWidthPx / 2f).coerceIn(0f, (trackWidthPx - badgeWidthPx).coerceAtLeast(0f))
                        IntOffset(badgeX.roundToInt(), 0)
                    },
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(width = 16.dp, height = 13.dp),
                ) {
                    Text(
                        text = "B",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 9.sp,
                            lineHeight = 9.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = markerFg,
                    )
                }
            }
        }
    }
}

@Composable
fun AbLoopHoldPromptDialog(
    targetPositionMs: Long,
    loopState: AbLoopState,
    onSetA: () -> Unit,
    onSetB: () -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit,
) {
    val formattedTarget = remember(targetPositionMs) { makeTimeString(targetPositionMs) }
    val pillShapes = ButtonDefaults.shapes(
        shape = CircleShape,
        pressedShape = RoundedCornerShape(14.dp),
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        icon = {
            Icon(
                painter = painterResource(if (loopState.isActive) R.drawable.repeat_on else R.drawable.repeat),
                contentDescription = null,
            )
        },
        title = { Text(stringResource(R.string.ab_loop_prompt_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = stringResource(R.string.ab_loop_prompt_desc, formattedTarget),
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = FontFamily.Monospace,
                        fontFeatureSettings = "tnum",
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.weight(1f),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.ab_loop_point_a),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = loopState.startMs?.let { makeTimeString(it) }
                                    ?: stringResource(R.string.ab_loop_not_set),
                                style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.weight(1f),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.ab_loop_point_b),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = loopState.endMs?.let { makeTimeString(it) }
                                    ?: stringResource(R.string.ab_loop_not_set),
                                style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onSetA,
                        shapes = pillShapes,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("ab_loop_dialog_set_a"),
                    ) {
                        Text(
                            text = stringResource(R.string.ab_loop_set_a_at, formattedTarget),
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    FilledTonalButton(
                        onClick = onSetB,
                        shapes = pillShapes,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("ab_loop_dialog_set_b"),
                    ) {
                        Text(
                            text = stringResource(R.string.ab_loop_set_b_at, formattedTarget),
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    if (loopState.hasAnyPoint) {
                        OutlinedButton(
                            onClick = onClear,
                            shapes = pillShapes,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("ab_loop_dialog_clear"),
                        ) {
                            Text(stringResource(R.string.ab_loop_clear))
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                shapes = pillShapes,
                modifier = Modifier.testTag("ab_loop_dialog_cancel"),
            ) {
                Text(stringResource(android.R.string.cancel))
            }
        },
    )
}

@Composable
fun AbLoopBottomSheet(onDismiss: () -> Unit) {
    val playerConnection = LocalPlayerConnection.current ?: return
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val rawLoopState by playerConnection.abLoopState.collectAsState()
    val currentMediaId = playerConnection.mediaMetadata.collectAsState().value?.id
    val activeLoop = remember(rawLoopState, currentMediaId) {
        if (rawLoopState.mediaId == null || rawLoopState.mediaId == currentMediaId) rawLoopState
        else AbLoopState()
    }

    var currentPosMs by remember { mutableLongStateOf(playerConnection.activePlayer.currentPosition.coerceAtLeast(0L)) }
    LaunchedEffect(playerConnection) {
        while (isActive) {
            currentPosMs = playerConnection.activePlayer.currentPosition.coerceAtLeast(0L)
            delay(250L)
        }
    }

    val pillShapes = ButtonDefaults.shapes(
        shape = CircleShape,
        pressedShape = RoundedCornerShape(14.dp),
    )

    val dismissWithAnimation: () -> Unit = {
        coroutineScope.launch { sheetState.hide() }.invokeOnCompletion { onDismiss() }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        dragHandle = { BottomSheetDefaults.DragHandle() },
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (activeLoop.isActive) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                    modifier = Modifier.size(44.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            painter = painterResource(if (activeLoop.isActive) R.drawable.repeat_on else R.drawable.repeat),
                            contentDescription = null,
                            tint = if (activeLoop.isActive) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.ab_loop),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = formatAbLoopSummary(activeLoop),
                        style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                        color = if (activeLoop.isActive) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.weight(1f),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = stringResource(R.string.ab_loop_point_a),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = activeLoop.startMs?.let { makeTimeString(it) }
                                    ?: stringResource(R.string.ab_loop_not_set),
                                style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Button(
                            onClick = {
                                val pos = playerConnection.activePlayer.currentPosition.coerceAtLeast(0L)
                                val other = activeLoop.endMs
                                if (other != null && abs(other - pos) < MIN_LOOP_GAP_MS) {
                                    Toast.makeText(context, R.string.ab_loop_too_close, Toast.LENGTH_SHORT).show()
                                } else {
                                    playerConnection.setAbLoopStart(pos)
                                }
                            },
                            shapes = pillShapes,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("ab_loop_sheet_set_a"),
                        ) {
                            Text(stringResource(R.string.ab_loop_set_a), fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.weight(1f),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = stringResource(R.string.ab_loop_point_b),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = activeLoop.endMs?.let { makeTimeString(it) }
                                    ?: stringResource(R.string.ab_loop_not_set),
                                style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        FilledTonalButton(
                            onClick = {
                                val pos = playerConnection.activePlayer.currentPosition.coerceAtLeast(0L)
                                val other = activeLoop.startMs
                                if (other != null && abs(other - pos) < MIN_LOOP_GAP_MS) {
                                    Toast.makeText(context, R.string.ab_loop_too_close, Toast.LENGTH_SHORT).show()
                                } else {
                                    playerConnection.setAbLoopEnd(pos)
                                }
                            },
                            shapes = pillShapes,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("ab_loop_sheet_set_b"),
                        ) {
                            Text(stringResource(R.string.ab_loop_set_b), fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            Text(
                text = "${makeTimeString(currentPosMs)}  ·  ${stringResource(R.string.ab_loop_hint_hold)}",
                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                if (activeLoop.hasAnyPoint) {
                    OutlinedButton(
                        onClick = {
                            playerConnection.clearAbLoop()
                        },
                        shapes = pillShapes,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("ab_loop_sheet_clear"),
                    ) {
                        Text(stringResource(R.string.ab_loop_clear))
                    }
                }
                TextButton(
                    onClick = dismissWithAnimation,
                    shapes = pillShapes,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                ) {
                    Text(stringResource(android.R.string.ok))
                }
            }
        }
    }
}
