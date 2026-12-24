package com.cgens67.avidtune.utils

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.datastore.preferences.core.edit
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.cgens67.avidtune.BuildConfig
import com.cgens67.avidtune.MainActivity
import com.cgens67.avidtune.R
import com.cgens67.avidtune.constants.EnableUpdateNotificationsKey
import com.cgens67.avidtune.constants.LastNotifiedUpdateVersionKey
import com.cgens67.avidtune.constants.UpdateChannel
import com.cgens67.avidtune.constants.UpdateChannelKey
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit

data class AvailableUpdate(
    val version: String,
    val isBeta: Boolean,
)

object UpdateNotificationManager {
    const val CHANNEL_ID = "app_updates"
    const val NOTIFICATION_ID = 4201
    private const val PERIODIC_WORK_NAME = "avidtune_update_check_periodic"
    private const val IMMEDIATE_WORK_NAME = "avidtune_update_check_once"

    const val EXTRA_OPEN_UPDATE_VERSION = "extra_open_update_version"
    const val EXTRA_OPEN_UPDATE_IS_BETA = "extra_open_update_is_beta"

    /**
     * Compares semantic version strings (e.g. "v1.8.1", "1.9.0-beta.2", "1.9.0-beta.10").
     * Returns true if [remoteVersion] is strictly newer than [currentVersion].
     */
    fun isNewerVersion(remoteVersion: String, currentVersion: String): Boolean {
        val remoteNormalized = remoteVersion.trim().removePrefix("v").removePrefix("V")
        val currentNormalized = currentVersion.trim().removePrefix("v").removePrefix("V")
        if (remoteNormalized.isEmpty()) return false

        val remoteCore = remoteNormalized.substringBefore("-")
            .split(".")
            .map { it.toIntOrNull() ?: 0 }
        val currentCore = currentNormalized.substringBefore("-")
            .split(".")
            .map { it.toIntOrNull() ?: 0 }

        for (i in 0 until maxOf(remoteCore.size, currentCore.size)) {
            val r = remoteCore.getOrNull(i) ?: 0
            val c = currentCore.getOrNull(i) ?: 0
            if (r > c) return true
            if (r < c) return false
        }

        val remotePre = remoteNormalized.substringAfter("-", "")
        val currentPre = currentNormalized.substringAfter("-", "")

        // A stable release (no prerelease tag) is newer than a prerelease of the same core version.
        if (remotePre.isEmpty() && currentPre.isNotEmpty()) return true
        if (remotePre.isNotEmpty() && currentPre.isEmpty()) return false
        if (remotePre.isEmpty() && currentPre.isEmpty()) return false

        val remoteTokens = remotePre.split(".", "-", "_")
        val currentTokens = currentPre.split(".", "-", "_")
        for (i in 0 until maxOf(remoteTokens.size, currentTokens.size)) {
            val rTok = remoteTokens.getOrNull(i) ?: return false
            val cTok = currentTokens.getOrNull(i) ?: return true
            val rNum = rTok.toIntOrNull()
            val cNum = cTok.toIntOrNull()
            val cmp = when {
                rNum != null && cNum != null -> rNum.compareTo(cNum)
                rNum != null -> -1
                cNum != null -> 1
                else -> rTok.compareTo(cTok, ignoreCase = true)
            }
            if (cmp != 0) return cmp > 0
        }
        return false
    }

    suspend fun checkForAvailableUpdate(
        channel: UpdateChannel,
        currentVersion: String = BuildConfig.VERSION_NAME,
    ): AvailableUpdate? {
        val stableTag = if (channel == UpdateChannel.STABLE || channel == UpdateChannel.BOTH) {
            Updater.fetchLatestReleaseTag(includePrerelease = false)
        } else {
            null
        }
        val betaTag = if (channel == UpdateChannel.BETA || channel == UpdateChannel.BOTH) {
            Updater.fetchLatestReleaseTag(includePrerelease = true)
        } else {
            null
        }

        val stableUpdate = stableTag
            ?.takeIf { isNewerVersion(it, currentVersion) }
            ?.let { AvailableUpdate(version = it, isBeta = false) }
        val betaUpdate = betaTag
            ?.takeIf { isNewerVersion(it, currentVersion) }
            ?.let { AvailableUpdate(version = it, isBeta = true) }

        return when (channel) {
            UpdateChannel.STABLE -> stableUpdate
            UpdateChannel.BETA -> betaUpdate
            UpdateChannel.BOTH -> when {
                stableUpdate != null && betaUpdate != null -> {
                    if (isNewerVersion(betaUpdate.version, stableUpdate.version)) betaUpdate else stableUpdate
                }
                else -> stableUpdate ?: betaUpdate
            }
        }
    }

