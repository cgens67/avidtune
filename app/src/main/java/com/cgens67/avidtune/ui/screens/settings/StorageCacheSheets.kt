@file:OptIn(
    ExperimentalCoilApi::class,
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class,
)

package com.cgens67.avidtune.ui.screens.settings

import android.os.Environment
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.media3.datasource.cache.Cache
import androidx.media3.exoplayer.offline.Download
import androidx.media3.exoplayer.offline.DownloadService
import coil.annotation.ExperimentalCoilApi
import coil.compose.AsyncImage
import coil.disk.DiskCache
import com.cgens67.avidtune.R
import com.cgens67.avidtune.constants.ThumbnailCornerRadius
import com.cgens67.avidtune.db.entities.Song
import com.cgens67.avidtune.extensions.reversed
import com.cgens67.avidtune.extensions.tryOrNull
import com.cgens67.avidtune.playback.ExoDownloadService
import com.cgens67.avidtune.ui.component.AnimatedArtworkHelper
import com.cgens67.avidtune.ui.component.AnimatedArtworkVideo
import com.cgens67.avidtune.ui.component.SortHeader
import com.cgens67.avidtune.ui.player.MusicVideoEngine
import com.cgens67.avidtune.viewmodels.HistoryViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.Collator
import java.text.DateFormat
import java.util.Date
import java.util.Locale

private enum class StorageCacheSortType {
    TIME_ENTERED,
    ARTIST,
    ALBUM,
    NAME,
    SIZE,
}

private data class CachedSongInfo(
    val song: Song,
    val size: Long,
    val enteredAt: Long,
)

private data class DownloadedSongEntry(
    val id: String,
    val song: Song?,
    val sizeBytes: Long,
)

private data class CachedImageEntry(
    val file: File,
    val sizeBytes: Long,
    val modifiedAtMs: Long,
)

private data class ApkUpdateFileEntry(
    val file: File,
    val sizeBytes: Long,
    val modifiedAtMs: Long,
)

@Composable
private fun rememberSheetScrollGuard(sheetState: SheetState): NestedScrollConnection =
    remember(sheetState) {
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset =
                if (available.y > 0f && sheetState.currentValue == SheetValue.Expanded) {
                    Offset(0f, available.y)
                } else {
                    Offset.Zero
                }
        }
    }

@Composable
private fun SheetDragHandle() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .width(32.dp)
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)),
        )
    }
}

