@file:OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class,
    UnstableApi::class,
)

package com.cgens67.avidtune.ui.screens.settings

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.media3.common.util.UnstableApi
import androidx.media3.common.util.Util
import androidx.media3.exoplayer.offline.Download
import androidx.media3.exoplayer.offline.DownloadService
import androidx.navigation.NavController
import com.cgens67.avidtune.LocalAudioExportManager
import com.cgens67.avidtune.LocalDatabase
import com.cgens67.avidtune.LocalDownloadUtil
import com.cgens67.avidtune.LocalPlayerAwareWindowInsets
import com.cgens67.avidtune.LocalPlayerConnection
import com.cgens67.avidtune.R
import com.cgens67.avidtune.db.entities.Song
import com.cgens67.avidtune.extensions.toMediaItem
import com.cgens67.avidtune.playback.AudioExportManager
import com.cgens67.avidtune.playback.ExoDownloadService
import com.cgens67.avidtune.playback.queues.ListQueue
import com.cgens67.avidtune.ui.component.BatchExportState
import com.cgens67.avidtune.ui.component.ExportState
import com.cgens67.avidtune.ui.utils.backToMain
import com.cgens67.avidtune.utils.ExportPhase
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import java.time.ZoneOffset

private const val STOP_REASON_USER_PAUSED = 1
private const val CONTENT_TYPE_OVERVIEW = "download_overview"
private const val CONTENT_TYPE_EMPTY = "download_empty"
private const val CONTENT_TYPE_SECTION_HEADER = "download_section_header"
private const val CONTENT_TYPE_ENTRY = "download_entry"
private const val CONTENT_TYPE_CHILD = "download_child"
private const val CONTENT_TYPE_SECTION_SPACER = "download_section_spacer"

