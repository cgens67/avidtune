@file:OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class,
    UnstableApi::class,
)

package com.cgens67.avidtune.ui.screens.settings

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.media3.common.util.UnstableApi
import androidx.media3.common.util.Util
import androidx.media3.exoplayer.offline.Download
import androidx.media3.exoplayer.offline.DownloadService
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.cgens67.avidtune.LocalAudioExportManager
import com.cgens67.avidtune.LocalDatabase
import com.cgens67.avidtune.LocalDownloadUtil
import com.cgens67.avidtune.LocalPlayerAwareWindowInsets
import com.cgens67.avidtune.R
import com.cgens67.avidtune.playback.AudioExportManager
import com.cgens67.avidtune.playback.BatchExportTaskState
import com.cgens67.avidtune.playback.ExoDownloadService
import com.cgens67.avidtune.playback.SingleExportTaskState
import com.cgens67.avidtune.ui.component.BatchExportState
import com.cgens67.avidtune.ui.component.ExportState
import com.cgens67.avidtune.ui.component.IconButton as AppIconButton
import com.cgens67.avidtune.ui.utils.backToMain
import com.cgens67.avidtune.utils.ExportPhase
import java.util.Locale

private const val STOP_REASON_USER_PAUSED = 1

private sealed interface PendingCancelAction {
    data object CancelAll : PendingCancelAction
    data class CancelOfflineDownload(val id: String, val title: String) : PendingCancelAction
    data class CancelSingleExport(val songId: String, val title: String) : PendingCancelAction
    data class CancelBatchExport(val title: String) : PendingCancelAction
}