@Composable
private fun SheetEmptyMessage(
    icon: Int,
    message: String,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 36.dp, horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
            modifier = Modifier.size(40.dp),
        )
        Text(
            text = message,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
internal fun DownloadedSongsBottomSheet(
    downloadCache: Cache,
    downloadsMap: Map<String, Download>,
    viewModel: HistoryViewModel,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState()
    val nestedScrollConnection = rememberSheetScrollGuard(sheetState)
    val coroutineScope = rememberCoroutineScope()
    var refreshTrigger by remember { mutableIntStateOf(0) }
    var clearedAll by remember { mutableStateOf(false) }

    val sizeMap by produceState<Map<String, Long>>(
        initialValue = emptyMap(),
        key1 = downloadCache,
        key2 = downloadsMap,
        key3 = refreshTrigger,
    ) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                val keys = (downloadCache.keys.map { it.toString() } +
                    downloadsMap.values.filter { it.state == Download.STATE_COMPLETED }.map { it.request.id }).distinct()
                keys.mapNotNull { id ->
                    val size = tryOrNull { downloadCache.getCachedBytes(id, 0, Long.MAX_VALUE) } ?: 0L
                    if (size > 0L || downloadsMap[id]?.state == Download.STATE_COMPLETED) {
                        id to size
                    } else null
                }.toMap()
            }.getOrDefault(emptyMap())
        }
    }

    val dbSongs by remember(sizeMap) {
        val ids = sizeMap.keys.toList()
        if (ids.isEmpty()) {
            flowOf(emptyList())
        } else {
            val chunks = ids.chunked(500)
            if (chunks.size == 1) {
                viewModel.database.songsByIds(chunks.first())
            } else {
                combine(chunks.map { viewModel.database.songsByIds(it) }) { lists -> lists.flatMap { it } }
            }
        }
    }.collectAsState(initial = emptyList())

    val entries = remember(dbSongs, sizeMap, clearedAll) {
        if (clearedAll) return@remember emptyList()
        val byId = dbSongs.associateBy { it.id }
        sizeMap.entries.map { (id, size) ->
            DownloadedSongEntry(id = id, song = byId[id], sizeBytes = size)
        }.sortedByDescending { it.sizeBytes }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        dragHandle = { SheetDragHandle() },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.storage_sheet_downloaded_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = stringResource(R.string.storage_count_songs, entries.size),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (entries.isNotEmpty()) {
                    FilledTonalIconButton(
                        onClick = {
                            coroutineScope.launch(Dispatchers.IO) {
                                entries.forEach { entry ->
                                    tryOrNull {
                                        DownloadService.sendRemoveDownload(
                                            context,
                                            ExoDownloadService::class.java,
                                            entry.id,
                                            false,
                                        )
                                    }
                                    tryOrNull { downloadCache.removeResource(entry.id) }
                                }
                                withContext(Dispatchers.Main) {
                                    clearedAll = true
                                    refreshTrigger++
                                }
                            }
                        },
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.75f),
                            contentColor = MaterialTheme.colorScheme.onErrorContainer,
                        ),
                        modifier = Modifier.testTag("clear_all_downloads_sheet_button"),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.delete),
                            contentDescription = stringResource(R.string.clear_all_downloads),
                        )
                    }
                }
            }

            if (entries.isEmpty()) {
                SheetEmptyMessage(
                    icon = R.drawable.download,
                    message = stringResource(R.string.storage_sheet_empty_downloads),
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .nestedScroll(nestedScrollConnection),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(entries, key = { it.id }) { entry ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            ),
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                AsyncImage(
                                    model = entry.song?.thumbnailUrl,
                                    contentDescription = entry.song?.title,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(ThumbnailCornerRadius)),
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text(
                                        text = entry.song?.title ?: entry.id,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    val artistText = entry.song?.artists?.joinToString(", ") { it.name }.orEmpty()
                                    if (artistText.isNotBlank()) {
                                        Text(
                                            text = artistText,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    Text(
                                        text = formatStorageSize(entry.sizeBytes),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                    )
                                }
                                FilledTonalIconButton(
                                    onClick = {
                                        coroutineScope.launch(Dispatchers.IO) {
                                            tryOrNull {
                                                DownloadService.sendRemoveDownload(
                                                    context,
                                                    ExoDownloadService::class.java,
                                                    entry.id,
                                                    false,
                                                )
                                            }
                                            tryOrNull { downloadCache.removeResource(entry.id) }
                                            withContext(Dispatchers.Main) { refreshTrigger++ }
                                        }
                                    },
                                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                                        containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.72f),
                                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                                    ),
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.delete),
                                        contentDescription = stringResource(R.string.storage_remove_item),
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                        }
                    }
                    item { Spacer(modifier = Modifier.height(16.dp)) }
                }
            }
        }
    }
}

