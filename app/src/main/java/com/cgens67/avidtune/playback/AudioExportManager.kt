package com.cgens67.avidtune.playback

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.cache.SimpleCache
import com.cgens67.avidtune.R
import com.cgens67.avidtune.db.MusicDatabase
import com.cgens67.avidtune.db.entities.Song
import com.cgens67.avidtune.di.DownloadCache
import com.cgens67.avidtune.di.PlayerCache
import com.cgens67.avidtune.lyrics.LyricsHelper
import com.cgens67.avidtune.models.toMediaMetadata
import com.cgens67.avidtune.models.toSong
import com.cgens67.avidtune.ui.component.BatchExportState
import com.cgens67.avidtune.ui.component.BatchTrackFailure
import com.cgens67.avidtune.ui.component.ExportState
import com.cgens67.avidtune.ui.component.StreamInfo
import com.cgens67.avidtune.ui.component.TrackBatchStatus
import com.cgens67.avidtune.utils.AudioExportHelper
import com.cgens67.avidtune.utils.AudioExportOptions
import com.cgens67.avidtune.utils.ExportPhase
import com.cgens67.innertube.YouTube
import com.cgens67.innertube.models.SongItem
import com.cgens67.innertube.utils.completed
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

sealed interface PresentedExportSheet {
    data class Single(val song: Song) : PresentedExportSheet
    data class Batch(
        val batchKey: String,
        val title: String,
    ) : PresentedExportSheet
}

data class SingleExportTaskState(
    val song: Song,
    val state: ExportState = ExportState.IDLE,
    val resumeState: ExportState = ExportState.DOWNLOADING,
    val phase: ExportPhase = ExportPhase.DOWNLOADING,
    val progress: Float = 0f,
    val downloadedBytes: Long = 0L,
    val totalSizeBytes: Long = 0L,
    val source: String = "",
    val tagsEmbedded: Boolean = false,
    val errorMessage: String = "",
    val availableStreams: List<StreamInfo> = emptyList(),
) {
    val isActive: Boolean
        get() = state == ExportState.FETCHING || state == ExportState.DOWNLOADING

    val isPaused: Boolean
        get() = state == ExportState.PAUSED

    val isOngoing: Boolean
        get() = isActive || isPaused
}

data class BatchExportTaskState(
    val batchKey: String,
    val title: String,
    val allSongs: List<Song>,
    val subfolderDefault: String?,
    val preserveTrackNumbers: Boolean,
    val isLoadingTracks: Boolean = false,
    val loadError: String? = null,
    val state: BatchExportState = BatchExportState.CONFIGURE,
    val currentIndex: Int = 0,
    val totalToExport: Int = 0,
    val currentSongTitle: String = "",
    val currentPhase: ExportPhase = ExportPhase.FETCHING_STREAM,
    val currentTrackProgress: Float = 0f,
    val succeededCount: Int = 0,
    val failedTracks: List<BatchTrackFailure> = emptyList(),
    val trackStatuses: Map<String, TrackBatchStatus> = emptyMap(),
    val wasCancelled: Boolean = false,
) {
    val isActive: Boolean
        get() = state == BatchExportState.RUNNING

    val isPaused: Boolean
        get() = state == BatchExportState.PAUSED

    val isOngoing: Boolean
        get() = isActive || isPaused
}

sealed interface ExportNotificationEvent {
    data class SingleCompleted(
        val songId: String,
        val title: String,
        val success: Boolean,
        val detail: String? = null,
    ) : ExportNotificationEvent

    data class BatchCompleted(
        val batchKey: String,
        val title: String,
        val succeededCount: Int,
        val failedCount: Int,
        val wasCancelled: Boolean,
    ) : ExportNotificationEvent
}

