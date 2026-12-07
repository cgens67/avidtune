package com.cgens67.avidtune.playback

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.cgens67.avidtune.MainActivity
import com.cgens67.avidtune.R
import com.cgens67.avidtune.ui.component.ExportState
import com.cgens67.avidtune.utils.ExportPhase
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class AudioExportService : Service() {

    @Inject
    lateinit var audioExportManager: AudioExportManager

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var monitorJob: Job? = null
    private var eventJob: Job? = null
    private var lastNotificationUpdateMs = 0L
    private var terminalNotificationId = TERMINAL_NOTIFICATION_BASE_ID

    private val notificationManager: NotificationManager by lazy {
        getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    }

    override fun onCreate() {
        super.onCreate()
        ensureChannel()
        observeExports()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_CANCEL_ALL -> {
                audioExportManager.cancelAllActiveExports()
                stopSelfCleanly()
                return START_NOT_STICKY
            }
            ACTION_PAUSE_ALL -> {
                audioExportManager.pauseAllExports()
                updateProgressNotification()
                return START_NOT_STICKY
            }
            ACTION_RESUME_ALL -> {
                audioExportManager.resumeAllExports()
                updateProgressNotification()
                return START_NOT_STICKY
            }
        }

        ensureChannel()
        startForegroundCompat(buildCurrentProgressNotification())

        if (!audioExportManager.hasOngoingExports.value) {
            serviceScope.launch {
                // Allow the manager a brief frame to flip state if startForegroundService raced coroutine launch
                delay(150)
                if (!audioExportManager.hasOngoingExports.value) {
                    stopSelfCleanly()
                }
            }
        }
        return START_NOT_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        monitorJob?.cancel()
        eventJob?.cancel()
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun observeExports() {
        monitorJob?.cancel()
        monitorJob = serviceScope.launch {
            var stopJob: Job? = null
            combine(
                audioExportManager.singleTasks,
                audioExportManager.batchTask,
                audioExportManager.hasOngoingExports,
            ) { singles, batch, hasOngoing ->
                Triple(singles, batch, hasOngoing)
            }.collect { (_, _, hasOngoing) ->
                if (!hasOngoing) {
                    stopJob?.cancel()
                    stopJob = serviceScope.launch {
                        delay(250L)
                        if (!audioExportManager.hasOngoingExports.value) {
                            stopSelfCleanly()
                        }
                    }
                } else {
                    stopJob?.cancel()
                    val now = System.currentTimeMillis()
                    if (now - lastNotificationUpdateMs >= 300L || !audioExportManager.hasActiveExports.value) {
                        lastNotificationUpdateMs = now
                        updateProgressNotification()
                    }
                }
            }
        }

        eventJob?.cancel()
        eventJob = serviceScope.launch {
            audioExportManager.notificationEvents.collect { event ->
                postTerminalNotification(event)
            }
        }
    }

    private fun startForegroundCompat(notification: Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceCompat.startForeground(
                this,
                FOREGROUND_NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC,
            )
        } else {
            startForeground(FOREGROUND_NOTIFICATION_ID, notification)
        }
    }

    private fun updateProgressNotification() {
        if (!canPostNotifications()) return
        notificationManager.notify(FOREGROUND_NOTIFICATION_ID, buildCurrentProgressNotification())
    }

    private fun buildCurrentProgressNotification(): Notification {
        val batch = audioExportManager.batchTask.value?.takeIf { it.isOngoing }
        val ongoingSingle = audioExportManager.singleTasks.value.values.firstOrNull { it.isActive }
            ?: audioExportManager.singleTasks.value.values.firstOrNull { it.isPaused }
        val isAllPaused = !audioExportManager.hasActiveExports.value && audioExportManager.hasOngoingExports.value

        val title: String
        val text: String
        val progressPercent: Int
        val indeterminate: Boolean
        val targetType: String
        val songId: String?

        when {
            batch != null -> {
                targetType = AudioExportManager.TARGET_BATCH
                songId = null
                val current = batch.currentIndex.coerceAtLeast(1)
                val total = batch.totalToExport.coerceAtLeast(1)
                title = getString(R.string.export_notification_batch_title, current, total)
                val phaseStr = if (batch.isPaused) getString(R.string.paused) else phaseLabel(batch.currentPhase)
                text = if (batch.currentSongTitle.isNotBlank()) {
                    "${batch.currentSongTitle} • $phaseStr"
                } else {
                    phaseStr
                }
                val overall = (((current - 1).coerceAtLeast(0) + batch.currentTrackProgress) / total.toFloat())
                    .coerceIn(0f, 1f)
                progressPercent = (overall * 100).toInt()
                indeterminate = !batch.isPaused && (total <= 0 || (current == 1 && batch.currentTrackProgress <= 0f))
            }

            ongoingSingle != null -> {
                targetType = AudioExportManager.TARGET_SINGLE
                songId = ongoingSingle.song.id
                title = getString(R.string.export_notification_single_title, ongoingSingle.song.song.title)
                val phaseStr = when (ongoingSingle.state) {
                    ExportState.PAUSED -> getString(R.string.paused)
                    ExportState.FETCHING -> getString(R.string.securing_stream)
                    else -> phaseLabel(ongoingSingle.phase)
                }
                val knownTotal = ongoingSingle.totalSizeBytes > 0L
                val isDownloading = (ongoingSingle.state == ExportState.DOWNLOADING || ongoingSingle.state == ExportState.PAUSED) &&
                    ongoingSingle.phase == ExportPhase.DOWNLOADING && knownTotal
                val isProcessing = (ongoingSingle.state == ExportState.DOWNLOADING || ongoingSingle.state == ExportState.PAUSED) &&
                    (ongoingSingle.phase == ExportPhase.PROCESSING_AUDIO || ongoingSingle.phase == ExportPhase.ENCODING_MP3) &&
                    ongoingSingle.progress > 0f
                val hasProgress = isDownloading || isProcessing
                progressPercent = if (hasProgress) (ongoingSingle.progress * 100).toInt().coerceIn(0, 100) else 0
                indeterminate = !ongoingSingle.isPaused && !hasProgress
                text = if (hasProgress) "$phaseStr • $progressPercent%" else phaseStr
            }

            else -> {
                targetType = AudioExportManager.TARGET_SINGLE
                songId = null
                title = getString(R.string.export_notification_preparing)
                text = getString(R.string.working)
                progressPercent = 0
                indeterminate = true
            }
        }

        val openIntent = buildOpenAppIntent(targetType = targetType, songId = songId)
        val pauseOrResumeIntent = PendingIntent.getService(
            this,
            if (isAllPaused) 2 else 1,
            Intent(this, AudioExportService::class.java).setAction(
                if (isAllPaused) ACTION_RESUME_ALL else ACTION_PAUSE_ALL
            ),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val cancelIntent = PendingIntent.getService(
            this,
            0,
            Intent(this, AudioExportService::class.java).setAction(ACTION_CANCEL_ALL),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.download)
            .setContentTitle(title)
            .setContentText(text)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setContentIntent(openIntent)
            .setProgress(100, progressPercent, indeterminate)
            .addAction(
                if (isAllPaused) R.drawable.play else R.drawable.pause,
                getString(if (isAllPaused) R.string.resume else R.string.pause_action),
                pauseOrResumeIntent,
            )
            .addAction(
                R.drawable.close,
                getString(android.R.string.cancel),
                cancelIntent,
            )
            .build()
    }

    private fun postTerminalNotification(event: ExportNotificationEvent) {
        if (!canPostNotifications()) return
        ensureChannel()

        val title: String
        val text: String
        val iconRes: Int
        val openIntent: PendingIntent

        when (event) {
            is ExportNotificationEvent.SingleCompleted -> {
                iconRes = if (event.success) R.drawable.check else R.drawable.error
                title = if (event.success) {
                    getString(R.string.export_notification_complete_title)
                } else {
                    getString(R.string.export_notification_failed_title)
                }
                text = if (event.success) {
                    event.title
                } else {
                    "${event.title}${event.detail?.let { ": $it" }.orEmpty()}"
                }
                openIntent = buildOpenAppIntent(
                    targetType = AudioExportManager.TARGET_SINGLE,
                    songId = event.songId,
                )
            }

            is ExportNotificationEvent.BatchCompleted -> {
                iconRes = if (event.failedCount > 0 && event.succeededCount == 0) {
                    R.drawable.error
                } else {
                    R.drawable.check
                }
                title = when {
                    event.wasCancelled -> getString(R.string.batch_export_cancelled_title)
                    event.failedCount == 0 -> getString(R.string.batch_export_complete_title)
                    else -> getString(R.string.batch_export_partial_title)
                }
                text = "${event.title} • ${getString(R.string.batch_export_summary, event.succeededCount, event.failedCount)}"
                openIntent = buildOpenAppIntent(targetType = AudioExportManager.TARGET_BATCH, songId = null)
            }
        }

        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(iconRes)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setAutoCancel(true)
            .setContentIntent(openIntent)
            .build()

        notificationManager.notify(terminalNotificationId++, notification)
    }

    private fun buildOpenAppIntent(targetType: String, songId: String?): PendingIntent {
        val intent = Intent(this, MainActivity::class.java).apply {
            action = ACTION_OPEN_EXPORT_SHEET
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_EXPORT_TARGET, targetType)
            if (songId != null) {
                putExtra(EXTRA_EXPORT_SONG_ID, songId)
            }
        }
        return PendingIntent.getActivity(
            this,
            (songId?.hashCode() ?: 0) + targetType.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun phaseLabel(phase: ExportPhase): String = when (phase) {
        ExportPhase.FETCHING_STREAM -> getString(R.string.securing_stream)
        ExportPhase.DOWNLOADING -> getString(R.string.downloading)
        ExportPhase.PROCESSING_AUDIO -> getString(R.string.export_phase_processing)
        ExportPhase.ENCODING_MP3 -> getString(R.string.export_phase_encoding_mp3)
        ExportPhase.EMBEDDING_METADATA -> getString(R.string.export_phase_embedding)
        ExportPhase.SAVING_TO_MEDIASTORE -> getString(R.string.export_phase_saving)
    }

    private fun canPostNotifications(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            notificationManager.areNotificationsEnabled()
        }
    }

    private fun ensureChannel() {
        val existing = notificationManager.getNotificationChannel(CHANNEL_ID)
        if (existing == null) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.export_notification_channel_name),
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = getString(R.string.export_notification_channel_desc)
                setShowBadge(false)
            }
            notificationManager.createNotificationChannel(channel)
        }
    }

    private fun stopSelfCleanly() {
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    companion object {
        const val CHANNEL_ID = "audio_export_channel"
        const val FOREGROUND_NOTIFICATION_ID = 4201
        private const val TERMINAL_NOTIFICATION_BASE_ID = 4300

        const val ACTION_START_OR_SYNC = "com.cgens67.avidtune.action.AUDIO_EXPORT_START"
        const val ACTION_PAUSE_ALL = "com.cgens67.avidtune.action.AUDIO_EXPORT_PAUSE_ALL"
        const val ACTION_RESUME_ALL = "com.cgens67.avidtune.action.AUDIO_EXPORT_RESUME_ALL"
        const val ACTION_CANCEL_ALL = "com.cgens67.avidtune.action.AUDIO_EXPORT_CANCEL_ALL"
        const val ACTION_OPEN_EXPORT_SHEET = "com.cgens67.avidtune.action.OPEN_EXPORT_SHEET"
        const val EXTRA_EXPORT_TARGET = "extra_export_target"
        const val EXTRA_EXPORT_SONG_ID = "extra_export_song_id"
    }
}