@Composable
internal fun CachedSongsBottomSheet(
    playerCache: Cache,
    viewModel: HistoryViewModel,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState()
    val nestedScrollConnection = rememberSheetScrollGuard(sheetState)
    val coroutineScope = rememberCoroutineScope()

    var sortType by remember { mutableStateOf(StorageCacheSortType.TIME_ENTERED) }
    var sortDescending by remember { mutableStateOf(true) }
    var refreshTrigger by remember { mutableIntStateOf(0) }
    var clearedAll by remember { mutableStateOf(false) }

    val cacheMetaMap by produceState<Map<String, Pair<Long, Long>>>(
        initialValue = emptyMap(),
        key1 = playerCache,
        key2 = refreshTrigger,
    ) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                playerCache.keys.mapNotNull { key ->
                    val id = key.toString()
                    val size = tryOrNull {
                        playerCache.getCachedBytes(id, 0, Long.MAX_VALUE)
                    } ?: 0L
                    if (size > 0L) {
                        val lastTouch = tryOrNull {
                            playerCache.getCachedSpans(id).maxOfOrNull { it.lastTouchTimestamp }
                        } ?: 0L
                        id to (size to lastTouch)
                    } else null
                }.toMap()
            }.getOrDefault(emptyMap())
        }
    }

    val dbSongs by remember(cacheMetaMap) {
        val ids = cacheMetaMap.keys.toList()
        if (ids.isEmpty()) {
            flowOf(emptyList())
        } else {
            val chunks = ids.chunked(500)
            if (chunks.size == 1) {
                viewModel.database.songsByIds(chunks.first())
            } else {
                combine(chunks.map { viewModel.database.songsByIds(it) }) { lists ->
                    lists.flatMap { it }
                }
            }
        }
    }.collectAsState(initial = emptyList())

    val displayedSongs = remember(dbSongs, cacheMetaMap, sortType, sortDescending, clearedAll) {
        if (clearedAll) return@remember emptyList()
        val collator = Collator.getInstance(Locale.getDefault()).apply {
            strength = Collator.PRIMARY
        }
        val items = dbSongs.mapNotNull { song ->
            val meta = cacheMetaMap[song.id] ?: return@mapNotNull null
            CachedSongInfo(song = song, size = meta.first, enteredAt = meta.second)
        }
        when (sortType) {
            StorageCacheSortType.TIME_ENTERED ->
                items.sortedWith(
                    compareBy<CachedSongInfo> { it.enteredAt }
                        .thenBy(collator) { it.song.song.title }
                        .thenBy { it.song.id }
                ).reversed(sortDescending)

            StorageCacheSortType.NAME ->
                items.sortedWith(
                    compareBy<CachedSongInfo, String>(collator) { it.song.song.title }
                        .thenBy(collator) { it.song.artists.joinToString(", ") { a -> a.name } }
                        .thenBy { it.song.id }
                ).reversed(sortDescending)

            StorageCacheSortType.ARTIST ->
                items.sortedWith(
                    compareBy<CachedSongInfo, String>(collator) { it.song.artists.joinToString(", ") { a -> a.name } }
                        .thenBy(collator) { it.song.album?.title ?: it.song.song.albumName.orEmpty() }
                        .thenBy(collator) { it.song.song.title }
                        .thenBy { it.song.id }
                ).reversed(sortDescending)

            StorageCacheSortType.ALBUM -> {
                val withAlbum = items.filter { !(it.song.album?.title ?: it.song.song.albumName).isNullOrBlank() }
                    .sortedWith(
                        compareBy<CachedSongInfo, String>(collator) { it.song.album?.title ?: it.song.song.albumName.orEmpty() }
                            .thenBy(collator) { it.song.artists.joinToString(", ") { a -> a.name } }
                            .thenBy(collator) { it.song.song.title }
                            .thenBy { it.song.id }
                    )
                    .reversed(sortDescending)
                val withoutAlbum = items.filter { (it.song.album?.title ?: it.song.song.albumName).isNullOrBlank() }
                    .sortedWith(
                        compareBy<CachedSongInfo, String>(collator) { it.song.artists.joinToString(", ") { a -> a.name } }
                            .thenBy(collator) { it.song.song.title }
                            .thenBy { it.song.id }
                    )
                    .reversed(sortDescending)
                withAlbum + withoutAlbum
            }

            StorageCacheSortType.SIZE ->
                items.sortedWith(
                    compareBy<CachedSongInfo> { it.size }
                        .thenBy(collator) { it.song.song.title }
                        .thenBy { it.song.id }
                ).reversed(sortDescending)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        dragHandle = { SheetDragHandle() },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.cached_playlist),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = pluralStringResource(
                            R.plurals.n_song,
                            displayedSongs.size,
                            displayedSongs.size,
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                if (displayedSongs.isNotEmpty()) {
                    FilledTonalIconButton(
                        onClick = {
                            coroutineScope.launch(Dispatchers.IO) {
                                try {
                                    playerCache.keys.toList().forEach { key ->
                                        tryOrNull { playerCache.removeResource(key) }
                                    }
                                    withContext(Dispatchers.Main) {
                                        clearedAll = true
                                        refreshTrigger++
                                    }
                                } catch (e: Exception) {
                                    e.printStackTrace()
                                }
                            }
                        },
                        shapes = IconButtonDefaults.shapes(),
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.75f),
                            contentColor = MaterialTheme.colorScheme.onErrorContainer,
                        ),
                        modifier = Modifier.testTag("clear_all_cached_songs_button"),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.delete),
                            contentDescription = stringResource(R.string.clear_all_downloads),
                        )
                    }
                }
            }

            if (displayedSongs.isNotEmpty()) {
                SortHeader(
                    sortType = sortType,
                    sortDescending = sortDescending,
                    onSortTypeChange = { sortType = it },
                    onSortDescendingChange = { sortDescending = it },
                    sortTypeText = { type ->
                        when (type) {
                            StorageCacheSortType.TIME_ENTERED -> R.string.sort_by_time_entered
                            StorageCacheSortType.ARTIST -> R.string.sort_by_artist
                            StorageCacheSortType.ALBUM -> R.string.sort_by_album
                            StorageCacheSortType.NAME -> R.string.sort_by_name
                            StorageCacheSortType.SIZE -> R.string.sort_by_size
                        }
                    },
                    modifier = Modifier
                        .padding(bottom = 8.dp)
                        .testTag("storage_cache_sort_header"),
                )
            } else {
                Spacer(modifier = Modifier.height(12.dp))
            }

            if (displayedSongs.isEmpty()) {
                SheetEmptyMessage(
                    icon = R.drawable.music_note,
                    message = stringResource(R.string.song_cache),
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .nestedScroll(nestedScrollConnection),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(displayedSongs, key = { it.song.id }) { songInfo ->
                        CachedSongItem(
                            songInfo = songInfo,
                            onDeleteClick = {
                                coroutineScope.launch(Dispatchers.IO) {
                                    try {
                                        val keysToRemove = playerCache.keys.filter { key ->
                                            key.contains(songInfo.song.id)
                                        }
                                        keysToRemove.forEach { key ->
                                            tryOrNull { playerCache.removeResource(key) }
                                        }
                                        withContext(Dispatchers.Main) {
                                            refreshTrigger++
                                        }
                                    } catch (e: Exception) {
                                        e.printStackTrace()
                                    }
                                }
                            },
                        )
                    }

                    item {
                        Spacer(modifier = Modifier.height(16.dp))
                    }
                }
            }
        }
    }
}

