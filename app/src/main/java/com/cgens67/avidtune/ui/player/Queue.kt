@file:OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
package com.cgens67.avidtune.ui.player

import android.annotation.SuppressLint
import android.content.res.Configuration
import android.graphics.drawable.BitmapDrawable
import android.text.format.Formatter
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.*
import androidx.compose.ui.res.*
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.style.*
import androidx.compose.ui.unit.*
import androidx.compose.ui.window.DialogProperties
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.media3.common.Player
import androidx.media3.common.Timeline
import androidx.media3.exoplayer.source.ShuffleOrder.DefaultShuffleOrder
import androidx.navigation.NavController
import androidx.palette.graphics.Palette
import coil.compose.AsyncImage
import coil.imageLoader
import coil.request.ImageRequest
import com.cgens67.avidtune.LocalPlayerConnection
import com.cgens67.avidtune.R
import com.cgens67.avidtune.constants.*
import com.cgens67.avidtune.rememberAppSystemBarsInsets
import com.cgens67.avidtune.extensions.*
import com.cgens67.avidtune.models.MediaMetadata
import com.cgens67.avidtune.ui.component.*
import com.cgens67.avidtune.ui.menu.*
import com.cgens67.avidtune.ui.screens.settings.DarkMode
import com.cgens67.avidtune.ui.theme.PlayerColorExtractor
import com.cgens67.avidtune.utils.*
import kotlinx.coroutines.*
import sh.calvin.reorderable.*

