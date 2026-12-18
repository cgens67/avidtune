@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.cgens67.avidtune.ui.component

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cgens67.avidtune.R
import com.cgens67.avidtune.constants.DisableLiquidGlassKey
import com.cgens67.avidtune.rememberAppSystemBarsInsets
import com.cgens67.avidtune.ui.screens.Screens
import com.cgens67.avidtune.utils.rememberPreference
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberCanvasBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.colorControls
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.Shadow
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sign

val LocalFloatingToolbarBackdrop = staticCompositionLocalOf<LayerBackdrop?> { null }

private val GlassSpring: AnimationSpec<Float> = spring(
    dampingRatio = 0.65f,
    stiffness = 400f,
)

private val PILL_GROW_HEIGHT = 9.dp
private val PILL_LENS_HEIGHT = 12.dp
private val PILL_LENS_AMOUNT = 14.dp
private val BAR_BLUR_RADIUS = 8.dp
private val BAR_LENS_HEIGHT = 24.dp
private val BAR_LENS_AMOUNT = 24.dp

private val PILL_SHADOW = Shadow(
    radius = 12.dp,
    offset = DpOffset(0.dp, 2.dp),
    color = Color.Black.copy(alpha = 0.3f),
)

@Composable
fun FloatingNavigationToolbar(
    items: List<Screens>,
    pureBlack: Boolean,
    modifier: Modifier = Modifier,
    slimNav: Boolean = false,
    backdrop: LayerBackdrop? = null,
    onFabClick: (() -> Unit)? = null,
    fabIconRes: Int? = null,
    fabContentDescription: String = "",
    onShuffleClick: (() -> Unit)? = null,
    shuffleIconRes: Int? = null,
    shuffleContentDescription: String = "",
    onMusicRecognitionClick: (() -> Unit)? = null,
    musicRecognitionContentDescription: String = "",
    isSelected: (Screens) -> Boolean,
    onItemClick: (Screens, Boolean) -> Unit,
) {
    if (items.isEmpty()) return

    val disableLiquidGlass by rememberPreference(DisableLiquidGlassKey, defaultValue = false)
    val glassSupported = !disableLiquidGlass && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    val fallbackSurfaceColor = if (pureBlack) Color.Black else MaterialTheme.colorScheme.surface
    val fallbackBackdrop = rememberCanvasBackdrop {
        drawRect(fallbackSurfaceColor)
    }
    val localBackdrop = backdrop ?: LocalFloatingToolbarBackdrop.current
    val resolvedBackdrop: Backdrop = if (localBackdrop != null && !localBackdrop.graphicsLayer.isReleased) {
        localBackdrop
    } else {
        fallbackBackdrop
    }

    val hasOverflowAction = onShuffleClick != null && shuffleIconRes != null
    val hasFabAction = onFabClick != null && fabIconRes != null
    val hasSideAction = hasOverflowAction || hasFabAction

    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(rememberAppSystemBarsInsets().only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal))
            .padding(horizontal = 20.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (hasSideAction) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                LiquidBottomTabs(
                    items = items,
                    pureBlack = pureBlack,
                    slimNav = slimNav,
                    glassSupported = glassSupported,
                    backdrop = resolvedBackdrop,
                    isSelected = isSelected,
                    onItemClick = onItemClick,
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .widthIn(max = 348.dp),
                )

                if (hasOverflowAction) {
                    FloatingToolbarOverflowAction(
                        pureBlack = pureBlack,
                        glassSupported = glassSupported,
                        backdrop = resolvedBackdrop,
                        onShuffleClick = onShuffleClick,
                        shuffleIconRes = shuffleIconRes,
                        shuffleContentDescription = shuffleContentDescription,
                        onMusicRecognitionClick = onMusicRecognitionClick,
                        musicRecognitionContentDescription = musicRecognitionContentDescription,
                    )
                } else if (hasFabAction) {
                    FloatingToolbarFabAction(
                        pureBlack = pureBlack,
                        glassSupported = glassSupported,
                        backdrop = resolvedBackdrop,
                        onClick = onFabClick,
                        iconRes = fabIconRes,
                        contentDescription = fabContentDescription,
                    )
                }
            }
        } else {
            LiquidBottomTabs(
                items = items,
                pureBlack = pureBlack,
                slimNav = slimNav,
                glassSupported = glassSupported,
                backdrop = resolvedBackdrop,
                isSelected = isSelected,
                onItemClick = onItemClick,
                modifier = Modifier
                    .widthIn(max = if (items.size <= 2) 308.dp else 388.dp)
                    .fillMaxWidth(),
            )
        }
    }
}