@Composable
fun OngoingDownloadsScreen(
    navController: NavController,
    scrollBehavior: TopAppBarScrollBehavior,
) {
    val context = LocalContext.current
    val database = LocalDatabase.current
    val downloadUtil = LocalDownloadUtil.current
    val audioExportManager = LocalAudioExportManager.current

    val downloadsMap by downloadUtil.downloads.collectAsState()
    val singleTasks by audioExportManager.singleTasks.collectAsState()
    val batchTask by audioExportManager.batchTask.collectAsState()

    val ongoingDownloads = remember(downloadsMap) {
        downloadsMap.values
            .filter { it.state != Download.STATE_COMPLETED }
            .sortedByDescending { it.startTimeMs }
    }
    val visibleSingleExports = remember(singleTasks) {
        singleTasks.values
            .filter { it.state != ExportState.IDLE }
            .sortedByDescending { it.isOngoing }
    }
    val visibleBatch = remember(batchTask) {
        batchTask?.takeIf { it.state != BatchExportState.CONFIGURE }
    }

    val activeOfflineCount = ongoingDownloads.count {
        it.state == Download.STATE_DOWNLOADING || it.state == Download.STATE_QUEUED || it.state == Download.STATE_RESTARTING
    }
    val pausedOfflineCount = ongoingDownloads.count { it.state == Download.STATE_STOPPED }
    val activeExportsCount = visibleSingleExports.count { it.isActive } + if (visibleBatch?.isActive == true) 1 else 0
    val pausedExportsCount = visibleSingleExports.count { it.isPaused } + if (visibleBatch?.isPaused == true) 1 else 0

    val activeTotal = activeOfflineCount + activeExportsCount
    val pausedTotal = pausedOfflineCount + pausedExportsCount
    val hasAnyStoppable = ongoingDownloads.any { it.state != Download.STATE_REMOVING } ||
        visibleSingleExports.any { it.isOngoing } ||
        (visibleBatch?.isOngoing == true)
    val hasFinishedExports = visibleSingleExports.any { !it.isOngoing } ||
        (visibleBatch != null && !visibleBatch.isOngoing)

    var pendingCancelAction by remember { mutableStateOf<PendingCancelAction?>(null) }

    val bottomPadding = LocalPlayerAwareWindowInsets.current.asPaddingValues().calculateBottomPadding() + 24.dp

    val appSystemBars = com.cgens67.avidtune.rememberAppSystemBarsInsets()
    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        contentWindowInsets = appSystemBars,
        topBar = {
            TopAppBar(
                windowInsets = appSystemBars.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
                title = {
                    Text(
                        text = stringResource(R.string.ongoing_downloads),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                    )
                },
                navigationIcon = {
                    AppIconButton(
                        onClick = navController::navigateUp,
                        onLongClick = navController::backToMain,
                        modifier = Modifier.testTag("ongoing_downloads_back_button"),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.arrow_back),
                            contentDescription = stringResource(R.string.back),
                        )
                    }
                },
                actions = {},
                scrollBehavior = scrollBehavior,
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.96f),
                ),
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = paddingValues.calculateTopPadding() + 8.dp,
                bottom = bottomPadding,
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item(key = "hero_summary") {
                OngoingSummaryHeroCard(
                    activeCount = activeTotal,
                    pausedCount = pausedTotal,
                    canPauseAll = activeTotal > 0,
                    canResumeAll = pausedTotal > 0 || ongoingDownloads.any { it.state == Download.STATE_FAILED },
                    canCancelAll = hasAnyStoppable,
                    hasFinishedExports = hasFinishedExports,
                    onClearFinished = { audioExportManager.clearFinishedExports() },
                    onPauseAll = {
                        pauseAllOfflineDownloads(context, ongoingDownloads)
                        audioExportManager.pauseAllExports()
                    },
                    onResumeAll = {
                        resumeAllOfflineDownloads(context, ongoingDownloads)
                        audioExportManager.resumeAllExports()
                    },
                    onCancelAll = {
                        pendingCancelAction = PendingCancelAction.CancelAll
                    },
                )
            }

            if (visibleBatch == null && visibleSingleExports.isEmpty() && ongoingDownloads.isEmpty()) {
                item(key = "empty_state") {
                    OngoingEmptyCard()
                }
            }

            if (visibleBatch != null || visibleSingleExports.isNotEmpty()) {
                item(key = "exports_header") {
                    SectionLabel(
                        title = stringResource(R.string.exports_section),
                        count = visibleSingleExports.size + if (visibleBatch != null) 1 else 0,
                        actionText = if (hasFinishedExports) stringResource(R.string.clear_finished) else null,
                        onAction = if (hasFinishedExports) { { audioExportManager.clearFinishedExports() } } else null,
                    )
                }

                if (visibleBatch != null) {
                    item(key = "batch_export_${visibleBatch.batchKey}") {
                        BatchExportTransferCard(
                            task = visibleBatch,
                            onOpen = {
                                audioExportManager.reopenFromNotification(AudioExportManager.TARGET_BATCH)
                            },
                            onPause = { audioExportManager.pauseBatchExport() },
                            onResume = { audioExportManager.resumeBatchExport() },
                            onStop = {
                                pendingCancelAction = PendingCancelAction.CancelBatchExport(visibleBatch.title)
                            },
                            onDismiss = { audioExportManager.resetBatchToConfigure() },
                        )
                    }
                }

                items(
                    items = visibleSingleExports,
                    key = { "single_export_${it.song.id}" },
                ) { task ->
                    SingleExportTransferCard(
                        task = task,
                        onOpen = { audioExportManager.openSingleExport(task.song) },
                        onPause = { audioExportManager.pauseSingleExport(task.song.id) },
                        onResume = { audioExportManager.resumeSingleExport(task.song.id) },
                        onStop = {
                            pendingCancelAction = PendingCancelAction.CancelSingleExport(
                                songId = task.song.id,
                                title = task.song.song.title,
                            )
                        },
                        onDismiss = { audioExportManager.resetSingleExport(task.song.id) },
                    )
                }
            }

            if (ongoingDownloads.isNotEmpty()) {
                item(key = "offline_header") {
                    SectionLabel(
                        title = stringResource(R.string.offline_downloads_section),
                        count = ongoingDownloads.size,
                    )
                }

                items(
                    items = ongoingDownloads,
                    key = { "offline_${it.request.id}" },
                ) { download ->
                    val song by database.song(download.request.id).collectAsState(initial = null)
                    val fallbackTitle = remember(download.request.id, download.request.data) {
                        runCatching { Util.fromUtf8Bytes(download.request.data) }.getOrNull()
                            ?.takeIf { it.isNotBlank() }
                            ?: download.request.id
                    }
                    OfflineDownloadTransferCard(
                        download = download,
                        title = song?.song?.title ?: fallbackTitle,
                        artist = song?.artists?.joinToString { it.name }.orEmpty(),
                        thumbnailUrl = song?.song?.thumbnailUrl,
                        onPause = {
                            DownloadService.sendSetStopReason(
                                context,
                                ExoDownloadService::class.java,
                                download.request.id,
                                STOP_REASON_USER_PAUSED,
                                false,
                            )
                        },
                        onResume = {
                            DownloadService.sendSetStopReason(
                                context,
                                ExoDownloadService::class.java,
                                download.request.id,
                                Download.STOP_REASON_NONE,
                                false,
                            )
                        },
                        onRetry = {
                            DownloadService.sendAddDownload(
                                context,
                                ExoDownloadService::class.java,
                                download.request,
                                false,
                            )
                        },
                        onStop = {
                            pendingCancelAction = PendingCancelAction.CancelOfflineDownload(
                                id = download.request.id,
                                title = song?.song?.title ?: fallbackTitle,
                            )
                        },
                    )
                }
            }
        }
    }

    pendingCancelAction?.let { action ->
        ConfirmCancelTransferDialog(
            action = action,
            onDismiss = { pendingCancelAction = null },
            onConfirm = {
                when (action) {
                    PendingCancelAction.CancelAll -> {
                        cancelAllOfflineDownloads(context, ongoingDownloads)
                        audioExportManager.cancelAllActiveExports()
                    }
                    is PendingCancelAction.CancelOfflineDownload -> {
                        DownloadService.sendRemoveDownload(
                            context,
                            ExoDownloadService::class.java,
                            action.id,
                            false,
                        )
                    }
                    is PendingCancelAction.CancelSingleExport -> {
                        audioExportManager.cancelSingleExport(action.songId)
                    }
                    is PendingCancelAction.CancelBatchExport -> {
                        audioExportManager.cancelBatchExport()
                    }
                }
                pendingCancelAction = null
            },
        )
    }
}

