@file:OptIn(ExperimentalCoilApi::class)

package com.cgens67.avidtune.utils

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.util.Log
import android.widget.Toast
import androidx.core.content.FileProvider
import androidx.media3.datasource.cache.Cache
import androidx.media3.datasource.cache.ContentMetadata
import coil.annotation.ExperimentalCoilApi
import coil.imageLoader
import com.cgens67.avidtune.BuildConfig
import com.cgens67.avidtune.R
import com.cgens67.avidtune.db.MusicDatabase
import com.cgens67.avidtune.playback.DownloadUtil
import com.cgens67.avidtune.playback.MusicService
import com.cgens67.avidtune.ui.component.AnimatedArtworkHelper
import com.cgens67.avidtune.ui.component.ArtistCanvasHelper
import com.cgens67.avidtune.ui.player.MusicVideoEngine
import com.cgens67.avidtune.ui.screens.settings.formatStorageSize
import com.cgens67.avidtune.utils.potoken.PoTokenGenerator
import com.cgens67.jiosaavn.SaavnRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class RepairStepId {
    STREAM_PAUSE,
    STREAM_URLS,
    AUDIO_CHUNKS,
    FORMAT_DATA,
    IMAGE_AND_MEDIA_CACHE,
    SAVE_LOG_AND_RESTORE,
}

enum class AudioCacheRepairMode {
    BROKEN_ONLY,
    ALL_TEMPORARY,
}

data class RepairOptions(
    val resetStreamUrls: Boolean = true,
    val clearAudioCache: Boolean = true,
    val audioCacheMode: AudioCacheRepairMode = AudioCacheRepairMode.BROKEN_ONLY,
    val refreshFormatData: Boolean = true,
    val clearImageAndArtworkCache: Boolean = true,
    val clearTempCaches: Boolean = true,
) {
    val selectedCount: Int
        get() = listOf(
            resetStreamUrls,
            clearAudioCache,
            refreshFormatData,
            clearImageAndArtworkCache,
            clearTempCaches,
        ).count { it }

    val hasAnySelected: Boolean
        get() = selectedCount > 0
}

enum class RepairStepStatus {
    PENDING,
    RUNNING,
    DONE,
    SKIPPED,
    WARNING,
}

data class RepairStepState(
    val id: RepairStepId,
    val status: RepairStepStatus = RepairStepStatus.PENDING,
    val detail: String? = null,
)

data class SavedRepairLog(
    val file: File,
    val fileName: String,
    val timestampMs: Long,
    val sizeBytes: Long,
)

data class RepairResult(
    val completedAtMs: Long,
    val durationMs: Long,
    val bytesFreed: Long,
    val streamUrlsReset: Int,
    val audioChunksRemoved: Int,
    val audioChunksKept: Int,
    val brokenAudioChunksDetected: Int,
    val formatEntriesRefreshed: Int,
    val mediaCacheBytesFreed: Long,
    val restoredActiveStream: Boolean,
    val hadWarnings: Boolean,
    val options: RepairOptions,
    val savedLog: SavedRepairLog?,
    val logText: String,
    val steps: List<RepairStepState>,
)

object RepairModeManager {
    private const val TAG = "RepairMode"
    private const val LOG_DIR_NAME = "repair_logs"
    private const val MAX_SAVED_LOGS = 20
    const val GITHUB_NEW_ISSUE_URL = "https://github.com/cgens67/AvidTune/issues/new"
    private const val MAX_GITHUB_BODY_CHARS = 3500

    fun getLogsDirectory(context: Context): File =
        File(context.filesDir, LOG_DIR_NAME).apply { mkdirs() }

    fun listSavedLogs(context: Context): List<SavedRepairLog> {
        val dir = getLogsDirectory(context)
        return dir.listFiles { file -> file.isFile && file.extension.equals("txt", ignoreCase = true) }
            .orEmpty()
            .sortedByDescending { it.lastModified() }
            .map { file ->
                SavedRepairLog(
                    file = file,
                    fileName = file.name,
                    timestampMs = file.lastModified(),
                    sizeBytes = file.length(),
                )
            }
    }

    fun readLogText(log: SavedRepairLog): String =
        runCatching { log.file.readText() }.getOrDefault("")

    fun deleteLog(log: SavedRepairLog): Boolean =
        runCatching { log.file.delete() }.getOrDefault(false)

