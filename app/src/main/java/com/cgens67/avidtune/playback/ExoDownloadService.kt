package com.cgens67.avidtune.playback

import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Icon
import androidx.media3.common.util.NotificationUtil
import androidx.media3.common.util.Util
import androidx.media3.datasource.HttpDataSource
import androidx.media3.exoplayer.offline.Download
import androidx.media3.exoplayer.offline.DownloadManager
import androidx.media3.exoplayer.offline.DownloadNotificationHelper
import androidx.media3.exoplayer.offline.DownloadService
import androidx.media3.exoplayer.scheduler.PlatformScheduler
import androidx.media3.exoplayer.scheduler.Scheduler
import com.cgens67.avidtune.MainActivity
import com.cgens67.avidtune.R
import com.cgens67.avidtune.utils.reportException
import dagger.hilt.android.AndroidEntryPoint
import timber.log.Timber
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.Collections
import javax.inject.Inject


@AndroidEntryPoint
class ExoDownloadService : DownloadService(
    NOTIFICATION_ID,
    1000L,
    CHANNEL_ID,
    R.string.download,
    0
) {
    @Inject
    lateinit var downloadUtil: DownloadUtil

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == REMOVE_ALL_PENDING_DOWNLOADS) {
            runCatching {
                downloadManager.currentDownloads.forEach { download ->
                    downloadManager.removeDownload(download.request.id)
                }
            }
        }
        return super.onStartCommand(intent, flags, startId)
    }

    override fun getDownloadManager() = downloadUtil.downloadManager

    override fun getScheduler(): Scheduler = PlatformScheduler(this, JOB_ID)

    override fun getForegroundNotification(
        downloads: MutableList<Download>,
        notMetRequirements: Int
    ): Notification =
        Notification.Builder.recoverBuilder(
            this, downloadUtil.downloadNotificationHelper.buildProgressNotification(
                this,
                R.drawable.download,
                null,
                if (downloads.size == 1) runCatching { Util.fromUtf8Bytes(downloads[0].request.data) }.getOrDefault("")
                else resources.getQuantityString(R.plurals.n_song, downloads.size, downloads.size),
                downloads,
                notMetRequirements
            )
        ).addAction(
            Notification.Action.Builder(
                Icon.createWithResource(this, R.drawable.close),
                getString(android.R.string.cancel),
                PendingIntent.getService(
                    this,
                    0,
                    Intent(this, ExoDownloadService::class.java).setAction(
                        REMOVE_ALL_PENDING_DOWNLOADS
                    ),
                    PendingIntent.FLAG_IMMUTABLE
                )
            ).build()
        ).build()


    /**
     * This helper will outlive the lifespan of a single instance of
     * [ExoDownloadService]
     */
    class TerminalStateNotificationHelper(
        private val context: Context,
        private val notificationHelper: DownloadNotificationHelper,
        private val nextNotificationId: Int,
    ) : DownloadManager.Listener {
        private val failedDownloadIds: MutableSet<String> = Collections.synchronizedSet(LinkedHashSet())

        override fun onDownloadChanged(
            downloadManager: DownloadManager,
            download: Download,
            finalException: Exception?,
        ) {
            val id = download.request.id
            when (download.state) {
                Download.STATE_FAILED -> {
                    val title = runCatching { Util.fromUtf8Bytes(download.request.data) }
                        .getOrDefault("")
                        .ifBlank { id }
                    val reason = formatFailureReason(finalException)
                    Timber.tag(TAG).e(finalException, "Download failed for $id ($title): $reason")
                    if (finalException != null) {
                        reportException(finalException)
                    }

                    failedDownloadIds.add(id)
                    val failedCount = failedDownloadIds.size
                    val message = if (failedCount <= 1) {
                        if (reason.isNotBlank()) "$title • $reason" else title
                    } else {
                        "$failedCount failed • $title" + if (reason.isNotBlank()) " ($reason)" else ""
                    }

                    val contentIntent = PendingIntent.getActivity(
                        context,
                        nextNotificationId,
                        Intent(context, MainActivity::class.java).apply {
                            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                        },
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                    )

                    val notification = notificationHelper.buildDownloadFailedNotification(
                        context,
                        R.drawable.error,
                        contentIntent,
                        message,
                    )
                    NotificationUtil.setNotification(context, nextNotificationId, notification)
                }

                Download.STATE_COMPLETED,
                Download.STATE_REMOVING,
                Download.STATE_QUEUED,
                Download.STATE_DOWNLOADING -> {
                    if (failedDownloadIds.remove(id) && failedDownloadIds.isEmpty()) {
                        NotificationUtil.setNotification(context, nextNotificationId, null)
                    }
                }

                else -> Unit
            }
        }

        override fun onDownloadRemoved(
            downloadManager: DownloadManager,
            download: Download,
        ) {
            if (failedDownloadIds.remove(download.request.id) && failedDownloadIds.isEmpty()) {
                NotificationUtil.setNotification(context, nextNotificationId, null)
            }
        }

        private fun formatFailureReason(exception: Exception?): String {
            if (exception == null) return ""
            val chain = generateSequence<Throwable>(exception) { it.cause }.toList()
            val httpEx = chain.filterIsInstance<HttpDataSource.InvalidResponseCodeException>().firstOrNull()
            return when {
                httpEx != null -> "HTTP ${httpEx.responseCode}"
                chain.any { it is UnknownHostException || it is ConnectException } ->
                    context.getString(R.string.error_no_internet)
                chain.any { it is SocketTimeoutException } ->
                    context.getString(R.string.error_timeout)
                else -> exception.message?.lineSequence()?.firstOrNull()?.take(80).orEmpty()
            }
        }
    }

    companion object {
        private const val TAG = "ExoDownloadService"
        const val CHANNEL_ID = "download"
        const val NOTIFICATION_ID = 1
        const val JOB_ID = 1
        const val REMOVE_ALL_PENDING_DOWNLOADS = "REMOVE_ALL_PENDING_DOWNLOADS"
    }
}
