@file:OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class,
    ExperimentalFoundationApi::class,
)

package com.cgens67.avidtune.ui.player

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.media3.common.Player
import androidx.media3.common.Timeline
import androidx.media3.exoplayer.source.ShuffleOrder.DefaultShuffleOrder
import androidx.navigation.NavController
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.cgens67.avidtune.LocalPlayerConnection
import com.cgens67.avidtune.R
import com.cgens67.avidtune.constants.QueueEditLockKey
import com.cgens67.avidtune.extensions.metadata
import com.cgens67.avidtune.extensions.move
import com.cgens67.avidtune.extensions.toggleRepeatMode
import com.cgens67.avidtune.rememberAppSystemBarsInsets
import com.cgens67.avidtune.together.TogetherRole
import com.cgens67.avidtune.together.TogetherSessionState
import com.cgens67.avidtune.ui.component.BottomSheetState
import com.cgens67.avidtune.ui.component.LocalBottomSheetPageState
import com.cgens67.avidtune.ui.component.LocalMenuState
import com.cgens67.avidtune.ui.component.SafeSwipeToDismissBox
import com.cgens67.avidtune.ui.component.SleepTimerSheet
import com.cgens67.avidtune.ui.component.rememberSafeSwipeToDismissBoxState
import com.cgens67.avidtune.ui.menu.PlayerMenu
import com.cgens67.avidtune.ui.menu.ShowMediaInfo
import com.cgens67.avidtune.ui.utils.resize
import com.cgens67.avidtune.utils.makeTimeString
import com.cgens67.avidtune.utils.rememberPreference
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