@Composable
internal fun CachedVideosBottomSheet(
    viewModel: HistoryViewModel,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState()
    val nestedScrollConnection = rememberSheetScrollGuard(sheetState)
    val coroutineScope = rememberCoroutineScope()
    var refreshTrigger by remember { mutableIntStateOf(0) }

    val entries by produceState<List<MusicVideoEngine.VideoCacheEntry>>(
        initialValue = emptyList(),
        key1 = refreshTrigger,
    ) {
        value = withContext(Dispatchers.IO) {
            MusicVideoEngine.getVideoCacheEntries(context)
        }
    }

    val dbSongs by remember(entries) {
        val ids = entries.map { it.videoId }.distinct()
        if (ids.isEmpty()) {
            flowOf(emptyList())
        } else {
            val chunks = ids.chunked(500)
            if (chunks.size == 1) {
                viewModel.database.songsByIds(chunks.first())
            } else {
                combine(chunks.map { viewModel.database.songsByIds(it) }) { lists -> lists.flatMap { it } }
            }
        }
    }.collectAsState(initial = emptyList())

    val songMap = remember(dbSongs) { dbSongs.associateBy { it.id } }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        dragHandle = { SheetDragHandle() },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.storage_sheet_videos_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = stringResource(R.string.storage_count_videos, entries.size),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (entries.isNotEmpty()) {
                    FilledTonalIconButton(
                        onClick = {
                            coroutineScope.launch(Dispatchers.IO) {
                                MusicVideoEngine.clearVideoCache(context)
                                withContext(Dispatchers.Main) { refreshTrigger++ }
                            }
                        },
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.75f),
                            contentColor = MaterialTheme.colorScheme.onErrorContainer,
                        ),
                        modifier = Modifier.testTag("clear_all_cached_videos_button"),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.delete),
                            contentDescription = stringResource(R.string.clear),
                        )
                    }
                }
            }

            if (entries.isEmpty()) {
                SheetEmptyMessage(
                    icon = R.drawable.slow_motion_video,
                    message = stringResource(R.string.storage_sheet_empty_videos),
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .nestedScroll(nestedScrollConnection),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(entries, key = { it.cacheKey }) { entry ->
                        val song = songMap[entry.videoId]
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            ),
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                AsyncImage(
                                    model = song?.thumbnailUrl,
                                    contentDescription = song?.title ?: entry.videoId,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(ThumbnailCornerRadius)),
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text(
                                        text = song?.title ?: entry.videoId,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    val detailParts = buildList {
                                        entry.height?.let { add("${it}p") }
                                        if (entry.mimeType.isNotBlank()) add(entry.mimeType.substringAfter("/"))
                                        add(formatStorageSize(entry.sizeBytes))
                                    }.joinToString(" • ")
                                    Text(
                                        text = detailParts,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                FilledTonalIconButton(
                                    onClick = {
                                        coroutineScope.launch(Dispatchers.IO) {
                                            MusicVideoEngine.removeVideoCacheEntry(context, entry.cacheKey)
                                            withContext(Dispatchers.Main) { refreshTrigger++ }
                                        }
                                    },
                                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                                        containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.72f),
                                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                                    ),
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.delete),
                                        contentDescription = stringResource(R.string.storage_remove_item),
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                        }
                    }
                    item { Spacer(modifier = Modifier.height(16.dp)) }
                }
            }
        }
    }
}