@SuppressLint("UnrememberedMutableState", "StringFormatInvalid")
@Composable
fun Queue(
    state: BottomSheetState,
    playerBottomSheetState: BottomSheetState,
    navController: NavController,
    modifier: Modifier = Modifier,
    backgroundColor: Color,
    onBackgroundColor: Color,
    textBackgroundColor: Color
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val clipboardManager = LocalClipboardManager.current
    val menuState = LocalMenuState.current
    val playerConnection = LocalPlayerConnection.current ?: return

    val isPlaying by playerConnection.isPlaying.collectAsState()
    val repeatMode by playerConnection.repeatMode.collectAsState()
    val shuffleModeEnabled by playerConnection.shuffleModeEnabled.collectAsState()
    val currentWindowIndex by playerConnection.currentWindowIndex.collectAsState()
    val mediaMetadata by playerConnection.mediaMetadata.collectAsState()
    val currentFormat by playerConnection.currentFormat.collectAsState(initial = null)
    val queueWindows by playerConnection.queueWindows.collectAsState()
    val automix by playerConnection.service.automixItems.collectAsState()
    val currentSong by playerConnection.currentSong.collectAsState(initial = null)

    val selectedSongs = remember { mutableStateListOf<MediaMetadata>() }
    val selectedItems = remember { mutableStateListOf<Timeline.Window>() }
    var selection by remember { mutableStateOf(false) }
    var showDetailsDialog by rememberSaveable { mutableStateOf(false) }
    var locked by rememberPreference(QueueEditLockKey, true)
    val (enableHapticFeedback) = rememberPreference(booleanPreferencesKey("enable_haptic_feedback"), true)
    val snackbarHostState = remember { SnackbarHostState() }
    var dismissJob: Job? by remember { mutableStateOf(null) }
    val coroutineScope = rememberCoroutineScope()

    // Player Background preferences
    val playerBackground by rememberEnumPreference(
        key = PlayerBackgroundStyleKey,
        defaultValue = PlayerBackgroundStyle.DEFAULT
    )
    val disableBlur by rememberPreference(DisableBlurKey, false)
    val pureBlack by rememberPreference(PureBlackKey, false)
    val isSystemInDarkTheme = isSystemInDarkTheme()
    val darkTheme by rememberEnumPreference(DarkModeKey, defaultValue = DarkMode.AUTO)
    val useDarkTheme = remember(darkTheme, isSystemInDarkTheme) {
        if (darkTheme == DarkMode.AUTO) isSystemInDarkTheme else darkTheme == DarkMode.ON
    }

    val isCustomBackground = playerBackground != PlayerBackgroundStyle.DEFAULT

    var gradientColors by remember { mutableStateOf<List<Color>>(emptyList()) }
    val fallbackColorArgb = MaterialTheme.colorScheme.surface.toArgb()

    LaunchedEffect(mediaMetadata, playerBackground) {
        if (playerBackground == PlayerBackgroundStyle.GRADIENT ||
            playerBackground == PlayerBackgroundStyle.APPLE_MUSIC ||
            playerBackground == PlayerBackgroundStyle.LIVE_MESH
        ) {
            val thumbUrl = mediaMetadata?.thumbnailUrl
            val cached = thumbUrl?.let { PlayerColorExtractor.gradientCache.get(it) }
            if (cached != null && cached.isNotEmpty()) {
                gradientColors = cached
                return@LaunchedEffect
            }
            withContext(Dispatchers.IO) {
                val result = runCatching {
                    context.imageLoader.execute(
                        ImageRequest.Builder(context)
                            .data(thumbUrl)
                            .size(192, 192)
                            .allowHardware(false)
                            .build()
                    ).drawable as? BitmapDrawable
                }.getOrNull()

                result?.bitmap?.let { bitmap ->
                    val palette = Palette.from(bitmap)
                        .maximumColorCount(24)
                        .resizeBitmapArea(120 * 120)
                        .generate()

                    val extracted = PlayerColorExtractor.extractGradientColors(
                        palette = palette,
                        fallbackColor = fallbackColorArgb
                    )
                    if (thumbUrl != null) {
                        PlayerColorExtractor.gradientCache.put(thumbUrl, extracted)
                    }
                    withContext(Dispatchers.Main) {
                        gradientColors = extracted
                    }
                }
            }
        } else {
            gradientColors = emptyList()
        }
    }

    val sheetBgColor = when {
        isCustomBackground -> Color.Transparent
        useDarkTheme && pureBlack -> Color.Black
        else -> backgroundColor
    }

    val effectiveOnBgColor = when {
        isCustomBackground -> Color.White
        sheetBgColor.luminance() < 0.5f -> Color.White
        else -> MaterialTheme.colorScheme.onSurface
    }

    fun clearSelection() {
        selection = false
        selectedSongs.clear()
        selectedItems.clear()
    }

    if (selection) BackHandler { clearSelection() }

    val onRemoveMultipleWithUndo: (List<Timeline.Window>) -> Unit = { windows ->
        if (windows.isNotEmpty()) {
            val sorted = windows.sortedBy { it.firstPeriodIndex }
            var i = 0
            sorted.forEach { playerConnection.player.removeMediaItem(it.firstPeriodIndex - i++) }
            dismissJob?.cancel()
            dismissJob = coroutineScope.launch {
                val msg = if (windows.size == 1) {
                    context.getString(R.string.removed_song_from_playlist, sorted.first().mediaItem.metadata?.title)
                } else {
                    context.resources.getQuantityString(R.plurals.removed_songs_from_queue, windows.size, windows.size)
                }
                val res = snackbarHostState.showSnackbar(
                    msg,
                    context.getString(R.string.undo),
                    duration = SnackbarDuration.Short
                )
                if (res == SnackbarResult.ActionPerformed) {
                    sorted.forEach { w ->
                        playerConnection.player.addMediaItem(w.mediaItem)
                        val lastIdx = (playerConnection.player.mediaItemCount - 1).coerceAtLeast(0)
                        val targetIdx = w.firstPeriodIndex.coerceIn(0, lastIdx)
                        playerConnection.player.moveMediaItem(lastIdx, targetIdx)
                    }
                }
            }
        }
    }

    if (showDetailsDialog) {
        mediaMetadata?.id?.let { mediaId ->
            MediaInfoBottomSheet(
                videoId = mediaId,
                onDismiss = { showDetailsDialog = false }
            )
        } ?: run { showDetailsDialog = false }
    }

    BottomSheet(
        state = state,
        background = {
            Box(modifier = Modifier.fillMaxSize().background(sheetBgColor)) {
                if (isCustomBackground) {
                    PlayerBackground(
                        playerBackground = playerBackground,
                        mediaMetadata = mediaMetadata,
                        gradientColors = gradientColors,
                        disableBlur = disableBlur,
                        isPlaying = isPlaying,
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.45f))
                    )
                }
            }
        },
        modifier = modifier,
        collapsedContent = {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(rememberAppSystemBarsInsets().only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal)),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { state.expandSoft() }) {
                    Icon(
                        painter = painterResource(R.drawable.expand_less),
                        tint = effectiveOnBgColor,
                        contentDescription = null
                    )
                }
            }
        }
    ) {
        val mutableQueueWindows = remember { mutableStateListOf<Timeline.Window>() }
        val queueLength = remember(queueWindows) { queueWindows.sumOf { it.mediaItem.metadata?.duration ?: 0 } }
        val lazyListState = rememberLazyListState()
        var dragInfo by remember { mutableStateOf<Pair<Int, Int>?>(null) }
        val headerItems = 0
        val appSystemBarsInsets = rememberAppSystemBarsInsets()
        val currentPlayingUid = remember(currentWindowIndex, queueWindows) {
            queueWindows.getOrNull(currentWindowIndex)?.uid
        }

        val reorderableState = rememberReorderableLazyListState(
            lazyListState = lazyListState,
            scrollThresholdPadding = PaddingValues(top = 24.dp, bottom = 24.dp)
        ) { from, to ->
            if (from.index >= headerItems && to.index >= headerItems && mutableQueueWindows.isNotEmpty()) {
                dragInfo = (dragInfo?.first ?: from.index) to to.index
                val safeFrom = (from.index - headerItems).coerceIn(0, mutableQueueWindows.lastIndex)
                val safeTo = (to.index - headerItems).coerceIn(0, mutableQueueWindows.lastIndex)
                mutableQueueWindows.move(safeFrom, safeTo)
            }
        }

        LaunchedEffect(reorderableState.isAnyItemDragging) {
            if (!reorderableState.isAnyItemDragging) dragInfo?.let { (from, to) ->
                val count = playerConnection.player.mediaItemCount
                if (queueWindows.isNotEmpty() && count > 0) {
                    val safeFrom = (from - headerItems).coerceIn(0, queueWindows.lastIndex)
                    val safeTo = (to - headerItems).coerceIn(0, queueWindows.lastIndex)
                    if (safeFrom != safeTo) {
                        if (!playerConnection.player.shuffleModeEnabled) {
                            if (safeFrom in 0 until count && safeTo in 0 until count) {
                                playerConnection.player.moveMediaItem(safeFrom, safeTo)
                            }
                        } else {
                            playerConnection.player.setShuffleOrder(
                                DefaultShuffleOrder(
                                    queueWindows.map { it.firstPeriodIndex }.toMutableList().move(safeFrom, safeTo).toIntArray(),
                                    System.currentTimeMillis()
                                )
                            )
                        }
                    }
                }
                dragInfo = null
            }
        }

        LaunchedEffect(queueWindows) {
            if (!reorderableState.isAnyItemDragging && dragInfo == null) {
                mutableQueueWindows.apply { clear(); addAll(queueWindows) }
            }
        }

        LaunchedEffect(state.isCollapsed) {
            if (!state.isCollapsed && currentWindowIndex in queueWindows.indices) {
                lazyListState.scrollToItem(currentWindowIndex + headerItems)
            }
        }

        val itemKey = { item: Timeline.Window -> item.uid.hashCode().toLong() xor item.mediaItem.mediaId.hashCode().toLong() }

        val configuration = LocalConfiguration.current
        val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

        val resolvedQueueHeaderMetadata = rememberResolvedPlayerMetadata(
            rawMediaMetadata = mediaMetadata,
            currentSong = currentSong
        ) ?: mediaMetadata

        val onToggleLikeClick: () -> Unit = { playerConnection.service.toggleLike() }
        val onMenuClickAction: () -> Unit = {
            mediaMetadata?.let { currentMeta ->
                menuState.show {
                    PlayerMenu(
                        mediaMetadata = currentMeta,
                        navController = navController,
                        playerBottomSheetState = playerBottomSheetState,
                        isQueueTrigger = true,
                        onShowDetailsDialog = { showDetailsDialog = true },
                        onDismiss = { menuState.dismiss() }
                    )
                }
            }
        }
        val onClearQueueAction: () -> Unit = {
            val w = if (currentWindowIndex in queueWindows.indices) {
                queueWindows.filterIndexed { i, _ -> i != currentWindowIndex }
            } else emptyList()
            onRemoveMultipleWithUndo(w)
            clearSelection()
        }
        val onRepeatAction: () -> Unit = { playerConnection.player.toggleRepeatMode() }
        val onShuffleAction: () -> Unit = {
            playerConnection.player.shuffleModeEnabled = !playerConnection.player.shuffleModeEnabled
        }
        val onLockAction: () -> Unit = { locked = !locked }

        val sheetNestedScroll = remember(state, reorderableState) {
            val baseConnection = state.preUpPostDownNestedScrollConnection
            object : androidx.compose.ui.input.nestedscroll.NestedScrollConnection {
                override fun onPreScroll(
                    available: Offset,
                    source: androidx.compose.ui.input.nestedscroll.NestedScrollSource
                ): Offset {
                    return if (reorderableState.isAnyItemDragging) {
                        Offset.Zero
                    } else {
                        baseConnection.onPreScroll(available, source)
                    }
                }

                override fun onPostScroll(
                    consumed: Offset,
                    available: Offset,
                    source: androidx.compose.ui.input.nestedscroll.NestedScrollSource
                ): Offset {
                    return if (reorderableState.isAnyItemDragging) {
                        Offset.Zero
                    } else {
                        baseConnection.onPostScroll(consumed, available, source)
                    }
                }

                override suspend fun onPreFling(available: Velocity): Velocity {
                    return if (reorderableState.isAnyItemDragging) {
                        Velocity.Zero
                    } else {
                        baseConnection.onPreFling(available)
                    }
                }

                override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                    return if (reorderableState.isAnyItemDragging) {
                        Velocity.Zero
                    } else {
                        baseConnection.onPostFling(consumed, available)
                    }
                }
            }
        }

        @Composable
        fun QueueItemsList(
            contentPadding: PaddingValues,
            modifier: Modifier = Modifier
        ) {
            CompositionLocalProvider(LocalContentColor provides effectiveOnBgColor) {
                LazyColumn(
                    state = lazyListState,
                    contentPadding = contentPadding,
                    modifier = modifier
                        .clipToBounds()
                        .nestedScroll(sheetNestedScroll)
                ) {
                    itemsIndexed(items = mutableQueueWindows, key = { _, item -> itemKey(item) }) { _, window ->
                        val metadata = window.mediaItem.metadata ?: return@itemsIndexed
                        ReorderableItem(state = reorderableState, key = itemKey(window)) { isDragging ->
                            val currentItem by rememberUpdatedState(window)
                            val isActive = window.uid == currentPlayingUid
                            val dismissBoxState = rememberSafeSwipeToDismissBoxState(
                                positionalThreshold = { totalDistance -> totalDistance * 0.5f }
                            )
                            var processedDismiss by remember { mutableStateOf(false) }

                            LaunchedEffect(dismissBoxState.currentValue) {
                                val dv = dismissBoxState.currentValue
                                if (!processedDismiss && (dv == SwipeToDismissBoxValue.StartToEnd || dv == SwipeToDismissBoxValue.EndToStart)) {
                                    processedDismiss = true
                                    onRemoveMultipleWithUndo(listOf(currentItem))
                                }
                                if (dv == SwipeToDismissBoxValue.Settled) processedDismiss = false
                            }

                            val dragScale by animateFloatAsState(
                                targetValue = if (isDragging) 1.02f else 1f,
                                animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                                label = "queueV1DragScale"
                            )
                            val dragElevation by animateDpAsState(
                                targetValue = if (isDragging) 8.dp else 0.dp,
                                animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                                label = "queueV1DragElevation"
                            )
                            val dragShape = remember { RoundedCornerShape(16.dp) }
                            val dragBgColor by animateColorAsState(
                                targetValue = if (isDragging) {
                                    if (isCustomBackground) Color.Black.copy(alpha = 0.65f)
                                    else MaterialTheme.colorScheme.surfaceContainerHigh
                                } else {
                                    Color.Transparent
                                },
                                animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                                label = "queueV1DragBg"
                            )

                            val content: @Composable () -> Unit = {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .graphicsLayer {
                                            scaleX = dragScale
                                            scaleY = dragScale
                                            shadowElevation = dragElevation.toPx()
                                            shape = dragShape
                                            clip = isDragging
                                        }
                                        .background(dragBgColor, dragShape)
                                ) {
                                    MediaMetadataListItem(
                                        mediaMetadata = metadata,
                                        isSelected = selection && metadata in selectedSongs,
                                        isActive = isActive,
                                        isPlaying = isPlaying && isActive,
                                        trailingContent = {
                                            IconButton(onClick = {
                                                val targetSongs = if (selection && selectedSongs.isNotEmpty()) {
                                                    selectedSongs.toList()
                                                } else {
                                                    listOf(metadata)
                                                }
                                                val targetItems = if (selection && selectedItems.isNotEmpty()) {
                                                    selectedItems.toList()
                                                } else {
                                                    listOf(currentItem)
                                                }
                                                menuState.show {
                                                    SelectionMediaMetadataMenu(
                                                        songSelection = targetSongs,
                                                        currentItems = targetItems,
                                                        onDismiss = { menuState.dismiss() },
                                                        clearAction = { clearSelection() }
                                                    )
                                                }
                                            }) {
                                                Icon(painterResource(R.drawable.more_vert), stringResource(R.string.more_options))
                                            }
                                            if (!locked) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(48.dp)
                                                        .draggableHandle(
                                                            onDragStarted = {
                                                                if (enableHapticFeedback) {
                                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                                }
                                                            },
                                                            onDragStopped = {
                                                                if (enableHapticFeedback) {
                                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                                }
                                                            }
                                                        ),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        painterResource(R.drawable.drag_handle),
                                                        stringResource(R.string.drag_to_reorder),
                                                        tint = if (isDragging) effectiveOnBgColor else effectiveOnBgColor.copy(alpha = 0.72f)
                                                    )
                                                }
                                            }
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .combinedClickable(
                                                onClick = {
                                                    if (selection) {
                                                        if (metadata in selectedSongs) {
                                                            selectedSongs.remove(metadata)
                                                            selectedItems.remove(currentItem)
                                                            if (selectedSongs.isEmpty()) selection = false
                                                        } else {
                                                            selectedSongs.add(metadata)
                                                            selectedItems.add(currentItem)
                                                        }
                                                    } else {
                                                        if (isActive) {
                                                            playerConnection.player.togglePlayPause()
                                                        } else {
                                                            playerConnection.seekToQueueItem(window.firstPeriodIndex)
                                                        }
                                                    }
                                                },
                                                onLongClick = {
                                                    if (enableHapticFeedback) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    selection = true
                                                    selectedSongs.clear()
                                                    selectedItems.clear()
                                                    selectedSongs.add(metadata)
                                                    selectedItems.add(currentItem)
                                                }
                                            )
                                    )
                                }
                            }

                            // Keep SafeSwipeToDismissBox permanently in the tree and toggle gesturesEnabled
                            // so switching branches when isDragging flips never unmounts draggableHandle().
                            SafeSwipeToDismissBox(
                                state = dismissBoxState,
                                gesturesEnabled = !locked && !selection && !isDragging,
                                backgroundContent = {
                                    val bgColor by animateColorAsState(
                                        targetValue = if (dismissBoxState.targetValue == SwipeToDismissBoxValue.Settled) {
                                            Color.Transparent
                                        } else {
                                            MaterialTheme.colorScheme.error
                                        },
                                        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                                        label = "queueV1DismissBg"
                                    )
                                    val iconAlpha by animateFloatAsState(
                                        targetValue = if (dismissBoxState.targetValue != SwipeToDismissBoxValue.Settled) 1f else 0f,
                                        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                                        label = "queueV1DismissIconAlpha"
                                    )
                                    val alignment = when (dismissBoxState.dismissDirection) {
                                        SwipeToDismissBoxValue.StartToEnd -> Alignment.CenterStart
                                        else -> Alignment.CenterEnd
                                    }
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(bgColor),
                                        contentAlignment = alignment
                                    ) {
                                        Icon(
                                            painter = painterResource(R.drawable.delete),
                                            contentDescription = stringResource(R.string.delete),
                                            tint = MaterialTheme.colorScheme.onError,
                                            modifier = Modifier
                                                .padding(horizontal = 20.dp)
                                                .alpha(iconAlpha)
                                                .size(22.dp)
                                        )
                                    }
                                }
                            ) {
                                content()
                            }
                        }
                    }

                    if (automix.isNotEmpty()) {
                        item(key = "automix_header") {
                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                                color = effectiveOnBgColor.copy(alpha = 0.12f)
                            )
                            ItemWithGlowingIcon()
                        }

                        itemsIndexed(items = automix, key = { index, it -> "automix_${index}_${it.mediaId}" }) { index, item ->
                            val automixMeta = item.metadata ?: return@itemsIndexed
                            Row(horizontalArrangement = Arrangement.Center) {
                                MediaMetadataListItem(
                                    mediaMetadata = automixMeta,
                                    trailingContent = {
                                        IconButton(onClick = { playerConnection.service.playNextAutomix(item, index) }) {
                                            Icon(painterResource(R.drawable.playlist_play), null, tint = effectiveOnBgColor)
                                        }
                                        IconButton(onClick = { playerConnection.service.addToQueueAutomix(item, index) }) {
                                            Icon(painterResource(R.drawable.queue_music), null, tint = effectiveOnBgColor)
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .combinedClickable(
                                            onClick = {},
                                            onLongClick = {
                                                menuState.show {
                                                    PlayerMenu(
                                                        mediaMetadata = automixMeta,
                                                        navController = navController,
                                                        playerBottomSheetState = playerBottomSheetState,
                                                        isQueueTrigger = true,
                                                        onShowDetailsDialog = { showDetailsDialog = true },
                                                        onDismiss = { menuState.dismiss() }
                                                    )
                                                }
                                            }
                                        )
                                        .animateItem()
                                )
                            }
                        }
                    }
                }
            }
        }

        @Composable
        fun BoxScope.QueueOverlays(bottomInsetPadding: Dp) {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .padding(bottom = (if (selection) ListItemHeight * 2 + 16.dp else ListItemHeight) + bottomInsetPadding)
                    .align(Alignment.BottomCenter)
            )

            AnimatedVisibility(
                visible = selection,
                enter = fadeIn() + expandVertically(expandFrom = Alignment.Bottom),
                exit = fadeOut() + shrinkVertically(shrinkTowards = Alignment.Bottom),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = ListItemHeight + bottomInsetPadding)
            ) {
                QueueSelectionFloatingToolbar(
                    allSelected = selectedSongs.size == mutableQueueWindows.size,
                    pureBlack = isCustomBackground || sheetBgColor == Color.Black,
                    onClose = ::clearSelection,
                    onToggleSelectAll = {
                        if (selectedSongs.size == mutableQueueWindows.size) {
                            clearSelection()
                        } else {
                            selectedSongs.clear()
                            selectedItems.clear()
                            mutableQueueWindows.forEach { w ->
                                w.mediaItem.metadata?.let { meta ->
                                    selectedSongs.add(meta)
                                    selectedItems.add(w)
                                }
                            }
                        }
                    },
                    onMenuAction = {
                        menuState.show {
                            SelectionMediaMetadataMenu(
                                songSelection = selectedSongs,
                                onDismiss = { menuState.dismiss() },
                                clearAction = { clearSelection() },
                                currentItems = selectedItems
                            )
                        }
                    },
                    onDelete = {
                        onRemoveMultipleWithUndo(selectedItems.toList())
                        clearSelection()
                    },
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
        }

        val systemBottomInset = appSystemBarsInsets.asPaddingValues().calculateBottomPadding()

        Box(modifier = Modifier.fillMaxSize().background(sheetBgColor).testTag("queue_sheet_root")) {
            if (isLandscape) {
                Row(modifier = Modifier.fillMaxSize()) {
                    LandscapeQueueInfoPane(
                        mediaMetadata = resolvedQueueHeaderMetadata,
                        liked = currentSong?.song?.liked == true,
                        repeatMode = repeatMode,
                        shuffleModeEnabled = shuffleModeEnabled,
                        locked = locked,
                        songCount = queueWindows.size,
                        queueDuration = queueLength,
                        backgroundColor = sheetBgColor,
                        onBackgroundColor = effectiveOnBgColor,
                        onToggleLike = onToggleLikeClick,
                        onMenuClick = onMenuClickAction,
                        onClearQueueClick = onClearQueueAction,
                        onRepeatClick = onRepeatAction,
                        onShuffleClick = onShuffleAction,
                        onLockClick = onLockAction,
                        modifier = Modifier
                            .weight(0.42f)
                            .fillMaxHeight()
                    )

                    VerticalDivider(
                        thickness = 1.dp,
                        color = effectiveOnBgColor.copy(alpha = 0.10f)
                    )

                    Box(
                        modifier = Modifier
                            .weight(0.58f)
                            .fillMaxHeight()
                    ) {
                        Column(modifier = Modifier.fillMaxSize()) {
                            LandscapeQueueListHeader(
                                onBackgroundColor = effectiveOnBgColor,
                                backgroundColor = sheetBgColor
                            )

                            QueueItemsList(
                                contentPadding = appSystemBarsInsets
                                    .only(WindowInsetsSides.Bottom + WindowInsetsSides.End)
                                    .add(WindowInsets(bottom = ListItemHeight + if (selection) 88.dp else 12.dp))
                                    .asPaddingValues(),
                                modifier = Modifier.weight(1f)
                            )
                        }

                        QueueOverlays(bottomInsetPadding = systemBottomInset)
                    }
                }
            } else {
                Column(modifier = Modifier.fillMaxSize()) {
                    CurrentSongHeader(
                        mediaMetadata = resolvedQueueHeaderMetadata,
                        liked = currentSong?.song?.liked == true,
                        repeatMode = repeatMode,
                        shuffleModeEnabled = shuffleModeEnabled,
                        locked = locked,
                        songCount = queueWindows.size,
                        queueDuration = queueLength,
                        backgroundColor = sheetBgColor,
                        onBackgroundColor = effectiveOnBgColor,
                        onToggleLike = onToggleLikeClick,
                        onMenuClick = onMenuClickAction,
                        onClearQueueClick = onClearQueueAction,
                        onRepeatClick = onRepeatAction,
                        onShuffleClick = onShuffleAction,
                        onLockClick = onLockAction
                    )

                    QueueItemsList(
                        contentPadding = appSystemBarsInsets
                            .only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal)
                            .add(WindowInsets(bottom = ListItemHeight + if (selection) 88.dp else 8.dp))
                            .asPaddingValues(),
                        modifier = Modifier.weight(1f)
                    )
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    QueueOverlays(bottomInsetPadding = systemBottomInset)
                }
            }
        }
    }
}

