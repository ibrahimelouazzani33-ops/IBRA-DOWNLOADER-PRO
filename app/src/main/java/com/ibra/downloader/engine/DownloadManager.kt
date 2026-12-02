package com.ibra.downloader.engine

import android.app.Application
import android.content.Context
import android.content.Intent
import android.os.Environment
import android.util.Log
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.ibra.downloader.data.DownloadRepository
import com.ibra.downloader.model.DownloadItem
import com.ibra.downloader.model.DownloadStatus
import com.ibra.downloader.service.DownloadForegroundService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.concurrent.atomic.AtomicInteger

/**
 * Central download manager handling queue, concurrency, and coordination with foreground service
 */
class DownloadManager(private val application: Application) {

    private val TAG = "DownloadManager"
    private val repository = DownloadRepository.getInstance(application)
    private val ytDlpEngine = YtDlpEngine(application)

    // Concurrency control
    private val maxConcurrentDownloads = 3
    private val activeDownloads = AtomicInteger(0)
    private val downloadQueue = Channel<DownloadItem>(100)
    private val workerScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    // Download directory
    private val downloadDir: File by lazy {
        val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "IBRA_Downloader")
        if (!dir.exists()) dir.mkdirs()
        dir
    }

    // State flows for UI
    val queueState = MutableStateFlow<List<DownloadItem>>(emptyList())
    val isProcessing = MutableStateFlow(false)

    init {
        startQueueProcessor()
        loadInitialQueue()
    }

    /**
     * Add a new download to the queue
     */
    suspend fun addDownload(item: DownloadItem): Long {
        val position = repository.getNextQueuePosition()
        val newItem = item.copy(queuePosition = position)
        val id = repository.insert(newItem)
        refreshQueue()
        return id
    }

    /**
     * Add multiple downloads at once (batch)
     */
    suspend fun addDownloads(items: List<DownloadItem>) {
        val startPos = repository.getNextQueuePosition()
        val itemsWithPosition = items.mapIndexed { index, item ->
            item.copy(queuePosition = startPos + index)
        }
        repository.insertAll(itemsWithPosition)
        refreshQueue()
    }

    /**
     * Start download for a specific item
     */
    fun startDownload(item: DownloadItem) {
        if (activeDownloads.get() < maxConcurrentDownloads) {
            launchDownload(item)
        } else {
            // Update status to pending
            workerScope.launch {
                repository.updateStatus(item.id, DownloadStatus.PENDING)
                refreshQueue()
            }
        }
    }

    /**
     * Start all pending downloads
     */
    fun startAllDownloads() {
        workerScope.launch {
            val pendingItems = repository.dao.getByStatus(DownloadStatus.PENDING).value ?: emptyList()
            pendingItems.forEach { item ->
                if (activeDownloads.get() < maxConcurrentDownloads) {
                    launchDownload(item)
                }
            }
        }
    }

    /**
     * Pause a specific download
     */
    fun pauseDownload(item: DownloadItem) {
        workerScope.launch {
            repository.updateStatus(item.id, DownloadStatus.PAUSED)
            activeDownloads.decrementAndGet()
            refreshQueue()
            processQueue()
        }
    }

    /**
     * Resume a paused download
     */
    fun resumeDownload(item: DownloadItem) {
        if (activeDownloads.get() < maxConcurrentDownloads) {
            launchDownload(item)
        } else {
            workerScope.launch {
                repository.updateStatus(item.id, DownloadStatus.PENDING)
                refreshQueue()
            }
        }
    }

    /**
     * Cancel a download
     */
    fun cancelDownload(item: DownloadItem) {
        workerScope.launch {
            val finalStatus = if (item.isDownloading) DownloadStatus.CANCELLED else DownloadStatus.CANCELLED
            repository.updateStatus(item.id, finalStatus)
            if (item.isDownloading) {
                activeDownloads.decrementAndGet()
            }
            refreshQueue()
            processQueue()

            // Stop foreground service if no active downloads
            if (activeDownloads.get() == 0) {
                stopForegroundService()
            }
        }
    }

    /**
     * Retry a failed download
     */
    fun retryDownload(item: DownloadItem) {
        workerScope.launch {
            repository.updateStatus(item.id, DownloadStatus.PENDING)
            repository.updateProgress(item.id, 0f, 0, 0, "0 B/s", "--:--")
            refreshQueue()
            if (activeDownloads.get() < maxConcurrentDownloads) {
                launchDownload(item)
            }
        }
    }

    /**
     * Remove download from queue
     */
    suspend fun removeDownload(id: Long) {
        repository.delete(id)
        refreshQueue()
    }

    /**
     * Clear all completed/failed downloads
     */
    suspend fun clearCompleted() {
        val items = queueState.value.filter { it.isCompleted || it.isFailed || it.status == DownloadStatus.CANCELLED }
        items.forEach { repository.delete(it.id) }
        refreshQueue()
    }

    /**
     * Clear entire queue
     */
    suspend fun clearAll() {
        repository.deleteAll()
        refreshQueue()
    }

    /**
     * Reorder queue
     */
    suspend fun reorderQueue(items: List<DownloadItem>) {
        repository.reorderQueue(items)
        refreshQueue()
    }

    /**
     * Get download directory
     */
    fun getDownloadDir(): File = downloadDir

    /**
     * Generate filename from video info
     */
    fun generateFileName(item: DownloadItem): String {
        val cleanTitle = item.title
            .replace(Regex("[\\\\/:*?\"<>|]"), "_")
            .take(100)
        val ext = when (item.selectedFormat) {
            "mp3" -> "mp3"
            "m4a" -> "m4a"
            else -> "mp4"
        }
        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(System.currentTimeMillis())
        return "${cleanTitle}_${timestamp}.${ext}"
    }

    /**
     * Extract video info from URL
     */
    suspend fun extractVideoInfo(url: String) = ytDlpEngine.extractInfo(url)

    // Private methods

    private fun launchDownload(item: DownloadItem) {
        activeDownloads.incrementAndGet()
        workerScope.launch {
            repository.markStarted(item.id)
            startForegroundService(item)

            val fileName = generateFileName(item)
            val outputPath = downloadDir.absolutePath

            val result = ytDlpEngine.download(
                url = item.url,
                quality = item.selectedQuality,
                outputPath = outputPath,
                fileName = fileName,
                progressCallback = { progress, downloaded, total, speed, eta ->
                    workerScope.launch {
                        repository.updateProgress(item.id, progress, downloaded, total, speed, eta)
                        refreshQueue()
                        updateNotification(item.id, progress, downloaded, total, speed, eta)
                    }
                }
            )

            when (result) {
                is Result.Success -> {
                    val filePath = result.getOrNull() ?: ""
                    workerScope.launch {
                        repository.markCompleted(item.id, filePath, fileName, DownloadStatus.COMPLETED)
                        activeDownloads.decrementAndGet()
                        refreshQueue()
                        showCompletionNotification(item.title)
                        processQueue()
                    }
                }
                is Result.Failure -> {
                    val error = result.exceptionOrNull()?.message ?: "Unknown error"
                    workerScope.launch {
                        repository.markFailed(item.id, error)
                        activeDownloads.decrementAndGet()
                        refreshQueue()
                        showErrorNotification(item.title, error)
                        processQueue()
                    }
                }
            }
        }
    }

    private fun processQueue() {
        if (activeDownloads.get() >= maxConcurrentDownloads) return

        workerScope.launch {
            val pendingItems = repository.dao.getByStatus(DownloadStatus.PENDING).value ?: emptyList()
            val slotsAvailable = maxConcurrentDownloads - activeDownloads.get()
            pendingItems.take(slotsAvailable).forEach { item ->
                launchDownload(item)
            }
        }
    }

    private fun startQueueProcessor() {
        workerScope.launch {
            while (true) {
                processQueue()
                kotlinx.coroutines.delay(5000) // Check every 5 seconds
            }
        }
    }

    private fun loadInitialQueue() {
        workerScope.launch {
            // Resume any downloads that were active when app was killed
            val activeItems = repository.dao.getByStatuses(
                listOf(DownloadStatus.DOWNLOADING, DownloadStatus.PENDING)
            ).value ?: emptyList()

            activeItems.forEach { item ->
                when (item.status) {
                    DownloadStatus.DOWNLOADING -> {
                        // Reset to pending to restart
                        repository.updateStatus(item.id, DownloadStatus.PENDING)
                    }
                    DownloadStatus.PENDING -> {
                        // Keep as pending
                    }
                }
            }
            refreshQueue()
        }
    }

    private fun refreshQueue() {
        workerScope.launch(Dispatchers.Main) {
            queueState.value = repository.allDownloads.value ?: emptyList()
        }
    }

    private fun startForegroundService(item: DownloadItem) {
        val intent = Intent(application, DownloadForegroundService::class.java)
        intent.action = DownloadForegroundService.ACTION_START_DOWNLOAD
        intent.putExtra("download_id", item.id)
        intent.putExtra("title", item.title)
        application.startForegroundService(intent)
    }

    private fun stopForegroundService() {
        val intent = Intent(application, DownloadForegroundService::class.java)
        intent.action = DownloadForegroundService.ACTION_STOP
        application.startForegroundService(intent)
    }

    private fun updateNotification(
        id: Long,
        progress: Float,
        downloaded: Long,
        total: Long,
        speed: String,
        eta: String
    ) {
        val intent = Intent(application, DownloadForegroundService::class.java)
        intent.action = DownloadForegroundService.ACTION_UPDATE_PROGRESS
        intent.putExtra("download_id", id)
        intent.putExtra("progress", progress)
        intent.putExtra("downloaded", downloaded)
        intent.putExtra("total", total)
        intent.putExtra("speed", speed)
        intent.putExtra("eta", eta)
        application.startForegroundService(intent)
    }

    private fun showCompletionNotification(title: String) {
        val intent = Intent(application, DownloadForegroundService::class.java)
        intent.action = DownloadForegroundService.ACTION_SHOW_COMPLETION
        intent.putExtra("title", title)
        application.startForegroundService(intent)
    }

    private fun showErrorNotification(title: String, error: String) {
        val intent = Intent(application, DownloadForegroundService::class.java)
        intent.action = DownloadForegroundService.ACTION_SHOW_ERROR
        intent.putExtra("title", title)
        intent.putExtra("error", error)
        application.startForegroundService(intent)
    }

    fun shutdown() {
        workerScope.coroutineContext.cancelChildren()
    }
}