@Composable
internal fun ImageCacheGalleryBottomSheet(
    imageDiskCache: DiskCache?,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState()
    val nestedScrollConnection = rememberSheetScrollGuard(sheetState)
    val coroutineScope = rememberCoroutineScope()
    var refreshTrigger by remember { mutableIntStateOf(0) }
    var selectedImage by remember { mutableStateOf<CachedImageEntry?>(null) }

    val imageEntries by produceState<List<CachedImageEntry>>(
        initialValue = emptyList(),
        key1 = refreshTrigger,
    ) {
        value = withContext(Dispatchers.IO) {
            val coilDir = context.cacheDir.resolve("coil")
            coilDir.listFiles { file ->
                file.isFile && file.name.endsWith(".1") && file.length() > 0L
            }?.sortedByDescending { it.lastModified() }
                ?.map { file ->
                    CachedImageEntry(
                        file = file,
                        sizeBytes = file.length(),
                        modifiedAtMs = file.lastModified(),
                    )
                } ?: emptyList()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        dragHandle = { SheetDragHandle() },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.storage_sheet_images_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = stringResource(R.string.storage_count_images, imageEntries.size) +
                            " • " + stringResource(R.string.storage_sheet_images_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (imageEntries.isNotEmpty()) {
                    FilledTonalIconButton(
                        onClick = {
                            coroutineScope.launch(Dispatchers.IO) {
                                tryOrNull { imageDiskCache?.clear() }
                                withContext(Dispatchers.Main) {
                                    selectedImage = null
                                    refreshTrigger++
                                }
                            }
                        },
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.75f),
                            contentColor = MaterialTheme.colorScheme.onErrorContainer,
                        ),
                        modifier = Modifier.testTag("clear_all_cached_images_button"),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.delete),
                            contentDescription = stringResource(R.string.clear_image_cache),
                        )
                    }
                }
            }

            if (imageEntries.isEmpty()) {
                SheetEmptyMessage(
                    icon = R.drawable.image,
                    message = stringResource(R.string.storage_sheet_empty_images),
                )
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    contentPadding = PaddingValues(bottom = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .nestedScroll(nestedScrollConnection)
                        .testTag("coil_cache_grid"),
                ) {
                    items(imageEntries, key = { it.file.absolutePath }) { item ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                .clickable { selectedImage = item }
                                .testTag("cached_image_tile_${item.file.nameWithoutExtension}"),
                        ) {
                            AsyncImage(
                                model = item.file,
                                contentDescription = item.file.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.matchParentSize(),
                            )
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.78f),
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(6.dp),
                            ) {
                                Text(
                                    text = formatStorageSize(item.sizeBytes),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    selectedImage?.let { entry ->
        val dateFormat = remember { DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT) }
        ArtworkPreviewDialog(
            title = stringResource(R.string.storage_sheet_images_title),
            subtitle = "${formatStorageSize(entry.sizeBytes)} • ${dateFormat.format(Date(entry.modifiedAtMs))}",
            onDismiss = { selectedImage = null },
            onDelete = {
                coroutineScope.launch(Dispatchers.IO) {
                    tryOrNull {
                        entry.file.delete()
                        val metadataSibling = File(entry.file.parentFile, entry.file.name.removeSuffix(".1") + ".0")
                        if (metadataSibling.exists()) metadataSibling.delete()
                    }
                    withContext(Dispatchers.Main) {
                        selectedImage = null
                        refreshTrigger++
                    }
                }
            },
            previewContent = {
                AsyncImage(
                    model = entry.file,
                    contentDescription = entry.file.name,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(20.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerLowest),
                )
            },
        )
    }
}

@Composable
internal fun AnimatedArtworkCacheBottomSheet(
    onCacheChanged: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState()
    val nestedScrollConnection = rememberSheetScrollGuard(sheetState)
    val coroutineScope = rememberCoroutineScope()
    var refreshTrigger by remember { mutableIntStateOf(0) }
    var selectedArtwork by remember {
        mutableStateOf<AnimatedArtworkHelper.AnimatedArtworkCacheEntry?>(null)
    }

    val entries by produceState<List<AnimatedArtworkHelper.AnimatedArtworkCacheEntry>>(
        initialValue = emptyList(),
        key1 = refreshTrigger,
    ) {
        value = withContext(Dispatchers.IO) {
            AnimatedArtworkHelper.getDiskCacheEntries(context)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        dragHandle = { SheetDragHandle() },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.storage_sheet_animated_artwork_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = stringResource(R.string.storage_count_files, entries.size) +
                            " • " + stringResource(R.string.storage_sheet_animated_artwork_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (entries.isNotEmpty()) {
                    FilledTonalIconButton(
                        onClick = {
                            coroutineScope.launch(Dispatchers.IO) {
                                AnimatedArtworkHelper.clearDiskCache(context)
                                withContext(Dispatchers.Main) {
                                    selectedArtwork = null
                                    refreshTrigger++
                                    onCacheChanged()
                                }
                            }
                        },
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.75f),
                            contentColor = MaterialTheme.colorScheme.onErrorContainer,
                        ),
                        modifier = Modifier.testTag("clear_all_animated_artwork_button"),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.delete),
                            contentDescription = stringResource(R.string.clear_animated_artwork_cache),
                        )
                    }
                }
            }

            if (entries.isEmpty()) {
                SheetEmptyMessage(
                    icon = R.drawable.slow_motion_video,
                    message = stringResource(R.string.storage_sheet_empty_animated_artwork),
                )
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    contentPadding = PaddingValues(bottom = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .nestedScroll(nestedScrollConnection)
                        .testTag("animated_artwork_cache_grid"),
                ) {
                    items(entries, key = { it.cacheKey }) { item ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                .clickable { selectedArtwork = item }
                                .testTag("animated_artwork_tile_${item.displayTitle}"),
                        ) {
                            Column(
                                modifier = Modifier
                                    .matchParentSize()
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.slow_motion_video),
                                    contentDescription = item.displayTitle,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(28.dp),
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = item.displayTitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center,
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.9f),
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(6.dp),
                            ) {
                                Text(
                                    text = item.formatLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.82f),
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(6.dp),
                            ) {
                                Text(
                                    text = formatStorageSize(item.sizeBytes),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    selectedArtwork?.let { entry ->
        val subtitle = buildList {
            entry.subtitle?.let(::add)
            add(entry.formatLabel)
            add(formatStorageSize(entry.sizeBytes))
        }.joinToString(" • ")

        ArtworkPreviewDialog(
            title = entry.displayTitle,
            subtitle = subtitle,
            onDismiss = { selectedArtwork = null },
            onDelete = {
                coroutineScope.launch(Dispatchers.IO) {
                    AnimatedArtworkHelper.removeDiskCacheEntry(context, entry.relatedKeys)
                    withContext(Dispatchers.Main) {
                        selectedArtwork = null
                        refreshTrigger++
                        onCacheChanged()
                    }
                }
            },
            previewContent = {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(20.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerLowest),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.slow_motion_video),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                        modifier = Modifier.size(48.dp),
                    )
                    AnimatedArtworkVideo(
                        videoUrl = entry.cacheKey,
                        isActive = true,
                        modifier = Modifier.matchParentSize(),
                    )
                }
            },
        )
    }
}

