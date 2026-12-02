package com.ibra.downloader.data

import android.content.Context
import androidx.lifecycle.LiveData
import androidx.lifecycle.map
import com.ibra.downloader.model.DownloadItem
import com.ibra.downloader.model.DownloadStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

class DownloadRepository(private val dao: DownloadDao) {

    // Get all downloads as LiveData
    val allDownloads: LiveData<List<DownloadItem>> = dao.getAll()

    // Get all downloads as Flow for Compose
    val allDownloadsFlow: Flow<List<DownloadItem>> = dao.getAllFlow()

    // Get active downloads (downloading + pending)
    val activeDownloads: LiveData<List<DownloadItem>> = dao.getActiveDownloads()

    suspend fun insert(item: DownloadItem): Long {
        return dao.insert(item)
    }

    suspend fun insertAll(items: List<DownloadItem>) {
        dao.insertAll(items)
    }

    suspend fun update(item: DownloadItem) {
        dao.update(item)
    }

    suspend fun updateAll(items: List<DownloadItem>) {
        dao.updateAll(items)
    }

    suspend fun delete(id: Long) {
        dao.delete(id)
    }

    suspend fun deleteAll() {
        dao.deleteAll()
    }

    suspend fun updateStatus(id: Long, status: DownloadStatus) {
        dao.updateStatus(id, status)
    }

    suspend fun updateProgress(
        id: Long,
        progress: Float,
        downloadedBytes: Long,
        totalBytes: Long,
        speed: String,
        eta: String
    ) {
        dao.updateProgress(id, progress, downloadedBytes, totalBytes, speed, eta)
    }

    suspend fun markCompleted(id: Long, filePath: String, fileName: String, status: DownloadStatus) {
        dao.markCompleted(id, filePath, fileName, status, System.currentTimeMillis())
    }

    suspend fun markFailed(id: Long, error: String, status: DownloadStatus = DownloadStatus.FAILED) {
        dao.markFailed(id, error, status)
    }

    suspend fun markStarted(id: Long) {
        dao.markStarted(id, System.currentTimeMillis())
    }

    suspend fun updateQueuePosition(id: Long, position: Int) {
        dao.updateQueuePosition(id, position)
    }

    suspend fun getNextQueuePosition(): Int {
        return dao.getMaxQueuePosition()?.plus(1) ?: 0
    }

    suspend fun reorderQueue(items: List<DownloadItem>) {
        items.forEachIndexed { index, item ->
            dao.updateQueuePosition(item.id, index)
        }
    }

    companion object {
        @Volatile
        private var INSTANCE: DownloadRepository? = null

        fun getInstance(context: Context): DownloadRepository {
            return INSTANCE ?: synchronized(this) {
                val database = DownloaderDatabase.getDatabase(context)
                val instance = DownloadRepository(database.downloadDao())
                INSTANCE = instance
                instance
            }
        }
    }
}