@Composable
fun LiquidBottomTabs(
    items: List<Screens>,
    pureBlack: Boolean,
    slimNav: Boolean,
    backdrop: Backdrop,
    isSelected: (Screens) -> Boolean,
    onItemClick: (Screens, Boolean) -> Unit,
    modifier: Modifier = Modifier,
    glassSupported: Boolean? = null,
) {
    val disableLiquidGlass by rememberPreference(DisableLiquidGlassKey, defaultValue = false)
    val resolvedGlassSupported = glassSupported ?: (!disableLiquidGlass && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S)
    val isDark = pureBlack || MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val barHeight = if (slimNav) 56.dp else 64.dp
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val isRtl = layoutDirection == LayoutDirection.Rtl
    val coroutineScope = rememberCoroutineScope()

    val selectedTabIndex = items.indexOfFirst { isSelected(it) }
    val currentSelectedTabIndex by rememberUpdatedState(selectedTabIndex)
    val currentItems by rememberUpdatedState(items)
    val currentOnItemClick by rememberUpdatedState(onItemClick)

    val pill = remember { GlassPillMotion(coroutineScope, selectedTabIndex.coerceAtLeast(0)) }
    val barGlass = rememberLayerBackdrop()
    val tabRow = rememberLayerBackdrop()

    var rowSize by remember { mutableStateOf(IntSize.Zero) }
    var lastHapticTab by remember { mutableIntStateOf(selectedTabIndex) }
    var lastSelectedTabIndex by remember { mutableIntStateOf(selectedTabIndex) }

    val tabCount = items.size.coerceAtLeast(1)
    val tabWidthPx = if (rowSize.width > 0) rowSize.width.toFloat() / tabCount else 0f
    val tabStepPx = tabWidthPx
    pill.stepDp = tabStepPx / density.density
    val currentTabStepPx by rememberUpdatedState(tabStepPx)
    val currentIsRtl by rememberUpdatedState(isRtl)

    val contentPadding = PaddingValues(4.dp)
    val padLeftPx = with(density) { contentPadding.calculateLeftPadding(layoutDirection).toPx() }
    val padTopPx = with(density) { contentPadding.calculateTopPadding().toPx() }
    val padBottomPx = with(density) { contentPadding.calculateBottomPadding().toPx() }

    val rowHeightPx = rowSize.height.toFloat()
    val restSize = Size(tabWidthPx, rowHeightPx)
    val liftedHeightPx = rowHeightPx + padTopPx + padBottomPx + with(density) { PILL_GROW_HEIGHT.toPx() }
    val liftedSize = if (rowHeightPx > 0f) {
        Size(liftedHeightPx * tabWidthPx / rowHeightPx, liftedHeightPx)
    } else {
        restSize
    }

    val pillCenterInRow: (Float) -> Offset = { position ->
        val x = position * tabStepPx + tabWidthPx / 2f
        Offset(if (isRtl) rowSize.width - x else x, rowHeightPx / 2f)
    }
    val showPill = selectedTabIndex >= 0 && tabWidthPx > 0f

    LaunchedEffect(selectedTabIndex) {
        if (selectedTabIndex >= 0) {
            if (lastSelectedTabIndex < 0) {
                pill.snapTo(selectedTabIndex)
            } else {
                pill.animateTo(selectedTabIndex)
            }
        }
        lastSelectedTabIndex = selectedTabIndex
        lastHapticTab = selectedTabIndex
    }

    val barTintColor = when {
        pureBlack -> Color(0xFF0A0A0A).copy(alpha = 0.48f)
        isDark -> Color(0xFF121212).copy(alpha = 0.40f)
        else -> Color(0xFFFAFAFA).copy(alpha = 0.40f)
    }
    val indicatorFillColor = if (resolvedGlassSupported) {
        when {
            pureBlack -> Color.White.copy(alpha = 0.16f)
            isDark -> Color.White.copy(alpha = 0.14f)
            else -> Color.White.copy(alpha = 0.50f)
        }
    } else {
        when {
            pureBlack -> Color.White.copy(alpha = 0.16f)
            else -> MaterialTheme.colorScheme.secondaryContainer
        }
    }

    Box(modifier = modifier) {
        val barSurfaceModifier = if (resolvedGlassSupported) {
            Modifier.drawBackdrop(
                backdrop = backdrop,
                shape = { CircleShape },
                effects = {
                    colorControls(saturation = 1.5f)
                    blur(BAR_BLUR_RADIUS.toPx())
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        lens(
                            refractionHeight = BAR_LENS_HEIGHT.toPx(),
                            refractionAmount = BAR_LENS_AMOUNT.toPx(),
                            depthEffect = true,
                            chromaticAberration = true,
                        )
                    }
                },
                highlight = { Highlight.Default },
                shadow = { Shadow.Default },
                onDrawSurface = { drawRect(barTintColor) },
                exportedBackdrop = barGlass,
            )
        } else {
            Modifier
                .clip(CircleShape)
                .background(
                    color = if (pureBlack) Color(0xFF121212) else MaterialTheme.colorScheme.surfaceContainerHigh,
                    shape = CircleShape,
                )
                .border(
                    width = 0.75.dp,
                    color = if (pureBlack) Color.White.copy(alpha = 0.12f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f),
                    shape = CircleShape,
                )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(barHeight)
                .then(barSurfaceModifier)
                .padding(contentPadding),
        ) {
            if (showPill && (!resolvedGlassSupported || pill.isFlat)) {
                FlatSelectionPill(
                    color = indicatorFillColor,
                    modifier = Modifier
                        .matchParentSize()
                        .pillPlacement(
                            center = { pillCenterInRow(pill.position) },
                            size = { pill.liveSize(restSize, liftedSize) },
                        ),
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .onSizeChanged { rowSize = it }
                    .let { if (resolvedGlassSupported) it.layerBackdrop(tabRow) else it }
                    .pointerInput(Unit) {
                        var totalDrag = 0f
                        var dragStartIndex = currentSelectedTabIndex
                        var direction = 1f
                        var step = 0f
                        var holding = false
                        detectHorizontalDragGestures(
                            onDragStart = {
                                step = currentTabStepPx
                                holding = currentSelectedTabIndex >= 0 && step > 0f && currentItems.size > 1
                                if (!holding) return@detectHorizontalDragGestures
                                direction = if (currentIsRtl) -1f else 1f
                                totalDrag = 0f
                                dragStartIndex = currentSelectedTabIndex
                                pill.startDrag()
                                haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                            },
                            onDragCancel = {
                                if (holding) pill.release(currentSelectedTabIndex)
                                holding = false
                            },
                            onDragEnd = {
                                if (!holding) return@detectHorizontalDragGestures
                                holding = false
                                val lastIdx = currentItems.lastIndex.coerceAtLeast(0)
                                val absoluteIndexFloat = (dragStartIndex + totalDrag / step)
                                    .coerceIn(0f, lastIdx.toFloat())
                                val newIndex = absoluteIndexFloat.roundToInt().coerceIn(0, lastIdx)
                                pill.release(newIndex)
                                if (newIndex != currentSelectedTabIndex) {
                                    currentOnItemClick(currentItems[newIndex], false)
                                }
                            },
                            onHorizontalDrag = { change, delta ->
                                if (!holding) return@detectHorizontalDragGestures
                                change.consume()
                                val lastIdx = currentItems.lastIndex.coerceAtLeast(0)
                                totalDrag += delta * direction
                                val absoluteIndexFloat = (dragStartIndex + totalDrag / step)
                                    .coerceIn(0f, lastIdx.toFloat())
                                pill.dragTo(absoluteIndexFloat)

                                val approximateTab = absoluteIndexFloat.roundToInt()
                                if (approximateTab != lastHapticTab) {
                                    haptic.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
                                    lastHapticTab = approximateTab
                                }
                            },
                        )
                    },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                items.forEach { screen ->
                    val selected = isSelected(screen)
                    LiquidBottomTabItem(
                        screen = screen,
                        selected = selected,
                        showLabel = !slimNav,
                        pureBlack = pureBlack,
                        onClick = {
                            if (!selected) {
                                haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                            }
                            onItemClick(screen, selected)
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        if (resolvedGlassSupported && showPill && !pill.isFlat) {
            GlassSelectionPill(
                motion = pill,
                fillColor = indicatorFillColor,
                pageBackdrop = backdrop,
                barGlass = barGlass,
                tabRow = tabRow,
                modifier = Modifier
                    .matchParentSize()
                    .pillPlacement(
                        center = { pillCenterInRow(pill.position) + Offset(padLeftPx, padTopPx) },
                        size = { pill.liveSize(restSize, liftedSize) },
                    ),
            )
        }
    }
}

@Composable
private fun LiquidBottomTabItem(
    screen: Screens,
    selected: Boolean,
    showLabel: Boolean,
    pureBlack: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isDark = pureBlack || MaterialTheme.colorScheme.surface.luminance() < 0.5f

    val contentColor by animateColorAsState(
        targetValue = when {
            selected && (pureBlack || isDark) -> Color.White
            selected -> Color.Black
            pureBlack || isDark -> Color.White.copy(alpha = 0.68f)
            else -> Color.Black.copy(alpha = 0.65f)
        },
        animationSpec = tween(160),
        label = "liquidTabItemContentColor",
    )

    val iconScale by animateFloatAsState(
        targetValue = if (selected) 1.08f else 1f,
        animationSpec = GlassSpring,
        label = "glassTabScale",
    )

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .fillMaxHeight()
            .testTag("nav_tab_${screen.route}")
            .clip(CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Tab,
                onClick = onClick,
            )
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(
                painter = painterResource(if (selected) screen.iconIdActive else screen.iconIdInactive),
                contentDescription = stringResource(screen.titleId),
                tint = contentColor,
                modifier = Modifier
                    .size(24.dp)
                    .graphicsLayer {
                        scaleX = iconScale
                        scaleY = iconScale
                    },
            )

            if (showLabel) {
                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = stringResource(screen.titleId),
                    color = contentColor,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        lineHeight = 12.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    softWrap = false,
                )
            }
        }
    }
}

@Stable
private class GlassPillMotion(
    private val scope: CoroutineScope,
    initialIndex: Int,
) {
    var position by mutableFloatStateOf(initialIndex.toFloat())
        private set

    var liftX by mutableFloatStateOf(0f)
        private set

    var liftY by mutableFloatStateOf(0f)
        private set

    var material by mutableFloatStateOf(0f)
        private set

    var deviation by mutableFloatStateOf(0f)
        private set

    var glassPresence by mutableFloatStateOf(0f)
        private set

    var isFlat by mutableStateOf(true)
        private set

    var index: Int = initialIndex
        private set

    var stepDp: Float = 0f

    private var travelPos = initialIndex.toDouble()
    private var travelVel = 0.0
    private var travelTarget = travelPos
    private var travelFrom = travelPos
    private var travelActive = false

    private var lifted = false
    private var liftXPos = 0.0
    private var liftXVel = 0.0
    private var liftYPos = 0.0
    private var liftYVel = 0.0
    private var liftPos = 0.0
    private var liftVel = 0.0

    private var dragging = false
    private var dragTarget = 0.0
    private var dragFollow = 0.0

    private var travelSign = 0.0
    private var travelSignEased = 0.0
    private var handover = 1.0
    private var squash = 0.0
    private val squashModel = PillSquashModel()

    private var running = false

    fun animateTo(next: Int) {
        if (next == index) return
        index = next
        travelActive = true
        lifted = true
        travelFrom = travelPos
        travelTarget = next.toDouble()
        travelSign = signOfTravel(travelTarget - travelFrom)
        isFlat = false
        start()
    }

    fun snapTo(target: Int) {
        index = target
        travelPos = target.toDouble()
        travelTarget = travelPos
        travelFrom = travelPos
        travelVel = 0.0
        travelActive = false
        dragging = false
        lifted = false
        liftXPos = 0.0; liftXVel = 0.0
        liftYPos = 0.0; liftYVel = 0.0
        liftPos = 0.0; liftVel = 0.0
        handover = 1.0
        squash = 0.0
        squashModel.stop()
        travelSign = 0.0
        travelSignEased = 0.0
        publish()
        isFlat = true
    }

    fun startDrag() {
        dragging = true
        travelActive = false
        lifted = true
        travelSign = 0.0
        dragFollow = travelPos
        dragTarget = travelPos
        travelVel = 0.0
        isFlat = false
        start()
    }

    fun dragTo(position: Float) {
        if (dragging) dragTarget = position.toDouble()
    }

    fun release(next: Int) {
        if (!dragging) return
        val from = dragFollow
        dragging = false
        index = next
        travelActive = true
        travelPos = from
        travelVel = 0.0
        travelFrom = from
        travelTarget = next.toDouble()
        travelSign = signOfTravel(travelTarget - travelFrom)
        start()
    }

    private fun start() {
        if (running) return
        running = true
        scope.launch {
            var last = -1L
            try {
                while (true) {
                    val now = withFrameNanos { it }
                    val dt = if (last < 0) 0.0 else (now - last) / 1e9
                    last = now
                    if (!tick(dt, now / 1e9)) break
                }
            } finally {
                running = false
            }
        }
    }

    private fun tick(dt: Double, now: Double): Boolean {
        var travelSettled = true
        if (travelActive) {
            val r = springStep(travelPos, travelVel, travelTarget, dt, TRAVEL_STIFFNESS, TRAVEL_DAMPING)
            travelPos = r.first
            travelVel = r.second
            travelSettled = abs(travelPos - travelTarget) < 0.003 && abs(travelVel) < 0.05
            if (travelSettled) {
                travelPos = travelTarget
                travelVel = 0.0
            }
        }

        if (dragging) {
            dragFollow += (dragTarget - dragFollow) * (1 - exp(-dt / FOLLOW_TAU))
        }

        if (!dragging && (travelSettled || travelProgress() >= HANDOVER_START)) {
            lifted = false
        }
        val liftTarget = if (lifted) 1.0 else 0.0
        stepLift(liftXPos, liftXVel, liftTarget, dt, LIFT_STIFFNESS, LIFT_DAMPING_X).let {
            liftXPos = it.first; liftXVel = it.second
        }
        stepLift(liftYPos, liftYVel, liftTarget, dt, LIFT_STIFFNESS, LIFT_DAMPING_Y).let {
            liftYPos = it.first; liftYVel = it.second
        }
        stepLift(liftPos, liftVel, liftTarget, dt, MATERIAL_STIFFNESS, MATERIAL_DAMPING).let {
            liftPos = it.first; liftVel = it.second
        }
        val liftSettled = !lifted && liftXPos == 0.0 && liftYPos == 0.0 && liftPos == 0.0

        if (travelActive && travelSettled && liftSettled && !dragging) {
            travelActive = false
        }

        val frac = if (dragging) dragFollow else travelPos
        if (stepDp > 0f) {
            if (!squashModel.isTracking) squashModel.start()
            squash = squashModel.track(frac * stepDp, now, dt)
            if (travelSignEased == 0.0) {
                travelSignEased = travelSign
            } else if (travelSignEased != travelSign) {
                travelSignEased += (travelSign - travelSignEased) * (1 - exp(-dt / SIGN_TAU))
                if (abs(travelSign - travelSignEased) < 0.01) travelSignEased = travelSign
            }
            val key = travelSignEased
            if (key != 0.0) squash = squash * (1 - abs(key)) - key * abs(squash)
        }

        val handoverTarget = if (lifted) 0.0 else 1.0
        val tau = if (handoverTarget > handover) HANDOVER_TAU else GLASS_RETURN_TAU
        handover += (handoverTarget - handover) * (1 - exp(-dt / tau))
        if (abs(handoverTarget - handover) < 0.002) handover = handoverTarget

        val settled = !travelActive && !dragging && liftSettled &&
            abs(squash) < 0.0005 && handover >= 1.0
        if (settled) {
            squashModel.stop()
            squash = 0.0
            travelSign = 0.0
            travelSignEased = 0.0
        }
        publish()
        isFlat = settled
        return !settled
    }

    private fun publish() {
        position = (if (dragging) dragFollow else travelPos).toFloat()
        liftX = liftXPos.toFloat()
        liftY = liftYPos.toFloat()
        material = liftPos.coerceIn(0.0, 1.0).toFloat()
        deviation = squash.toFloat()
        glassPresence = (1 - handover).coerceIn(0.0, 1.0).toFloat()
    }

    private fun travelProgress(): Double {
        val span = abs(travelTarget - travelFrom)
        if (span < 1e-6) return 1.0
        return (1 - abs(travelTarget - travelPos) / span).coerceIn(0.0, 1.0)
    }

    private fun signOfTravel(span: Double): Double = if (abs(span) < 1e-6) 0.0 else sign(span)

    fun liveSize(rest: Size, lifted: Size): Size {
        val w = rest.width + (lifted.width - rest.width) * liftX
        val h = rest.height + (lifted.height - rest.height) * liftY
        return Size(w * (1 + deviation), h * (1 - deviation))
    }

    private companion object {
        const val TRAVEL_STIFFNESS = 280.0
        const val TRAVEL_DAMPING = 31.4

        const val LIFT_STIFFNESS = 250.0
        const val LIFT_DAMPING_X = 19.0
        const val LIFT_DAMPING_Y = 22.1

        const val MATERIAL_STIFFNESS = 1000.0
        const val MATERIAL_DAMPING = 63.3

        const val HANDOVER_START = 0.92
        const val HANDOVER_TAU = 0.09
        const val GLASS_RETURN_TAU = 0.05
        const val FOLLOW_TAU = 0.05
        const val SIGN_TAU = 0.25

        fun springStep(
            x: Double,
            vel: Double,
            target: Double,
            dt: Double,
            stiffness: Double,
            damping: Double,
        ): Pair<Double, Double> {
            var t = dt
            var px = x
            var pv = vel
            while (t > 0) {
                val step = if (t > 1 / 240.0) 1 / 240.0 else t
                val accel = -stiffness * (px - target) - damping * pv
                pv += accel * step
                px += pv * step
                t -= step
            }
            return px to pv
        }

        fun stepLift(
            x: Double,
            vel: Double,
            target: Double,
            dt: Double,
            stiffness: Double,
            damping: Double,
        ): Pair<Double, Double> {
            val r = springStep(x, vel, target, dt, stiffness, damping)
            return if (abs(r.first - target) < 0.0008 && abs(r.second) < 0.01) target to 0.0 else r
        }
    }
}

private class PillSquashModel {
    private val history = ArrayList<Pair<Double, Double>>()
    var isTracking = false
        private set
    private var value = 0.0

    fun start() {
        history.clear()
        value = 0.0
        isTracking = true
    }

    fun stop() {
        isTracking = false
        history.clear()
        value = 0.0
    }

    fun track(x: Double, now: Double, dt: Double): Double {
        if (!isTracking) return value
        history.add(x to now)
        val cutoff = now - SAMPLE_WINDOW
        history.removeAll { it.second < cutoff }
        val raw = (averageAcceleration() * SENSITIVITY).coerceIn(-MAX_DEFORMATION, MAX_DEFORMATION)
        val ease = (dt / RESPONSE_TIME).coerceIn(0.0, 1.0)
        value += (raw - value) * ease
        return value
    }

    private fun averageAcceleration(): Double {
        if (history.size < 3) return 0.0
        val velocities = ArrayList<Pair<Double, Double>>(history.size)
        for (i in 1 until history.size) {
            val dt = history[i].second - history[i - 1].second
            if (dt <= 0) continue
            velocities.add(
                (history[i].first - history[i - 1].first) / dt to
                    (history[i].second + history[i - 1].second) / 2,
            )
        }
        if (velocities.size < 2) return 0.0
        var total = 0.0
        var count = 0
        for (i in 1 until velocities.size) {
            val dt = velocities[i].second - velocities[i - 1].second
            if (dt <= 0) continue
            total += (velocities[i].first - velocities[i - 1].first) / dt
            count++
        }
        return if (count == 0) 0.0 else total / count
    }

    private companion object {
        const val SAMPLE_WINDOW = 0.3
        const val SENSITIVITY = 0.00007
        const val MAX_DEFORMATION = 0.12
        const val RESPONSE_TIME = 0.18
    }
}

private fun Modifier.pillPlacement(center: () -> Offset, size: () -> Size): Modifier =
    layout { measurable, constraints ->
        val s = size()
        val w = s.width.roundToInt().coerceAtLeast(1)
        val h = s.height.roundToInt().coerceAtLeast(1)
        val placeable = measurable.measure(Constraints.fixed(w, h))
        layout(constraints.minWidth, constraints.minHeight) {
            val c = center()
            placeable.place((c.x - w / 2f).roundToInt(), (c.y - h / 2f).roundToInt())
        }
    }

@Composable
private fun FlatSelectionPill(
    color: Color,
    modifier: Modifier,
) {
    val shape = remember { RoundedCornerShape(percent = 50) }
    Box(modifier.background(color, shape))
}

@Composable
private fun GlassSelectionPill(
    motion: GlassPillMotion,
    fillColor: Color,
    pageBackdrop: Backdrop,
    barGlass: LayerBackdrop,
    tabRow: LayerBackdrop,
    modifier: Modifier,
) {
    val shape = remember { RoundedCornerShape(percent = 50) }
    val backdrop = remember(pageBackdrop, barGlass, tabRow, fillColor) {
        SelectionPillBackdrop(pageBackdrop, barGlass, tabRow) {
            fillColor.copy(alpha = fillColor.alpha * (1f - motion.material))
        }
    }
    Box(
        modifier.drawBackdrop(
            backdrop = backdrop,
            shape = { shape },
            effects = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    lens(
                        refractionHeight = PILL_LENS_HEIGHT.toPx() * motion.glassPresence,
                        refractionAmount = PILL_LENS_AMOUNT.toPx() * motion.material,
                        chromaticAberration = true,
                    )
                }
            },
            highlight = {
                val alpha = motion.material * rimOf(motion.glassPresence)
                if (alpha > 0f) Highlight.Default.copy(alpha = alpha) else null
            },
            shadow = {
                val alpha = motion.material * rimOf(motion.glassPresence)
                if (alpha > 0f) PILL_SHADOW.copy(alpha = alpha) else null
            },
        ),
    )
}

