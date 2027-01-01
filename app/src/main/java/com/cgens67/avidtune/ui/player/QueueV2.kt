@file:OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)

package com.cgens67.avidtune.ui.player

import android.content.res.Configuration
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.cgens67.avidtune.ui.component.SafeSwipeToDismissBox
import com.cgens67.avidtune.ui.component.rememberSafeSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.media3.common.Player
import androidx.media3.common.Timeline
import androidx.media3.exoplayer.source.ShuffleOrder.DefaultShuffleOrder
import androidx.navigation.NavController
import com.cgens67.avidtune.LocalPlayerConnection
import com.cgens67.avidtune.R
import com.cgens67.avidtune.constants.PlayerBackgroundStyle
import com.cgens67.avidtune.constants.PlayerBackgroundStyleKey
import com.cgens67.avidtune.constants.QueueEditLockKey
import com.cgens67.avidtune.extensions.metadata
import com.cgens67.avidtune.extensions.move
import com.cgens67.avidtune.extensions.toggleRepeatMode
import com.cgens67.avidtune.together.TogetherRole
import com.cgens67.avidtune.together.TogetherSessionState
import com.cgens67.avidtune.ui.component.ActionPromptDialog
import com.cgens67.avidtune.ui.component.BottomSheetState
import com.cgens67.avidtune.ui.component.LocalBottomSheetPageState
import com.cgens67.avidtune.ui.component.LocalMenuState
import com.cgens67.avidtune.ui.component.MediaMetadataListItem
import com.cgens67.avidtune.ui.component.SleepTimerSheet
import com.cgens67.avidtune.ui.menu.PlayerMenu
import com.cgens67.avidtune.ui.menu.ShowMediaInfo
import com.cgens67.avidtune.utils.makeTimeString
import com.cgens67.avidtune.utils.rememberEnumPreference
import com.cgens67.avidtune.utils.rememberPreference
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState
import kotlin.math.roundToInt