    fun ensureNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(NotificationManager::class.java) ?: return
            val existing = manager.getNotificationChannel(CHANNEL_ID)
            if (existing == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    context.getString(R.string.update_notification_channel_name),
                    NotificationManager.IMPORTANCE_DEFAULT,
                ).apply {
                    description = context.getString(R.string.update_notification_channel_desc)
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }
    }

    fun showUpdateNotification(context: Context, update: AvailableUpdate): Boolean {
        if (!hasNotificationPermission(context)) return false
        ensureNotificationChannel(context)

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_UPDATE_VERSION, update.version)
            putExtra(EXTRA_OPEN_UPDATE_IS_BETA, update.isBeta)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            NOTIFICATION_ID,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val title = if (update.isBeta) {
            context.getString(R.string.new_beta_version_available)
        } else {
            context.getString(R.string.new_version_available)
        }
        val contentText = if (update.isBeta) {
            context.getString(R.string.beta_version_name, update.version)
        } else {
            context.getString(R.string.version_name, update.version)
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.update)
            .setContentTitle(title)
            .setContentText(contentText)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        return try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
            true
        } catch (_: SecurityException) {
            false
        }
    }

    fun parseChannel(raw: String?): UpdateChannel {
        if (raw.isNullOrBlank()) return UpdateChannel.STABLE
        return runCatching { UpdateChannel.valueOf(raw) }.getOrDefault(UpdateChannel.STABLE)
    }

    fun syncBackgroundWorker(context: Context, enabled: Boolean) {
        val workManager = WorkManager.getInstance(context)
        if (!enabled) {
            workManager.cancelUniqueWork(PERIODIC_WORK_NAME)
            workManager.cancelUniqueWork(IMMEDIATE_WORK_NAME)
            return
        }
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val periodicRequest = PeriodicWorkRequestBuilder<UpdateCheckWorker>(15, TimeUnit.MINUTES)
            .setConstraints(constraints)
            .build()
        workManager.enqueueUniquePeriodicWork(
            PERIODIC_WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            periodicRequest,
        )
    }

    fun triggerImmediateCheck(context: Context) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val request = OneTimeWorkRequestBuilder<UpdateCheckWorker>()
            .setConstraints(constraints)
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            IMMEDIATE_WORK_NAME,
            ExistingWorkPolicy.REPLACE,
            request,
        )
    }

    suspend fun notifyIfNeeded(context: Context, update: AvailableUpdate) {
        val prefs = context.dataStore.data.first()
        val enabled = prefs[EnableUpdateNotificationsKey] ?: false
        if (!enabled) return
        val lastNotified = prefs[LastNotifiedUpdateVersionKey].orEmpty()
        if (lastNotified == update.version) return
        if (showUpdateNotification(context, update)) {
            context.dataStore.edit { settings ->
                settings[LastNotifiedUpdateVersionKey] = update.version
            }
        }
    }
}

class UpdateCheckWorker(
    appContext: Context,
    workerParams: WorkerParameters,
) : CoroutineWorker(appContext, workerParams) {
    override suspend fun doWork(): Result {
        val prefs = applicationContext.dataStore.data.first()
        val enabled = prefs[EnableUpdateNotificationsKey] ?: false
        if (!enabled) return Result.success()

        val channel = UpdateNotificationManager.parseChannel(prefs[UpdateChannelKey])
        val update = runCatching {
            UpdateNotificationManager.checkForAvailableUpdate(
                channel = channel,
                currentVersion = BuildConfig.VERSION_NAME,
            )
        }.getOrElse {
            return Result.retry()
        }

        if (update != null) {
            UpdateNotificationManager.notifyIfNeeded(applicationContext, update)
        }
        return Result.success()
    }
}