@Singleton
@OptIn(UnstableApi::class)
class AudioExportManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val database: MusicDatabase,
    private val lyricsHelper: LyricsHelper,
    @DownloadCache private val downloadCache: SimpleCache,
    @PlayerCache private val playerCache: SimpleCache,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _presentedSheet = MutableStateFlow<PresentedExportSheet?>(null)
    val presentedSheet: StateFlow<PresentedExportSheet?> = _presentedSheet.asStateFlow()

    private val _singleTasks = MutableStateFlow<Map<String, SingleExportTaskState>>(emptyMap())
    val singleTasks: StateFlow<Map<String, SingleExportTaskState>> = _singleTasks.asStateFlow()

    private val _batchTask = MutableStateFlow<BatchExportTaskState?>(null)
    val batchTask: StateFlow<BatchExportTaskState?> = _batchTask.asStateFlow()

    private val _notificationEvents = MutableSharedFlow<ExportNotificationEvent>(extraBufferCapacity = 16)
    val notificationEvents: SharedFlow<ExportNotificationEvent> = _notificationEvents.asSharedFlow()

    val hasActiveExports: StateFlow<Boolean> = combine(_singleTasks, _batchTask) { singles, batch ->
        singles.values.any { it.isActive } || (batch?.isActive == true)
    }.stateIn(scope, SharingStarted.Eagerly, false)

    val hasOngoingExports: StateFlow<Boolean> = combine(_singleTasks, _batchTask) { singles, batch ->
        singles.values.any { it.isOngoing } || (batch?.isOngoing == true)
    }.stateIn(scope, SharingStarted.Eagerly, false)

    private val singleJobs = ConcurrentHashMap<String, Job>()
    private val singlePauseGates = ConcurrentHashMap<String, MutableStateFlow<Boolean>>()
    private var batchJob: Job? = null
    private var batchFetchJob: Job? = null
    private val batchPauseGate = MutableStateFlow(false)

    @Volatile
    private var lastNotificationTargetType: String? = null

    @Volatile
    private var lastNotificationSongId: String? = null

    private fun isKnownLivestream(songId: String): Boolean {
        return MusicService.instance?.isMediaLive(songId) == true
    }

    fun openSingleExport(song: Song) {
        if (isKnownLivestream(song.id)) {
            android.os.Handler(android.os.Looper.getMainLooper()).post {
                android.widget.Toast.makeText(
                    context,
                    R.string.livestream_export_unsupported,
                    android.widget.Toast.LENGTH_SHORT
                ).show()
            }
            return
        }
        _singleTasks.update { current ->
            if (current.containsKey(song.id)) current
            else current + (song.id to SingleExportTaskState(
                song = song,
                source = context.getString(R.string.source_google_innertube)
            ))
        }
        lastNotificationTargetType = TARGET_SINGLE
        lastNotificationSongId = song.id
        _presentedSheet.value = PresentedExportSheet.Single(song)
    }

    fun openBatchExport(
        title: String,
        songs: List<Song>,
        subfolderDefault: String? = title,
        preserveTrackNumbers: Boolean = false,
    ) {
        val batchKey = buildBatchKey(title, songs)
        val existing = _batchTask.value
        val shouldKeepExisting = existing != null && (
            existing.isOngoing ||
                (existing.batchKey == batchKey && !existing.isLoadingTracks && existing.loadError == null)
            )
        if (!shouldKeepExisting) {
            batchFetchJob?.cancel()
            _batchTask.value = BatchExportTaskState(
                batchKey = batchKey,
                title = title,
                allSongs = songs,
                subfolderDefault = subfolderDefault,
                preserveTrackNumbers = preserveTrackNumbers,
            )
        }
        val activeBatch = _batchTask.value
        lastNotificationTargetType = TARGET_BATCH
        _presentedSheet.value = PresentedExportSheet.Batch(
            batchKey = activeBatch?.batchKey ?: batchKey,
            title = activeBatch?.title ?: title,
        )
    }

    fun openYouTubePlaylistBatchExport(
        playlistId: String,
        title: String,
        preloadedSongs: List<SongItem>,
    ) {
        if (preloadedSongs.isNotEmpty()) {
            openBatchExport(
                title = title,
                songs = preloadedSongs.map { it.toMediaMetadata().toSong() },
                subfolderDefault = title,
                preserveTrackNumbers = true,
            )
            return
        }

        val existing = _batchTask.value
        if (existing != null && existing.isOngoing) {
            _presentedSheet.value = PresentedExportSheet.Batch(existing.batchKey, existing.title)
            return
        }

        val batchKey = "yt_playlist:$playlistId"
        batchFetchJob?.cancel()
        _batchTask.value = BatchExportTaskState(
            batchKey = batchKey,
            title = title,
            allSongs = emptyList(),
            subfolderDefault = title,
            preserveTrackNumbers = true,
            isLoadingTracks = true,
        )
        lastNotificationTargetType = TARGET_BATCH
        _presentedSheet.value = PresentedExportSheet.Batch(batchKey, title)

        batchFetchJob = scope.launch {
            try {
                val fetched = YouTube.playlist(playlistId).completed().getOrNull()?.songs.orEmpty()
                val mapped = fetched.map { it.toMediaMetadata().toSong() }
                if (mapped.isEmpty()) {
                    _batchTask.update { current ->
                        if (current?.batchKey == batchKey) {
                            current.copy(
                                isLoadingTracks = false,
                                loadError = context.getString(R.string.export_error_extraction_failed)
                            )
                        } else current
                    }
                } else {
                    _batchTask.update { current ->
                        if (current?.batchKey == batchKey) {
                            current.copy(
                                allSongs = mapped,
                                isLoadingTracks = false,
                                loadError = null,
                            )
                        } else current
                    }
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                _batchTask.update { current ->
                    if (current?.batchKey == batchKey) {
                        current.copy(
                            isLoadingTracks = false,
                            loadError = e.message ?: context.getString(R.string.export_error_network)
                        )
                    } else current
                }
            }
        }
    }

    fun dismissSheet() {
        _presentedSheet.value = null
    }

    fun reopenFromNotification(targetType: String? = null, songId: String? = null) {
        val resolvedType = targetType ?: lastNotificationTargetType
        if (resolvedType == TARGET_BATCH || (resolvedType == null && _batchTask.value != null)) {
            val batch = _batchTask.value
            if (batch != null) {
                _presentedSheet.value = PresentedExportSheet.Batch(batch.batchKey, batch.title)
                return
            }
        }

        val resolvedSongId = songId ?: lastNotificationSongId
        val task = resolvedSongId?.let { _singleTasks.value[it] }
            ?: _singleTasks.value.values.firstOrNull { it.isActive }
            ?: _singleTasks.value.values.lastOrNull()
        if (task != null) {
            _presentedSheet.value = PresentedExportSheet.Single(task.song)
            return
        }

        _batchTask.value?.let { batch ->
            _presentedSheet.value = PresentedExportSheet.Batch(batch.batchKey, batch.title)
        }
    }

    fun startSingleExport(song: Song, options: AudioExportOptions) {
        singlePauseGates.remove(song.id)?.value = false
        singleJobs.remove(song.id)?.cancel()
        singlePauseGates[song.id] = MutableStateFlow(false)
        lastNotificationTargetType = TARGET_SINGLE
        lastNotificationSongId = song.id

        _singleTasks.update { current ->
            current + (song.id to SingleExportTaskState(
                song = song,
                state = ExportState.FETCHING,
                resumeState = ExportState.FETCHING,
                phase = ExportPhase.FETCHING_STREAM,
                source = context.getString(R.string.source_google_innertube),
            ))
        }
        startForegroundExportService()

        val job = scope.launch {
            try {
                val dbFormat = runCatching { database.format(song.id).first() }.getOrNull()
                if (isKnownLivestream(song.id) || dbFormat?.mimeType.equals("application/x-mpegURL", ignoreCase = true)) {
                    val errorMsg = context.getString(R.string.livestream_export_unsupported)
                    _singleTasks.update { current ->
                        current + (song.id to (current[song.id] ?: SingleExportTaskState(song)).copy(
                            state = ExportState.ERROR,
                            errorMessage = errorMsg,
                        ))
                    }
                    return@launch
                }
                val cachedOutcome = AudioExportHelper.tryExportFromLocalCache(
                    context = context,
                    database = database,
                    lyricsHelper = lyricsHelper,
                    downloadCache = downloadCache,
                    playerCache = playerCache,
                    song = song,
                    options = options,
                    onCacheHit = { _, totalBytes, sourceLabel ->
                        _singleTasks.update { current ->
                            current + (song.id to (current[song.id] ?: SingleExportTaskState(song)).copy(
                                state = ExportState.DOWNLOADING,
                                phase = ExportPhase.DOWNLOADING,
                                progress = 0f,
                                downloadedBytes = 0L,
                                totalSizeBytes = totalBytes,
                                source = sourceLabel,
                                errorMessage = "",
                            ))
                        }
                    },
                    onPhase = { phase ->
                        _singleTasks.update { current ->
                            val existing = current[song.id] ?: return@update current
                            current + (song.id to existing.copy(phase = phase))
                        }
                    },
                    onProgress = { dlBytes, totalBytes, fraction ->
                        _singleTasks.update { current ->
                            val existing = current[song.id] ?: return@update current
                            current + (song.id to existing.copy(
                                downloadedBytes = dlBytes,
                                totalSizeBytes = if (totalBytes > 0) totalBytes else existing.totalSizeBytes,
                                progress = fraction,
                            ))
                        }
                    },
                    awaitIfPaused = { awaitSingleNotPaused(song.id) },
                )
                coroutineContext.ensureActive()
                awaitSingleNotPaused(song.id)

                if (cachedOutcome != null) {
                    _singleTasks.update { current ->
                        val existing = current[song.id] ?: SingleExportTaskState(song)
                        current + (song.id to existing.copy(
                            state = ExportState.SUCCESS,
                            progress = 1f,
                            totalSizeBytes = cachedOutcome.bytesWritten.coerceAtLeast(existing.totalSizeBytes),
                            tagsEmbedded = cachedOutcome.tagsEmbedded,
                            source = cachedOutcome.source,
                        ))
                    }
                    _notificationEvents.tryEmit(
                        ExportNotificationEvent.SingleCompleted(
                            songId = song.id,
                            title = song.song.title,
                            success = true,
                        )
                    )
                    return@launch
                }

                val streams = AudioExportHelper.fetchCandidateStreams(
                    context = context,
                    database = database,
                    songId = song.song.id,
                )
                coroutineContext.ensureActive()

                if (streams.isEmpty()) {
                    val errorMsg = context.getString(R.string.export_error_extraction_failed)
                    _singleTasks.update { current ->
                        current + (song.id to (current[song.id] ?: SingleExportTaskState(song)).copy(
                            state = ExportState.ERROR,
                            errorMessage = errorMsg,
                        ))
                    }
                    _notificationEvents.tryEmit(
                        ExportNotificationEvent.SingleCompleted(
                            songId = song.id,
                            title = song.song.title,
                            success = false,
                            detail = errorMsg,
                        )
                    )
                    return@launch
                }

                val match = AudioExportHelper.selectBestStream(
                    streams = streams,
                    preferredFormat = options.format,
                    preferredQuality = options.quality,
                )
                if (match == null) {
                    _singleTasks.update { current ->
                        current + (song.id to (current[song.id] ?: SingleExportTaskState(song)).copy(
                            state = ExportState.QUALITY_UNAVAILABLE,
                            availableStreams = streams,
                        ))
                    }
                    return@launch
                }

                val orderedCandidates = buildList {
                    add(match)
                    addAll(streams.filter { it.url != match.url }.take(2))
                }
                var lastStreamError: Exception? = null
                var exported = false
                for (candidate in orderedCandidates) {
                    try {
                        runSingleStreamExport(song = song, stream = candidate, options = options)
                        exported = true
                        break
                    } catch (ce: CancellationException) {
                        throw ce
                    } catch (e: Exception) {
                        lastStreamError = e
                        val is403 = e.message?.contains("403") == true
                        if (!is403) throw e
                        Timber.w(e, "Export stream returned 403 for %s, trying next candidate", song.song.title)
                    }
                }
                if (!exported) {
                    val connectivityManager =
                        context.getSystemService(Context.CONNECTIVITY_SERVICE) as? android.net.ConnectivityManager
                    val fallbackData = com.cgens67.avidtune.utils.YTPlayerUtils.playerResponseForPlayback(
                        videoId = song.song.id,
                        audioQuality = com.cgens67.avidtune.constants.AudioQuality.HIGH,
                        connectivityManager = connectivityManager,
                        context = context,
                        requireProgressiveForDownload = true,
                    ).getOrNull()
                    if (fallbackData != null) {
                        val fmt = fallbackData.format
                        val isWebm = fmt.mimeType.contains("webm", ignoreCase = true) ||
                            fmt.mimeType.contains("opus", ignoreCase = true)
                        val fallbackStream = StreamInfo(
                            url = fallbackData.streamUrl,
                            ext = if (isWebm) "opus" else "m4a",
                            bitrate = (fmt.bitrate.takeIf { it > 0 } ?: 128000) / 1000,
                            itag = fmt.itag,
                            source = context.getString(R.string.source_google_innertube),
                            sizeBytes = fmt.contentLength ?: 0L,
                            headers = fallbackData.streamHeaders,
                        )
                        runSingleStreamExport(song = song, stream = fallbackStream, options = options)
                    } else {
                        throw lastStreamError ?: IllegalStateException(context.getString(R.string.export_error_extraction_failed))
                    }
                }
            } catch (_: CancellationException) {
                _singleTasks.update { current ->
                    current + (song.id to SingleExportTaskState(
                        song = song,
                        state = ExportState.IDLE,
                        source = context.getString(R.string.source_google_innertube),
                    ))
                }
            } catch (e: Exception) {
                Timber.e(e, "Single export failed for %s", song.song.title)
                val msg = e.message ?: context.getString(R.string.export_error_network)
                _singleTasks.update { current ->
                    current + (song.id to (current[song.id] ?: SingleExportTaskState(song)).copy(
                        state = ExportState.ERROR,
                        errorMessage = msg,
                    ))
                }
                _notificationEvents.tryEmit(
                    ExportNotificationEvent.SingleCompleted(
                        songId = song.id,
                        title = song.song.title,
                        success = false,
                        detail = msg,
                    )
                )
            } finally {
                singleJobs.remove(song.id)
                singlePauseGates.remove(song.id)?.value = false
            }
        }
        singleJobs[song.id] = job
    }

    fun startSingleWithStream(song: Song, stream: StreamInfo, options: AudioExportOptions) {
        singlePauseGates.remove(song.id)?.value = false
        singleJobs.remove(song.id)?.cancel()
        singlePauseGates[song.id] = MutableStateFlow(false)
        lastNotificationTargetType = TARGET_SINGLE
        lastNotificationSongId = song.id

        _singleTasks.update { current ->
            current + (song.id to SingleExportTaskState(
                song = song,
                state = ExportState.DOWNLOADING,
                resumeState = ExportState.DOWNLOADING,
                phase = ExportPhase.DOWNLOADING,
                source = stream.source,
                totalSizeBytes = stream.sizeBytes,
            ))
        }
        startForegroundExportService()

        val job = scope.launch {
            try {
                runSingleStreamExport(song = song, stream = stream, options = options)
            } catch (_: CancellationException) {
                _singleTasks.update { current ->
                    current + (song.id to SingleExportTaskState(
                        song = song,
                        state = ExportState.IDLE,
                        source = context.getString(R.string.source_google_innertube),
                    ))
                }
            } catch (e: Exception) {
                Timber.e(e, "Single stream export failed for %s", song.song.title)
                val msg = e.message ?: context.getString(R.string.export_error_network)
                _singleTasks.update { current ->
                    current + (song.id to (current[song.id] ?: SingleExportTaskState(song)).copy(
                        state = ExportState.ERROR,
                        errorMessage = msg,
                    ))
                }
                _notificationEvents.tryEmit(
                    ExportNotificationEvent.SingleCompleted(
                        songId = song.id,
                        title = song.song.title,
                        success = false,
                        detail = msg,
                    )
                )
            } finally {
                singleJobs.remove(song.id)
                singlePauseGates.remove(song.id)?.value = false
            }
        }
        singleJobs[song.id] = job
    }

    private suspend fun runSingleStreamExport(
        song: Song,
        stream: StreamInfo,
        options: AudioExportOptions,
    ) {
        _singleTasks.update { current ->
            current + (song.id to (current[song.id] ?: SingleExportTaskState(song)).copy(
                state = ExportState.DOWNLOADING,
                phase = ExportPhase.DOWNLOADING,
                progress = 0f,
                downloadedBytes = 0L,
                totalSizeBytes = stream.sizeBytes,
                source = stream.source,
                errorMessage = "",
            ))
        }

        val outcome = AudioExportHelper.exportSongWithStream(
            context = context,
            database = database,
            lyricsHelper = lyricsHelper,
            song = song,
            stream = stream,
            options = options,
            onPhase = { phase ->
                _singleTasks.update { current ->
                    val existing = current[song.id] ?: return@update current
                    current + (song.id to existing.copy(phase = phase))
                }
            },
            onProgress = { dlBytes, totalBytes, fraction ->
                _singleTasks.update { current ->
                    val existing = current[song.id] ?: return@update current
                    current + (song.id to existing.copy(
                        downloadedBytes = dlBytes,
                        totalSizeBytes = if (totalBytes > 0) totalBytes else existing.totalSizeBytes,
                        progress = fraction,
                    ))
                }
            },
            awaitIfPaused = { awaitSingleNotPaused(song.id) },
        )

        _singleTasks.update { current ->
            val existing = current[song.id] ?: SingleExportTaskState(song)
            current + (song.id to existing.copy(
                state = ExportState.SUCCESS,
                progress = 1f,
                totalSizeBytes = outcome.bytesWritten.coerceAtLeast(existing.totalSizeBytes),
                tagsEmbedded = outcome.tagsEmbedded,
                source = outcome.source,
            ))
        }
        _notificationEvents.tryEmit(
            ExportNotificationEvent.SingleCompleted(
                songId = song.id,
                title = song.song.title,
                success = true,
            )
        )
    }

    fun pauseSingleExport(songId: String) {
        val currentTask = _singleTasks.value[songId] ?: return
        if (!currentTask.isActive) return
        singlePauseGates.getOrPut(songId) { MutableStateFlow(false) }.value = true
        _singleTasks.update { current ->
            val existing = current[songId] ?: return@update current
            if (!existing.isActive) return@update current
            current + (songId to existing.copy(
                state = ExportState.PAUSED,
                resumeState = existing.state,
            ))
        }
    }

    fun resumeSingleExport(songId: String) {
        val currentTask = _singleTasks.value[songId] ?: return
        if (currentTask.state != ExportState.PAUSED) return
        singlePauseGates[songId]?.value = false
        _singleTasks.update { current ->
            val existing = current[songId] ?: return@update current
            if (existing.state != ExportState.PAUSED) return@update current
            current + (songId to existing.copy(
                state = existing.resumeState,
            ))
        }
    }

    fun cancelSingleExport(songId: String) {
        singlePauseGates.remove(songId)?.value = false
        singleJobs.remove(songId)?.cancel()
        _singleTasks.update { current ->
            val existing = current[songId] ?: return@update current
            current + (songId to SingleExportTaskState(
                song = existing.song,
                state = ExportState.IDLE,
                source = context.getString(R.string.source_google_innertube),
            ))
        }
    }

    fun resetSingleExport(songId: String) {
        if (singleJobs[songId]?.isActive == true) return
        singlePauseGates.remove(songId)?.value = false
        _singleTasks.update { current ->
            val existing = current[songId] ?: return@update current
            current + (songId to SingleExportTaskState(
                song = existing.song,
                state = ExportState.IDLE,
                source = context.getString(R.string.source_google_innertube),
            ))
        }
    }

    fun startBatchExport(
        targetSongs: List<Song>,
        options: AudioExportOptions,
    ) {
        val currentBatch = _batchTask.value ?: return
        if (targetSongs.isEmpty()) return

        batchPauseGate.value = false
        batchJob?.cancel()
        lastNotificationTargetType = TARGET_BATCH

        val allSongs = currentBatch.allSongs
        val preserveTrackNumbers = currentBatch.preserveTrackNumbers
        val batchKey = currentBatch.batchKey
        val batchTitle = currentBatch.title

        _batchTask.value = currentBatch.copy(
            state = BatchExportState.RUNNING,
            currentIndex = 0,
            totalToExport = targetSongs.size,
            currentSongTitle = targetSongs.first().song.title,
            currentPhase = ExportPhase.FETCHING_STREAM,
            currentTrackProgress = 0f,
            succeededCount = 0,
            failedTracks = emptyList(),
            trackStatuses = targetSongs.associate { it.id to TrackBatchStatus.PENDING },
            wasCancelled = false,
        )
        startForegroundExportService()

        batchJob = scope.launch {
            val failures = mutableListOf<BatchTrackFailure>()
            var succeeded = 0
            var cancelled = false
            try {
                targetSongs.forEachIndexed { idx, song ->
                    coroutineContext.ensureActive()
                    awaitBatchNotPaused()
                    _batchTask.update { state ->
                        state?.copy(
                            currentIndex = idx + 1,
                            currentSongTitle = song.song.title,
                            currentPhase = ExportPhase.FETCHING_STREAM,
                            currentTrackProgress = 0f,
                        )
                    }

                    val trackNum = if (preserveTrackNumbers) {
                        (allSongs.indexOfFirst { it.id == song.id }.takeIf { it >= 0 } ?: idx) + 1
                    } else null
                    val totalTrackNum = if (preserveTrackNumbers) allSongs.size else null

                    try {
                        val cachedOutcome = AudioExportHelper.tryExportFromLocalCache(
                            context = context,
                            database = database,
                            lyricsHelper = lyricsHelper,
                            downloadCache = downloadCache,
                            playerCache = playerCache,
                            song = song,
                            options = options,
                            trackNumber = trackNum,
                            totalTracks = totalTrackNum,
                            onPhase = { phase ->
                                _batchTask.update { state ->
                                    state?.copy(currentPhase = phase)
                                }
                            },
                            onProgress = { _, _, fraction ->
                                _batchTask.update { state ->
                                    state?.copy(currentTrackProgress = fraction)
                                }
                            },
                            awaitIfPaused = { awaitBatchNotPaused() },
                        )

                        if (cachedOutcome == null) {
                            awaitBatchNotPaused()
                            val streams = AudioExportHelper.fetchCandidateStreams(
                                context = context,
                                database = database,
                                songId = song.song.id,
                            )
                            val match = AudioExportHelper.selectBestStream(
                                streams = streams,
                                preferredFormat = options.format,
                                preferredQuality = options.quality,
                            ) ?: throw IllegalStateException(
                                context.getString(R.string.export_error_extraction_failed)
                            )

                            AudioExportHelper.exportSongWithStream(
                                context = context,
                                database = database,
                                lyricsHelper = lyricsHelper,
                                song = song,
                                stream = match,
                                options = options,
                                trackNumber = trackNum,
                                totalTracks = totalTrackNum,
                                onPhase = { phase ->
                                    _batchTask.update { state ->
                                        state?.copy(currentPhase = phase)
                                    }
                                },
                                onProgress = { _, _, fraction ->
                                    _batchTask.update { state ->
                                        state?.copy(currentTrackProgress = fraction)
                                    }
                                },
                                awaitIfPaused = { awaitBatchNotPaused() },
                            )
                        }

                        succeeded++
                        _batchTask.update { state ->
                            state?.copy(
                                succeededCount = succeeded,
                                trackStatuses = state.trackStatuses + (song.id to TrackBatchStatus.COMPLETED),
                            )
                        }
                    } catch (ce: CancellationException) {
                        throw ce
                    } catch (e: Exception) {
                        val msg = e.message ?: context.getString(R.string.export_error_network)
                        failures.add(BatchTrackFailure(song, msg))
                        _batchTask.update { state ->
                            state?.copy(
                                failedTracks = failures.toList(),
                                trackStatuses = state.trackStatuses + (song.id to TrackBatchStatus.FAILED),
                            )
                        }
                    }
                }
            } catch (_: CancellationException) {
                cancelled = true
            } finally {
                batchPauseGate.value = false
                _batchTask.update { state ->
                    state?.copy(
                        failedTracks = failures.toList(),
                        wasCancelled = cancelled,
                        state = BatchExportState.COMPLETE,
                    )
                }
                _notificationEvents.tryEmit(
                    ExportNotificationEvent.BatchCompleted(
                        batchKey = batchKey,
                        title = batchTitle,
                        succeededCount = succeeded,
                        failedCount = failures.size,
                        wasCancelled = cancelled,
                    )
                )
            }
        }
    }

    fun pauseBatchExport() {
        val current = _batchTask.value ?: return
        if (current.state != BatchExportState.RUNNING) return
        batchPauseGate.value = true
        _batchTask.update { state ->
            if (state?.state == BatchExportState.RUNNING) {
                state.copy(state = BatchExportState.PAUSED)
            } else state
        }
    }

    fun resumeBatchExport() {
        val current = _batchTask.value ?: return
        if (current.state != BatchExportState.PAUSED) return
        batchPauseGate.value = false
        _batchTask.update { state ->
            if (state?.state == BatchExportState.PAUSED) {
                state.copy(state = BatchExportState.RUNNING)
            } else state
        }
    }

    fun cancelBatchExport() {
        batchPauseGate.value = false
        batchJob?.cancel()
    }

    fun resetBatchToConfigure() {
        if (batchJob?.isActive == true) return
        batchPauseGate.value = false
        _batchTask.update { state ->
            state?.copy(
                state = BatchExportState.CONFIGURE,
                currentIndex = 0,
                currentTrackProgress = 0f,
                wasCancelled = false,
            )
        }
    }

    fun pauseAllExports() {
        _singleTasks.value.values.filter { it.isActive }.forEach { pauseSingleExport(it.song.id) }
        pauseBatchExport()
    }

    fun resumeAllExports() {
        _singleTasks.value.values.filter { it.isPaused }.forEach { resumeSingleExport(it.song.id) }
        resumeBatchExport()
    }

    fun clearFinishedExports() {
        _singleTasks.update { current ->
            current.filterValues { it.isOngoing }
        }
        _batchTask.update { current ->
            if (current != null && !current.isOngoing) null else current
        }
    }

    fun cancelAllActiveExports() {
        singleJobs.keys.toList().forEach { cancelSingleExport(it) }
        cancelBatchExport()
    }

    private suspend fun awaitSingleNotPaused(songId: String) {
        val gate = singlePauseGates[songId] ?: return
        if (gate.value) {
            gate.first { !it }
        }
    }

    private suspend fun awaitBatchNotPaused() {
        if (batchPauseGate.value) {
            batchPauseGate.first { !it }
        }
    }

    private fun startForegroundExportService() {
        val intent = Intent(context, AudioExportService::class.java).setAction(AudioExportService.ACTION_START_OR_SYNC)
        runCatching {
            ContextCompat.startForegroundService(context, intent)
        }.onFailure {
            Timber.e(it, "Unable to start AudioExportService")
        }
    }

    private fun buildBatchKey(title: String, songs: List<Song>): String =
        "$title:${songs.size}:${songs.firstOrNull()?.id.orEmpty()}:${songs.lastOrNull()?.id.orEmpty()}"

    companion object {
        const val TARGET_SINGLE = "single"
        const val TARGET_BATCH = "batch"
    }
}
