@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package com.cgens67.avidtune.ui.component

import android.text.format.DateFormat
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.cgens67.avidtune.R
import com.cgens67.avidtune.playback.SleepTimer
import com.cgens67.avidtune.rememberAppSystemBarsInsets
import com.cgens67.avidtune.utils.makeTimeString
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Date
import kotlin.math.roundToInt

private val SleepTimerPresets = listOf(15, 30, 45, 60, 90, 120)
private val SleepTimerSongOptions = listOf(1, 2, 3, 5)

@Composable
fun SleepTimerSheet(
    sleepTimer: SleepTimer,
    onDismiss: () -> Unit,
    currentSongRemainingMsProvider: () -> Long = { 0L },
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var selectedMinutes by remember { mutableFloatStateOf(30f) }
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var currentSongRemainingMs by remember {
        mutableLongStateOf(currentSongRemainingMsProvider().coerceAtLeast(0L))
    }

    val isTimerActive = sleepTimer.isActive
    val isSongMode = sleepTimer.songsRemaining > 0 || sleepTimer.pauseWhenSongEnd
    val fadeOutEnabled = sleepTimer.fadeOutEnabled
    val isFadingOut = sleepTimer.isFadingOut

    LaunchedEffect(isTimerActive, sleepTimer.triggerTime, sleepTimer.songsRemaining) {
        while (isActive) {
            nowMs = System.currentTimeMillis()
            if (isSongMode) {
                currentSongRemainingMs = currentSongRemainingMsProvider().coerceAtLeast(0L)
            }
            delay(if (isTimerActive) 250L else 15_000L)
        }
    }

    val dismissWithAnimation: (afterHide: () -> Unit) -> Unit = { afterHide ->
        scope.launch {
            sheetState.hide()
        }.invokeOnCompletion {
            afterHide()
            onDismiss()
        }
    }

    val timeFormatter = remember(context) { DateFormat.getTimeFormat(context) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        dragHandle = { BottomSheetDefaults.DragHandle() },
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 24.dp)
                .windowInsetsPadding(
                    rememberAppSystemBarsInsets().only(
                        WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal
                    )
                )
                .testTag("sleep_timer_sheet"),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(
                            if (isTimerActive) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.primaryContainer
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.bedtime),
                        contentDescription = null,
                        tint = if (isTimerActive) MaterialTheme.colorScheme.onPrimary
                        else MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(24.dp),
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = stringResource(R.string.sleep_timer),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = when {
                            isFadingOut -> stringResource(R.string.sleep_timer_fading_out)
                            isTimerActive -> stringResource(R.string.sleep_timer_active).trimEnd(':')
                            else -> stringResource(R.string.sleep_timer_subtitle)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isTimerActive) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                IconButton(
                    onClick = { dismissWithAnimation {} },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("sleep_timer_close_button"),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.close),
                        contentDescription = stringResource(R.string.close),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            val fastEffectsSpec = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
            val fastSpatialSpec = MaterialTheme.motionScheme.fastSpatialSpec<Float>()

            AnimatedContent(
                targetState = isTimerActive,
                transitionSpec = {
                    (fadeIn(fastEffectsSpec) +
                        scaleIn(fastSpatialSpec, initialScale = 0.96f)) togetherWith
                        (fadeOut(fastEffectsSpec) +
                            scaleOut(fastSpatialSpec, targetScale = 0.96f))
                },
                label = "sleepTimerModeTransition",
            ) { active ->
                if (active) {
                    ActiveSleepTimerContent(
                        sleepTimer = sleepTimer,
                        isSongMode = isSongMode,
                        nowMs = nowMs,
                        currentSongRemainingMs = currentSongRemainingMs,
                        fadeOutEnabled = fadeOutEnabled,
                        isFadingOut = isFadingOut,
                        formatClockTime = { millis -> timeFormatter.format(Date(millis)) },
                        onAddMinutes = { mins ->
                            haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                            sleepTimer.addMinutes(mins)
                        },
                        onAddSong = {
                            haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                            sleepTimer.addSongs(1)
                        },
                        onToggleFadeOut = { enabled ->
                            sleepTimer.setFadeOut(enabled)
                        },
                        onCancel = {
                            haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                            dismissWithAnimation { sleepTimer.clear() }
                        },
                        onDone = {
                            dismissWithAnimation {}
                        },
                    )
                } else {
                    IdleSleepTimerContent(
                        selectedMinutes = selectedMinutes,
                        onMinutesChange = { selectedMinutes = it },
                        fadeOutEnabled = fadeOutEnabled,
                        onToggleFadeOut = { sleepTimer.setFadeOut(it) },
                        formatClockTime = { millis -> timeFormatter.format(Date(millis)) },
                        nowMs = nowMs,
                        onSelectSongCount = { count ->
                            haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                            dismissWithAnimation { sleepTimer.pauseAfterSongs(count) }
                        },
                        onStartTimer = {
                            haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                            val mins = selectedMinutes.roundToInt().coerceIn(5, 180)
                            dismissWithAnimation { sleepTimer.start(mins) }
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun IdleSleepTimerContent(
    selectedMinutes: Float,
    onMinutesChange: (Float) -> Unit,
    fadeOutEnabled: Boolean,
    onToggleFadeOut: (Boolean) -> Unit,
    formatClockTime: (Long) -> String,
    nowMs: Long,
    onSelectSongCount: (Int) -> Unit,
    onStartTimer: () -> Unit,
) {
    val minutesInt = selectedMinutes.roundToInt().coerceIn(5, 180)
    val stopAtLabel = remember(minutesInt, nowMs / 60_000L) {
        formatClockTime(nowMs + minutesInt * 60_000L)
    }
    val pillShapes = ButtonDefaults.shapes(
        shape = CircleShape,
        pressedShape = RoundedCornerShape(14.dp),
    )

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Quick Presets
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = stringResource(R.string.sleep_timer_presets),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            SleepTimerPresets.chunked(3).forEach { rowPresets ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    rowPresets.forEach { preset ->
                        val isSelected = minutesInt == preset
                        val bg by animateColorAsState(
                            targetValue = if (isSelected) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceContainerHighest,
                            animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                            label = "sleepPresetBg",
                        )
                        val fg by animateColorAsState(
                            targetValue = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer
                            else MaterialTheme.colorScheme.onSurface,
                            animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                            label = "sleepPresetFg",
                        )
                        val corner by animateDpAsState(
                            targetValue = if (isSelected) 16.dp else 24.dp,
                            animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                            label = "sleepPresetCorner",
                        )
                        Surface(
                            onClick = { onMinutesChange(preset.toFloat()) },
                            shape = RoundedCornerShape(corner),
                            color = bg,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("sleep_timer_preset_$preset"),
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp),
                            ) {
                                Text(
                                    text = formatPresetLabel(preset),
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontFeatureSettings = "tnum"
                                    ),
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = fg,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Custom Duration Card
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    FilledTonalIconButton(
                        onClick = { onMinutesChange((minutesInt - 5).coerceAtLeast(5).toFloat()) },
                        enabled = minutesInt > 5,
                        shapes = IconButtonDefaults.shapes(),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("sleep_timer_minus_5"),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.remove),
                            contentDescription = stringResource(R.string.sleep_timer_decrease_5_min),
                            modifier = Modifier.size(20.dp),
                        )
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = formatDurationLabel(minutesInt),
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontFeatureSettings = "tnum"
                            ),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.schedule),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.size(13.dp),
                                )
                                Text(
                                    text = stringResource(R.string.sleep_timer_stops_at, stopAtLabel),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    maxLines = 1,
                                )
                            }
                        }
                    }

                    FilledTonalIconButton(
                        onClick = { onMinutesChange((minutesInt + 5).coerceAtMost(180).toFloat()) },
                        enabled = minutesInt < 180,
                        shapes = IconButtonDefaults.shapes(),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("sleep_timer_plus_5"),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.add),
                            contentDescription = stringResource(R.string.sleep_timer_increase_5_min),
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                Slider(
                    value = selectedMinutes,
                    onValueChange = { onMinutesChange((it / 5f).roundToInt() * 5f) },
                    valueRange = 5f..180f,
                    steps = (180 - 5) / 5 - 1,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sleep_timer_slider"),
                )
            }
        }

        // Stop after songs
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = stringResource(R.string.sleep_timer_stop_after_songs),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SleepTimerSongOptions.forEachIndexed { index, count ->
                    val shapes = when (index) {
                        0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                        SleepTimerSongOptions.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                        else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                    }
                    ToggleButton(
                        checked = false,
                        onCheckedChange = { onSelectSongCount(count) },
                        shapes = shapes,
                        colors = ToggleButtonDefaults.colors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                        ),
                        modifier = Modifier
                            .weight(if (index == 0) 1.65f else 1f)
                            .heightIn(min = 48.dp)
                            .semantics { role = Role.Button }
                            .testTag("sleep_timer_songs_$count"),
                    ) {
                        Text(
                            text = if (count == 1) {
                                stringResource(R.string.end_of_song)
                            } else {
                                count.toString()
                            },
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFeatureSettings = "tnum"
                            ),
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        // Gentle fade out switch card
        FadeOutToggleCard(
            checked = fadeOutEnabled,
            onCheckedChange = onToggleFadeOut,
        )

        // Start button
        Button(
            onClick = onStartTimer,
            shapes = pillShapes,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .testTag("sleep_timer_start_button"),
        ) {
            Icon(
                painter = painterResource(R.drawable.bedtime),
                contentDescription = null,
                modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.start_timer),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
private fun ActiveSleepTimerContent(
    sleepTimer: SleepTimer,
    isSongMode: Boolean,
    nowMs: Long,
    currentSongRemainingMs: Long,
    fadeOutEnabled: Boolean,
    isFadingOut: Boolean,
    formatClockTime: (Long) -> String,
    onAddMinutes: (Int) -> Unit,
    onAddSong: () -> Unit,
    onToggleFadeOut: (Boolean) -> Unit,
    onCancel: () -> Unit,
    onDone: () -> Unit,
) {
    val remainingMs = if (isSongMode) {
        currentSongRemainingMs
    } else {
        (sleepTimer.triggerTime - nowMs).coerceAtLeast(0L)
    }
    val totalMs = sleepTimer.totalDurationMs.coerceAtLeast(1L)
    val rawProgress = if (isSongMode) {
        1f
    } else {
        (remainingMs.toFloat() / totalMs.toFloat()).coerceIn(0f, 1f)
    }
    val animatedProgress by animateFloatAsState(
        targetValue = rawProgress,
        animationSpec = MaterialTheme.motionScheme.slowEffectsSpec(),
        label = "sleepTimerRingProgress",
    )
    val pillShapes = ButtonDefaults.shapes(
        shape = CircleShape,
        pressedShape = RoundedCornerShape(14.dp),
    )

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Countdown hero card
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 24.dp, horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (isSongMode) {
                    val count = sleepTimer.songsRemaining.coerceAtLeast(1)
                    Box(
                        modifier = Modifier
                            .size(88.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.music_note),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(38.dp),
                        )
                    }
                    Text(
                        text = if (count == 1) {
                            stringResource(R.string.end_of_song)
                        } else {
                            pluralStringResource(R.plurals.sleep_timer_songs_remaining, count, count)
                        },
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    if (currentSongRemainingMs > 0L) {
                        Text(
                            text = makeTimeString(currentSongRemainingMs),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFeatureSettings = "tnum"
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(176.dp),
                    ) {
                        CircularProgressIndicator(
                            progress = { animatedProgress },
                            modifier = Modifier.size(176.dp),
                            color = if (isFadingOut) MaterialTheme.colorScheme.tertiary
                            else MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                            strokeWidth = 10.dp,
                            strokeCap = StrokeCap.Round,
                        )
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = makeTimeString(remainingMs),
                                style = MaterialTheme.typography.headlineLarge.copy(
                                    fontFeatureSettings = "tnum"
                                ),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = stringResource(
                                    R.string.sleep_timer_stops_at,
                                    formatClockTime(sleepTimer.triggerTime),
                                ),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFeatureSettings = "tnum"
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }

        // Quick extend actions
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (isSongMode) {
                FilledTonalButton(
                    onClick = onAddSong,
                    shapes = pillShapes,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("sleep_timer_add_song_button"),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.add),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.sleep_timer_add_song),
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            } else {
                FilledTonalButton(
                    onClick = { onAddMinutes(5) },
                    shapes = pillShapes,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("sleep_timer_add_5_button"),
                ) {
                    Text(
                        text = stringResource(R.string.sleep_timer_add_5_min),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFeatureSettings = "tnum"
                        ),
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                FilledTonalButton(
                    onClick = { onAddMinutes(15) },
                    shapes = pillShapes,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("sleep_timer_add_15_button"),
                ) {
                    Text(
                        text = stringResource(R.string.sleep_timer_add_15_min),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFeatureSettings = "tnum"
                        ),
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }

        if (!isSongMode) {
            FadeOutToggleCard(
                checked = fadeOutEnabled,
                onCheckedChange = onToggleFadeOut,
            )
        }

        // Bottom actions
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            OutlinedButton(
                onClick = onCancel,
                shapes = pillShapes,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 50.dp)
                    .testTag("sleep_timer_cancel_button"),
            ) {
                Text(
                    text = stringResource(R.string.cancel_timer),
                    color = MaterialTheme.colorScheme.error,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Button(
                onClick = onDone,
                shapes = pillShapes,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 50.dp)
                    .testTag("sleep_timer_done_button"),
            ) {
                Text(
                    text = stringResource(R.string.sleep_timer_done),
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun FadeOutToggleCard(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable { onCheckedChange(!checked) }
            .testTag("sleep_timer_fade_out_row"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(
                        if (checked) MaterialTheme.colorScheme.secondaryContainer
                        else MaterialTheme.colorScheme.surfaceContainerHighest
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(if (checked) R.drawable.volume_up else R.drawable.volume_mute),
                    contentDescription = null,
                    tint = if (checked) MaterialTheme.colorScheme.onSecondaryContainer
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp),
            ) {
                Text(
                    text = stringResource(R.string.sleep_timer_fade_out),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(R.string.sleep_timer_fade_out_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                modifier = Modifier.testTag("sleep_timer_fade_out_switch"),
            )
        }
    }
}

@Composable
private fun formatPresetLabel(minutes: Int): String {
    return when {
        minutes % 60 == 0 -> stringResource(R.string.sleep_timer_preset_hr, minutes / 60)
        minutes > 60 -> stringResource(R.string.sleep_timer_preset_hr_min, minutes / 60, minutes % 60)
        else -> stringResource(R.string.sleep_timer_preset_min, minutes)
    }
}

@Composable
private fun formatDurationLabel(minutes: Int): String {
    val hours = minutes / 60
    val rem = minutes % 60
    return when {
        hours == 0 -> pluralStringResource(R.plurals.minute, minutes, minutes)
        rem == 0 -> stringResource(R.string.sleep_timer_duration_h, hours)
        else -> stringResource(R.string.sleep_timer_duration_hm, hours, rem)
    }
}
