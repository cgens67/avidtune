package com.cgens67.avidtune.ui.component

import androidx.compose.animation.core.DecayAnimationSpec
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.rememberSplineBasedDecay
import androidx.compose.foundation.gestures.AnchoredDraggableState
import androidx.compose.foundation.gestures.DraggableAnchors
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.anchoredDraggable
import androidx.compose.foundation.gestures.animateTo
import androidx.compose.foundation.gestures.snapTo
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.offset
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SwipeToDismissBoxDefaults
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/**
 * Drop-in replacement for Material3's SwipeToDismissBox that avoids
 * `DraggableAnchorsNode`'s uninitialized-offset `IllegalStateException`
 * when used inside LazyColumn `animateItem()`, `ReorderableItem`, or `SharedTransitionLayout`.
 */
@Stable
class SafeSwipeToDismissBoxState(
    initialValue: SwipeToDismissBoxValue,
    density: Density,
    decayAnimationSpec: DecayAnimationSpec<Float>,
    confirmValueChange: (SwipeToDismissBoxValue) -> Boolean = { true },
    positionalThreshold: (totalDistance: Float) -> Float
) {
    internal val anchoredDraggableState: AnchoredDraggableState<SwipeToDismissBoxValue> =
        AnchoredDraggableState(
            initialValue = initialValue,
            positionalThreshold = positionalThreshold,
            velocityThreshold = { with(density) { 125.dp.toPx() } },
            snapAnimationSpec = SpringSpec(),
            decayAnimationSpec = decayAnimationSpec,
            confirmValueChange = confirmValueChange
        )

    val currentValue: SwipeToDismissBoxValue
        get() = anchoredDraggableState.currentValue

    val targetValue: SwipeToDismissBoxValue
        get() = anchoredDraggableState.targetValue

    val settledValue: SwipeToDismissBoxValue
        get() = anchoredDraggableState.settledValue

    val offset: Float
        get() = anchoredDraggableState.offset

    val dismissDirection: SwipeToDismissBoxValue
        get() {
            val rawOffset = anchoredDraggableState.offset
            return when {
                rawOffset.isNaN() || rawOffset == 0f -> SwipeToDismissBoxValue.Settled
                rawOffset > 0f -> SwipeToDismissBoxValue.StartToEnd
                else -> SwipeToDismissBoxValue.EndToStart
            }
        }

    suspend fun snapTo(targetValue: SwipeToDismissBoxValue) {
        anchoredDraggableState.snapTo(targetValue)
    }

    suspend fun reset() {
        anchoredDraggableState.animateTo(SwipeToDismissBoxValue.Settled)
    }

    suspend fun dismiss(direction: SwipeToDismissBoxValue) {
        anchoredDraggableState.animateTo(direction)
    }

    companion object {
        fun Saver(
            density: Density,
            decayAnimationSpec: DecayAnimationSpec<Float>,
            confirmValueChange: (SwipeToDismissBoxValue) -> Boolean,
            positionalThreshold: (totalDistance: Float) -> Float
        ): Saver<SafeSwipeToDismissBoxState, SwipeToDismissBoxValue> = Saver(
            save = { it.currentValue },
            restore = { savedValue ->
                SafeSwipeToDismissBoxState(
                    initialValue = savedValue,
                    density = density,
                    decayAnimationSpec = decayAnimationSpec,
                    confirmValueChange = confirmValueChange,
                    positionalThreshold = positionalThreshold
                )
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun rememberSafeSwipeToDismissBoxState(
    initialValue: SwipeToDismissBoxValue = SwipeToDismissBoxValue.Settled,
    confirmValueChange: (SwipeToDismissBoxValue) -> Boolean = { true },
    positionalThreshold: (totalDistance: Float) -> Float = SwipeToDismissBoxDefaults.positionalThreshold
): SafeSwipeToDismissBoxState {
    val density = LocalDensity.current
    val decayAnimationSpec = rememberSplineBasedDecay<Float>()
    return rememberSaveable(
        inputs = arrayOf(density, positionalThreshold),
        saver = SafeSwipeToDismissBoxState.Saver(
            density = density,
            decayAnimationSpec = decayAnimationSpec,
            confirmValueChange = confirmValueChange,
            positionalThreshold = positionalThreshold
        )
    ) {
        SafeSwipeToDismissBoxState(
            initialValue = initialValue,
            density = density,
            decayAnimationSpec = decayAnimationSpec,
            confirmValueChange = confirmValueChange,
            positionalThreshold = positionalThreshold
        )
    }
}

internal fun updateDismissAnchors(
    state: SafeSwipeToDismissBoxState,
    widthPx: Int,
    enableDismissFromStartToEnd: Boolean,
    enableDismissFromEndToStart: Boolean
) {
    if (widthPx <= 0) return
    val width = widthPx.toFloat()
    val newAnchors = DraggableAnchors {
        SwipeToDismissBoxValue.Settled at 0f
        if (enableDismissFromStartToEnd) {
            SwipeToDismissBoxValue.StartToEnd at width
        }
        if (enableDismissFromEndToStart) {
            SwipeToDismissBoxValue.EndToStart at -width
        }
    }
    val currentTarget = state.anchoredDraggableState.targetValue
    val newTarget = when {
        currentTarget == SwipeToDismissBoxValue.StartToEnd && enableDismissFromStartToEnd -> currentTarget
        currentTarget == SwipeToDismissBoxValue.EndToStart && enableDismissFromEndToStart -> currentTarget
        else -> SwipeToDismissBoxValue.Settled
    }
    state.anchoredDraggableState.updateAnchors(newAnchors, newTarget)
}

@Composable
fun SafeSwipeToDismissBox(
    state: SafeSwipeToDismissBoxState,
    backgroundContent: @Composable RowScope.() -> Unit,
    modifier: Modifier = Modifier,
    enableDismissFromStartToEnd: Boolean = true,
    enableDismissFromEndToStart: Boolean = true,
    gesturesEnabled: Boolean = true,
    content: @Composable RowScope.() -> Unit
) {
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    var measuredWidthPx by remember { mutableIntStateOf(0) }

    LaunchedEffect(state, measuredWidthPx, enableDismissFromStartToEnd, enableDismissFromEndToStart) {
        updateDismissAnchors(
            state = state,
            widthPx = measuredWidthPx,
            enableDismissFromStartToEnd = enableDismissFromStartToEnd,
            enableDismissFromEndToStart = enableDismissFromEndToStart
        )
    }

    Box(
        modifier = modifier.anchoredDraggable(
            state = state.anchoredDraggableState,
            orientation = Orientation.Horizontal,
            enabled = gesturesEnabled && (enableDismissFromStartToEnd || enableDismissFromEndToStart),
            reverseDirection = isRtl
        ),
        propagateMinConstraints = true
    ) {
        Row(
            modifier = Modifier.matchParentSize(),
            content = backgroundContent
        )
        Row(
            modifier = Modifier
                .onSizeChanged { layoutSize ->
                    if (layoutSize.width > 0 && layoutSize.width != measuredWidthPx) {
                        measuredWidthPx = layoutSize.width
                        updateDismissAnchors(
                            state = state,
                            widthPx = layoutSize.width,
                            enableDismissFromStartToEnd = enableDismissFromStartToEnd,
                            enableDismissFromEndToStart = enableDismissFromEndToStart
                        )
                    }
                }
                .offset {
                    val rawOffset = state.anchoredDraggableState.offset
                    IntOffset(
                        x = if (rawOffset.isNaN()) 0 else rawOffset.roundToInt(),
                        y = 0
                    )
                },
            content = content
        )
    }
}