@Composable
private fun QueueSelectionFloatingToolbar(
    allSelected: Boolean,
    pureBlack: Boolean,
    onClose: () -> Unit,
    onToggleSelectAll: () -> Unit,
    onMenuAction: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    HorizontalFloatingToolbar(
        expanded = true,
        modifier = modifier.widthIn(max = 420.dp),
        floatingActionButton = {
            FloatingToolbarDefaults.VibrantFloatingActionButton(
                onClick = onClose,
                containerColor = if (pureBlack) Color.White.copy(0.12f) else cs.surfaceContainerHighest,
                contentColor = if (pureBlack) Color.White else cs.onSurface
            ) {
                Icon(painterResource(R.drawable.close), null, modifier = Modifier.size(22.dp))
            }
        },
        colors = FloatingToolbarDefaults.standardFloatingToolbarColors(
            toolbarContainerColor = if (pureBlack) Color.Black else cs.surfaceContainerHigh
        )
    ) {
        Row(
            modifier = Modifier.heightIn(min = 56.dp).padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            QueueSelectionToolbarAction(
                icon = if (allSelected) R.drawable.deselect else R.drawable.select_all,
                desc = null,
                onClick = onToggleSelectAll,
                tint = if (pureBlack) Color.White else cs.onSurface
            )
            QueueSelectionToolbarAction(
                icon = R.drawable.more_vert,
                desc = null,
                onClick = onMenuAction,
                tint = cs.primary
            )
            QueueSelectionToolbarAction(
                icon = R.drawable.delete,
                desc = stringResource(R.string.delete),
                onClick = onDelete,
                tint = cs.error
            )
        }
    }
}