@Composable
fun QueueV2(
    navController: NavController,
    playerBottomSheetState: BottomSheetState,
    modifier: Modifier = Modifier,
    useThemeColors: Boolean = false,
    onControlsVisibilityChange: (Boolean) -> Unit = {}
) {
    val playerConnection = LocalPlayerConnection.current ?: return
    val menuState = LocalMenuState.current
    val bottomSheetPageState = LocalBottomSheetPageState.current
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    val queueWindows by playerConnection.queueWindows.collectAsState()
    val currentWindowIndex by playerConnection.currentWindowIndex.collectAsState()
    val shuffleModeEnabled by playerConnection.shuffleModeEnabled.collectAsState()
    val repeatMode by playerConnection.repeatMode.collectAsState()
    val isPlaying by playerConnection.isPlaying.collectAsState()
    val queueTitle by playerConnection.queueTitle.collectAsState()

    val togetherSessionState by playerConnection.service.togetherSessionState.collectAsState()
    val isGuest = (togetherSessionState as? TogetherSessionState.Joined)?.role is TogetherRole.Guest

    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    var dismissJob: Job? by remember { mutableStateOf(null) }
    val (enableHapticFeedback) = rememberPreference(booleanPreferencesKey("enable_haptic_feedback"), true)

    var locked by rememberPreference(QueueEditLockKey, true)
    val isQueueEffectivelyLocked = locked || isGuest

    val mutableQueueWindows = remember { mutableStateListOf<Timeline.Window>() }
    val onRemoveWithUndo: (Timeline.Window) -> Unit = { removedWindow ->
        val removeIdx = removedWindow.firstPeriodIndex
        if (removeIdx in 0 until playerConnection.player.mediaItemCount) {
            mutableQueueWindows.removeAll { it.uid == removedWindow.uid }
            playerConnection.player.removeMediaItem(removeIdx)
            dismissJob?.cancel()
            dismissJob = coroutineScope.launch {
                val msg = context.getString(
                    R.string.removed_song_from_queue,
                    removedWindow.mediaItem.metadata?.title ?: ""
                )
                val res = snackbarHostState.showSnackbar(
                    message = msg,
                    actionLabel = context.getString(R.string.undo),
                    duration = SnackbarDuration.Short
                )
                if (res == SnackbarResult.ActionPerformed) {
                    playerConnection.player.addMediaItem(removedWindow.mediaItem)
                    val lastIdx = (playerConnection.player.mediaItemCount - 1).coerceAtLeast(0)
                    val targetIdx = removeIdx.coerceIn(0, lastIdx)
                    playerConnection.player.moveMediaItem(lastIdx, targetIdx)
                }
            }
        }
    }

    val sleepTimer = playerConnection.service.sleepTimer
    var showSleepTimerDialog by remember { mutableStateOf(false) }
    val sleepTimerEnabled = remember(
        sleepTimer.triggerTime,
        sleepTimer.pauseWhenSongEnd,
        sleepTimer.songsRemaining,
    ) {
        sleepTimer.isActive
    }
    var sleepTimerTimeLeft by remember { mutableLongStateOf(0L) }

    LaunchedEffect(sleepTimerEnabled, sleepTimer.triggerTime, sleepTimer.songsRemaining) {
        if (sleepTimerEnabled) {
            while (isActive) {
                sleepTimerTimeLeft = if (sleepTimer.songsRemaining > 0 || sleepTimer.pauseWhenSongEnd) {
                    (playerConnection.player.duration - playerConnection.player.currentPosition).coerceAtLeast(0L)
                } else {
                    (sleepTimer.triggerTime - System.currentTimeMillis()).coerceAtLeast(0L)
                }
                delay(1000L)
            }
        }
    }

    val playerBackground by rememberEnumPreference(
        key = PlayerBackgroundStyleKey,
        defaultValue = PlayerBackgroundStyle.DEFAULT
    )
    val useMaterialSurfaceColors = useThemeColors || playerBackground == PlayerBackgroundStyle.DEFAULT
    val adaptivePrimary = if (useMaterialSurfaceColors) MaterialTheme.colorScheme.onSurface else Color.White
    val adaptiveSecondary = if (useMaterialSurfaceColors) MaterialTheme.colorScheme.onSurfaceVariant else Color.White.copy(alpha = 0.7f)

    val lazyListState = rememberLazyListState()

    var previousIndex by remember { mutableIntStateOf(0) }
    var previousScrollOffset by remember { mutableIntStateOf(0) }

    LaunchedEffect(lazyListState) {
        snapshotFlow {
            Triple(lazyListState.firstVisibleItemIndex, lazyListState.firstVisibleItemScrollOffset, lazyListState.isScrollInProgress)
        }.collect { (index, offset, isScrollInProgress) ->
            if (index == 0 && offset < 50) {
                onControlsVisibilityChange(true)
            } else if (isScrollInProgress) {
                if (index != previousIndex) {
                    onControlsVisibilityChange(index <= previousIndex)
                } else {
                    val delta = offset - previousScrollOffset
                    if (delta > 15) {
                        onControlsVisibilityChange(false)
                    } else if (delta < -15) {
                        onControlsVisibilityChange(true)
                    }
                }
            }
            previousIndex = index
            previousScrollOffset = offset
        }
    }

    var dragInfo by remember { mutableStateOf<Pair<Int, Int>?>(null) }

    val currentPlayingUid = remember(currentWindowIndex, queueWindows) {
        if (currentWindowIndex in queueWindows.indices) {
            queueWindows[currentWindowIndex].uid
        } else null
    }

    LaunchedEffect(queueWindows) {
        mutableQueueWindows.apply {
            clear()
            addAll(queueWindows)
        }
    }

    val headerItems = 0
    var lastAutoScrolledPlayingUid by remember { mutableStateOf<Any?>(null) }

    LaunchedEffect(currentPlayingUid, mutableQueueWindows.isNotEmpty()) {
        if (mutableQueueWindows.isNotEmpty() &&
            currentPlayingUid != null &&
            currentPlayingUid != lastAutoScrolledPlayingUid
        ) {
            val targetIdx = mutableQueueWindows.indexOfFirst { it.uid == currentPlayingUid }
            if (targetIdx in mutableQueueWindows.indices) {
                lastAutoScrolledPlayingUid = currentPlayingUid
                lazyListState.scrollToItem(targetIdx)
            }
        }
    }

    val reorderableState = rememberReorderableLazyListState(
        lazyListState = lazyListState
    ) { from, to ->
        val currentDragInfo = dragInfo
        dragInfo = if (currentDragInfo == null) {
            from.index to to.index
        } else {
            currentDragInfo.first to to.index
        }

        val safeFrom = (from.index - headerItems).coerceIn(0, mutableQueueWindows.lastIndex)
        val safeTo = (to.index - headerItems).coerceIn(0, mutableQueueWindows.lastIndex)
        mutableQueueWindows.move(safeFrom, safeTo)
    }

    LaunchedEffect(reorderableState.isAnyItemDragging) {
        if (!reorderableState.isAnyItemDragging) {
            dragInfo?.let { (from, to) ->
                val safeFrom = (from - headerItems).coerceIn(0, queueWindows.lastIndex)
                val safeTo = (to - headerItems).coerceIn(0, queueWindows.lastIndex)

                if (!shuffleModeEnabled) {
                    playerConnection.player.moveMediaItem(safeFrom, safeTo)
                } else {
                    playerConnection.player.setShuffleOrder(
                        DefaultShuffleOrder(
                            queueWindows.map { it.firstPeriodIndex }
                                .toMutableList()
                                .move(safeFrom, safeTo)
                                .toIntArray(),
                            System.currentTimeMillis()
                        )
                    )
                }
                dragInfo = null
            }
        }
    }

    CompositionLocalProvider(LocalContentColor provides adaptivePrimary) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(Color.Transparent)
        ) {
        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            // Control Pills
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val pillShape = RoundedCornerShape(16.dp)
                val activeColor = if (useMaterialSurfaceColors) {
                    MaterialTheme.colorScheme.secondaryContainer
                } else {
                    adaptivePrimary.copy(alpha = 0.25f)
                }
                val inactiveColor = if (useMaterialSurfaceColors) {
                    MaterialTheme.colorScheme.surfaceContainerHighest
                } else {
                    adaptivePrimary.copy(alpha = 0.1f)
                }
                val activeContentColor = if (useMaterialSurfaceColors) {
                    MaterialTheme.colorScheme.onSecondaryContainer
                } else {
                    adaptivePrimary
                }

                // Shuffle
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .clip(pillShape)
                        .background(if (shuffleModeEnabled) activeColor else inactiveColor, pillShape)
                        .clickable(enabled = !isGuest) {
                            playerConnection.player.shuffleModeEnabled = !shuffleModeEnabled
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(R.drawable.shuffle),
                        contentDescription = stringResource(R.string.shuffle),
                        tint = if (shuffleModeEnabled) activeContentColor else adaptivePrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }

                // Repeat
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .clip(pillShape)
                        .background(if (repeatMode != Player.REPEAT_MODE_OFF) activeColor else inactiveColor, pillShape)
                        .clickable(enabled = !isGuest) { playerConnection.player.toggleRepeatMode() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(
                            when (repeatMode) {
                                Player.REPEAT_MODE_ONE -> R.drawable.repeat_one
                                else -> R.drawable.repeat
                            }
                        ),
                        contentDescription = stringResource(R.string.repeat),
                        tint = if (repeatMode != Player.REPEAT_MODE_OFF) activeContentColor else adaptivePrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }

                // Timer
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(pillShape)
                        .background(if (sleepTimerEnabled) activeColor else inactiveColor, pillShape)
                        .clickable(enabled = !isGuest) {
                            showSleepTimerDialog = true
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            painter = painterResource(R.drawable.bedtime),
                            contentDescription = stringResource(R.string.sleep_timer),
                            tint = if (sleepTimerEnabled) activeContentColor else adaptivePrimary,
                            modifier = Modifier.size(20.dp)
                        )
                        if (sleepTimerEnabled) {
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = when {
                                    sleepTimer.songsRemaining > 1 -> "${sleepTimer.songsRemaining}"
                                    sleepTimer.pauseWhenSongEnd || sleepTimer.songsRemaining == 1 -> stringResource(R.string.end_of_song)
                                    else -> makeTimeString(sleepTimerTimeLeft.coerceAtLeast(0L))
                                },
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                color = activeContentColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            // Queue Header Row
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        if (!queueTitle.isNullOrBlank()) {
                            Text(
                                text = stringResource(R.string.playing_from),
                                style = MaterialTheme.typography.labelMedium,
                                color = adaptiveSecondary
                            )
                            Text(
                                text = queueTitle!!,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = adaptivePrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        } else {
                            Text(
                                text = stringResource(R.string.queue),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = adaptivePrimary
                            )
                        }
                    }
                    if (!isGuest) {
                        IconButton(onClick = { locked = !locked }) {
                            Icon(
                                painter = painterResource(if (locked) R.drawable.lock else R.drawable.lock_open),
                                contentDescription = if (locked) stringResource(R.string.unlock_queue) else stringResource(R.string.lock_queue),
                                tint = adaptiveSecondary
                            )
                        }
                    }
                }
            }

            val bottomPadding = when {
                useThemeColors -> 88.dp
                isLandscape -> 64.dp
                else -> 72.dp
            }

            LazyColumn(
                state = lazyListState,
                contentPadding = PaddingValues(bottom = bottomPadding, top = 4.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                itemsIndexed(
                    items = mutableQueueWindows,
                    key = { _, item -> item.uid.hashCode() }
                ) { _, window ->
                    val metadata = window.mediaItem.metadata ?: return@itemsIndexed
                    ReorderableItem(
                        state = reorderableState,
                        key = window.uid.hashCode()
                    ) { isDragging ->
                        val currentItem by rememberUpdatedState(window)
                        val isActive = window.uid == currentPlayingUid

                        val dismissBoxState = rememberSafeSwipeToDismissBoxState(
                            positionalThreshold = { totalDistance -> totalDistance * 0.42f }
                        )
                        var processedDismiss by remember { mutableStateOf(false) }

                        LaunchedEffect(dismissBoxState.currentValue) {
                            val dv = dismissBoxState.currentValue
                            if (!processedDismiss && dv == SwipeToDismissBoxValue.EndToStart) {
                                processedDismiss = true
                                onRemoveWithUndo(currentItem)
                            }
                            if (dv == SwipeToDismissBoxValue.Settled) {
                                processedDismiss = false
                            }
                        }

                        val swipeRowAlpha by animateFloatAsState(
                            targetValue = if (dismissBoxState.targetValue != SwipeToDismissBoxValue.Settled) 0.82f else 1f,
                            label = "queueV2SwipeRowAlpha"
                        )

                        val content: @Composable () -> Unit = {
                            MediaMetadataListItem(
                                mediaMetadata = metadata,
                                isSelected = false,
                                isActive = isActive,
                                isPlaying = isPlaying && isActive,
                                trailingContent = {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(
                                            onClick = {
                                                menuState.show {
                                                    PlayerMenu(
                                                        mediaMetadata = metadata,
                                                        navController = navController,
                                                        playerBottomSheetState = playerBottomSheetState,
                                                        isQueueTrigger = true,
                                                        onShowDetailsDialog = {
                                                            window.mediaItem.mediaId.let { mediaId ->
                                                                bottomSheetPageState.show {
                                                                    ShowMediaInfo(mediaId) {
                                                                        bottomSheetPageState.dismiss()
                                                                    }
                                                                }
                                                            }
                                                        },
                                                        onDismiss = menuState::dismiss
                                                    )
                                                }
                                            }
                                        ) {
                                            Icon(
                                                painter = painterResource(R.drawable.more_vert),
                                                contentDescription = stringResource(R.string.more_options)
                                            )
                                        }

                                        if (!isQueueEffectivelyLocked) {
                                            IconButton(
                                                onClick = { },
                                                modifier = Modifier.draggableHandle()
                                            ) {
                                                Icon(
                                                    painter = painterResource(R.drawable.drag_handle),
                                                    contentDescription = stringResource(R.string.drag_to_reorder)
                                                )
                                            }
                                        }
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .graphicsLayer { alpha = swipeRowAlpha }
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable(enabled = !isGuest) {
                                        playerConnection.seekToQueueItem(window.firstPeriodIndex)
                                    }
                            )
                        }

                        SafeSwipeToDismissBox(
                            state = dismissBoxState,
                            enableDismissFromStartToEnd = false,
                            gesturesEnabled = !isQueueEffectivelyLocked && !isDragging,
                            backgroundContent = {
                                QueueSwipeRemoveBackground(
                                    dismissBoxState = dismissBoxState,
                                    thresholdFraction = 0.42f,
                                    enableHapticFeedback = enableHapticFeedback,
                                    isCustomBackground = !useMaterialSurfaceColors,
                                )
                            },
                            content = { content() }
                        )
                    }
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .then(if (useThemeColors) Modifier.navigationBarsPadding() else Modifier)
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) { data ->
            Snackbar(
                shape = RoundedCornerShape(14.dp),
                containerColor = if (useMaterialSurfaceColors) {
                    MaterialTheme.colorScheme.inverseSurface
                } else {
                    Color(0xE6222222)
                },
                contentColor = if (useMaterialSurfaceColors) {
                    MaterialTheme.colorScheme.inverseOnSurface
                } else {
                    Color.White
                },
                action = data.visuals.actionLabel?.let { actionLabel ->
                    {
                        TextButton(onClick = { data.performAction() }) {
                            Text(
                                text = actionLabel,
                                color = if (useMaterialSurfaceColors) {
                                    MaterialTheme.colorScheme.inversePrimary
                                } else {
                                    MaterialTheme.colorScheme.primaryContainer
                                },
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                            )
                        }
                    }
                },
            ) {
                Text(
                    text = data.visuals.message,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        }
    }

    if (showSleepTimerDialog) {
        SleepTimerSheet(
            sleepTimer = sleepTimer,
            onDismiss = { showSleepTimerDialog = false },
            currentSongRemainingMsProvider = {
                (playerConnection.player.duration - playerConnection.player.currentPosition).coerceAtLeast(0L)
            },
        )
    }
}