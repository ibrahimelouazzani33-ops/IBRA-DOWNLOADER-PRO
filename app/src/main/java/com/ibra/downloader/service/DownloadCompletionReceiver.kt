package com.ibra.downloader.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.app.NotificationManagerCompat
import com.ibra.downloader.data.DownloadRepository
import com.ibra.downloader.model.DownloadStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Broadcast receiver for handling download completion actions from notifications
 */
class DownloadCompletionReceiver : BroadcastReceiver() {

    private val TAG = "DownloadCompletionReceiver"

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return

        when (action) {
            DownloadForegroundService.ACTION_PAUSE_DOWNLOAD -> {
                val downloadId = intent.getLongExtra("download_id", -1)
                if (downloadId != -1L) {
                    pauseDownload(context, downloadId)
                }
            }
            DownloadForegroundService.ACTION_RESUME_DOWNLOAD -> {
                val downloadId = intent.getLongExtra("download_id", -1)
                if (downloadId != -1L) {
                    resumeDownload(context, downloadId)
                }
            }
            DownloadForegroundService.ACTION_CANCEL_DOWNLOAD -> {
                val downloadId = intent.getLongExtra("download_id", -1)
                if (downloadId != -1L) {
                    cancelDownload(context, downloadId)
                }
            }
        }
    }

    private fun pauseDownload(context: Context, downloadId: Long) {
        CoroutineScope(Dispatchers.IO).launch {
            val repository = DownloadRepository.getInstance(context)
            repository.updateStatus(downloadId, DownloadStatus.PAUSED)
            Log.d(TAG, "Download paused: $downloadId")
        }
    }

    private fun resumeDownload(context: Context, downloadId: Long) {
        CoroutineScope(Dispatchers.IO).launch {
            val repository = DownloadRepository.getInstance(context)
            repository.updateStatus(downloadId, DownloadStatus.PENDING)
            Log.d(TAG, "Download resumed: $downloadId")
        }
    }

    private fun cancelDownload(context: Context, downloadId: Long) {
        CoroutineScope(Dispatchers.IO).launch {
            val repository = DownloadRepository.getInstance(context)
            repository.updateStatus(downloadId, DownloadStatus.CANCELLED)

            // Cancel notification
            val notificationManager = NotificationManagerCompat.from(context)
            val notificationId = (DownloadForegroundService.NOTIFICATION_ID_BASE + downloadId).toInt()
            notificationManager.cancel(notificationId)

            Log.d(TAG, "Download cancelled: $downloadId")
        }
    }
}