@Composable
fun OngoingDownloadsScreen(
    navController: NavController,
    @Suppress("UNUSED_PARAMETER") scrollBehavior: TopAppBarScrollBehavior,
) {
    val context = LocalContext.current
    val database = LocalDatabase.current
    val downloadUtil = LocalDownloadUtil.current
    val audioExportManager = LocalAudioExportManager.current
    val playerConnection = LocalPlayerConnection.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val downloadsMap by downloadUtil.downloads.collectAsState()
    val allSongs by remember(database) { database.allSongs() }.collectAsState(initial = emptyList())
    val singleTasks by audioExportManager.singleTasks.collectAsState()
    val batchTask by audioExportManager.batchTask.collectAsState()

    val songsById = remember(allSongs) { allSongs.associateBy { it.id } }

    var selectedTab by rememberSaveable { mutableStateOf(DownloadLibraryTab.PROGRESS) }
    var isSearchActive by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    var sortField by rememberSaveable { mutableStateOf(DownloadLibrarySortField.DATE_MODIFIED) }
    var sortOrder by rememberSaveable { mutableStateOf(DownloadLibrarySortOrder.DESCENDING) }
    var categoryFilter by rememberSaveable { mutableStateOf<DownloadFilterCategory?>(null) }
    var selectedIds by rememberSaveable { mutableStateOf(emptySet<String>()) }
    var pendingRemoval by remember { mutableStateOf<DownloadRemovalConfirmation?>(null) }

    val sort = remember(sortField, sortOrder) { DownloadLibrarySort(sortField, sortOrder) }

    // Completed offline downloads data
    val completedDownloads = remember(downloadsMap) {
        downloadsMap.values.filter { it.state == Download.STATE_COMPLETED }
    }
    val completedSongs = remember(completedDownloads, songsById) {
        completedDownloads.mapNotNull { songsById[it.request.id] }
    }
    val completedDownloadById = remember(completedDownloads) {
        completedDownloads.associateBy { it.request.id }
    }

    val downloadedBytes = remember(completedDownloads) {
        completedDownloads.sumOf { d ->
            if (d.bytesDownloaded > 0L) d.bytesDownloaded else d.contentLength.coerceAtLeast(0L)
        }
    }

    val downloadedAlbumEntries = remember(completedSongs, completedDownloadById) {
        completedSongs
            .filter { it.album != null }
            .groupBy { it.album!!.id }
            .values
            .filter { it.size > 1 }
            .map { albumSongs ->
                val album = albumSongs.first().album!!
                val sortedSongs = albumSongs.sortedBy { it.song.title.lowercase() }
                val children = sortedSongs.map { song ->
                    val dl = completedDownloadById[song.id]
                    val bytes = dl?.let { if (it.bytesDownloaded > 0L) it.bytesDownloaded else it.contentLength.coerceAtLeast(0L) } ?: 0L
                    DownloadEntryUiModel(
                        id = "song:${song.id}",
                        title = song.song.title,
                        supportingText = song.artists.joinToString { it.name }.ifBlank { null },
                        thumbnailUrl = song.song.thumbnailUrl,
                        category = DownloadFilterCategory.SONGS,
                        payload = dl?.let { DownloadEntryPayload.OfflineSong(song.id, song, it) }
                            ?: DownloadEntryPayload.OfflineAlbum(album.id, listOf(song), listOf(song.id)),
                        sizeBytes = bytes,
                        durationSeconds = song.song.duration.takeIf { it > 0 },
                        completed = true,
                        timestampMs = dl?.updateTimeMs ?: song.song.dateDownload?.toInstant(ZoneOffset.UTC)?.toEpochMilli() ?: 0L,
                    )
                }
                val totalBytes = children.sumOf { it.sizeBytes }
                val latestTs = children.maxOfOrNull { it.timestampMs } ?: 0L
                DownloadEntryUiModel(
                    id = "album:${album.id}",
                    title = album.title,
                    supportingText = sortedSongs.firstOrNull()?.artists?.joinToString { it.name }?.ifBlank { null },
                    thumbnailUrl = album.thumbnailUrl ?: sortedSongs.firstOrNull()?.song?.thumbnailUrl,
                    category = DownloadFilterCategory.ALBUMS,
                    payload = DownloadEntryPayload.OfflineAlbum(
                        albumId = album.id,
                        songs = sortedSongs,
                        downloadIds = sortedSongs.map { it.id },
                    ),
                    sizeBytes = totalBytes,
                    totalCount = sortedSongs.size,
                    completed = true,
                    timestampMs = latestTs,
                    destinationRoute = "album/${album.id}",
                    children = children,
                )
            }
    }

    val downloadedSongEntries = remember(completedDownloads, songsById) {
        completedDownloads.map { dl ->
            val song = songsById[dl.request.id]
            val fallbackTitle = runCatching { Util.fromUtf8Bytes(dl.request.data) }.getOrNull()
                ?.takeIf { it.isNotBlank() } ?: dl.request.id
            val bytes = if (dl.bytesDownloaded > 0L) dl.bytesDownloaded else dl.contentLength.coerceAtLeast(0L)
            DownloadEntryUiModel(
                id = "dl_song:${dl.request.id}",
                title = song?.song?.title ?: fallbackTitle,
                supportingText = song?.artists?.joinToString { it.name }?.ifBlank { null },
                thumbnailUrl = song?.song?.thumbnailUrl,
                category = DownloadFilterCategory.SONGS,
                payload = DownloadEntryPayload.OfflineSong(dl.request.id, song, dl),
                sizeBytes = bytes,
                durationSeconds = song?.song?.duration?.takeIf { it > 0 },
                completed = true,
                timestampMs = dl.updateTimeMs,
            )
        }
    }

    val storageSummary = remember(completedDownloads, downloadedAlbumEntries, downloadedBytes) {
        DownloadStorageSummary(
            songCount = completedDownloads.size,
            albumCount = downloadedAlbumEntries.size,
            bytes = downloadedBytes,
        )
    }

    // Ongoing offline downloads & exports data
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

    val progressOfflineEntries = remember(ongoingDownloads, songsById) {
        ongoingDownloads.map { dl ->
            val song = songsById[dl.request.id]
            val fallbackTitle = runCatching { Util.fromUtf8Bytes(dl.request.data) }.getOrNull()
                ?.takeIf { it.isNotBlank() } ?: dl.request.id
            val rawPercent = dl.percentDownloaded
            val hasDeterminate = rawPercent >= 0f
            val fraction = if (hasDeterminate) (rawPercent / 100f).coerceIn(0f, 1f) else 0f
            DownloadEntryUiModel(
                id = "offline:${dl.request.id}",
                title = song?.song?.title ?: fallbackTitle,
                supportingText = song?.artists?.joinToString { it.name }?.ifBlank { null },
                thumbnailUrl = song?.song?.thumbnailUrl,
                category = DownloadFilterCategory.OFFLINE,
                payload = DownloadEntryPayload.OfflineSong(dl.request.id, song, dl),
                sizeBytes = dl.bytesDownloaded.coerceAtLeast(0L),
                totalBytes = dl.contentLength.coerceAtLeast(0L),
                progress = fraction,
                hasDeterminateProgress = hasDeterminate,
                paused = dl.state == Download.STATE_STOPPED,
                failed = dl.state == Download.STATE_FAILED,
                removing = dl.state == Download.STATE_REMOVING,
                timestampMs = dl.startTimeMs,
            )
        }
    }

    val progressExportEntries = remember(visibleBatch, visibleSingleExports) {
        buildList {
            visibleBatch?.let { task ->
                val overallProgress = if (task.totalToExport > 0) {
                    (((task.currentIndex - 1).coerceAtLeast(0) + task.currentTrackProgress) / task.totalToExport.toFloat())
                        .coerceIn(0f, 1f)
                } else {
                    0f
                }
                add(
                    DownloadEntryUiModel(
                        id = "batch:${task.batchKey}",
                        title = task.title,
                        supportingText = task.currentSongTitle.takeIf { it.isNotBlank() && task.isOngoing },
                        thumbnailUrl = task.allSongs.firstOrNull()?.song?.thumbnailUrl,
                        category = DownloadFilterCategory.EXPORTS,
                        payload = DownloadEntryPayload.BatchExport(task),
                        progress = if (task.state == BatchExportState.COMPLETE) 1f else overallProgress,
                        hasDeterminateProgress = task.totalToExport > 0,
                        paused = task.isPaused,
                        failed = task.state == BatchExportState.COMPLETE && task.failedTracks.isNotEmpty(),
                        completed = task.state == BatchExportState.COMPLETE && task.failedTracks.isEmpty(),
                        timestampMs = System.currentTimeMillis(),
                    )
                )
            }
            visibleSingleExports.forEachIndexed { idx, task ->
                val isDeterminate = (task.state == ExportState.DOWNLOADING && (
                    (task.phase == ExportPhase.DOWNLOADING && task.totalSizeBytes > 0L) ||
                        ((task.phase == ExportPhase.PROCESSING_AUDIO || task.phase == ExportPhase.ENCODING_MP3) && task.progress > 0f)
                    )) || task.state == ExportState.PAUSED
                add(
                    DownloadEntryUiModel(
                        id = "export:${task.song.id}",
                        title = task.song.song.title,
                        supportingText = task.song.artists.joinToString { it.name }.ifBlank { null },
                        thumbnailUrl = task.song.song.thumbnailUrl,
                        category = DownloadFilterCategory.EXPORTS,
                        payload = DownloadEntryPayload.SingleExport(task),
                        sizeBytes = task.downloadedBytes.coerceAtLeast(0L),
                        totalBytes = task.totalSizeBytes.coerceAtLeast(0L),
                        progress = task.progress.coerceIn(0f, 1f),
                        hasDeterminateProgress = isDeterminate,
                        paused = task.isPaused,
                        failed = task.state == ExportState.ERROR || task.state == ExportState.QUALITY_UNAVAILABLE,
                        completed = task.state == ExportState.SUCCESS,
                        timestampMs = (visibleSingleExports.size - idx).toLong(),
                    )
                )
            }
        }
    }

    val queueSummary = remember(ongoingDownloads, visibleSingleExports, visibleBatch, progressOfflineEntries, progressExportEntries) {
        val activeOffline = ongoingDownloads.count {
            it.state == Download.STATE_DOWNLOADING || it.state == Download.STATE_QUEUED || it.state == Download.STATE_RESTARTING
        }
        val pausedOffline = ongoingDownloads.count { it.state == Download.STATE_STOPPED }
        val failedOffline = ongoingDownloads.count { it.state == Download.STATE_FAILED }
        val activeExports = visibleSingleExports.count { it.isActive } + if (visibleBatch?.isActive == true) 1 else 0
        val pausedExports = visibleSingleExports.count { it.isPaused } + if (visibleBatch?.isPaused == true) 1 else 0
        val failedExports = visibleSingleExports.count {
            it.state == ExportState.ERROR || it.state == ExportState.QUALITY_UNAVAILABLE
        } + if (visibleBatch?.state == BatchExportState.COMPLETE && visibleBatch.failedTracks.isNotEmpty()) 1 else 0
        val finishedExports = visibleSingleExports.count { !it.isOngoing } +
            if (visibleBatch != null && !visibleBatch.isOngoing) 1 else 0

        val activeTotal = activeOffline + activeExports
        val pausedTotal = pausedOffline + pausedExports
        val failedTotal = failedOffline + failedExports
        val ongoingEntries = (progressOfflineEntries + progressExportEntries).filter { !it.completed && !it.removing }
        val avgProgress = if (ongoingEntries.isEmpty()) 0f else ongoingEntries.map { it.progress }.average().toFloat().coerceIn(0f, 1f)
        val totalDown = ongoingEntries.sumOf { it.sizeBytes }
        val totalLen = ongoingEntries.sumOf { it.totalBytes }
        DownloadQueueSummary(
            activeCount = activeTotal,
            pausedCount = pausedTotal,
            failedCount = failedTotal,
            finishedExportCount = finishedExports,
            progress = avgProgress,
            allPaused = activeTotal == 0 && pausedTotal > 0,
            hasOngoing = activeTotal > 0 || pausedTotal > 0,
            bytesDownloaded = totalDown,
            totalBytes = totalLen,
        )
    }

    val downloadedSections = remember(downloadedAlbumEntries, downloadedSongEntries, query, sort, categoryFilter) {
        buildFilteredSections(
            tab = DownloadLibraryTab.DOWNLOADED,
            query = query,
            sort = sort,
            categoryFilter = categoryFilter,
            rawSections = listOf(
                DownloadSectionUiModel(DownloadFilterCategory.ALBUMS, downloadedAlbumEntries),
                DownloadSectionUiModel(DownloadFilterCategory.SONGS, downloadedSongEntries),
            ),
        )
    }

    val progressSections = remember(progressExportEntries, progressOfflineEntries, query, sort, categoryFilter) {
        buildFilteredSections(
            tab = DownloadLibraryTab.PROGRESS,
            query = query,
            sort = sort,
            categoryFilter = categoryFilter,
            rawSections = listOf(
                DownloadSectionUiModel(DownloadFilterCategory.EXPORTS, progressExportEntries),
                DownloadSectionUiModel(DownloadFilterCategory.OFFLINE, progressOfflineEntries),
            ),
        )
    }

    val currentSections = if (selectedTab == DownloadLibraryTab.DOWNLOADED) downloadedSections else progressSections
    val visibleEntries = remember(currentSections) { currentSections.flatMap { it.entries } }
    val selectedEntries = remember(visibleEntries, selectedIds) { visibleEntries.filter { it.id in selectedIds } }
    val selectionActive = selectedEntries.isNotEmpty()
    val allVisibleSelected = visibleEntries.isNotEmpty() && selectedEntries.size == visibleEntries.size
    val hasActiveFilter = query.isNotBlank() || categoryFilter != null

    val tabs = remember { DownloadLibraryTab.entries }
    val pagerState = rememberPagerState(initialPage = tabs.indexOf(selectedTab), pageCount = { tabs.size })
    val localScrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val topBarEnterSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    val topBarExitSpec = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
    val topBarMode = when {
        selectionActive -> DownloadTopBarMode.SELECTION
        isSearchActive -> DownloadTopBarMode.SEARCH
        else -> DownloadTopBarMode.DEFAULT
    }

    LaunchedEffect(selectedTab) {
        val targetPage = tabs.indexOf(selectedTab)
        if (pagerState.currentPage != targetPage) {
            pagerState.animateScrollToPage(targetPage)
        }
    }
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.currentPage }
            .distinctUntilChanged()
            .collect { page ->
                val newTab = tabs[page]
                if (newTab != selectedTab) {
                    selectedTab = newTab
                    categoryFilter = null
                    selectedIds = emptySet()
                }
            }
    }

    BackHandler(enabled = selectionActive) { selectedIds = emptySet() }
    BackHandler(enabled = !selectionActive && isSearchActive) {
        isSearchActive = false
        query = ""
    }

    val showMessage: (Int) -> Unit = { resId ->
        scope.launch { snackbarHostState.showSnackbar(context.getString(resId)) }
    }

    val playSongs: (List<Song>, Int, Boolean, String?) -> Unit = { songs, startIndex, shuffle, title ->
        if (songs.isNotEmpty() && playerConnection != null) {
            val queueSongs = if (shuffle) songs.shuffled() else songs
            playerConnection.playQueue(
                ListQueue(
                    title = title,
                    items = queueSongs.map { it.toMediaItem() },
                    startIndex = if (shuffle) 0 else startIndex.coerceIn(0, queueSongs.lastIndex),
                )
            )
        }
    }

    val pauseEntry: (DownloadEntryUiModel) -> Unit = { entry ->
        when (val p = entry.payload) {
            is DownloadEntryPayload.OfflineSong -> {
                DownloadService.sendSetStopReason(
                    context,
                    ExoDownloadService::class.java,
                    p.songId,
                    STOP_REASON_USER_PAUSED,
                    false,
                )
            }
            is DownloadEntryPayload.SingleExport -> audioExportManager.pauseSingleExport(p.task.song.id)
            is DownloadEntryPayload.BatchExport -> audioExportManager.pauseBatchExport()
            is DownloadEntryPayload.OfflineAlbum -> Unit
        }
    }

    val resumeOrRetryEntry: (DownloadEntryUiModel) -> Unit = { entry ->
        when (val p = entry.payload) {
            is DownloadEntryPayload.OfflineSong -> {
                if (p.download.state == Download.STATE_FAILED) {
                    DownloadService.sendAddDownload(
                        context,
                        ExoDownloadService::class.java,
                        p.download.request,
                        false,
                    )
                } else {
                    DownloadService.sendSetStopReason(
                        context,
                        ExoDownloadService::class.java,
                        p.songId,
                        Download.STOP_REASON_NONE,
                        false,
                    )
                }
            }
            is DownloadEntryPayload.SingleExport -> {
                if (p.task.isPaused) {
                    audioExportManager.resumeSingleExport(p.task.song.id)
                } else {
                    audioExportManager.openSingleExport(p.task.song)
                }
            }
            is DownloadEntryPayload.BatchExport -> {
                if (p.task.isPaused) {
                    audioExportManager.resumeBatchExport()
                } else {
                    audioExportManager.reopenFromNotification(AudioExportManager.TARGET_BATCH)
                }
            }
            is DownloadEntryPayload.OfflineAlbum -> Unit
        }
    }

    val removeEntryImmediately: (DownloadEntryUiModel) -> Unit = { entry ->
        when (val p = entry.payload) {
            is DownloadEntryPayload.OfflineSong -> {
                DownloadService.sendRemoveDownload(context, ExoDownloadService::class.java, p.songId, false)
            }
            is DownloadEntryPayload.OfflineAlbum -> {
                p.downloadIds.forEach { id ->
                    DownloadService.sendRemoveDownload(context, ExoDownloadService::class.java, id, false)
                }
            }
            is DownloadEntryPayload.SingleExport -> {
                if (p.task.isOngoing) audioExportManager.cancelSingleExport(p.task.song.id)
                else audioExportManager.resetSingleExport(p.task.song.id)
            }
            is DownloadEntryPayload.BatchExport -> {
                if (p.task.isOngoing) audioExportManager.cancelBatchExport()
                else audioExportManager.resetBatchToConfigure()
            }
        }
    }

    val openEntry: (DownloadEntryUiModel) -> Unit = { entry ->
        when (val p = entry.payload) {
            is DownloadEntryPayload.OfflineAlbum -> navController.navigate("album/${p.albumId}")
            is DownloadEntryPayload.OfflineSong -> {
                if (entry.completed && p.song != null) {
                    playSongs(listOf(p.song), 0, false, p.song.song.title)
                }
            }
            is DownloadEntryPayload.SingleExport -> audioExportManager.openSingleExport(p.task.song)
            is DownloadEntryPayload.BatchExport -> audioExportManager.reopenFromNotification(AudioExportManager.TARGET_BATCH)
        }
    }

    val toggleSelection: (DownloadEntryUiModel) -> Unit = { entry ->
        selectedIds = if (entry.id in selectedIds) selectedIds - entry.id else selectedIds + entry.id
    }

    val availableCategories = remember(selectedTab) {
        if (selectedTab == DownloadLibraryTab.DOWNLOADED) {
            listOf(DownloadFilterCategory.ALBUMS, DownloadFilterCategory.SONGS)
        } else {
            listOf(DownloadFilterCategory.EXPORTS, DownloadFilterCategory.OFFLINE)
        }
    }

    val layoutDirection = LocalLayoutDirection.current
    val playerPadding = LocalPlayerAwareWindowInsets.current.asPaddingValues()

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(localScrollBehavior.nestedScrollConnection),
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            Column(modifier = Modifier.background(MaterialTheme.colorScheme.surface)) {
                AnimatedContent(
                    targetState = topBarMode,
                    transitionSpec = { fadeIn(topBarEnterSpec) togetherWith fadeOut(topBarExitSpec) },
                    label = "downloadLibraryTopBar",
                ) { mode ->
                    when (mode) {
                        DownloadTopBarMode.SELECTION -> {
                            DownloadSelectionTopBar(
                                count = selectedEntries.size,
                                allSelected = allVisibleSelected,
                                onClearSelection = { selectedIds = emptySet() },
                                onToggleSelectAll = {
                                    selectedIds = if (allVisibleSelected) {
                                        emptySet()
                                    } else {
                                        visibleEntries.map { it.id }.toSet()
                                    }
                                },
                            )
                        }
                        DownloadTopBarMode.SEARCH -> {
                            DownloadSearchField(
                                query = query,
                                onQueryChange = { query = it },
                                onClearQuery = { query = "" },
                                onClose = {
                                    isSearchActive = false
                                    query = ""
                                },
                            )
                        }
                        DownloadTopBarMode.DEFAULT -> {
                            DownloadDefaultTopBar(
                                storage = storageSummary,
                                queue = queueSummary,
                                scrollBehavior = localScrollBehavior,
                                onBack = navController::navigateUp,
                                onBackToMain = navController::backToMain,
                                onActivateSearch = { isSearchActive = true },
                            )
                        }
                    }
                }
                AnimatedVisibility(
                    visible = !selectionActive,
                    enter = expandVertically(MaterialTheme.motionScheme.defaultSpatialSpec()) + fadeIn(),
                    exit = shrinkVertically(MaterialTheme.motionScheme.fastSpatialSpec()) + fadeOut(),
                ) {
                    Column(modifier = Modifier.padding(bottom = 8.dp)) {
                        DownloadViewSwitcher(
                            selectedPage = pagerState.currentPage,
                            activeCount = queueSummary.activeCount + queueSummary.pausedCount,
                            onSelect = { index -> scope.launch { pagerState.animateScrollToPage(index) } },
                        )
                        DownloadFilterRow(
                            sort = sort,
                            availableCategories = availableCategories,
                            selectedCategory = categoryFilter,
                            onSortFieldSelected = { sortField = it },
                            onSortOrderSelected = { sortOrder = it },
                            onCategorySelected = { categoryFilter = it },
                        )
                    }
                }
            }
        },
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.windowInsetsPadding(
                    LocalPlayerAwareWindowInsets.current.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)
                ),
            )
        },
        contentWindowInsets = WindowInsets(0.dp),
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize()) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize(),
                userScrollEnabled = !selectionActive,
                verticalAlignment = Alignment.Top,
            ) { page ->
                val tab = tabs[page]
                val inProgress = tab == DownloadLibraryTab.PROGRESS
                val sections = if (inProgress) progressSections else downloadedSections
                var expandedIds by rememberSaveable(tab) { mutableStateOf(emptyList<String>()) }
                val itemModifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 840.dp)

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    contentPadding = PaddingValues(
                        start = innerPadding.calculateStartPadding(layoutDirection) + 16.dp,
                        top = innerPadding.calculateTopPadding() + 8.dp,
                        end = innerPadding.calculateEndPadding(layoutDirection) + 16.dp,
                        bottom = playerPadding.calculateBottomPadding() + if (selectionActive) 112.dp else 24.dp,
                    ),
                ) {
                    if (!inProgress && storageSummary.songCount > 0 && query.isBlank() && !selectionActive) {
                        item(key = "overview_downloaded", contentType = CONTENT_TYPE_OVERVIEW) {
                            DownloadedOverview(
                                storage = storageSummary,
                                onPlayAll = {
                                    playSongs(completedSongs, 0, false, context.getString(R.string.downloads))
                                },
                                onShuffleAll = {
                                    playSongs(completedSongs, 0, true, context.getString(R.string.downloads))
                                },
                                modifier = itemModifier
                                    .padding(bottom = 16.dp)
                                    .animateItem(),
                            )
                        }
                    }

                    if (inProgress && (queueSummary.totalVisibleCount > 0 || queueSummary.finishedExportCount > 0) && !selectionActive) {
                        item(key = "overview_queue", contentType = CONTENT_TYPE_OVERVIEW) {
                            DownloadQueueOverview(
                                queue = queueSummary,
                                onPauseAll = {
                                    pauseAllOfflineDownloads(context, ongoingDownloads)
                                    audioExportManager.pauseAllExports()
                                },
                                onResumeAll = {
                                    resumeAllOfflineDownloads(context, ongoingDownloads)
                                    audioExportManager.resumeAllExports()
                                },
                                onRetryFailed = {
                                    retryFailedOfflineDownloads(context, ongoingDownloads)
                                },
                                onClearFinished = {
                                    audioExportManager.clearFinishedExports()
                                },
                                onCancelAll = {
                                    pendingRemoval = DownloadRemovalConfirmation.Queue(cancelsActiveDownloads = true)
                                },
                                modifier = itemModifier
                                    .padding(bottom = 16.dp)
                                    .animateItem(),
                            )
                        }
                    }

                    if (sections.isEmpty()) {
                        item(key = "empty_${tab.name}", contentType = CONTENT_TYPE_EMPTY) {
                            when {
                                hasActiveFilter -> {
                                    DownloadEmptyState(
                                        icon = R.drawable.search,
                                        title = stringResource(R.string.no_matching_downloads),
                                        body = stringResource(R.string.no_matching_downloads_body),
                                        actionLabel = stringResource(R.string.clear_filters),
                                        onAction = {
                                            query = ""
                                            categoryFilter = null
                                        },
                                        modifier = Modifier.animateItem(),
                                    )
                                }
                                inProgress -> {
                                    DownloadEmptyState(
                                        icon = R.drawable.download,
                                        title = stringResource(R.string.no_downloads_in_progress),
                                        body = stringResource(R.string.no_downloads_in_progress_body),
                                        actionLabel = if (storageSummary.songCount > 0) stringResource(R.string.view_downloaded) else null,
                                        onAction = { selectedTab = DownloadLibraryTab.DOWNLOADED },
                                        modifier = Modifier.animateItem(),
                                    )
                                }
                                else -> {
                                    DownloadEmptyState(
                                        icon = R.drawable.offline,
                                        title = stringResource(R.string.no_downloads),
                                        body = stringResource(R.string.no_downloads_body),
                                        actionLabel = if (queueSummary.totalVisibleCount > 0) stringResource(R.string.view_in_progress) else null,
                                        onAction = { selectedTab = DownloadLibraryTab.PROGRESS },
                                        modifier = Modifier.animateItem(),
                                    )
                                }
                            }
                        }
                    }

                    sections.forEach { section ->
                        item(key = "header:${tab.name}:${section.category}", contentType = CONTENT_TYPE_SECTION_HEADER) {
                            val hasFinishedInSection = section.category == DownloadFilterCategory.EXPORTS &&
                                section.entries.any { !it.isOngoing }
                            DownloadSectionHeader(
                                section = section,
                                inProgress = inProgress,
                                selectionActive = selectionActive,
                                hasFinishedInSection = hasFinishedInSection,
                                onPauseSection = {
                                    if (section.category == DownloadFilterCategory.EXPORTS) {
                                        audioExportManager.pauseAllExports()
                                    } else {
                                        pauseAllOfflineDownloads(context, ongoingDownloads)
                                    }
                                },
                                onResumeSection = {
                                    if (section.category == DownloadFilterCategory.EXPORTS) {
                                        audioExportManager.resumeAllExports()
                                    } else {
                                        resumeAllOfflineDownloads(context, ongoingDownloads)
                                    }
                                },
                                onPlaySection = { shuffle ->
                                    val songs = section.entries.flatMap { it.playableSongs }.distinctBy { it.id }
                                    playSongs(songs, 0, shuffle, context.getString(section.category.titleRes()))
                                },
                                onSelectSection = {
                                    selectedIds = section.entries.map { it.id }.toSet()
                                },
                                onClearFinished = {
                                    audioExportManager.clearFinishedExports()
                                },
                                onRequestRemoveSection = {
                                    pendingRemoval = DownloadRemovalConfirmation.Section(
                                        section = section,
                                        cancelsActiveDownloads = inProgress,
                                    )
                                },
                                modifier = itemModifier.animateItem(),
                            )
                        }

                        val rows = section.rows(if (inProgress || selectionActive) emptyList() else expandedIds)
                        itemsIndexed(
                            items = rows,
                            key = { _, row -> "${tab.name}:${row.key}" },
                            contentType = { _, row -> if (row is DownloadRow.Child) CONTENT_TYPE_CHILD else CONTENT_TYPE_ENTRY },
                        ) { index, row ->
                            val rowModifier = itemModifier
                                .padding(bottom = ListItemDefaults.SegmentedGap)
                                .animateItem()
                            when (row) {
                                is DownloadRow.Entry -> {
                                    val isSelected = row.entry.id in selectedIds
                                    if (inProgress) {
                                        ProgressEntryRow(
                                            entry = row.entry,
                                            index = index,
                                            count = rows.size,
                                            selected = isSelected,
                                            selectionActive = selectionActive,
                                            onOpen = { openEntry(row.entry) },
                                            onToggleSelection = { toggleSelection(row.entry) },
                                            onPause = { pauseEntry(row.entry) },
                                            onResume = { resumeOrRetryEntry(row.entry) },
                                            onCancel = {
                                                if (row.entry.isOngoing) {
                                                    pendingRemoval = DownloadRemovalConfirmation.Entry(
                                                        entry = row.entry,
                                                        cancelsActiveDownloads = true,
                                                    )
                                                } else {
                                                    removeEntryImmediately(row.entry)
                                                }
                                            },
                                            modifier = rowModifier,
                                        )
                                    } else {
                                        val isExpanded = row.entry.id in expandedIds
                                        DownloadedEntryRow(
                                            entry = row.entry,
                                            index = index,
                                            count = rows.size,
                                            selected = isSelected,
                                            selectionActive = selectionActive,
                                            expanded = isExpanded,
                                            onToggleExpanded = {
                                                expandedIds = if (isExpanded) expandedIds - row.entry.id else expandedIds + row.entry.id
                                            },
                                            onOpen = { openEntry(row.entry) },
                                            onPlay = { shuffle ->
                                                playSongs(row.entry.playableSongs, 0, shuffle, row.entry.title)
                                            },
                                            onPlayNext = {
                                                val items = row.entry.playableSongs.map { it.toMediaItem() }
                                                if (items.isNotEmpty() && playerConnection != null) {
                                                    playerConnection.playNext(items)
                                                    showMessage(R.string.download_playing_next)
                                                }
                                            },
                                            onAddToQueue = {
                                                val items = row.entry.playableSongs.map { it.toMediaItem() }
                                                if (items.isNotEmpty() && playerConnection != null) {
                                                    playerConnection.addToQueue(items)
                                                    showMessage(R.string.download_added_to_queue)
                                                }
                                            },
                                            onToggleSelection = { toggleSelection(row.entry) },
                                            onRequestRemove = {
                                                pendingRemoval = DownloadRemovalConfirmation.Entry(
                                                    entry = row.entry,
                                                    cancelsActiveDownloads = false,
                                                )
                                            },
                                            modifier = rowModifier,
                                        )
                                    }
                                }
                                is DownloadRow.Child -> {
                                    DownloadChildRow(
                                        child = row.child,
                                        index = index,
                                        count = rows.size,
                                        onPlay = {
                                            val albumSongs = row.parent.playableSongs
                                            val startIdx = albumSongs.indexOfFirst {
                                                it.id == row.child.playableSongs.firstOrNull()?.id
                                            }.coerceAtLeast(0)
                                            playSongs(albumSongs, startIdx, false, row.parent.title)
                                        },
                                        onRemove = {
                                            pendingRemoval = DownloadRemovalConfirmation.Entry(
                                                entry = row.child,
                                                cancelsActiveDownloads = false,
                                            )
                                        },
                                        modifier = rowModifier,
                                    )
                                }
                            }
                        }

                        item(key = "spacer:${tab.name}:${section.category}", contentType = CONTENT_TYPE_SECTION_SPACER) {
                            Spacer(Modifier.height(20.dp))
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = selectionActive,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .windowInsetsPadding(
                        LocalPlayerAwareWindowInsets.current.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)
                    )
                    .padding(16.dp),
                enter = slideInVertically(MaterialTheme.motionScheme.defaultSpatialSpec()) { it } + fadeIn(),
                exit = slideOutVertically(MaterialTheme.motionScheme.fastSpatialSpec()) { it } + fadeOut(),
            ) {
                DownloadSelectionToolbar(
                    inProgress = selectedTab == DownloadLibraryTab.PROGRESS,
                    onPlaySelection = { shuffle ->
                        val songs = selectedEntries.flatMap { it.playableSongs }.distinctBy { it.id }
                        playSongs(songs, 0, shuffle, context.getString(R.string.downloads))
                        selectedIds = emptySet()
                    },
                    onPlaySelectionNext = {
                        val items = selectedEntries.flatMap { it.playableSongs }.distinctBy { it.id }.map { it.toMediaItem() }
                        if (items.isNotEmpty() && playerConnection != null) {
                            playerConnection.playNext(items)
                            showMessage(R.string.download_playing_next)
                        }
                        selectedIds = emptySet()
                    },
                    onAddSelectionToQueue = {
                        val items = selectedEntries.flatMap { it.playableSongs }.distinctBy { it.id }.map { it.toMediaItem() }
                        if (items.isNotEmpty() && playerConnection != null) {
                            playerConnection.addToQueue(items)
                            showMessage(R.string.download_added_to_queue)
                        }
                        selectedIds = emptySet()
                    },
                    onPauseSelection = {
                        selectedEntries.forEach(pauseEntry)
                        selectedIds = emptySet()
                    },
                    onResumeSelection = {
                        selectedEntries.forEach(resumeOrRetryEntry)
                        selectedIds = emptySet()
                    },
                    onRequestRemoveSelection = {
                        pendingRemoval = DownloadRemovalConfirmation.Selection(
                            entries = selectedEntries,
                            cancelsActiveDownloads = selectedTab == DownloadLibraryTab.PROGRESS,
                        )
                    },
                )
            }
        }
    }

    pendingRemoval?.let { confirmation ->
        DownloadRemovalDialog(
            confirmation = confirmation,
            onConfirm = {
                when (confirmation) {
                    is DownloadRemovalConfirmation.Entry -> removeEntryImmediately(confirmation.entry)
                    is DownloadRemovalConfirmation.Section -> confirmation.section.entries.forEach(removeEntryImmediately)
                    is DownloadRemovalConfirmation.Selection -> {
                        confirmation.entries.forEach(removeEntryImmediately)
                        selectedIds = emptySet()
                    }
                    is DownloadRemovalConfirmation.Queue -> {
                        cancelAllOfflineDownloads(context, ongoingDownloads)
                        audioExportManager.cancelAllActiveExports()
                    }
                }
                pendingRemoval = null
            },
            onDismiss = { pendingRemoval = null },
        )
    }
}

