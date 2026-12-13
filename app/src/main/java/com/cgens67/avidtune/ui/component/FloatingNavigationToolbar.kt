@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.cgens67.avidtune.ui.component

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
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
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import com.cgens67.avidtune.R
import com.cgens67.avidtune.ui.screens.Screens
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.backdrops.rememberCanvasBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.Shadow
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

val LocalFloatingToolbarBackdrop = staticCompositionLocalOf<LayerBackdrop?> { null }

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
            .navigationBarsPadding()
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
) {
    val isDark = pureBlack || MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val barHeight = if (slimNav) 58.dp else 66.dp
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val scope = rememberCoroutineScope()

    val selectedIndex = items.indexOfFirst { isSelected(it) }
    val hasSelection = selectedIndex >= 0
    val targetIndex = selectedIndex.coerceAtLeast(0)

    val containerTintColor = when {
        pureBlack -> Color(0xFF0A0A0A).copy(alpha = 0.62f)
        isDark -> MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.58f)
        else -> MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.68f)
    }

    val interactionSources = remember(items.size) { List(items.size) { MutableInteractionSource() } }
    val pressedStates = interactionSources.map { it.collectIsPressedAsState().value }
    val anyTabPressed = pressedStates.any { it }

    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(targetIndex.toFloat()) }
    var dragVelocityFraction by remember { mutableFloatStateOf(0f) }

    val indicatorIndexAnim = remember { Animatable(targetIndex.toFloat()) }
    val pressLiftAnim = remember { Animatable(0f) }
    val velocitySquashAnim = remember { Animatable(0f) }

    LaunchedEffect(targetIndex, isDragging) {
        if (!isDragging) {
            indicatorIndexAnim.animateTo(
                targetValue = targetIndex.toFloat(),
                animationSpec = spring(
                    dampingRatio = 0.62f,
                    stiffness = Spring.StiffnessMediumLow,
                ),
            )
        }
    }

    val activeLiftTarget = if (anyTabPressed || isDragging) 1f else 0f
    LaunchedEffect(activeLiftTarget) {
        pressLiftAnim.animateTo(
            targetValue = activeLiftTarget,
            animationSpec = spring(
                dampingRatio = 0.52f,
                stiffness = Spring.StiffnessMedium,
            ),
        )
    }

    val lastIndexRef = remember { mutableIntStateOf(targetIndex) }
    LaunchedEffect(targetIndex) {
        val delta = targetIndex - lastIndexRef.intValue
        if (delta != 0) {
            lastIndexRef.intValue = targetIndex
            velocitySquashAnim.snapTo(delta.coerceIn(-2, 2).toFloat())
            velocitySquashAnim.animateTo(
                targetValue = 0f,
                animationSpec = spring(
                    dampingRatio = 0.45f,
                    stiffness = Spring.StiffnessMediumLow,
                ),
            )
        }
    }

    val liftProgress = pressLiftAnim.value.coerceIn(0f, 1.35f)
    val squashFactor = (abs(velocitySquashAnim.value) * 0.08f + liftProgress * 0.045f).coerceIn(0f, 0.16f)

    // Capsule lift + subtle squash on press/drag
    val capsuleScaleX = 1f + squashFactor * 0.25f
    val capsuleScaleY = 1f - squashFactor * 0.18f

    val activePillTint by animateColorAsState(
        targetValue = when {
            pureBlack && liftProgress > 0.2f -> Color.White.copy(alpha = 0.24f)
            pureBlack -> Color.White.copy(alpha = 0.16f)
            liftProgress > 0.2f -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = if (isDark) 0.68f else 0.78f)
            else -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = if (isDark) 0.82f else 0.88f)
        },
        animationSpec = tween(160),
        label = "liquidTabPillTint",
    )

    val activePillBorderColor = if (pureBlack) {
        Color.White.copy(alpha = lerp(0.22f, 0.44f, liftProgress))
    } else {
        MaterialTheme.colorScheme.primary.copy(alpha = lerp(0.18f, 0.36f, liftProgress))
    }

    BoxWithConstraints(
        modifier = modifier
            .height(barHeight)
            .drawBackdrop(
                backdrop = backdrop,
                shape = { CircleShape },
                effects = {
                    vibrancy()
                    blur(10f.dp.toPx())
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        lens(
                            refractionHeight = 14f.dp.toPx(),
                            refractionAmount = 28f.dp.toPx(),
                            depthEffect = true,
                        )
                    }
                },
                highlight = { Highlight.Ambient },
                shadow = { Shadow.Default },
                layerBlock = {
                    scaleX = capsuleScaleX
                    scaleY = capsuleScaleY
                    translationY = with(density) { (-1.5f * liftProgress).dp.toPx() }
                },
                onDrawSurface = {
                    drawRect(containerTintColor)
                },
            ),
    ) {
        val innerPadding = 4.dp
        val innerWidthPx = with(density) { (maxWidth - innerPadding * 2).toPx().coerceAtLeast(1f) }
        val tabWidthPx = innerWidthPx / items.size

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .pointerInput(items, selectedIndex, tabWidthPx, isRtl) {
                    detectHorizontalDragGestures(
                        onDragStart = { offset ->
                            isDragging = true
                            val rawIndex = (offset.x / tabWidthPx).coerceIn(0f, (items.size - 1).toFloat())
                            dragFraction = if (isRtl) (items.size - 1) - rawIndex else rawIndex
                            scope.launch {
                                indicatorIndexAnim.snapTo(dragFraction)
                            }
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        },
                        onHorizontalDrag = { change, dragAmount ->
                            change.consume()
                            val deltaFraction = (dragAmount / tabWidthPx) * if (isRtl) -1f else 1f
                            dragFraction = (dragFraction + deltaFraction).coerceIn(0f, (items.size - 1).toFloat())
                            dragVelocityFraction = (deltaFraction * 6f).coerceIn(-1.5f, 1.5f)
                            scope.launch {
                                indicatorIndexAnim.snapTo(dragFraction)
                                velocitySquashAnim.snapTo(dragVelocityFraction)
                            }
                        },
                        onDragEnd = {
                            val snapped = dragFraction.roundToInt().coerceIn(0, items.lastIndex)
                            isDragging = false
                            dragVelocityFraction = 0f
                            scope.launch {
                                velocitySquashAnim.animateTo(
                                    targetValue = 0f,
                                    animationSpec = spring(
                                        dampingRatio = 0.45f,
                                        stiffness = Spring.StiffnessMediumLow,
                                    ),
                                )
                            }
                            val targetScreen = items[snapped]
                            onItemClick(targetScreen, snapped == selectedIndex)
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        },
                        onDragCancel = {
                            isDragging = false
                            dragVelocityFraction = 0f
                            scope.launch {
                                velocitySquashAnim.animateTo(0f)
                            }
                        },
                    )
                },
        ) {
            if (hasSelection && tabWidthPx > 0f) {
                val visualIndex = indicatorIndexAnim.value.coerceIn(0f, (items.size - 1).toFloat())
                val rtlAwareIndex = if (isRtl) (items.size - 1) - visualIndex else visualIndex
                val indicatorOffsetPx = (rtlAwareIndex * tabWidthPx)
                    .coerceIn(0f, (innerWidthPx - tabWidthPx).coerceAtLeast(0f))

                // Lift & squash on the liquid glass thumb pill
                val pillLiftScale = lerp(1f, 1.09f, liftProgress)
                val pillStretchX = pillLiftScale + squashFactor * 0.65f
                val pillSquashY = pillLiftScale - squashFactor * 0.50f

                Box(
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                x = indicatorOffsetPx.roundToInt(),
                                y = 0,
                            )
                        }
                        .width(with(density) { tabWidthPx.toDp() })
                        .fillMaxHeight()
                        .graphicsLayer {
                            scaleX = pillStretchX
                            scaleY = pillSquashY
                        }
                        .drawBackdrop(
                            backdrop = backdrop,
                            shape = { CircleShape },
                            effects = {
                                vibrancy()
                                blur(6f.dp.toPx())
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    lens(
                                        refractionHeight = lerp(6f, 12f, liftProgress).dp.toPx(),
                                        refractionAmount = lerp(12f, 24f, liftProgress).dp.toPx(),
                                        depthEffect = true,
                                        chromaticAberration = liftProgress > 0.15f,
                                    )
                                }
                            },
                            highlight = {
                                if (liftProgress > 0.15f) Highlight.Default else Highlight.Plain
                            },
                            onDrawSurface = {
                                drawRect(activePillTint)
                            },
                        )
                        .border(
                            width = 0.75.dp,
                            color = activePillBorderColor,
                            shape = CircleShape,
                        ),
                )
            }

            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                items.forEachIndexed { index, screen ->
                    val selected = isSelected(screen)
                    LiquidBottomTabItem(
                        screen = screen,
                        selected = selected,
                        showLabel = !slimNav,
                        pureBlack = pureBlack,
                        interactionSource = interactionSources[index],
                        isPressed = pressedStates[index],
                        onClick = { onItemClick(screen, selected) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun LiquidBottomTabItem(
    screen: Screens,
    selected: Boolean,
    showLabel: Boolean,
    pureBlack: Boolean,
    interactionSource: MutableInteractionSource,
    isPressed: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current

    val contentColor by animateColorAsState(
        targetValue = when {
            selected && pureBlack -> Color.White
            selected -> MaterialTheme.colorScheme.onSecondaryContainer
            isPressed && pureBlack -> Color.White.copy(alpha = 0.90f)
            isPressed -> MaterialTheme.colorScheme.onSurface
            pureBlack -> Color.White.copy(alpha = 0.72f)
            else -> MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = tween(180),
        label = "liquidTabItemContentColor",
    )

    // Individual tab squash & lift feedback on press
    val pressScaleX by animateFloatAsState(
        targetValue = if (isPressed) 1.04f else 1f,
        animationSpec = spring(
            dampingRatio = 0.48f,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "liquidTabPressScaleX",
    )
    val pressScaleY by animateFloatAsState(
        targetValue = if (isPressed) 0.90f else 1f,
        animationSpec = spring(
            dampingRatio = 0.48f,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "liquidTabPressScaleY",
    )

    val iconPopScale = remember { Animatable(if (selected) 1.05f else 1f) }
    val iconTilt = remember { Animatable(0f) }
    var wasSelected by remember { mutableStateOf(selected) }

    LaunchedEffect(selected) {
        if (selected && !wasSelected) {
            iconPopScale.animateTo(
                targetValue = 1.24f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessHigh,
                ),
            )
            iconPopScale.animateTo(
                targetValue = 1.05f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMedium,
                ),
            )
        } else if (!selected) {
            iconPopScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMedium,
                ),
            )
        }
        wasSelected = selected
    }

    LaunchedEffect(selected) {
        if (selected) {
            iconTilt.snapTo(-8f)
            iconTilt.animateTo(
                targetValue = 0f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMedium,
                ),
            )
        } else {
            iconTilt.animateTo(0f, tween(120))
        }
    }

    val labelScale by animateFloatAsState(
        targetValue = if (selected) 1.04f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "liquidTabLabelScale",
    )

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .fillMaxHeight()
            .testTag("nav_tab_${screen.route}")
            .graphicsLayer {
                scaleX = pressScaleX
                scaleY = pressScaleY
            }
            .clip(CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Tab,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                },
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
                        val s = iconPopScale.value
                        scaleX = s
                        scaleY = s
                        rotationZ = iconTilt.value
                    },
            )

            if (showLabel) {
                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = stringResource(screen.titleId),
                    color = contentColor,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 11.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    softWrap = false,
                    modifier = Modifier.graphicsLayer {
                        scaleX = labelScale
                        scaleY = labelScale
                    },
                )
            }
        }
    }
}