@Composable
internal fun QueueV4(
    navController: NavController,
    playerBottomSheetState: BottomSheetState,
    waveColors: WaveThemeColors,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler { onClose() }

    val playerConnection = LocalPlayerConnection.current ?: return
    val menuState = LocalMenuState.current
    val bottomSheetPageState = LocalBottomSheetPageState.current
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val appSystemBarsInsets = rememberAppSystemBarsInsets()

    val queueWindows by playerConnection.queueWindows.collectAsState()
    val currentWindowIndex by playerConnection.currentWindowIndex.collectAsState()
    val shuffleModeEnabled by playerConnection.shuffleModeEnabled.collectAsState()
    val repeatMode by playerConnection.repeatMode.collectAsState()
    val isPlaying by playerConnection.isPlaying.collectAsState()
    val queueTitle by playerConnection.queueTitle.collectAsState()

    val togetherSessionState by playerConnection.service.togetherSessionState.collectAsState()
    val isGuest = (togetherSessionState as? TogetherSessionState.Joined)?.role is TogetherRole.Guest

    var locked by rememberPreference(QueueEditLockKey, true)
    val isQueueEffectivelyLocked = locked || isGuest

    val sleepTimer = playerConnection.service.sleepTimer
    var showSleepTimerSheet by remember { mutableStateOf(false) }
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

    val mutableQueueWindows = remember { mutableStateListOf<Timeline.Window>() }
    var dragInfo by remember { mutableStateOf<Pair<Int, Int>?>(null) }

    val currentPlayingWindow = remember(currentWindowIndex, queueWindows) {
        queueWindows.getOrNull(currentWindowIndex)
    }
    val currentPlayingUid = currentPlayingWindow?.uid

    val lazyListState = rememberLazyListState()
    val reorderableState = rememberReorderableLazyListState(
        lazyListState = lazyListState,
        scrollThresholdPadding = PaddingValues(top = 24.dp, bottom = 24.dp),
    ) { from, to ->
        if (mutableQueueWindows.isNotEmpty()) {
            val existing = dragInfo
            dragInfo = if (existing == null) from.index to to.index else existing.first to to.index
            val safeFrom = from.index.coerceIn(0, mutableQueueWindows.lastIndex)
            val safeTo = to.index.coerceIn(0, mutableQueueWindows.lastIndex)
            mutableQueueWindows.move(safeFrom, safeTo)
        }
    }

    LaunchedEffect(queueWindows) {
        if (!reorderableState.isAnyItemDragging && dragInfo == null) {
            mutableQueueWindows.apply {
                clear()
                addAll(queueWindows)
            }
        }
    }

    LaunchedEffect(currentWindowIndex) {
        if (currentWindowIndex in mutableQueueWindows.indices && !reorderableState.isAnyItemDragging) {
            lazyListState.scrollToItem(currentWindowIndex)
        }
    }

    LaunchedEffect(reorderableState.isAnyItemDragging) {
        if (!reorderableState.isAnyItemDragging) {
            dragInfo?.let { (from, to) ->
                if (queueWindows.isNotEmpty()) {
                    val safeFrom = from.coerceIn(0, queueWindows.lastIndex)
                    val safeTo = to.coerceIn(0, queueWindows.lastIndex)
                    if (safeFrom != safeTo) {
                        if (!shuffleModeEnabled) {
                            playerConnection.player.moveMediaItem(safeFrom, safeTo)
                        } else {
                            playerConnection.player.setShuffleOrder(
                                DefaultShuffleOrder(
                                    queueWindows.map { it.firstPeriodIndex }
                                        .toMutableList()
                                        .move(safeFrom, safeTo)
                                        .toIntArray(),
                                    System.currentTimeMillis(),
                                )
                            )
                        }
                    }
                }
                dragInfo = null
            }
        }
    }

    val timerBadgeText = when {
        !sleepTimerEnabled -> null
        sleepTimer.songsRemaining > 1 -> "${sleepTimer.songsRemaining}♪"
        sleepTimer.pauseWhenSongEnd || sleepTimer.songsRemaining == 1 -> makeTimeString(sleepTimerTimeLeft.coerceAtLeast(0L))
        else -> makeTimeString(sleepTimerTimeLeft.coerceAtLeast(0L))
    }

    val backdropBrush = remember(waveColors.backdropTop, waveColors.backdropBottom) {
        if (waveColors.backdropTop != Color.Transparent) {
            Brush.verticalGradient(listOf(waveColors.backdropTop, waveColors.backdropBottom))
        } else {
            Brush.verticalGradient(
                listOf(
                    Color(0xFF0E0D0B).copy(alpha = 0.96f),
                    Color(0xFF090807).copy(alpha = 0.98f),
                )
            )
        }
    }

    val nowPlayingMeta = currentPlayingWindow?.mediaItem?.metadata

    @Composable
    fun QueueHeaderInfo(showCloseButton: Boolean, modifier: Modifier = Modifier) {
        Row(
            modifier = modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = if (showCloseButton) 10.dp else 20.dp, top = 12.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = stringResource(R.string.v4_up_next),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = waveColors.primaryText,
                    )
                    if (mutableQueueWindows.isNotEmpty()) {
                        Surface(
                            color = waveColors.pillInactive,
                            shape = CircleShape,
                        ) {
                            Text(
                                text = mutableQueueWindows.size.toString(),
                                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.SemiBold,
                                color = waveColors.secondaryText,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
                if (!queueTitle.isNullOrBlank()) {
                    Text(
                        text = "${stringResource(R.string.playing_from)} $queueTitle",
                        style = MaterialTheme.typography.bodySmall,
                        color = waveColors.secondaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (showCloseButton) {
                IconButton(
                    onClick = onClose,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("queue_v4_close_button"),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.close),
                        contentDescription = stringResource(R.string.close),
                        tint = waveColors.primaryText,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }
        }
    }

    @Composable
    fun NowPlayingCard(modifier: Modifier = Modifier) {
        if (nowPlayingMeta == null) return
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = waveColors.pillInactive.copy(alpha = 0.9f),
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 6.dp)
                .border(
                    width = 0.75.dp,
                    color = waveColors.waveActive.copy(alpha = 0.25f),
                    shape = RoundedCornerShape(24.dp),
                ),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFF1F1D1B)),
                ) {
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(nowPlayingMeta.thumbnailUrl?.resize(256, 256))
                            .memoryCachePolicy(CachePolicy.ENABLED)
                            .diskCachePolicy(CachePolicy.ENABLED)
                            .crossfade(true)
                            .build(),
                        contentDescription = stringResource(R.string.cover_art),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        WaveMiniBars(
                            isPlaying = isPlaying,
                            color = waveColors.waveActive,
                            modifier = Modifier.size(width = 16.dp, height = 12.dp),
                        )
                        Text(
                            text = nowPlayingMeta.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = waveColors.primaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE),
                        )
                    }
                    Text(
                        text = nowPlayingMeta.artists.joinToString(", ") { it.name },
                        style = MaterialTheme.typography.bodySmall,
                        color = waveColors.secondaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.width(8.dp))
                val playInteraction = remember { MutableInteractionSource() }
                val playPressed by playInteraction.collectIsPressedAsState()
                val playScale by animateFloatAsState(
                    targetValue = if (playPressed) 0.90f else 1f,
                    animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                    label = "queueV4PlayScale",
                )
                val playCorner by animateDpAsState(
                    targetValue = when {
                        playPressed -> 12.dp
                        isPlaying -> 16.dp
                        else -> 24.dp
                    },
                    animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                    label = "queueV4PlayCorner",
                )
                val queuePlaySpatial = MaterialTheme.motionScheme.fastSpatialSpec<Float>()
                val queuePlayEffects = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
                val playShape = RoundedCornerShape(playCorner)

                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .scale(playScale)
                        .shadow(elevation = 4.dp, shape = playShape, clip = false)
                        .clip(playShape)
                        .background(waveColors.podSurface)
                        .clickable(
                            interactionSource = playInteraction,
                            indication = androidx.compose.material3.ripple(),
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                                playerConnection.togglePlayPause()
                            },
                        )
                        .testTag("queue_v4_play_pause_button"),
                    contentAlignment = Alignment.Center,
                ) {
                    AnimatedContent(
                        targetState = isPlaying,
                        transitionSpec = {
                            (scaleIn(queuePlaySpatial, initialScale = 0.62f) + fadeIn(queuePlayEffects)) togetherWith
                                (scaleOut(queuePlaySpatial, targetScale = 0.62f) + fadeOut(queuePlayEffects))
                        },
                        label = "queueV4PlayIconMorph",
                    ) { playing ->
                        Icon(
                            painter = painterResource(if (playing) R.drawable.pause else R.drawable.play),
                            contentDescription = stringResource(if (playing) R.string.pause_action else R.string.play),
                            tint = waveColors.podIcon,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }
        }
    }

    @Composable
    fun ShufflePill(modifier: Modifier = Modifier) {
        val pillIconSpatial = MaterialTheme.motionScheme.fastSpatialSpec<Float>()
        val pillIconEffects = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
        QueueWavePill(
            active = shuffleModeEnabled,
            enabled = !isGuest,
            waveColors = waveColors,
            onClick = { playerConnection.player.shuffleModeEnabled = !shuffleModeEnabled },
            modifier = modifier.testTag("queue_v4_shuffle_button"),
        ) { fg ->
            AnimatedContent(
                targetState = shuffleModeEnabled,
                transitionSpec = {
                    (scaleIn(pillIconSpatial, initialScale = 0.65f) + fadeIn(pillIconEffects)) togetherWith
                        (scaleOut(pillIconSpatial, targetScale = 0.65f) + fadeOut(pillIconEffects))
                },
                label = "queueV4ShuffleIcon",
            ) { on ->
                Icon(
                    painter = painterResource(if (on) R.drawable.shuffle_on else R.drawable.shuffle),
                    contentDescription = stringResource(R.string.shuffle),
                    tint = fg,
                    modifier = Modifier.size(19.dp),
                )
            }
        }
    }

    @Composable
    fun RepeatPill(modifier: Modifier = Modifier) {
        val pillIconSpatial = MaterialTheme.motionScheme.fastSpatialSpec<Float>()
        val pillIconEffects = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
        QueueWavePill(
            active = repeatMode != Player.REPEAT_MODE_OFF,
            enabled = !isGuest,
            waveColors = waveColors,
            onClick = { playerConnection.player.toggleRepeatMode() },
            modifier = modifier.testTag("queue_v4_repeat_button"),
        ) { fg ->
            AnimatedContent(
                targetState = repeatMode,
                transitionSpec = {
                    (scaleIn(pillIconSpatial, initialScale = 0.65f) + fadeIn(pillIconEffects)) togetherWith
                        (scaleOut(pillIconSpatial, targetScale = 0.65f) + fadeOut(pillIconEffects))
                },
                label = "queueV4RepeatIcon",
            ) { mode ->
                Icon(
                    painter = painterResource(
                        when (mode) {
                            Player.REPEAT_MODE_ONE -> R.drawable.repeat_one_on
                            Player.REPEAT_MODE_ALL -> R.drawable.repeat_on
                            else -> R.drawable.repeat
                        }
                    ),
                    contentDescription = stringResource(R.string.repeat),
                    tint = fg,
                    modifier = Modifier.size(19.dp),
                )
            }
        }
    }

    @Composable
    fun LockPill(modifier: Modifier = Modifier) {
        val pillIconSpatial = MaterialTheme.motionScheme.fastSpatialSpec<Float>()
        val pillIconEffects = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
        QueueWavePill(
            active = !locked && !isGuest,
            enabled = !isGuest,
            waveColors = waveColors,
            onClick = { locked = !locked },
            modifier = modifier.testTag("queue_v4_lock_button"),
        ) { fg ->
            AnimatedContent(
                targetState = isQueueEffectivelyLocked,
                transitionSpec = {
                    (scaleIn(pillIconSpatial, initialScale = 0.65f) + fadeIn(pillIconEffects)) togetherWith
                        (scaleOut(pillIconSpatial, targetScale = 0.65f) + fadeOut(pillIconEffects))
                },
                label = "queueV4LockIcon",
            ) { isLocked ->
                Icon(
                    painter = painterResource(if (isLocked) R.drawable.lock else R.drawable.lock_open),
                    contentDescription = stringResource(
                        if (isLocked) R.string.unlock_queue else R.string.lock_queue
                    ),
                    tint = fg,
                    modifier = Modifier.size(19.dp),
                )
            }
        }
    }

    @Composable
    fun TimerPill(modifier: Modifier = Modifier) {
        QueueWavePill(
            active = sleepTimerEnabled,
            enabled = !isGuest,
            waveColors = waveColors,
            onClick = { showSleepTimerSheet = true },
            modifier = modifier.testTag("queue_v4_timer_button"),
        ) { fg ->
            Icon(
                painter = painterResource(R.drawable.bedtime),
                contentDescription = stringResource(R.string.sleep_timer),
                tint = fg,
                modifier = Modifier.size(18.dp),
            )
            if (timerBadgeText != null) {
                Spacer(Modifier.width(5.dp))
                Text(
                    text = timerBadgeText,
                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.SemiBold,
                    color = fg,
                    maxLines = 1,
                )
            }
        }
    }

    @Composable
    fun QueueList(
        contentPadding: PaddingValues,
        modifier: Modifier = Modifier,
    ) {
        LazyColumn(
            state = lazyListState,
            contentPadding = contentPadding,
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = modifier
                .clipToBounds()
                .fillMaxWidth(),
        ) {
            itemsIndexed(
                items = mutableQueueWindows,
                key = { _, item -> item.uid.hashCode() },
            ) { _, window ->
                val metadata = window.mediaItem.metadata ?: return@itemsIndexed
                val isActive = window.uid == currentPlayingUid

                ReorderableItem(
                    state = reorderableState,
                    key = window.uid.hashCode(),
                ) { isDragging ->
                    val dismissBoxState = rememberSafeSwipeToDismissBoxState(
                        positionalThreshold = { totalDistance -> totalDistance * 0.6f },
                    )
                    var processedDismiss by remember { mutableStateOf(false) }

                    LaunchedEffect(dismissBoxState.currentValue) {
                        val dv = dismissBoxState.currentValue
                        if (!processedDismiss && dv == SwipeToDismissBoxValue.EndToStart) {
                            processedDismiss = true
                            playerConnection.player.removeMediaItem(window.firstPeriodIndex)
                        }
                        if (dv == SwipeToDismissBoxValue.Settled) {
                            processedDismiss = false
                        }
                    }

                    val rowCard: @Composable () -> Unit = {
                        val rowBg by animateColorAsState(
                            targetValue = when {
                                isDragging -> waveColors.pillActive.copy(alpha = 0.22f)
                                isActive -> waveColors.waveActive.copy(alpha = 0.16f)
                                else -> waveColors.pillInactive.copy(alpha = 0.45f)
                            },
                            animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                            label = "v4QueueRowBg",
                        )
                        val rowScale by animateFloatAsState(
                            targetValue = if (isDragging) 1.03f else 1f,
                            animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                            label = "v4QueueRowScale",
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .zIndex(if (isDragging) 1f else 0f)
                                .scale(rowScale)
                                .clip(RoundedCornerShape(18.dp))
                                .background(rowBg)
                                .then(
                                    if (isActive) {
                                        Modifier.border(
                                            0.75.dp,
                                            waveColors.waveActive.copy(alpha = 0.35f),
                                            RoundedCornerShape(18.dp),
                                        )
                                    } else {
                                        Modifier
                                    }
                                )
                                .clickable(enabled = !isGuest) {
                                    haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                                    playerConnection.seekToQueueItem(window.firstPeriodIndex)
                                }
                                .padding(start = 10.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(RoundedCornerShape(13.dp))
                                    .background(Color(0xFF1F1D1B)),
                                contentAlignment = Alignment.Center,
                            ) {
                                AsyncImage(
                                    model = ImageRequest.Builder(context)
                                        .data(metadata.thumbnailUrl?.resize(180, 180))
                                        .memoryCachePolicy(CachePolicy.ENABLED)
                                        .diskCachePolicy(CachePolicy.ENABLED)
                                        .crossfade(true)
                                        .build(),
                                    contentDescription = stringResource(R.string.cover_art),
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                                if (isActive) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(Color.Black.copy(alpha = 0.48f)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        WaveMiniBars(
                                            isPlaying = isPlaying,
                                            color = Color.White,
                                            modifier = Modifier.size(width = 18.dp, height = 14.dp),
                                        )
                                    }
                                }
                            }

                            Spacer(Modifier.width(12.dp))

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = metadata.title,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isActive) waveColors.waveActive else waveColors.primaryText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = metadata.artists.joinToString(", ") { it.name },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = waveColors.secondaryText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }

                            IconButton(
                                onClick = {
                                    menuState.show {
                                        PlayerMenu(
                                            mediaMetadata = metadata,
                                            navController = navController,
                                            playerBottomSheetState = playerBottomSheetState,
                                            isQueueTrigger = true,
                                            onShowDetailsDialog = {
                                                bottomSheetPageState.show {
                                                    ShowMediaInfo(window.mediaItem.mediaId) {
                                                        bottomSheetPageState.dismiss()
                                                    }
                                                }
                                            },
                                            onDismiss = menuState::dismiss,
                                        )
                                    }
                                },
                                modifier = Modifier.size(48.dp),
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.more_vert),
                                    contentDescription = stringResource(R.string.more_options),
                                    tint = waveColors.secondaryText,
                                    modifier = Modifier.size(20.dp),
                                )
                            }

                            if (!isQueueEffectivelyLocked) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .draggableHandle(),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.drag_handle),
                                        contentDescription = stringResource(R.string.drag_to_reorder),
                                        tint = waveColors.secondaryText,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                        }
                    }

                    if (isQueueEffectivelyLocked || isDragging) {
                        rowCard()
                    } else {
                        SafeSwipeToDismissBox(
                            state = dismissBoxState,
                            enableDismissFromStartToEnd = false,
                            backgroundContent = {
                                val bg by animateColorAsState(
                                    targetValue = if (dismissBoxState.targetValue == SwipeToDismissBoxValue.Settled) {
                                        Color.Transparent
                                    } else {
                                        MaterialTheme.colorScheme.error
                                    },
                                    animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                                    label = "v4DismissBg",
                                )
                                val iconAlpha by animateFloatAsState(
                                    targetValue = if (dismissBoxState.targetValue != SwipeToDismissBoxValue.Settled) 1f else 0f,
                                    animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                                    label = "v4DismissIconAlpha",
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(bg),
                                    contentAlignment = Alignment.CenterEnd,
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.delete),
                                        contentDescription = stringResource(R.string.delete),
                                        tint = MaterialTheme.colorScheme.onError,
                                        modifier = Modifier
                                            .padding(end = 20.dp)
                                            .alpha(iconAlpha)
                                            .size(22.dp),
                                    )
                                }
                            },
                            content = { rowCard() },
                        )
                    }
                }
            }
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(backdropBrush),
    ) {
        val isWideLandscape = maxWidth > maxHeight && maxWidth >= 560.dp

        if (isWideLandscape) {
            Row(modifier = Modifier.fillMaxSize()) {
                // Left pane: Header + Now Playing card + 2x2 action pills
                Column(
                    modifier = Modifier
                        .weight(0.42f)
                        .fillMaxHeight()
                        .windowInsetsPadding(
                            appSystemBarsInsets.only(
                                WindowInsetsSides.Top + WindowInsetsSides.Start + WindowInsetsSides.Bottom
                            )
                        )
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    QueueHeaderInfo(showCloseButton = false)
                    NowPlayingCard()

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            ShufflePill(modifier = Modifier.weight(1f))
                            RepeatPill(modifier = Modifier.weight(1f))
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            LockPill(modifier = Modifier.weight(1f))
                            TimerPill(modifier = Modifier.weight(1f))
                        }
                    }
                }

                VerticalDivider(
                    thickness = 1.dp,
                    color = waveColors.pillInactive.copy(alpha = 0.65f),
                )

                // Right pane: Close control + full-height reorderable queue list
                Column(
                    modifier = Modifier
                        .weight(0.58f)
                        .fillMaxHeight()
                        .windowInsetsPadding(
                            appSystemBarsInsets.only(
                                WindowInsetsSides.Top + WindowInsetsSides.End + WindowInsetsSides.Bottom
                            )
                        ),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 8.dp, top = 6.dp, bottom = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = stringResource(R.string.continue_playing),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = waveColors.secondaryText,
                        )
                        IconButton(
                            onClick = onClose,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("queue_v4_close_button"),
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.close),
                                contentDescription = stringResource(R.string.close),
                                tint = waveColors.primaryText,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                    }

                    QueueList(
                        contentPadding = PaddingValues(start = 12.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(appSystemBarsInsets)
                    .widthIn(max = 600.dp)
                    .align(Alignment.Center),
            ) {
                QueueHeaderInfo(showCloseButton = true)
                NowPlayingCard()

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ShufflePill(modifier = Modifier.weight(1f))
                    RepeatPill(modifier = Modifier.weight(1f))
                    LockPill(modifier = Modifier.weight(1f))
                    TimerPill(modifier = Modifier.weight(if (sleepTimerEnabled) 1.45f else 1f))
                }

                QueueList(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 32.dp),
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }

    if (showSleepTimerSheet) {
        SleepTimerSheet(
            sleepTimer = sleepTimer,
            onDismiss = { showSleepTimerSheet = false },
            currentSongRemainingMsProvider = {
                (playerConnection.player.duration - playerConnection.player.currentPosition).coerceAtLeast(0L)
            },
        )
    }
}

@Composable
private fun QueueWavePill(
    active: Boolean,
    enabled: Boolean,
    waveColors: WaveThemeColors,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable (Color) -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.92f else 1f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "v4QueuePillScale",
    )
    val corner by animateDpAsState(
        targetValue = when {
            isPressed -> 12.dp
            active -> 16.dp
            else -> 24.dp
        },
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "v4QueuePillCorner",
    )
    val bg by animateColorAsState(
        targetValue = if (active) waveColors.pillActive else waveColors.pillInactive,
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "v4QueuePillBg",
    )
    val fg by animateColorAsState(
        targetValue = if (active) waveColors.pillActiveText else waveColors.pillInactiveText,
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "v4QueuePillFg",
    )
    val shape = RoundedCornerShape(corner)

    Row(
        modifier = modifier
            .height(48.dp)
            .scale(scale)
            .clip(shape)
            .background(bg, shape)
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(),
                enabled = enabled,
                onClick = onClick,
            )
            .padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        content(fg)
    }
}