@Composable
private fun ArtworkPreviewDialog(
    title: String,
    subtitle: String,
    onDismiss: () -> Unit,
    onDelete: () -> Unit,
    previewContent: @Composable () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .widthIn(max = 460.dp)
                .testTag("artwork_preview_dialog"),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("artwork_preview_close_button"),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.close),
                            contentDescription = stringResource(R.string.storage_preview_close),
                        )
                    }
                }

                previewContent()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    FilledTonalIconButton(
                        onClick = onDelete,
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.85f),
                            contentColor = MaterialTheme.colorScheme.onErrorContainer,
                        ),
                        modifier = Modifier.testTag("artwork_preview_delete_button"),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.delete),
                            contentDescription = stringResource(R.string.storage_remove_item),
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun UpdateFilesBottomSheet(
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState()
    val nestedScrollConnection = rememberSheetScrollGuard(sheetState)
    val coroutineScope = rememberCoroutineScope()
    var refreshTrigger by remember { mutableIntStateOf(0) }
    val dateFormat = remember { DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT) }

    val apkFiles by produceState<List<ApkUpdateFileEntry>>(
        initialValue = emptyList(),
        key1 = refreshTrigger,
    ) {
        value = withContext(Dispatchers.IO) {
            val dir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
            dir?.listFiles { file -> file.isFile && file.extension.equals("apk", ignoreCase = true) }
                ?.sortedByDescending { it.lastModified() }
                ?.map {
                    ApkUpdateFileEntry(
                        file = it,
                        sizeBytes = it.length(),
                        modifiedAtMs = it.lastModified(),
                    )
                } ?: emptyList()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        dragHandle = { SheetDragHandle() },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.storage_sheet_updates_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = stringResource(R.string.storage_count_files, apkFiles.size),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (apkFiles.isNotEmpty()) {
                    FilledTonalIconButton(
                        onClick = {
                            coroutineScope.launch(Dispatchers.IO) {
                                apkFiles.forEach { tryOrNull { it.file.delete() } }
                                withContext(Dispatchers.Main) { refreshTrigger++ }
                            }
                        },
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.75f),
                            contentColor = MaterialTheme.colorScheme.onErrorContainer,
                        ),
                        modifier = Modifier.testTag("clear_all_update_files_button"),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.delete),
                            contentDescription = stringResource(R.string.clear),
                        )
                    }
                }
            }

            if (apkFiles.isEmpty()) {
                SheetEmptyMessage(
                    icon = R.drawable.update,
                    message = stringResource(R.string.storage_sheet_empty_updates),
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .nestedScroll(nestedScrollConnection),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(apkFiles, key = { it.file.absolutePath }) { apk ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            ),
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.update),
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text(
                                        text = apk.file.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "${formatStorageSize(apk.sizeBytes)} • ${dateFormat.format(Date(apk.modifiedAtMs))}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                FilledTonalIconButton(
                                    onClick = {
                                        coroutineScope.launch(Dispatchers.IO) {
                                            tryOrNull { apk.file.delete() }
                                            withContext(Dispatchers.Main) { refreshTrigger++ }
                                        }
                                    },
                                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                                        containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.72f),
                                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                                    ),
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.delete),
                                        contentDescription = stringResource(R.string.storage_remove_item),
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                        }
                    }
                    item { Spacer(modifier = Modifier.height(16.dp)) }
                }
            }
        }
    }
}