private fun rimOf(presence: Float): Float = ((presence - 0.45f) / 0.55f).coerceIn(0f, 1f)

private class SelectionPillBackdrop(
    private val page: Backdrop,
    private val bar: Backdrop,
    private val tabs: Backdrop,
    private val fill: () -> Color,
) : Backdrop {

    override val isCoordinatesDependent: Boolean = true

    override fun DrawScope.drawBackdrop(
        density: Density,
        coordinates: LayoutCoordinates?,
        layerBlock: (GraphicsLayerScope.() -> Unit)?,
    ) {
        with(page) { drawBackdrop(density, coordinates, layerBlock) }
        with(bar) { drawBackdrop(density, coordinates, layerBlock) }
        val color = fill()
        if (color.alpha > 0f) {
            drawRect(
                color = color,
                topLeft = Offset(-size.width, -size.height),
                size = Size(size.width * 3, size.height * 3),
            )
        }
        with(tabs) { drawBackdrop(density, coordinates, layerBlock) }
    }
}

@Composable
private fun FloatingToolbarOverflowAction(
    pureBlack: Boolean,
    glassSupported: Boolean,
    backdrop: Backdrop,
    onShuffleClick: (() -> Unit)?,
    shuffleIconRes: Int?,
    shuffleContentDescription: String,
    onMusicRecognitionClick: (() -> Unit)?,
    musicRecognitionContentDescription: String,
) {
    var fabMenuExpanded by rememberSaveable { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val cornerRadius by animateDpAsState(
        targetValue = when {
            isPressed -> 16.dp
            fabMenuExpanded -> 20.dp
            else -> 28.dp
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "overflowFabCorner",
    )
    val pressScaleX by animateFloatAsState(
        targetValue = if (isPressed) 1.06f else 1f,
        animationSpec = spring(dampingRatio = 0.52f, stiffness = 280f),
        label = "overflowFabScaleX",
    )
    val pressScaleY by animateFloatAsState(
        targetValue = if (isPressed) 0.945f else 1f,
        animationSpec = spring(dampingRatio = 0.58f, stiffness = 320f),
        label = "overflowFabScaleY",
    )
    val iconRotation by animateFloatAsState(
        targetValue = if (fabMenuExpanded) 90f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "overflowIconRotation",
    )

    val fabShape = RoundedCornerShape(cornerRadius)
    val baseContainerColor = floatingToolbarFabContainerColor(pureBlack = pureBlack)
    val containerColor = if (glassSupported) baseContainerColor.copy(alpha = 0.58f) else baseContainerColor
    val contentColor = floatingToolbarFabContentColor(pureBlack = pureBlack)

    Box {
        val surfaceModifier = if (glassSupported) {
            Modifier.drawBackdrop(
                backdrop = backdrop,
                shape = { fabShape },
                effects = {
                    colorControls(saturation = 1.5f)
                    blur(BAR_BLUR_RADIUS.toPx())
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        lens(
                            refractionHeight = 16.dp.toPx(),
                            refractionAmount = 20.dp.toPx(),
                            depthEffect = true,
                            chromaticAberration = true,
                        )
                    }
                },
                highlight = { Highlight.Default },
                shadow = { Shadow.Default },
                onDrawSurface = { drawRect(containerColor) },
            )
        } else {
            Modifier
                .clip(fabShape)
                .background(containerColor, fabShape)
        }

        Box(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .size(56.dp)
                .testTag("nav_overflow_button")
                .graphicsLayer {
                    scaleX = pressScaleX
                    scaleY = pressScaleY
                }
                .then(surfaceModifier)
                .clip(fabShape)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    role = Role.Button,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                        fabMenuExpanded = !fabMenuExpanded
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(R.drawable.more_horiz),
                contentDescription =
                    shuffleContentDescription.ifEmpty {
                        stringResource(R.string.more)
                    },
                tint = contentColor,
                modifier = Modifier.graphicsLayer {
                    rotationZ = iconRotation
                },
            )
        }

        DropdownMenu(
            expanded = fabMenuExpanded,
            onDismissRequest = { fabMenuExpanded = false },
            shape = RoundedCornerShape(24.dp),
            containerColor = if (pureBlack) Color.Black else MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 6.dp,
        ) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.search)) },
                onClick = {
                    fabMenuExpanded = false
                    onMusicRecognitionClick?.invoke()
                },
                leadingIcon = {
                    Surface(
                        modifier = Modifier.size(40.dp),
                        shape = CircleShape,
                        color = floatingToolbarMenuIconContainerColor(pureBlack = pureBlack),
                        contentColor = floatingToolbarMenuIconContentColor(pureBlack = pureBlack),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                painter = painterResource(R.drawable.search),
                                contentDescription =
                                    musicRecognitionContentDescription.ifEmpty {
                                        stringResource(R.string.search)
                                    },
                            )
                        }
                    }
                },
                enabled = onMusicRecognitionClick != null,
                colors =
                    MenuDefaults.itemColors(
                        textColor = if (pureBlack) Color.White else MaterialTheme.colorScheme.onSurface,
                        leadingIconColor = if (pureBlack) Color.White.copy(alpha = 0.82f) else MaterialTheme.colorScheme.onSurfaceVariant,
                        disabledTextColor = if (pureBlack) Color.White.copy(alpha = 0.38f) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
                        disabledLeadingIconColor = if (pureBlack) Color.White.copy(alpha = 0.38f) else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f),
                    ),
            )

            if (onShuffleClick != null && shuffleIconRes != null) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.shuffle)) },
                    onClick = {
                        fabMenuExpanded = false
                        onShuffleClick()
                    },
                    leadingIcon = {
                        Surface(
                            modifier = Modifier.size(40.dp),
                            shape = CircleShape,
                            color = floatingToolbarMenuIconContainerColor(pureBlack = pureBlack),
                            contentColor = floatingToolbarMenuIconContentColor(pureBlack = pureBlack),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    painter = painterResource(shuffleIconRes),
                                    contentDescription =
                                        shuffleContentDescription.ifEmpty {
                                            stringResource(R.string.shuffle)
                                        },
                                )
                            }
                        }
                    },
                    colors =
                        MenuDefaults.itemColors(
                            textColor = if (pureBlack) Color.White else MaterialTheme.colorScheme.onSurface,
                            leadingIconColor = if (pureBlack) Color.White.copy(alpha = 0.82f) else MaterialTheme.colorScheme.onSurfaceVariant,
                        ),
                )
            }
        }
    }
}

