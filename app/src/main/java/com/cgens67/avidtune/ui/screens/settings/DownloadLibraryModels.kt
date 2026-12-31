@file:OptIn(androidx.media3.common.util.UnstableApi::class)

package com.cgens67.avidtune.ui.screens.settings

import androidx.compose.runtime.Immutable
import androidx.media3.exoplayer.offline.Download
import com.cgens67.avidtune.R
import com.cgens67.avidtune.db.entities.Song
import com.cgens67.avidtune.playback.BatchExportTaskState
import com.cgens67.avidtune.playback.SingleExportTaskState

internal enum class DownloadLibraryTab {
    DOWNLOADED,
    PROGRESS,
}

internal enum class DownloadLibrarySortField {
    NAME,
    DATE_MODIFIED,
}

internal enum class DownloadLibrarySortOrder {
    ASCENDING,
    DESCENDING,
}

@Immutable
internal data class DownloadLibrarySort(
    val field: DownloadLibrarySortField = DownloadLibrarySortField.DATE_MODIFIED,
    val order: DownloadLibrarySortOrder = DownloadLibrarySortOrder.DESCENDING,
)

internal enum class DownloadFilterCategory {
    ALBUMS,
    SONGS,
    OFFLINE,
    EXPORTS,
}

internal enum class DownloadTopBarMode {
    DEFAULT,
    SEARCH,
    SELECTION,
}

internal sealed interface DownloadEntryPayload {
    data class OfflineSong(
        val songId: String,
        val song: Song?,
        val download: Download,
    ) : DownloadEntryPayload

    data class OfflineAlbum(
        val albumId: String,
        val songs: List<Song>,
        val downloadIds: List<String>,
    ) : DownloadEntryPayload

    data class SingleExport(
        val task: SingleExportTaskState,
    ) : DownloadEntryPayload

    data class BatchExport(
        val task: BatchExportTaskState,
    ) : DownloadEntryPayload
}

@Immutable
internal data class DownloadEntryUiModel(
    val id: String,
    val title: String,
    val supportingText: String?,
    val thumbnailUrl: String?,
    val category: DownloadFilterCategory,
    val payload: DownloadEntryPayload,
    val sizeBytes: Long = 0L,
    val totalBytes: Long = 0L,
    val durationSeconds: Int? = null,
    val totalCount: Int = 1,
    val progress: Float = 0f,
    val hasDeterminateProgress: Boolean = true,
    val paused: Boolean = false,
    val failed: Boolean = false,
    val removing: Boolean = false,
    val completed: Boolean = false,
    val timestampMs: Long = 0L,
    val destinationRoute: String? = null,
    val children: List<DownloadEntryUiModel> = emptyList(),
) {
    val percent: Int
        get() = (progress * 100f).toInt().coerceIn(0, 100)

    val isOngoing: Boolean
        get() = when (payload) {
            is DownloadEntryPayload.OfflineSong -> payload.download.state != Download.STATE_COMPLETED &&
                payload.download.state != Download.STATE_REMOVING
            is DownloadEntryPayload.SingleExport -> payload.task.isOngoing
            is DownloadEntryPayload.BatchExport -> payload.task.isOngoing
            is DownloadEntryPayload.OfflineAlbum -> false
        }

    val isActive: Boolean
        get() = when (payload) {
            is DownloadEntryPayload.OfflineSong -> {
                val s = payload.download.state
                s == Download.STATE_DOWNLOADING || s == Download.STATE_QUEUED || s == Download.STATE_RESTARTING
            }
            is DownloadEntryPayload.SingleExport -> payload.task.isActive
            is DownloadEntryPayload.BatchExport -> payload.task.isActive
            is DownloadEntryPayload.OfflineAlbum -> false
        }

    val playableSongs: List<Song>
        get() = when (payload) {
            is DownloadEntryPayload.OfflineSong -> listOfNotNull(payload.song)
            is DownloadEntryPayload.OfflineAlbum -> payload.songs
            is DownloadEntryPayload.SingleExport -> listOf(payload.task.song)
            is DownloadEntryPayload.BatchExport -> payload.task.allSongs
        }

    val removableDownloadIds: List<String>
        get() = when (payload) {
            is DownloadEntryPayload.OfflineSong -> listOf(payload.songId)
            is DownloadEntryPayload.OfflineAlbum -> payload.downloadIds
            else -> emptyList()
        }
}