private fun buildFilteredSections(
    tab: DownloadLibraryTab,
    query: String,
    sort: DownloadLibrarySort,
    categoryFilter: DownloadFilterCategory?,
    rawSections: List<DownloadSectionUiModel>,
): List<DownloadSectionUiModel> {
    val trimmedQuery = query.trim().lowercase()
    return rawSections.mapNotNull { section ->
        if (categoryFilter != null && section.category != categoryFilter) return@mapNotNull null
        val filtered = section.entries.filter { entry ->
            if (trimmedQuery.isEmpty()) {
                true
            } else {
                entry.title.lowercase().contains(trimmedQuery) ||
                    entry.supportingText?.lowercase()?.contains(trimmedQuery) == true ||
                    entry.children.any { it.title.lowercase().contains(trimmedQuery) }
            }
        }
        if (filtered.isEmpty()) return@mapNotNull null
        val sorted = if (tab == DownloadLibraryTab.PROGRESS && sort.field == DownloadLibrarySortField.DATE_MODIFIED) {
            if (sort.order == DownloadLibrarySortOrder.DESCENDING) {
                filtered.sortedWith(compareByDescending<DownloadEntryUiModel> { it.isOngoing }.thenByDescending { it.timestampMs })
            } else {
                filtered.sortedWith(compareByDescending<DownloadEntryUiModel> { it.isOngoing }.thenBy { it.timestampMs })
            }
        } else {
            val comparator: Comparator<DownloadEntryUiModel> = when (sort.field) {
                DownloadLibrarySortField.NAME -> compareBy { it.title.lowercase() }
                DownloadLibrarySortField.DATE_MODIFIED -> compareBy { it.timestampMs }
            }
            if (sort.order == DownloadLibrarySortOrder.DESCENDING) {
                filtered.sortedWith(comparator.reversed())
            } else {
                filtered.sortedWith(comparator)
            }
        }
        DownloadSectionUiModel(section.category, sorted)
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
    retryFailedOfflineDownloads(context, downloads)
}

private fun retryFailedOfflineDownloads(context: Context, downloads: List<Download>) {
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