    fun clearAllLogs(context: Context): Int {
        val logs = listSavedLogs(context)
        var deleted = 0
        logs.forEach { if (runCatching { it.file.delete() }.getOrDefault(false)) deleted++ }
        return deleted
    }

    fun copyLogToClipboard(context: Context, logText: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(
            ClipData.newPlainText(context.getString(R.string.repair_log_clip_label), logText),
        )
        Toast.makeText(context, context.getString(R.string.repair_log_copied), Toast.LENGTH_SHORT).show()
    }

    fun shareLog(context: Context, log: SavedRepairLog?, fallbackText: String) {
        val intent = if (log != null && log.file.exists()) {
            val uri = runCatching {
                FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.FileProvider",
                    log.file,
                )
            }.getOrNull()
            if (uri != null) {
                Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    putExtra(Intent.EXTRA_SUBJECT, log.fileName)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
            } else {
                Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, fallbackText)
                }
            }
        } else {
            Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, fallbackText)
            }
        }
        runCatching {
            context.startActivity(
                Intent.createChooser(intent, context.getString(R.string.repair_log_share)),
            )
        }.onFailure {
            Toast.makeText(context, context.getString(R.string.error_unknown), Toast.LENGTH_SHORT).show()
        }
    }

    fun openGitHubIssue(context: Context, logText: String) {
        val title = "Repair Mode Report (AvidTune ${BuildConfig.VERSION_NAME})"
        val compactBody = sanitizeLogText(logText)
        val shouldCopyFull = compactBody.length > MAX_GITHUB_BODY_CHARS

        val issueBody = if (shouldCopyFull) {
            copyLogToClipboard(context, compactBody)
            buildString {
                appendLine("### What happened?")
                appendLine("(Describe the streaming, buffering, playback, or display issue here.)")
                appendLine()
                appendLine("### Repair Log")
                appendLine("The full repair log was copied to your clipboard—please paste it below:")
                appendLine()
                appendLine("```text")
                appendLine(compactBody.take(1200))
                appendLine("... (paste full log from clipboard)")
                appendLine("```")
            }
        } else {
            buildString {
                appendLine("### What happened?")
                appendLine("(Describe the streaming, buffering, playback, or display issue here.)")
                appendLine()
                appendLine("### Repair Log")
                appendLine("```text")
                appendLine(compactBody)
                appendLine("```")
            }
        }

        val uri = Uri.parse(GITHUB_NEW_ISSUE_URL).buildUpon()
            .appendQueryParameter("title", title)
            .appendQueryParameter("body", issueBody)
            .build()

        runCatching {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, uri).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                },
            )
            if (shouldCopyFull) {
                Toast.makeText(
                    context,
                    context.getString(R.string.repair_log_copied_for_github),
                    Toast.LENGTH_LONG,
                ).show()
            }
        }.onFailure {
            copyLogToClipboard(context, compactBody)
            Toast.makeText(context, context.getString(R.string.repair_log_github_fallback), Toast.LENGTH_LONG).show()
        }
    }

    suspend fun runRepair(
        context: Context,
        service: MusicService?,
        downloadUtil: DownloadUtil,
        playerCache: Cache,
        database: MusicDatabase,
        options: RepairOptions = RepairOptions(),
        onProgress: (List<RepairStepState>, Float) -> Unit,
    ): RepairResult {
        val startedAtMs = System.currentTimeMillis()
        val steps = RepairStepId.entries.map { RepairStepState(it) }.toMutableList()
        val reportLines = mutableListOf<String>()
        var hadWarnings = false

        var snapshot: MusicService.RepairPlaybackSnapshot? = null
        var streamUrlsReset = 0
        var audioChunksRemoved = 0
        var audioChunksKept = 0
        var brokenAudioChunksDetected = 0
        var audioBytesFreed = 0L
        var formatEntriesRefreshed = 0
        var mediaCacheBytesFreed = 0L
        var restoredActiveStream = false
        val needsPlaybackPause = options.resetStreamUrls || options.clearAudioCache || options.refreshFormatData

        fun updateStep(id: RepairStepId, status: RepairStepStatus, detail: String? = null) {
            val idx = steps.indexOfFirst { it.id == id }
            if (idx >= 0) {
                steps[idx] = RepairStepState(id = id, status = status, detail = detail)
            }
            val finishedCount = steps.count {
                it.status == RepairStepStatus.DONE ||
                    it.status == RepairStepStatus.SKIPPED ||
                    it.status == RepairStepStatus.WARNING
            }
            val runningBonus = if (steps.any { it.status == RepairStepStatus.RUNNING }) 0.45f else 0f
            val fraction = ((finishedCount + runningBonus) / steps.size.toFloat()).coerceIn(0f, 1f)
            onProgress(steps.toList(), fraction)
        }

        fun recordLine(line: String) {
            reportLines.add(line)
            LogManager.log(Log.INFO, TAG, line)
        }

        fun recordWarning(line: String, cause: Throwable? = null) {
            hadWarnings = true
            val msg = if (cause?.message.isNullOrBlank()) line else "$line (${cause?.message})"
            reportLines.add("WARN: $msg")
            LogManager.log(Log.WARN, TAG, msg, cause)
        }

        if (needsPlaybackPause) {
            withContext(Dispatchers.Main) {
                updateStep(RepairStepId.STREAM_PAUSE, RepairStepStatus.RUNNING)
            }

            // Step 1: Pause active stream safely so ExoPlayer is not reading chunks while we clean
            snapshot = runCatching {
                service?.pauseActiveStreamForRepair()
            }.onFailure {
                recordWarning("Could not pause active stream cleanly", it)
            }.getOrNull()

            val pauseDetail = if (snapshot != null) {
                recordLine("Paused active stream '${snapshot.mediaId}' at ${snapshot.positionMs}ms before cache reset")
                "Paused active stream"
            } else {
                recordLine("No active remote stream needed pausing")
                "Ready"
            }
            withContext(Dispatchers.Main) {
                updateStep(RepairStepId.STREAM_PAUSE, RepairStepStatus.DONE, pauseDetail)
            }
        } else {
            recordLine("Skipped pausing active stream (selected caches don't affect active playback)")
            withContext(Dispatchers.Main) {
                updateStep(RepairStepId.STREAM_PAUSE, RepairStepStatus.SKIPPED, "Playback kept running")
            }
        }

        // Step 2: Reset stale stream URLs, client preferences, headers, diagnostics, and PoToken state
        withContext(Dispatchers.IO) {
            if (options.resetStreamUrls) {
                withContext(Dispatchers.Main) {
                    updateStep(RepairStepId.STREAM_URLS, RepairStepStatus.RUNNING)
                }
                var stepWarn = false
                runCatching {
                    val (svcUrls, svcLive) = service?.clearAllStreamStateForRepair() ?: (0 to 0)
                    streamUrlsReset += svcUrls
                    val dlUrls = downloadUtil.clearAllCachedUrls()
                    streamUrlsReset += dlUrls
                    val ytEntries = YTPlayerUtils.clearAllPlaybackCaches(context)
                    streamUrlsReset += ytEntries
                    SaavnRepository.clearCache()
                    val saavnReports = SaavnDiagnostics.clearAllReports()
                    recordLine(
                        "Reset stream state: serviceUrls=$svcUrls, liveFlags=$svcLive, " +
                            "downloadUtilUrls=$dlUrls, ytClientEntries=$ytEntries, saavnReports=$saavnReports",
                    )
                }.onFailure {
                    stepWarn = true
                    recordWarning("Failed clearing some stream URL or client caches", it)
                }

                runCatching {
                    PoTokenGenerator.reset()
                    recordLine("Reset PoToken generator session")
                }.onFailure {
                    stepWarn = true
                    recordWarning("Failed resetting PoToken generator", it)
                }

                val detail = "$streamUrlsReset entries reset"
                withContext(Dispatchers.Main) {
                    updateStep(
                        RepairStepId.STREAM_URLS,
                        if (stepWarn) RepairStepStatus.WARNING else RepairStepStatus.DONE,
                        detail,
                    )
                }
            } else {
                recordLine("Skipped resetting stream URLs & clients (not selected)")
                withContext(Dispatchers.Main) {
                    updateStep(RepairStepId.STREAM_URLS, RepairStepStatus.SKIPPED, "Not selected")
                }
            }

            // Step 3: Remove broken or all temporary audio stream chunks in playerCache (downloadCache untouched!)
            if (options.clearAudioCache) {
                withContext(Dispatchers.Main) {
                    updateStep(RepairStepId.AUDIO_CHUNKS, RepairStepStatus.RUNNING)
                }
                var chunkWarn = false
                val brokenOnly = options.audioCacheMode == AudioCacheRepairMode.BROKEN_ONLY
                runCatching {
                    val keys = playerCache.keys.toList()
                    for (key in keys) {
                        val cachedBytes = runCatching {
                            playerCache.getCachedBytes(key, 0L, Long.MAX_VALUE)
                        }.getOrDefault(0L)
                        val expectedLength = runCatching {
                            ContentMetadata.getContentLength(playerCache.getContentMetadata(key))
                        }.getOrDefault(-1L)
                        val isIncompleteOrZero = cachedBytes <= 0L || (expectedLength > 0L && cachedBytes < expectedLength)
                        if (isIncompleteOrZero) {
                            brokenAudioChunksDetected++
                        }
                        if (brokenOnly && !isIncompleteOrZero) {
                            audioChunksKept++
                            continue
                        }
                        runCatching {
                            playerCache.removeResource(key)
                            audioChunksRemoved++
                            audioBytesFreed += cachedBytes.coerceAtLeast(0L)
                        }.onFailure {
                            chunkWarn = true
                            recordWarning("Failed to remove playerCache entry $key", it)
                        }
                    }
                    val modeLabel = if (brokenOnly) "broken_only" else "all_temporary"
                    recordLine(
                        "Audio stream cache scan ($modeLabel): removed=$audioChunksRemoved, " +
                            "keptIntact=$audioChunksKept, partialOrEmpty=$brokenAudioChunksDetected, " +
                            "freed=${formatStorageSize(audioBytesFreed)} (offline downloadCache untouched)",
                    )
                }.onFailure {
                    chunkWarn = true
                    recordWarning("Error scanning/clearing temporary audio stream cache", it)
                }

                val chunkDetail = if (brokenOnly) {
                    if (audioChunksRemoved == 0) {
                        "No broken chunks found ($audioChunksKept intact kept)"
                    } else {
                        "$audioChunksRemoved broken removed, $audioChunksKept intact kept (${formatStorageSize(audioBytesFreed)} freed)"
                    }
                } else {
                    "${formatStorageSize(audioBytesFreed)} freed ($audioChunksRemoved streams)"
                }
                withContext(Dispatchers.Main) {
                    updateStep(
                        RepairStepId.AUDIO_CHUNKS,
                        if (chunkWarn) RepairStepStatus.WARNING else RepairStepStatus.DONE,
                        chunkDetail,
                    )
                }
            } else {
                recordLine("Skipped temporary audio stream cache (not selected)")
                withContext(Dispatchers.Main) {
                    updateStep(RepairStepId.AUDIO_CHUNKS, RepairStepStatus.SKIPPED, "Not selected")
                }
            }

            // Step 4: Refresh audio format metadata table (library, playlists, lyrics, history untouched!)
            if (options.refreshFormatData) {
                withContext(Dispatchers.Main) {
                    updateStep(RepairStepId.FORMAT_DATA, RepairStepStatus.RUNNING)
                }
                var formatWarn = false
                runCatching {
                    val keptIds = mutableSetOf<String>()
                    runCatching {
                        keptIds.addAll(downloadUtil.downloadCache.keys)
                    }
                    if (!options.clearAudioCache || options.audioCacheMode == AudioCacheRepairMode.BROKEN_ONLY) {
                        runCatching {
                            for (key in playerCache.keys) {
                                val cachedBytes = runCatching {
                                    playerCache.getCachedBytes(key, 0L, Long.MAX_VALUE)
                                }.getOrDefault(0L)
                                val expectedLength = runCatching {
                                    ContentMetadata.getContentLength(playerCache.getContentMetadata(key))
                                }.getOrDefault(-1L)
                                val isIntact = cachedBytes > 0L && (expectedLength <= 0L || cachedBytes >= expectedLength)
                                if (isIntact) {
                                    keptIds.add(key)
                                }
                            }
                        }
                    }

                    val existingIds = database.allFormatIds()
                    val idsToDelete = existingIds.filterNot { it in keptIds }
                    var deleted = 0
                    idsToDelete.chunked(500).forEach { chunk ->
                        deleted += database.deleteFormatsByIds(chunk)
                    }
                    val preservedCount = existingIds.size - idsToDelete.size
                    formatEntriesRefreshed = deleted
                    recordLine(
                        "Refreshed audio format metadata: $deleted stale entries cleared, " +
                            "$preservedCount kept for downloaded/intact cached tracks (lyrics & library untouched)",
                    )
                }.onFailure {
                    formatWarn = true
                    recordWarning("Failed clearing cached audio format metadata", it)
                }

                val formatDetail = "$formatEntriesRefreshed entries refreshed"
                withContext(Dispatchers.Main) {
                    updateStep(
                        RepairStepId.FORMAT_DATA,
                        if (formatWarn) RepairStepStatus.WARNING else RepairStepStatus.DONE,
                        formatDetail,
                    )
                }
            } else {
                recordLine("Skipped audio format metadata refresh (not selected)")
                withContext(Dispatchers.Main) {
                    updateStep(RepairStepId.FORMAT_DATA, RepairStepStatus.SKIPPED, "Not selected")
                }
            }

            // Step 5: Clear Coil image cache, animated artwork, artist canvas, music video cache, temp dirs
            if (options.clearImageAndArtworkCache || options.clearTempCaches) {
                withContext(Dispatchers.Main) {
                    updateStep(RepairStepId.IMAGE_AND_MEDIA_CACHE, RepairStepStatus.RUNNING)
                }
                var mediaWarn = false
                if (options.clearImageAndArtworkCache) {
                    runCatching {
                        val loader = context.imageLoader
                        val coilDiskBytes = loader.diskCache?.size ?: 0L
                        loader.memoryCache?.clear()
                        loader.diskCache?.clear()
                        mediaCacheBytesFreed += coilDiskBytes
                        recordLine("Cleared image thumbnail cache: ${formatStorageSize(coilDiskBytes)} disk + memory")
                    }.onFailure {
                        mediaWarn = true
                        recordWarning("Failed clearing image thumbnail cache", it)
                    }

                    runCatching {
                        val artworkBytes = AnimatedArtworkHelper.getDiskCacheSizeBytes(context)
                        AnimatedArtworkHelper.clearDiskCache(context)
                        AnimatedArtworkHelper.clearCache()
                        mediaCacheBytesFreed += artworkBytes
                        recordLine("Cleared animated artwork cache: ${formatStorageSize(artworkBytes)}")
                    }.onFailure {
                        mediaWarn = true
                        recordWarning("Failed clearing animated artwork cache", it)
                    }

                    runCatching {
                        ArtistCanvasHelper.clearCache()
                        recordLine("Cleared artist canvas URL cache")
                    }.onFailure {
                        mediaWarn = true
                        recordWarning("Failed clearing artist canvas cache", it)
                    }
                } else {
                    recordLine("Skipped image & animated artwork caches (not selected)")
                }

                if (options.clearTempCaches) {
                    runCatching {
                        val videoBytes = MusicVideoEngine.getVideoCacheSizeBytes(context)
                        MusicVideoEngine.clearVideoCache(context)
                        mediaCacheBytesFreed += videoBytes
                        recordLine("Cleared music video temp cache: ${formatStorageSize(videoBytes)}")
                    }.onFailure {
                        mediaWarn = true
                        recordWarning("Failed clearing music video cache", it)
                    }

                    val tempDirs = listOf("export_tmp", "github_api_cache")
                    for (dirName in tempDirs) {
                        runCatching {
                            val dir = File(context.cacheDir, dirName)
                            if (dir.exists()) {
                                val size = calculateDirectorySize(dir)
                                if (dir.deleteRecursively()) {
                                    mediaCacheBytesFreed += size
                                    recordLine("Cleared temp folder '$dirName': ${formatStorageSize(size)}")
                                }
                            }
                        }.onFailure {
                            mediaWarn = true
                            recordWarning("Failed clearing temp folder '$dirName'", it)
                        }
                    }
                } else {
                    recordLine("Skipped temporary video, export & update caches (not selected)")
                }

                val mediaDetail = "${formatStorageSize(mediaCacheBytesFreed)} refreshed"
                withContext(Dispatchers.Main) {
                    updateStep(
                        RepairStepId.IMAGE_AND_MEDIA_CACHE,
                        if (mediaWarn) RepairStepStatus.WARNING else RepairStepStatus.DONE,
                        mediaDetail,
                    )
                }
            } else {
                recordLine("Skipped image, artwork & temp caches (not selected)")
                withContext(Dispatchers.Main) {
                    updateStep(RepairStepId.IMAGE_AND_MEDIA_CACHE, RepairStepStatus.SKIPPED, "Not selected")
                }
            }
        }

        withContext(Dispatchers.Main) {
            updateStep(RepairStepId.SAVE_LOG_AND_RESTORE, RepairStepStatus.RUNNING)
        }

        // Step 6: Restore active stream (re-prepares cleanly) and save repair log file
        if (snapshot != null) {
            runCatching {
                service?.restoreActiveStreamAfterRepair(snapshot)
                restoredActiveStream = true
                recordLine("Re-prepared active stream '${snapshot.mediaId}' at ${snapshot.positionMs}ms")
            }.onFailure {
                recordWarning("Could not re-prepare active stream after repair", it)
            }
        }

        val completedAtMs = System.currentTimeMillis()
        val durationMs = (completedAtMs - startedAtMs).coerceAtLeast(1L)
        val totalBytesFreed = audioBytesFreed + mediaCacheBytesFreed

        val logText = buildRepairReportText(
            startedAtMs = startedAtMs,
            completedAtMs = completedAtMs,
            durationMs = durationMs,
            totalBytesFreed = totalBytesFreed,
            streamUrlsReset = streamUrlsReset,
            audioChunksRemoved = audioChunksRemoved,
            audioChunksKept = audioChunksKept,
            brokenAudioChunksDetected = brokenAudioChunksDetected,
            formatEntriesRefreshed = formatEntriesRefreshed,
            mediaCacheBytesFreed = mediaCacheBytesFreed,
            restoredActiveStream = restoredActiveStream,
            hadWarnings = hadWarnings,
            options = options,
            stepLines = reportLines,
        )

        val savedLog = withContext(Dispatchers.IO) {
            saveLogFile(context, completedAtMs, logText)
        }

        withContext(Dispatchers.Main) {
            val finalDetail = savedLog?.fileName ?: "Saved to Debug Log"
            updateStep(
                RepairStepId.SAVE_LOG_AND_RESTORE,
                if (savedLog != null && !hadWarnings) RepairStepStatus.DONE else RepairStepStatus.WARNING,
                finalDetail,
            )
            onProgress(steps.toList(), 1f)
        }

        return RepairResult(
            completedAtMs = completedAtMs,
            durationMs = durationMs,
            bytesFreed = totalBytesFreed,
            streamUrlsReset = streamUrlsReset,
            audioChunksRemoved = audioChunksRemoved,
            audioChunksKept = audioChunksKept,
            brokenAudioChunksDetected = brokenAudioChunksDetected,
            formatEntriesRefreshed = formatEntriesRefreshed,
            mediaCacheBytesFreed = mediaCacheBytesFreed,
            restoredActiveStream = restoredActiveStream,
            hadWarnings = hadWarnings,
            options = options,
            savedLog = savedLog,
            logText = logText,
            steps = steps.toList(),
        )
    }

    private fun saveLogFile(context: Context, timestampMs: Long, content: String): SavedRepairLog? =
        runCatching {
            val dir = getLogsDirectory(context)
            val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date(timestampMs))
            val file = File(dir, "avidtune_repair_$stamp.txt")
            file.writeText(content)

            // Auto-prune old logs beyond MAX_SAVED_LOGS
            val all = dir.listFiles { f -> f.isFile && f.extension.equals("txt", ignoreCase = true) }
                .orEmpty()
                .sortedByDescending { it.lastModified() }
            if (all.size > MAX_SAVED_LOGS) {
                all.drop(MAX_SAVED_LOGS).forEach { old -> runCatching { old.delete() } }
            }

            SavedRepairLog(
                file = file,
                fileName = file.name,
                timestampMs = file.lastModified(),
                sizeBytes = file.length(),
            )
        }.onFailure {
            LogManager.log(Log.WARN, TAG, "Failed to write repair log file", it)
        }.getOrNull()

    private fun buildRepairReportText(
        startedAtMs: Long,
        completedAtMs: Long,
        durationMs: Long,
        totalBytesFreed: Long,
        streamUrlsReset: Int,
        audioChunksRemoved: Int,
        audioChunksKept: Int,
        brokenAudioChunksDetected: Int,
        formatEntriesRefreshed: Int,
        mediaCacheBytesFreed: Long,
        restoredActiveStream: Boolean,
        hadWarnings: Boolean,
        options: RepairOptions,
        stepLines: List<String>,
    ): String {
        val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss z", Locale.US)
        val recentIssues = LogManager.logs.value
            .filter { it.level == LogLevel.ERROR || it.level == LogLevel.WARN }
            .take(15)
        val audioModeLabel = when {
            !options.clearAudioCache -> "Skipped"
            options.audioCacheMode == AudioCacheRepairMode.BROKEN_ONLY -> "Incomplete/empty only"
            else -> "All temporary streams"
        }

        return sanitizeLogText(
            buildString {
                appendLine("=== AvidTune Repair Mode Report ===")
                appendLine("App Version: ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
                appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL}")
                appendLine("Android: ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
                appendLine("Started: ${dateFormat.format(Date(startedAtMs))}")
                appendLine("Completed: ${dateFormat.format(Date(completedAtMs))}")
                appendLine("Duration: ${durationMs}ms")
                appendLine("Status: ${if (hadWarnings) "Completed with warnings" else "Success"}")
                appendLine()
                appendLine("--- Selected Options ---")
                appendLine("Stream URLs & clients: ${if (options.resetStreamUrls) "Yes" else "Skipped"}")
                appendLine("Temporary audio stream cache: $audioModeLabel")
                appendLine("Audio format metadata: ${if (options.refreshFormatData) "Yes" else "Skipped"}")
                appendLine("Image & animated artwork caches: ${if (options.clearImageAndArtworkCache) "Yes" else "Skipped"}")
                appendLine("Temp video, export & update caches: ${if (options.clearTempCaches) "Yes" else "Skipped"}")
                appendLine()
                appendLine("--- Summary ---")
                appendLine("Total cache space freed: ${formatStorageSize(totalBytesFreed)}")
                appendLine("Stream URLs & client states reset: $streamUrlsReset")
                appendLine("Temporary audio stream caches removed: $audioChunksRemoved")
                appendLine("Intact cached audio streams kept: $audioChunksKept")
                appendLine("Incomplete/empty audio chunks detected: $brokenAudioChunksDetected")
                appendLine("Audio format records refreshed: $formatEntriesRefreshed")
                appendLine("Image & media cache freed: ${formatStorageSize(mediaCacheBytesFreed)}")
                appendLine("Active stream re-prepared: ${if (restoredActiveStream) "Yes" else "No"}")
                appendLine()
                appendLine("--- Preserved Data (NOT erased) ---")
                appendLine("Music library, playlists, offline downloads, lyrics, listen history, account settings")
                appendLine()
                appendLine("--- Repair Steps ---")
                stepLines.forEach { appendLine("- $it") }
                if (recentIssues.isNotEmpty()) {
                    appendLine()
                    appendLine("--- Recent Warnings / Errors (Sanitized) ---")
                    recentIssues.forEach { entry ->
                        appendLine("[${entry.formattedTime}] [${entry.level.label}] [${entry.tag}] ${entry.message.take(260)}")
                    }
                }
            }.trim(),
        )
    }

    private fun sanitizeLogText(raw: String): String =
        raw
            .replace(Regex("(?i)(authorization|cookie|set-cookie|x-goog-[a-z-]+)\\s*[:=]\\s*[^\\s,;]+"), "$1=[REDACTED]")
            .replace(Regex("https?://[^\\s\"']*googlevideo\\.com[^\\s\"']*"), "[REDACTED_STREAM_URL]")
            .replace(Regex("(?i)(sig|signature|n|pot|token|access_token|id_token|sapid|sapisid)=[^&\\s\"']+"), "$1=[REDACTED]")
            .replace(Regex("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}"), "[REDACTED_EMAIL]")

    private fun calculateDirectorySize(dir: File): Long {
        if (!dir.exists()) return 0L
        var total = 0L
        dir.walkTopDown().forEach { file ->
            if (file.isFile) {
                total += file.length()
            }
        }
        return total
    }
}
