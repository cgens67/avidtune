package com.cgens67.avidtune.utils

import android.os.Build
import android.util.Log
import com.cgens67.avidtune.BuildConfig
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import timber.log.Timber
import java.io.PrintWriter
import java.io.Serializable
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

data class SaavnErrorReport(
    val timestamp: Long,
    val videoId: String,
    val trackTitle: String,
    val artists: String,
    val stage: String,
    val summary: String,
    val details: String,
    val stackTrace: String,
    val notifyUser: Boolean,
) : Serializable {
    val formattedTime: String
        get() = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date(timestamp))

    fun toCrashReport(): CrashReport {
        val recentLogs = runCatching {
            LogManager.logs.value
                .take(25)
                .asReversed()
                .map { "[${it.formattedTime}] [${it.level.label}] [${it.tag}] ${it.message}" }
        }.getOrDefault(emptyList())

        return CrashReport(
            timestamp = timestamp,
            appVersion = BuildConfig.VERSION_NAME,
            versionCode = BuildConfig.VERSION_CODE,
            buildType = BuildConfig.BUILD_TYPE,
            device = "${Build.MANUFACTURER} ${Build.MODEL}",
            androidVersion = "${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
            threadName = "JioSaavn ($stage)",
            exceptionName = "JioSaavnError ($stage)",
            message = buildString {
                if (trackTitle.isNotBlank()) append("Track: $trackTitle")
                if (artists.isNotBlank()) append(" • $artists")
                if (videoId.isNotBlank()) append(" [$videoId]")
                appendLine()
                append(summary)
            }.trim(),
            stackTrace = buildString {
                appendLine(details.trim())
                if (stackTrace.isNotBlank()) {
                    appendLine()
                    appendLine("--- Cause Stack Trace ---")
                    appendLine(stackTrace.trim())
                }
            }.trim(),
            recentLogs = recentLogs,
        )
    }

    fun toFormattedText(): String = toCrashReport().toFormattedText()
        .replace("=== AvidTune Crash Report ===", "=== AvidTune JioSaavn Error Log ===")
}

object SaavnDiagnostics {
    private const val TAG = "JioSaavn"
    private const val NOTIFY_COOLDOWN_MS = 12_000L

    private val reportsByVideoId = ConcurrentHashMap<String, SaavnErrorReport>()
    private val lastNotifiedByVideoId = ConcurrentHashMap<String, Long>()

    @Volatile
    var latestReport: SaavnErrorReport? = null
        private set

    private val _errorEvents = MutableSharedFlow<SaavnErrorReport>(extraBufferCapacity = 8)
    val errorEvents = _errorEvents.asSharedFlow()

    fun getReportForMedia(videoId: String?): SaavnErrorReport? {
        if (videoId.isNullOrBlank()) return latestReport
        return reportsByVideoId[videoId]
    }

    fun clearReportForMedia(videoId: String?) {
        if (!videoId.isNullOrBlank()) {
            reportsByVideoId.remove(videoId)
        }
    }

    fun reportFailure(
        videoId: String,
        trackTitle: String,
        artists: List<String>,
        stage: String,
        summary: String,
        details: String,
        cause: Throwable? = null,
        notifyUser: Boolean = false,
    ) {
        val stack = cause?.let {
            val sw = StringWriter()
            it.printStackTrace(PrintWriter(sw))
            sw.toString()
        }.orEmpty()

        val report = SaavnErrorReport(
            timestamp = System.currentTimeMillis(),
            videoId = videoId,
            trackTitle = trackTitle,
            artists = artists.joinToString(", "),
            stage = stage,
            summary = summary,
            details = details,
            stackTrace = stack,
            notifyUser = notifyUser,
        )

        reportsByVideoId[videoId] = report
        latestReport = report

        val fullLogMessage = "[$stage] $summary (videoId=$videoId, title='$trackTitle')\n$details"
        if (cause != null) {
            Timber.tag(TAG).e(cause, fullLogMessage)
        } else {
            Timber.tag(TAG).e(fullLogMessage)
        }
        LogManager.log(Log.ERROR, TAG, fullLogMessage, cause)

        if (notifyUser) {
            val now = System.currentTimeMillis()
            val last = lastNotifiedByVideoId[videoId] ?: 0L
            if (now - last >= NOTIFY_COOLDOWN_MS) {
                lastNotifiedByVideoId[videoId] = now
                _errorEvents.tryEmit(report)
            }
        }
    }
}