@Immutable
internal data class DownloadSectionUiModel(
    val category: DownloadFilterCategory,
    val entries: List<DownloadEntryUiModel>,
) {
    val progress: Float
        get() = if (entries.isEmpty()) 0f else entries.map { it.progress }.average().toFloat().coerceIn(0f, 1f)

    val percent: Int
        get() = (progress * 100f).toInt().coerceIn(0, 100)

    val paused: Boolean
        get() = entries.isNotEmpty() && entries.all { it.paused } && entries.none { it.isActive }

    val bytesDownloaded: Long
        get() = entries.sumOf { it.sizeBytes }

    val totalBytes: Long
        get() = entries.sumOf { it.totalBytes }
}

@Immutable
internal data class DownloadStorageSummary(
    val songCount: Int,
    val albumCount: Int,
    val bytes: Long,
)

@Immutable
internal data class DownloadQueueSummary(
    val activeCount: Int,
    val pausedCount: Int,
    val failedCount: Int,
    val finishedExportCount: Int,
    val progress: Float,
    val allPaused: Boolean,
    val hasOngoing: Boolean,
    val bytesDownloaded: Long,
    val totalBytes: Long,
) {
    val percent: Int
        get() = (progress * 100f).toInt().coerceIn(0, 100)

    val totalVisibleCount: Int
        get() = activeCount + pausedCount + failedCount
}

internal sealed interface DownloadRow {
    val key: String

    data class Entry(
        val entry: DownloadEntryUiModel,
    ) : DownloadRow {
        override val key: String = entry.id
    }

    data class Child(
        val parent: DownloadEntryUiModel,
        val child: DownloadEntryUiModel,
    ) : DownloadRow {
        override val key: String = "child:${parent.id}:${child.id}"
    }
}

internal sealed interface DownloadRemovalConfirmation {
    val cancelsActiveDownloads: Boolean

    data class Entry(
        val entry: DownloadEntryUiModel,
        override val cancelsActiveDownloads: Boolean,
    ) : DownloadRemovalConfirmation

    data class Section(
        val section: DownloadSectionUiModel,
        override val cancelsActiveDownloads: Boolean,
    ) : DownloadRemovalConfirmation

    data class Selection(
        val entries: List<DownloadEntryUiModel>,
        override val cancelsActiveDownloads: Boolean,
    ) : DownloadRemovalConfirmation

    data class Queue(
        override val cancelsActiveDownloads: Boolean = true,
    ) : DownloadRemovalConfirmation
}

internal fun DownloadSectionUiModel.rows(expandedIds: List<String>): List<DownloadRow> =
    buildList {
        entries.forEach { entry ->
            add(DownloadRow.Entry(entry))
            if (entry.id in expandedIds) {
                entry.children.forEach { child ->
                    add(DownloadRow.Child(parent = entry, child = child))
                }
            }
        }
    }

internal fun DownloadFilterCategory.titleRes(): Int =
    when (this) {
        DownloadFilterCategory.ALBUMS -> R.string.albums
        DownloadFilterCategory.SONGS -> R.string.songs
        DownloadFilterCategory.OFFLINE -> R.string.offline_downloads_section
        DownloadFilterCategory.EXPORTS -> R.string.exports_section
    }

internal fun DownloadFilterCategory.chipLabelRes(): Int =
    when (this) {
        DownloadFilterCategory.ALBUMS -> R.string.albums
        DownloadFilterCategory.SONGS -> R.string.songs
        DownloadFilterCategory.OFFLINE -> R.string.offline_tab_label
        DownloadFilterCategory.EXPORTS -> R.string.exports_filter_label
    }

internal fun DownloadFilterCategory.iconRes(): Int =
    when (this) {
        DownloadFilterCategory.ALBUMS -> R.drawable.album
        DownloadFilterCategory.SONGS -> R.drawable.music_note
        DownloadFilterCategory.OFFLINE -> R.drawable.offline
        DownloadFilterCategory.EXPORTS -> R.drawable.download
    }

internal fun DownloadLibrarySortField.labelRes(): Int =
    when (this) {
        DownloadLibrarySortField.NAME -> R.string.sort_by_name
        DownloadLibrarySortField.DATE_MODIFIED -> R.string.sort_by_last_updated
    }

internal fun DownloadLibrarySortOrder.labelRes(): Int =
    when (this) {
        DownloadLibrarySortOrder.ASCENDING -> R.string.sort_order_ascending
        DownloadLibrarySortOrder.DESCENDING -> R.string.sort_order_descending
    }

internal fun DownloadLibrarySortOrder.iconRes(): Int =
    when (this) {
        DownloadLibrarySortOrder.ASCENDING -> R.drawable.arrow_upward
        DownloadLibrarySortOrder.DESCENDING -> R.drawable.arrow_downward
    }

internal fun DownloadEntryUiModel.placeholderIcon(): Int =
    when (category) {
        DownloadFilterCategory.ALBUMS -> R.drawable.album
        DownloadFilterCategory.EXPORTS -> R.drawable.download
        else -> R.drawable.music_note
    }