@Composable
private fun FloatingToolbarOverflowAction(
    pureBlack: Boolean,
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
        animationSpec = spring(
            dampingRatio = 0.48f,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "overflowFabScaleX",
    )
    val pressScaleY by animateFloatAsState(
        targetValue = if (isPressed) 0.90f else 1f,
        animationSpec = spring(
            dampingRatio = 0.48f,
            stiffness = Spring.StiffnessMedium,
        ),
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
    val containerColor = floatingToolbarFabContainerColor(pureBlack = pureBlack).copy(alpha = 0.85f)
    val contentColor = floatingToolbarFabContentColor(pureBlack = pureBlack)

    Box {
        Box(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .size(56.dp)
                .testTag("nav_overflow_button")
                .graphicsLayer {
                    scaleX = pressScaleX
                    scaleY = pressScaleY
                }
                .drawBackdrop(
                    backdrop = backdrop,
                    shape = { fabShape },
                    effects = {
                        vibrancy()
                        blur(8f.dp.toPx())
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            lens(12f.dp.toPx(), 20f.dp.toPx(), depthEffect = true)
                        }
                    },
                    highlight = { Highlight.Ambient },
                    shadow = { Shadow.Default },
                    onDrawSurface = { drawRect(containerColor) },
                )
                .clip(fabShape)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    role = Role.Button,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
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
        animationSpec = spring(
            dampingRatio = 0.48f,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "fabActionScaleX",
    )
    val pressScaleY by animateFloatAsState(
        targetValue = if (isPressed) 0.90f else 1f,
        animationSpec = spring(
            dampingRatio = 0.48f,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "fabActionScaleY",
    )

    val fabShape = RoundedCornerShape(cornerRadius)
    val containerColor = floatingToolbarFabContainerColor(pureBlack = pureBlack).copy(alpha = 0.85f)
    val contentColor = floatingToolbarFabContentColor(pureBlack = pureBlack)

    FloatingActionButton(
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        },
        interactionSource = interactionSource,
        shape = fabShape,
        containerColor = containerColor,
        contentColor = contentColor,
        elevation = FloatingActionButtonDefaults.elevation(
            defaultElevation = 0.dp,
            pressedElevation = 0.dp,
        ),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(56.dp)
            .testTag("nav_fab_button")
            .graphicsLayer {
                scaleX = pressScaleX
                scaleY = pressScaleY
            }
            .drawBackdrop(
                backdrop = backdrop,
                shape = { fabShape },
                effects = {
                    vibrancy()
                    blur(8f.dp.toPx())
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        lens(12f.dp.toPx(), 20f.dp.toPx(), depthEffect = true)
                    }
                },
                highlight = { Highlight.Ambient },
                shadow = { Shadow.Default },
                onDrawSurface = { drawRect(containerColor) },
            ),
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