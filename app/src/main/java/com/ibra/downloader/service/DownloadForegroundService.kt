package com.ibra.downloader.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.media.AudioAttributes
import android.net.Uri
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.ibra.downloader.R
import com.ibra.downloader.data.DownloadRepository
import com.ibra.downloader.model.DownloadItem
import com.ibra.downloader.model.DownloadStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class DownloadForegroundService : Service() {

    companion object {
        const val CHANNEL_ID = "ibra_downloads"
        const val NOTIFICATION_ID_BASE = 1000

        const val ACTION_START_DOWNLOAD = "START_DOWNLOAD"
        const val ACTION_UPDATE_PROGRESS = "UPDATE_PROGRESS"
        const val ACTION_PAUSE_DOWNLOAD = "PAUSE_DOWNLOAD"
        const val ACTION_RESUME_DOWNLOAD = "RESUME_DOWNLOAD"
        const val ACTION_CANCEL_DOWNLOAD = "CANCEL_DOWNLOAD"
        const val ACTION_STOP = "STOP_SERVICE"
        const val ACTION_SHOW_COMPLETION = "SHOW_COMPLETION"
        const val ACTION_SHOW_ERROR = "SHOW_ERROR"
    }

    private val TAG = "DownloadForegroundService"
    private val scope = CoroutineScope(Dispatchers.IO)
    private var notificationManager: NotificationManager? = null
    private var repository: DownloadRepository? = null

    override fun onCreate() {
        super.onCreate()
        notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        repository = DownloadRepository.getInstance(this)
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action ?: return START_NOT_STICKY

        when (action) {
            ACTION_START_DOWNLOAD -> {
                val downloadId = intent.getLongExtra("download_id", -1)
                val title = intent.getStringExtra("title") ?: "Unknown"
                if (downloadId != -1L) {
                    showDownloadNotification(downloadId, title, 0f, 0, 0, "0 B/s", "--:--", DownloadStatus.DOWNLOADING)
                }
            }
            ACTION_UPDATE_PROGRESS -> {
                val downloadId = intent.getLongExtra("download_id", -1)
                val progress = intent.getFloatExtra("progress", 0f)
                val downloaded = intent.getLongExtra("downloaded", 0)
                val total = intent.getLongExtra("total", 0)
                val speed = intent.getStringExtra("speed") ?: "0 B/s"
                val eta = intent.getStringExtra("eta") ?: "--:--"
                if (downloadId != -1L) {
                    updateDownloadNotification(downloadId, progress, downloaded, total, speed, eta)
                }
            }
            ACTION_PAUSE_DOWNLOAD -> {
                val downloadId = intent.getLongExtra("download_id", -1)
                if (downloadId != -1L) {
                    updateDownloadStatus(downloadId, DownloadStatus.PAUSED)
                }
            }
            ACTION_RESUME_DOWNLOAD -> {
                val downloadId = intent.getLongExtra("download_id", -1)
                if (downloadId != -1L) {
                    updateDownloadStatus(downloadId, DownloadStatus.DOWNLOADING)
                }
            }
            ACTION_CANCEL_DOWNLOAD -> {
                val downloadId = intent.getLongExtra("download_id", -1)
                if (downloadId != -1L) {
                    cancelNotification(downloadId)
                    updateDownloadStatus(downloadId, DownloadStatus.CANCELLED)
                }
            }
            ACTION_STOP -> {
                stopSelf()
            }
            ACTION_SHOW_COMPLETION -> {
                val title = intent.getStringExtra("title") ?: "Video"
                showCompletionNotification(title)
            }
            ACTION_SHOW_ERROR -> {
                val title = intent.getStringExtra("title") ?: "Video"
                val error = intent.getStringExtra("error") ?: "Unknown error"
                showErrorNotification(title, error)
            }
        }

        return START_NOT_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        scope.coroutineContext.cancelChildren()
        super.onDestroy()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.notification_channel_downloads),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.notification_channel_downloads_desc)
                enableVibration(false)
                setShowBadge(true)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            notificationManager?.createNotificationChannel(channel)
        }
    }

    private fun showDownloadNotification(
        downloadId: Long,
        title: String,
        progress: Float,
        downloaded: Long,
        total: Long,
        speed: String,
        eta: String,
        status: DownloadStatus
    ) {
        val notificationId = (NOTIFICATION_ID_BASE + downloadId).toInt()

        val contentTitle = when (status) {
            DownloadStatus.DOWNLOADING -> getString(R.string.notification_downloading, title)
            DownloadStatus.PAUSED -> getString(R.string.notification_paused, title)
            else -> title
        }

        val progressPercent = (progress * 100).toInt()

        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_download)
            .setContentTitle(contentTitle)
            .setContentText("$speed • $eta")
            .setProgress(100, progressPercent, total == 0L)
            .setOngoing(status == DownloadStatus.DOWNLOADING)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setColor(ContextCompat.getColor(this, R.color.neon_cyan))
            .addAction(buildPauseAction(downloadId))
            .addAction(buildCancelAction(downloadId))
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText("$speed • $eta • ${formatBytes(downloaded)}/${formatBytes(total)}")
            )
            .build()

        notificationManager?.notify(notificationId, notification)

        // Start foreground if downloading
        if (status == DownloadStatus.DOWNLOADING) {
            startForeground(notificationId, notification)
        }
    }

    private fun updateDownloadNotification(
        downloadId: Long,
        progress: Float,
        downloaded: Long,
        total: Long,
        speed: String,
        eta: String
    ) {
        val notificationId = (NOTIFICATION_ID_BASE + downloadId).toInt()
        val progressPercent = (progress * 100).toInt()

        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_download)
            .setContentTitle(getString(R.string.notification_downloading, ""))
            .setContentText("$speed • $eta")
            .setProgress(100, progressPercent, total == 0L)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setColor(ContextCompat.getColor(this, R.color.neon_cyan))
            .addAction(buildPauseAction(downloadId))
            .addAction(buildCancelAction(downloadId))
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText("$speed • $eta • ${formatBytes(downloaded)}/${formatBytes(total)}")
            )
            .build()

        notificationManager?.notify(notificationId, notification)

        // Update foreground service notification
        val foregroundNotification = notificationManager?.getActiveNotifications()
            ?.firstOrNull { it.id == notificationId }
        if (foregroundNotification != null) {
            // Update the foreground notification
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.notify(notificationId, notification)
        }
    }

    private fun updateDownloadStatus(downloadId: Long, status: DownloadStatus) {
        scope.launch {
            repository?.updateStatus(downloadId, status)
        }
    }

    private fun cancelNotification(downloadId: Long) {
        val notificationId = (NOTIFICATION_ID_BASE + downloadId).toInt()
        notificationManager?.cancel(notificationId)
    }

    private fun showCompletionNotification(title: String) {
        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_complete)
            .setContentTitle(getString(R.string.notification_completed, title))
            .setContentText("انقر للفتح")
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setColor(ContextCompat.getColor(this, R.color.success_green))
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText(getString(R.string.notification_completed, title))
            )
            .build()

        val notificationId = (NOTIFICATION_ID_BASE + System.currentTimeMillis()).toInt()
        notificationManager?.notify(notificationId, notification)
    }

    private fun showErrorNotification(title: String, error: String) {
        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_error)
            .setContentTitle(getString(R.string.notification_failed, title))
            .setContentText(error.take(100))
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_ERROR)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setColor(ContextCompat.getColor(this, R.color.error_red))
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText(error)
            )
            .build()

        val notificationId = (NOTIFICATION_ID_BASE + System.currentTimeMillis()).toInt()
        notificationManager?.notify(notificationId, notification)
    }

    private fun buildPauseAction(downloadId: Long): NotificationCompat.Action {
        val intent = Intent(this, DownloadForegroundService::class.java).apply {
            action = ACTION_PAUSE_DOWNLOAD
            putExtra("download_id", downloadId)
        }
        val pendingIntent = PendingIntent.getService(
            this, downloadId.hashCode(), intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Action.Builder(
            android.R.drawable.ic_media_pause,
            "إيقاف",
            pendingIntent
        ).build()
    }

    private fun buildCancelAction(downloadId: Long): NotificationCompat.Action {
        val intent = Intent(this, DownloadForegroundService::class.java).apply {
            action = ACTION_CANCEL_DOWNLOAD
            putExtra("download_id", downloadId)
        }
        val pendingIntent = PendingIntent.getService(
            this, (downloadId + 10000).hashCode(), intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Action.Builder(
            android.R.drawable.ic_delete,
            "إلغاء",
            pendingIntent
        ).build()
    }

    private fun formatBytes(bytes: Long): String {
        return when {
            bytes >= 1024 * 1024 * 1024 -> String.format("%.1f GB", bytes / (1024.0 * 1024 * 1024))
            bytes >= 1024 * 1024 -> String.format("%.1f MB", bytes / (1024.0 * 1024))
            bytes >= 1024 -> String.format("%.1f KB", bytes / 1024.0)
            else -> "$bytes B"
        }
    }
}