@Composable
private fun CachedSongItem(
    songInfo: CachedSongInfo,
    onDeleteClick: () -> Unit,
) {
    val artistsText = songInfo.song.artists.joinToString(", ") { it.name }
    val albumTitle = songInfo.song.album?.title ?: songInfo.song.song.albumName
    val subtitleText = if (!albumTitle.isNullOrBlank()) {
        if (artistsText.isNotBlank()) "$artistsText • $albumTitle" else albumTitle
    } else {
        artistsText
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            AsyncImage(
                model = songInfo.song.thumbnailUrl,
                contentDescription = songInfo.song.title,
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(ThumbnailCornerRadius)),
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = songInfo.song.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (subtitleText.isNotBlank()) {
                    Text(
                        text = subtitleText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = formatStorageSize(songInfo.size),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                )
            }

            FilledTonalIconButton(
                onClick = onDeleteClick,
                shapes = IconButtonDefaults.shapes(),
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.72f),
                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                ),
            ) {
                Icon(
                    painter = painterResource(R.drawable.delete),
                    contentDescription = stringResource(R.string.clear_song_cache),
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

internal fun formatStorageSize(bytes: Long): String {
    if (bytes <= 0) return "0 B"
    val units = arrayOf("B", "KB", "MB", "GB", "TB")
    var size = bytes.toDouble()
    var unitIndex = 0
    while (size >= 999.995 && unitIndex < units.size - 1) {
        size /= 1000.0
        unitIndex++
    }

    return if (unitIndex == 0) {
        "$bytes B"
    } else {
        val formattedSize = String.format(Locale.US, "%.2f", size)
        val cleanSize = formattedSize.trimEnd('0').trimEnd('.')
        "$cleanSize ${units[unitIndex]}"
    }
}

internal fun formatCacheLimitOptionMb(megabytes: Int): String =
    if (megabytes >= 1024 && megabytes % 1024 == 0) {
        "${megabytes / 1024} GB"
    } else if (megabytes >= 1000) {
        val gb = String.format(Locale.US, "%.2f", megabytes / 1024.0).trimEnd('0').trimEnd('.')
        "$gb GB"
    } else {
        "$megabytes MB"
    }