@Composable
private fun ConfirmCancelTransferDialog(
    action: PendingCancelAction,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    val isAll = action is PendingCancelAction.CancelAll
    val title = stringResource(
        if (isAll) R.string.cancel_all_downloads_confirm_title
        else R.string.cancel_download_confirm_title
    )
    val message = when (action) {
        PendingCancelAction.CancelAll -> stringResource(R.string.cancel_all_downloads_confirm_message)
        is PendingCancelAction.CancelOfflineDownload -> stringResource(R.string.cancel_download_confirm_message, action.title)
        is PendingCancelAction.CancelSingleExport -> stringResource(R.string.cancel_download_confirm_message, action.title)
        is PendingCancelAction.CancelBatchExport -> stringResource(R.string.cancel_download_confirm_message, action.title)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .widthIn(max = 400.dp)
                .testTag("ongoing_confirm_cancel_dialog"),
            shape = RoundedCornerShape(32.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 6.dp,
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(MaterialShapes.Cookie4Sided.toShape())
                        .background(MaterialTheme.colorScheme.errorContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.close),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.size(30.dp),
                    )
                }

                Spacer(Modifier.height(16.dp))

                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                )

                Spacer(Modifier.height(10.dp))

                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )

                Spacer(Modifier.height(22.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shapes = ButtonDefaults.shapes(),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("ongoing_dismiss_cancel_button"),
                    ) {
                        Text(
                            text = stringResource(R.string.keep_downloading),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Button(
                        onClick = onConfirm,
                        shapes = ButtonDefaults.shapes(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("ongoing_confirm_cancel_button"),
                    ) {
                        Text(
                            text = stringResource(R.string.confirm_cancel_transfer),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OngoingSummaryHeroCard(
    activeCount: Int,
    pausedCount: Int,
    canPauseAll: Boolean,
    canResumeAll: Boolean,
    canCancelAll: Boolean,
    hasFinishedExports: Boolean = false,
    onClearFinished: () -> Unit = {},
    onPauseAll: () -> Unit,
    onResumeAll: () -> Unit,
    onCancelAll: () -> Unit,
) {
    Card(
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.download),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(24.dp),
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.ongoing_downloads_active_count, activeCount, pausedCount),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = stringResource(R.string.ongoing_downloads_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (canPauseAll || canResumeAll || canCancelAll) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
                ) {
                    FilledTonalButton(
                        onClick = onPauseAll,
                        enabled = canPauseAll,
                        shapes = ButtonDefaults.shapes(
                            shape = RoundedCornerShape(topStart = 20.dp, bottomStart = 20.dp, topEnd = 6.dp, bottomEnd = 6.dp),
                            pressedShape = RoundedCornerShape(12.dp),
                        ),
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
                        modifier = Modifier.weight(1f).testTag("ongoing_pause_all_button"),
                    ) {
                        Text(
                            text = stringResource(R.string.pause_all),
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    FilledTonalButton(
                        onClick = onResumeAll,
                        enabled = canResumeAll,
                        shapes = ButtonDefaults.shapes(
                            shape = RoundedCornerShape(6.dp),
                            pressedShape = RoundedCornerShape(12.dp),
                        ),
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
                        modifier = Modifier.weight(1f).testTag("ongoing_resume_all_button"),
                    ) {
                        Text(
                            text = stringResource(R.string.resume_all),
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    OutlinedButton(
                        onClick = onCancelAll,
                        enabled = canCancelAll,
                        shapes = ButtonDefaults.shapes(
                            shape = RoundedCornerShape(topStart = 6.dp, bottomStart = 6.dp, topEnd = 20.dp, bottomEnd = 20.dp),
                            pressedShape = RoundedCornerShape(12.dp),
                        ),
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.weight(1f).testTag("ongoing_cancel_all_button"),
                    ) {
                        Text(
                            text = stringResource(R.string.cancel_all),
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            if (hasFinishedExports) {
                OutlinedButton(
                    onClick = onClearFinished,
                    shapes = ButtonDefaults.shapes(),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ongoing_downloads_clear_finished"),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.clear_all),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.clear_finished),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionLabel(
    title: String,
    count: Int,
    actionText: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (actionText != null && onAction != null) {
                TextButton(
                    onClick = onAction,
                    shapes = ButtonDefaults.shapes(),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.testTag("ongoing_downloads_clear_finished_section"),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.clear_all),
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = actionText,
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
            }
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.secondaryContainer,
            ) {
                Text(
                    text = count.toString(),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                )
            }
        }
    }
}

@Composable
private fun OfflineDownloadTransferCard(
    download: Download,
    title: String,
    artist: String,
    thumbnailUrl: String?,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onRetry: () -> Unit,
    onStop: () -> Unit,
) {
    val isDownloading = download.state == Download.STATE_DOWNLOADING || download.state == Download.STATE_RESTARTING
    val isQueued = download.state == Download.STATE_QUEUED
    val isPaused = download.state == Download.STATE_STOPPED
    val isFailed = download.state == Download.STATE_FAILED
    val isRemoving = download.state == Download.STATE_REMOVING

    val rawPercent = download.percentDownloaded
    val fraction = if (rawPercent >= 0f) (rawPercent / 100f).coerceIn(0f, 1f) else 0f

    val statusText = when {
        isDownloading -> stringResource(R.string.downloading)
        isQueued -> stringResource(R.string.queued)
        isPaused -> stringResource(R.string.paused)
        isFailed -> stringResource(R.string.download_error)
        isRemoving -> stringResource(R.string.removing)
        else -> stringResource(R.string.working)
    }

    val badgeContainer = when {
        isFailed -> MaterialTheme.colorScheme.errorContainer
        isPaused -> MaterialTheme.colorScheme.secondaryContainer
        else -> MaterialTheme.colorScheme.primaryContainer
    }
    val badgeContent = when {
        isFailed -> MaterialTheme.colorScheme.onErrorContainer
        isPaused -> MaterialTheme.colorScheme.onSecondaryContainer
        else -> MaterialTheme.colorScheme.onPrimaryContainer
    }

    val bytesSummary = if (download.contentLength > 0L) {
        "${formatTransferBytes(download.bytesDownloaded)} / ${formatTransferBytes(download.contentLength)}"
    } else if (download.bytesDownloaded > 0L) {
        formatTransferBytes(download.bytesDownloaded)
    } else ""

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("ongoing_offline_card_${download.request.id}"),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                TransferThumbnail(thumbnailUrl = thumbnailUrl)

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (artist.isNotBlank()) {
                        Text(
                            text = artist,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        itemVerticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(top = 4.dp),
                    ) {
                        StatusChip(text = statusText, containerColor = badgeContainer, contentColor = badgeContent)
                        if (bytesSummary.isNotBlank()) {
                            Text(
                                text = bytesSummary,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                }

                TransferActionIcons(
                    isActive = isDownloading || isQueued,
                    isPaused = isPaused,
                    isFailed = isFailed,
                    isRemoving = isRemoving,
                    onPause = onPause,
                    onResume = onResume,
                    onRetry = onRetry,
                    onStop = onStop,
                    testTagPrefix = "offline_${download.request.id}",
                )
            }

            if (isDownloading) {
                if (rawPercent >= 0f) {
                    LinearWavyProgressIndicator(
                        progress = { fraction },
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    )
                } else {
                    LinearWavyProgressIndicator(
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    )
                }
            } else if (!isRemoving) {
                LinearProgressIndicator(
                    progress = { fraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(CircleShape),
                    color = if (isFailed) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                )
            }
        }
    }
}

@Composable
private fun SingleExportTransferCard(
    task: SingleExportTaskState,
    onOpen: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onStop: () -> Unit,
    onDismiss: () -> Unit,
) {
    val phaseLabel = when (task.state) {
        ExportState.FETCHING -> stringResource(R.string.securing_stream)
        ExportState.PAUSED -> stringResource(R.string.paused)
        ExportState.SUCCESS -> stringResource(R.string.success_saved)
        ExportState.ERROR -> task.errorMessage.ifBlank { stringResource(R.string.export_failed) }
        ExportState.QUALITY_UNAVAILABLE -> stringResource(R.string.quality_unavailable)
        ExportState.DOWNLOADING -> when (task.phase) {
            ExportPhase.FETCHING_STREAM -> stringResource(R.string.securing_stream)
            ExportPhase.DOWNLOADING -> stringResource(R.string.downloading)
            ExportPhase.PROCESSING_AUDIO -> stringResource(R.string.export_phase_processing)
            ExportPhase.ENCODING_MP3 -> stringResource(R.string.export_phase_encoding_mp3)
            ExportPhase.EMBEDDING_METADATA -> stringResource(R.string.export_phase_embedding)
            ExportPhase.SAVING_TO_MEDIASTORE -> stringResource(R.string.export_phase_saving)
        }
        ExportState.IDLE -> ""
    }

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onOpen)
            .testTag("ongoing_export_card_${task.song.id}"),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                TransferThumbnail(thumbnailUrl = task.song.song.thumbnailUrl)

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = task.song.song.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = task.song.artists.joinToString { it.name },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        itemVerticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(top = 4.dp),
                    ) {
                        StatusChip(
                            text = phaseLabel,
                            containerColor = when (task.state) {
                                ExportState.ERROR, ExportState.QUALITY_UNAVAILABLE -> MaterialTheme.colorScheme.errorContainer
                                ExportState.PAUSED -> MaterialTheme.colorScheme.secondaryContainer
                                ExportState.SUCCESS -> MaterialTheme.colorScheme.tertiaryContainer
                                else -> MaterialTheme.colorScheme.primaryContainer
                            },
                            contentColor = when (task.state) {
                                ExportState.ERROR, ExportState.QUALITY_UNAVAILABLE -> MaterialTheme.colorScheme.onErrorContainer
                                ExportState.PAUSED -> MaterialTheme.colorScheme.onSecondaryContainer
                                ExportState.SUCCESS -> MaterialTheme.colorScheme.onTertiaryContainer
                                else -> MaterialTheme.colorScheme.onPrimaryContainer
                            },
                        )
                        if (task.totalSizeBytes > 0L) {
                            val sizeText = if (task.state == ExportState.SUCCESS || task.phase != ExportPhase.DOWNLOADING) {
                                formatTransferBytes(task.totalSizeBytes)
                            } else {
                                "${formatTransferBytes(task.downloadedBytes)} / ${formatTransferBytes(task.totalSizeBytes)}"
                            }
                            Text(
                                text = sizeText,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                        if (task.state == ExportState.DOWNLOADING &&
                            (task.phase == ExportPhase.PROCESSING_AUDIO || task.phase == ExportPhase.ENCODING_MP3) &&
                            task.progress > 0f
                        ) {
                            Text(
                                text = "${(task.progress * 100).toInt().coerceIn(0, 100)}%",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                }

                TransferActionIcons(
                    isActive = task.isActive,
                    isPaused = task.isPaused,
                    isFailed = false,
                    isRemoving = false,
                    onPause = onPause,
                    onResume = onResume,
                    onRetry = onOpen,
                    onStop = if (task.isOngoing) onStop else onDismiss,
                    testTagPrefix = "export_${task.song.id}",
                )
            }

            when {
                task.state == ExportState.FETCHING -> {
                    LinearWavyProgressIndicator(
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    )
                }
                task.state == ExportState.DOWNLOADING -> {
                    val showDeterminate = (task.phase == ExportPhase.DOWNLOADING && task.totalSizeBytes > 0L) ||
                        ((task.phase == ExportPhase.PROCESSING_AUDIO || task.phase == ExportPhase.ENCODING_MP3) && task.progress > 0f)
                    if (showDeterminate) {
                        LinearWavyProgressIndicator(
                            progress = { task.progress.coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth(),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        )
                    } else {
                        LinearWavyProgressIndicator(
                            modifier = Modifier.fillMaxWidth(),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        )
                    }
                }
                task.state == ExportState.PAUSED -> {
                    LinearProgressIndicator(
                        progress = { task.progress.coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(CircleShape),
                        color = MaterialTheme.colorScheme.secondary,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    )
                }
            }
        }
    }
}

@Composable
private fun BatchExportTransferCard(
    task: BatchExportTaskState,
    onOpen: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onStop: () -> Unit,
    onDismiss: () -> Unit,
) {
    val overallProgress = if (task.totalToExport > 0) {
        ((task.currentIndex - 1).coerceAtLeast(0) + task.currentTrackProgress) / task.totalToExport.toFloat()
    } else 0f

    val statusText = when (task.state) {
        BatchExportState.RUNNING -> stringResource(R.string.batch_export_progress_count, task.currentIndex, task.totalToExport)
        BatchExportState.PAUSED -> stringResource(R.string.batch_export_paused)
        BatchExportState.COMPLETE -> when {
            task.wasCancelled -> stringResource(R.string.batch_export_cancelled_title)
            task.failedTracks.isEmpty() -> stringResource(R.string.batch_export_complete_title)
            else -> stringResource(R.string.batch_export_partial_title)
        }
        BatchExportState.CONFIGURE -> ""
    }

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onOpen)
            .testTag("ongoing_batch_export_card"),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.download),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(24.dp),
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = task.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (task.currentSongTitle.isNotBlank() && task.isOngoing) {
                        Text(
                            text = task.currentSongTitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        itemVerticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(top = 4.dp),
                    ) {
                        StatusChip(
                            text = statusText,
                            containerColor = when {
                                task.isPaused -> MaterialTheme.colorScheme.secondaryContainer
                                task.state == BatchExportState.COMPLETE && task.failedTracks.isNotEmpty() -> MaterialTheme.colorScheme.errorContainer
                                task.state == BatchExportState.COMPLETE -> MaterialTheme.colorScheme.tertiaryContainer
                                else -> MaterialTheme.colorScheme.primaryContainer
                            },
                            contentColor = when {
                                task.isPaused -> MaterialTheme.colorScheme.onSecondaryContainer
                                task.state == BatchExportState.COMPLETE && task.failedTracks.isNotEmpty() -> MaterialTheme.colorScheme.onErrorContainer
                                task.state == BatchExportState.COMPLETE -> MaterialTheme.colorScheme.onTertiaryContainer
                                else -> MaterialTheme.colorScheme.onPrimaryContainer
                            },
                        )
                        if (task.isOngoing) {
                            Text(
                                text = "${(overallProgress * 100).toInt().coerceIn(0, 100)}%",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                }

                TransferActionIcons(
                    isActive = task.isActive,
                    isPaused = task.isPaused,
                    isFailed = false,
                    isRemoving = false,
                    onPause = onPause,
                    onResume = onResume,
                    onRetry = onOpen,
                    onStop = if (task.isOngoing) onStop else onDismiss,
                    testTagPrefix = "batch_export",
                )
            }

            if (task.isActive) {
                LinearWavyProgressIndicator(
                    progress = { overallProgress.coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                )
            } else if (task.isPaused) {
                LinearProgressIndicator(
                    progress = { overallProgress.coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(CircleShape),
                    color = MaterialTheme.colorScheme.secondary,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                )
            }
        }
    }
}

@Composable
private fun TransferThumbnail(thumbnailUrl: String?) {
    Box(
        modifier = Modifier
            .size(52.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHighest),
        contentAlignment = Alignment.Center,
    ) {
        if (!thumbnailUrl.isNullOrBlank()) {
            AsyncImage(
                model = thumbnailUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Icon(
                painter = painterResource(R.drawable.music_note),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

@Composable
private fun StatusChip(
    text: String,
    containerColor: Color,
    contentColor: Color,
) {
    Surface(
        shape = CircleShape,
        color = containerColor,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = contentColor,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
        )
    }
}

@Composable
private fun TransferActionIcons(
    isActive: Boolean,
    isPaused: Boolean,
    isFailed: Boolean,
    isRemoving: Boolean,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onRetry: () -> Unit,
    onStop: () -> Unit,
    testTagPrefix: String,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        when {
            isActive -> {
                FilledTonalIconButton(
                    onClick = onPause,
                    shapes = IconButtonDefaults.shapes(),
                    modifier = Modifier.size(48.dp).testTag("${testTagPrefix}_pause"),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.pause),
                        contentDescription = stringResource(R.string.pause_action),
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            isPaused -> {
                FilledTonalIconButton(
                    onClick = onResume,
                    shapes = IconButtonDefaults.shapes(),
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    ),
                    modifier = Modifier.size(48.dp).testTag("${testTagPrefix}_resume"),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.play),
                        contentDescription = stringResource(R.string.resume),
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            isFailed -> {
                FilledTonalIconButton(
                    onClick = onRetry,
                    shapes = IconButtonDefaults.shapes(),
                    modifier = Modifier.size(48.dp).testTag("${testTagPrefix}_retry"),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.replay),
                        contentDescription = stringResource(R.string.retry),
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }

        if (!isRemoving) {
            FilledTonalIconButton(
                onClick = onStop,
                shapes = IconButtonDefaults.shapes(),
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f),
                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                ),
                modifier = Modifier.size(48.dp).testTag("${testTagPrefix}_stop"),
            ) {
                Icon(
                    painter = painterResource(R.drawable.close),
                    contentDescription = stringResource(android.R.string.cancel),
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
private fun OngoingEmptyCard() {
    Card(
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 36.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.secondaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.check),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(28.dp),
                )
            }
            Text(
                text = stringResource(R.string.no_ongoing_downloads),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
            Text(
                text = stringResource(R.string.no_ongoing_downloads_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

private fun pauseAllOfflineDownloads(context: Context, downloads: List<Download>) {
    downloads
        .filter { it.state == Download.STATE_DOWNLOADING || it.state == Download.STATE_QUEUED }
        .forEach { d ->
            DownloadService.sendSetStopReason(
                context,
                ExoDownloadService::class.java,
                d.request.id,
                STOP_REASON_USER_PAUSED,
                false,
            )
        }
}

private fun resumeAllOfflineDownloads(context: Context, downloads: List<Download>) {
    downloads
        .filter { it.state == Download.STATE_STOPPED }
        .forEach { d ->
            DownloadService.sendSetStopReason(
                context,
                ExoDownloadService::class.java,
                d.request.id,
                Download.STOP_REASON_NONE,
                false,
            )
        }
    downloads
        .filter { it.state == Download.STATE_FAILED }
        .forEach { d ->
            DownloadService.sendAddDownload(
                context,
                ExoDownloadService::class.java,
                d.request,
                false,
            )
        }
}

private fun cancelAllOfflineDownloads(context: Context, downloads: List<Download>) {
    downloads
        .filter { it.state != Download.STATE_REMOVING }
        .forEach { d ->
            DownloadService.sendRemoveDownload(
                context,
                ExoDownloadService::class.java,
                d.request.id,
                false,
            )
        }
}

private fun formatTransferBytes(bytes: Long): String {
    if (bytes <= 0L) return "0 B"
    val units = arrayOf("B", "KB", "MB", "GB")
    var value = bytes.toDouble()
    var unitIdx = 0
    while (value >= 1024 && unitIdx < units.lastIndex) {
        value /= 1024.0
        unitIdx++
    }
    return if (unitIdx == 0) {
        "$bytes B"
    } else {
        val formatted = String.format(Locale.US, "%.1f", value).trimEnd('0').trimEnd('.')
        "$formatted ${units[unitIdx]}"
    }
}