@Composable
private fun FloatingToolbarFabAction(
    pureBlack: Boolean,
    glassSupported: Boolean,
    backdrop: Backdrop,
    onClick: (() -> Unit)?,
    iconRes: Int?,
    contentDescription: String,
) {
    if (onClick == null || iconRes == null) return

    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val cornerRadius by animateDpAsState(
        targetValue = if (isPressed) 16.dp else 28.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "fabActionCorner",
    )
    val pressScaleX by animateFloatAsState(
        targetValue = if (isPressed) 1.06f else 1f,
        animationSpec = spring(dampingRatio = 0.52f, stiffness = 280f),
        label = "fabActionScaleX",
    )
    val pressScaleY by animateFloatAsState(
        targetValue = if (isPressed) 0.945f else 1f,
        animationSpec = spring(dampingRatio = 0.58f, stiffness = 320f),
        label = "fabActionScaleY",
    )

    val fabShape = RoundedCornerShape(cornerRadius)
    val baseContainerColor = floatingToolbarFabContainerColor(pureBlack = pureBlack)
    val containerColor = if (glassSupported) baseContainerColor.copy(alpha = 0.58f) else baseContainerColor
    val contentColor = floatingToolbarFabContentColor(pureBlack = pureBlack)

    val backdropModifier = if (glassSupported) {
        Modifier.drawBackdrop(
            backdrop = backdrop,
            shape = { fabShape },
            effects = {
                colorControls(saturation = 1.5f)
                blur(BAR_BLUR_RADIUS.toPx())
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    lens(
                        refractionHeight = 16.dp.toPx(),
                        refractionAmount = 20.dp.toPx(),
                        depthEffect = true,
                        chromaticAberration = true,
                    )
                }
            },
            highlight = { Highlight.Default },
            shadow = { Shadow.Default },
            onDrawSurface = { drawRect(containerColor) },
        )
    } else {
        Modifier
    }

    FloatingActionButton(
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
            onClick()
        },
        interactionSource = interactionSource,
        shape = fabShape,
        containerColor = containerColor,
        contentColor = contentColor,
        elevation = FloatingActionButtonDefaults.elevation(
            defaultElevation = if (glassSupported) 0.dp else 3.dp,
            pressedElevation = if (glassSupported) 0.dp else 1.dp,
        ),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(56.dp)
            .testTag("nav_fab_button")
            .graphicsLayer {
                scaleX = pressScaleX
                scaleY = pressScaleY
            }
            .then(backdropModifier),
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription =
                contentDescription.ifEmpty {
                    stringResource(R.string.create_playlist)
                },
        )
    }
}

@Composable
private fun floatingToolbarFabContainerColor(pureBlack: Boolean): Color {
    return if (pureBlack) Color(0xFF1A1A1A) else MaterialTheme.colorScheme.tertiaryContainer
}

@Composable
private fun floatingToolbarFabContentColor(pureBlack: Boolean): Color {
    return if (pureBlack) Color.White else MaterialTheme.colorScheme.onTertiaryContainer
}

@Composable
private fun floatingToolbarMenuIconContainerColor(pureBlack: Boolean): Color {
    return if (pureBlack) Color.White.copy(alpha = 0.12f) else MaterialTheme.colorScheme.secondaryContainer
}

@Composable
private fun floatingToolbarMenuIconContentColor(pureBlack: Boolean): Color {
    return if (pureBlack) Color.White else MaterialTheme.colorScheme.onSecondaryContainer
}