@Composable
private fun QueueSelectionToolbarAction(
    icon: Int,
    desc: String?,
    onClick: () -> Unit,
    tint: Color
) = IconButton(onClick = onClick, modifier = Modifier.size(48.dp)) {
    Icon(painterResource(icon), desc, modifier = Modifier.size(22.dp), tint = tint)
}

@Composable
fun CurrentSongHeader(
    mediaMetadata: MediaMetadata?,
    liked: Boolean,
    repeatMode: Int,
    shuffleModeEnabled: Boolean,
    locked: Boolean,
    songCount: Int,
    queueDuration: Int,
    backgroundColor: Color,
    onBackgroundColor: Color,
    onToggleLike: () -> Unit,
    onMenuClick: () -> Unit,
    onClearQueueClick: () -> Unit,
    onRepeatClick: () -> Unit,
    onShuffleClick: () -> Unit,
    onLockClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(backgroundColor)
            .windowInsetsPadding(rememberAppSystemBarsInsets().only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
            .padding(horizontal = 16.dp)
            .padding(top = 20.dp, bottom = 8.dp)
    ) {
        Box(
            modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .width(48.dp)
                    .height(5.dp)
                    .clip(RoundedCornerShape(2.5.dp))
                    .background(onBackgroundColor.copy(0.4f))
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            AsyncImage(
                model = mediaMetadata?.thumbnailUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(onBackgroundColor.copy(0.06f))
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    mediaMetadata?.title ?: "",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = onBackgroundColor
                )
                Text(
                    mediaMetadata?.artists?.joinToString(", ") { it.name } ?: "",
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = onBackgroundColor.copy(0.6f)
                )
            }
            IconButton(
                onClick = onToggleLike,
                modifier = Modifier.size(48.dp),
                colors = IconButtonDefaults.iconButtonColors(contentColor = if (liked) MaterialTheme.colorScheme.primary else onBackgroundColor)
            ) {
                Icon(
                    painterResource(if (liked) R.drawable.favorite else R.drawable.favorite_border),
                    contentDescription = stringResource(R.string.like),
                    modifier = Modifier.size(26.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(onBackgroundColor.copy(0.06f))
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onLockClick,
                    modifier = Modifier.size(40.dp),
                    colors = IconButtonDefaults.iconButtonColors(contentColor = onBackgroundColor.copy(0.7f))
                ) {
                    Icon(painterResource(if (locked) R.drawable.lock else R.drawable.lock_open), null, modifier = Modifier.size(20.dp))
                }
                IconButton(
                    onClick = onMenuClick,
                    modifier = Modifier.size(40.dp),
                    colors = IconButtonDefaults.iconButtonColors(contentColor = onBackgroundColor.copy(0.7f))
                ) {
                    Icon(painterResource(R.drawable.more_vert), null, modifier = Modifier.size(20.dp))
                }
                IconButton(
                    onClick = onClearQueueClick,
                    modifier = Modifier.size(40.dp),
                    colors = IconButtonDefaults.iconButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Icon(painterResource(R.drawable.delete), null, modifier = Modifier.size(20.dp))
                }
            }
            Text(
                pluralStringResource(R.plurals.n_song, songCount, songCount) + "  •  " + makeTimeString(queueDuration * 1000L),
                style = MaterialTheme.typography.labelMedium,
                color = onBackgroundColor.copy(0.55f),
                modifier = Modifier.padding(end = 14.dp)
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val uc = ToggleButtonDefaults.colors(containerColor = onBackgroundColor.copy(0.12f), contentColor = onBackgroundColor)
            val cc = ToggleButtonDefaults.colors(checkedContainerColor = onBackgroundColor.copy(0.22f), checkedContentColor = onBackgroundColor)

            ToggleButton(
                checked = shuffleModeEnabled,
                onCheckedChange = { onShuffleClick() },
                modifier = Modifier.weight(1f).height(48.dp),
                shapes = ButtonGroupDefaults.connectedLeadingButtonShapes(),
                colors = if (shuffleModeEnabled) cc else uc
            ) {
                Icon(painterResource(R.drawable.shuffle), contentDescription = stringResource(R.string.shuffle), modifier = Modifier.size(22.dp))
            }
            ToggleButton(
                checked = repeatMode != Player.REPEAT_MODE_OFF,
                onCheckedChange = { onRepeatClick() },
                modifier = Modifier.weight(1f).height(48.dp),
                shapes = ButtonGroupDefaults.connectedTrailingButtonShapes(),
                colors = if (repeatMode != Player.REPEAT_MODE_OFF) cc else uc
            ) {
                Icon(
                    painterResource(
                        when (repeatMode) {
                            Player.REPEAT_MODE_ONE -> R.drawable.repeat_one
                            else -> R.drawable.repeat
                        }
                    ),
                    null,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        Text(stringResource(R.string.continue_playing), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = onBackgroundColor)
        Spacer(modifier = Modifier.height(2.dp))
        Text(stringResource(R.string.autoplaying_similar_content), style = MaterialTheme.typography.bodySmall, color = onBackgroundColor.copy(0.5f))
        Spacer(modifier = Modifier.height(12.dp))
        HorizontalDivider(color = onBackgroundColor.copy(0.08f), thickness = 1.dp)
    }
}

@Composable
private fun LandscapeQueueInfoPane(
    mediaMetadata: MediaMetadata?,
    liked: Boolean,
    repeatMode: Int,
    shuffleModeEnabled: Boolean,
    locked: Boolean,
    songCount: Int,
    queueDuration: Int,
    backgroundColor: Color,
    onBackgroundColor: Color,
    onToggleLike: () -> Unit,
    onMenuClick: () -> Unit,
    onClearQueueClick: () -> Unit,
    onRepeatClick: () -> Unit,
    onShuffleClick: () -> Unit,
    onLockClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .background(backgroundColor)
            .windowInsetsPadding(
                rememberAppSystemBarsInsets().only(
                    WindowInsetsSides.Top + WindowInsetsSides.Start + WindowInsetsSides.Bottom
                )
            )
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .width(44.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(onBackgroundColor.copy(0.38f))
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            AsyncImage(
                model = mediaMetadata?.thumbnailUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(onBackgroundColor.copy(0.06f))
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    mediaMetadata?.title ?: "",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    color = onBackgroundColor
                )
                Text(
                    mediaMetadata?.artists?.joinToString(", ") { it.name } ?: "",
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = onBackgroundColor.copy(0.65f)
                )
            }
            IconButton(
                onClick = onToggleLike,
                modifier = Modifier.size(48.dp),
                colors = IconButtonDefaults.iconButtonColors(
                    contentColor = if (liked) MaterialTheme.colorScheme.primary else onBackgroundColor
                )
            ) {
                Icon(
                    painterResource(if (liked) R.drawable.favorite else R.drawable.favorite_border),
                    contentDescription = stringResource(R.string.like),
                    modifier = Modifier.size(24.dp)
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(onBackgroundColor.copy(0.06f))
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onLockClick,
                    modifier = Modifier.size(40.dp),
                    colors = IconButtonDefaults.iconButtonColors(contentColor = onBackgroundColor.copy(0.75f))
                ) {
                    Icon(
                        painterResource(if (locked) R.drawable.lock else R.drawable.lock_open),
                        contentDescription = if (locked) stringResource(R.string.unlock_queue) else stringResource(R.string.lock_queue),
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(
                    onClick = onMenuClick,
                    modifier = Modifier.size(40.dp),
                    colors = IconButtonDefaults.iconButtonColors(contentColor = onBackgroundColor.copy(0.75f))
                ) {
                    Icon(
                        painterResource(R.drawable.more_vert),
                        contentDescription = stringResource(R.string.more_options),
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(
                    onClick = onClearQueueClick,
                    modifier = Modifier.size(40.dp),
                    colors = IconButtonDefaults.iconButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Icon(
                        painterResource(R.drawable.delete),
                        contentDescription = stringResource(R.string.delete),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Text(
                pluralStringResource(R.plurals.n_song, songCount, songCount) + "  •  " + makeTimeString(queueDuration * 1000L),
                style = MaterialTheme.typography.labelMedium,
                color = onBackgroundColor.copy(0.6f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(end = 12.dp)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val uc = ToggleButtonDefaults.colors(containerColor = onBackgroundColor.copy(0.12f), contentColor = onBackgroundColor)
            val cc = ToggleButtonDefaults.colors(checkedContainerColor = onBackgroundColor.copy(0.22f), checkedContentColor = onBackgroundColor)

            ToggleButton(
                checked = shuffleModeEnabled,
                onCheckedChange = { onShuffleClick() },
                modifier = Modifier.weight(1f).height(48.dp),
                shapes = ButtonGroupDefaults.connectedLeadingButtonShapes(),
                colors = if (shuffleModeEnabled) cc else uc
            ) {
                Icon(painterResource(R.drawable.shuffle), contentDescription = stringResource(R.string.shuffle), modifier = Modifier.size(22.dp))
            }
            ToggleButton(
                checked = repeatMode != Player.REPEAT_MODE_OFF,
                onCheckedChange = { onRepeatClick() },
                modifier = Modifier.weight(1f).height(48.dp),
                shapes = ButtonGroupDefaults.connectedTrailingButtonShapes(),
                colors = if (repeatMode != Player.REPEAT_MODE_OFF) cc else uc
            ) {
                Icon(
                    painterResource(
                        when (repeatMode) {
                            Player.REPEAT_MODE_ONE -> R.drawable.repeat_one
                            else -> R.drawable.repeat
                        }
                    ),
                    contentDescription = stringResource(R.string.repeat),
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
private fun LandscapeQueueListHeader(
    onBackgroundColor: Color,
    backgroundColor: Color
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(backgroundColor)
            .windowInsetsPadding(rememberAppSystemBarsInsets().only(WindowInsetsSides.Top + WindowInsetsSides.End))
            .padding(horizontal = 16.dp)
            .padding(top = 14.dp, bottom = 10.dp)
    ) {
        Text(
            text = stringResource(R.string.continue_playing),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = onBackgroundColor
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = stringResource(R.string.autoplaying_similar_content),
            style = MaterialTheme.typography.bodySmall,
            color = onBackgroundColor.copy(0.55f)
        )
        Spacer(modifier = Modifier.height(10.dp))
        HorizontalDivider(color = onBackgroundColor.copy(0.08f), thickness = 1.dp)
    }
}

@Composable
fun ItemWithGlowingIcon() {
    val t = rememberInfiniteTransition("glowingIcon")
    val s by t.animateFloat(1f, 1.15f, infiniteRepeatable(tween(2000, easing = FastOutSlowInEasing), RepeatMode.Reverse), "scale")
    val a by t.animateFloat(0.3f, 0.7f, infiniteRepeatable(tween(2000, easing = FastOutSlowInEasing), RepeatMode.Reverse), "alpha")

    Card(
        modifier = Modifier.fillMaxWidth().padding(16.dp, 8.dp),
        shape = RoundedCornerShape(28.dp),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box {
                Icon(
                    painterResource(R.drawable.ia_icon),
                    null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(30.dp).scale(s).alpha(a)
                )
            }
            Spacer(modifier = Modifier.width(16.dp))
            Text(
                stringResource(R.string.similar_content),
                fontSize = 16.sp,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                fontFamily = FontFamily.SansSerif,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
