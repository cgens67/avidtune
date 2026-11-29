package com.cgens67.avidtune.utils

import android.content.Context
import android.os.Build
import com.cgens67.avidtune.BuildConfig
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.PrintWriter
import java.io.Serializable
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean

data class CrashReport(
    val timestamp: Long,
    val appVersion: String,
    val versionCode: Int,
    val buildType: String,
    val device: String,
    val androidVersion: String,
    val threadName: String,
    val exceptionName: String,
    val message: String,
    val stackTrace: String,
    val recentLogs: List<String> = emptyList(),
) : Serializable {
    val formattedTime: String
        get() = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date(timestamp))

    fun toFormattedText(): String = buildString {
        appendLine("=== AvidTune Crash Report ===")
        appendLine("Time: $formattedTime")
        appendLine("App: $appVersion ($versionCode) [$buildType]")
        appendLine("Device: $device")
        appendLine("Android: $androidVersion")
        appendLine("Thread: $threadName")
        appendLine("Exception: $exceptionName: $message")
        appendLine()
        appendLine("--- Stack Trace ---")
        appendLine(stackTrace.trim())
        if (recentLogs.isNotEmpty()) {
            appendLine()
            appendLine("--- Recent Logs ---")
            recentLogs.forEach { appendLine(it) }
        }
    }
}

object CrashHandler {
    private const val CRASH_FILE_NAME = "last_crash.json"
    private const val MAX_RECENT_LOGS = 25

    private val isInstalled = AtomicBoolean(false)
    private val isHandlingCrash = AtomicBoolean(false)
    private var defaultHandler: Thread.UncaughtExceptionHandler? = null

    fun install(context: Context) {
        if (!isInstalled.compareAndSet(false, true)) return

        val appContext = context.applicationContext
        defaultHandler = Thread.getDefaultUncaughtExceptionHandler()

        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            if (isHandlingCrash.compareAndSet(false, true)) {
                try {
                    saveCrashReport(appContext, thread, throwable)
                } catch (_: Throwable) {
                    // Never block the default handler if saving fails
                }
            }
            defaultHandler?.uncaughtException(thread, throwable)
        }
    }

    private fun saveCrashReport(context: Context, thread: Thread, throwable: Throwable) {
        val sw = StringWriter()
        throwable.printStackTrace(PrintWriter(sw))

        val recentLogs = runCatching {
            LogManager.logs.value
                .take(MAX_RECENT_LOGS)
                .asReversed()
                .map { "[${it.formattedTime}] [${it.level.label}] [${it.tag}] ${it.message}" }
        }.getOrDefault(emptyList())

        val json = JSONObject().apply {
            put("timestamp", System.currentTimeMillis())
            put("appVersion", BuildConfig.VERSION_NAME)
            put("versionCode", BuildConfig.VERSION_CODE)
            put("buildType", BuildConfig.BUILD_TYPE)
            put("device", "${Build.MANUFACTURER} ${Build.MODEL}")
            put("androidVersion", "${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
            put("threadName", thread.name)
            put("exceptionName", throwable.javaClass.simpleName.ifBlank { throwable.javaClass.name })
            put("message", throwable.localizedMessage ?: throwable.message ?: "Unknown error")
            put("stackTrace", sw.toString())
            put("recentLogs", JSONArray(recentLogs))
        }

        File(context.filesDir, CRASH_FILE_NAME).writeText(json.toString(), Charsets.UTF_8)
    }

    fun consumePendingCrash(context: Context): CrashReport? {
        val crashFile = File(context.filesDir, CRASH_FILE_NAME)
        if (!crashFile.exists()) return null

        val report = runCatching {
            val json = JSONObject(crashFile.readText(Charsets.UTF_8))
            val logsArray = json.optJSONArray("recentLogs")
            val logs = buildList {
                if (logsArray != null) {
                    for (i in 0 until logsArray.length()) {
                        add(logsArray.optString(i))
                    }
                }
            }

            CrashReport(
                timestamp = json.optLong("timestamp", System.currentTimeMillis()),
                appVersion = json.optString("appVersion", BuildConfig.VERSION_NAME),
                versionCode = json.optInt("versionCode", BuildConfig.VERSION_CODE),
                buildType = json.optString("buildType", BuildConfig.BUILD_TYPE),
                device = json.optString("device", "${Build.MANUFACTURER} ${Build.MODEL}"),
                androidVersion = json.optString("androidVersion", "${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})"),
                threadName = json.optString("threadName", "unknown"),
                exceptionName = json.optString("exceptionName", "Exception"),
                message = json.optString("message", ""),
                stackTrace = json.optString("stackTrace", ""),
                recentLogs = logs,
            )
        }.getOrNull()

        // Delete immediately so reopening again won't re-trigger the dialog
        runCatching { crashFile.delete() }
        return report
    }
}