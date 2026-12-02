package com.ibra.downloader.data

import androidx.lifecycle.LiveData
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.ibra.downloader.model.DownloadItem
import com.ibra.downloader.model.DownloadStatus
import kotlinx.coroutines.flow.Flow

@Dao
interface DownloadDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: DownloadItem): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<DownloadItem>)

    @Update
    suspend fun update(item: DownloadItem): Int

    @Update
    suspend fun updateAll(items: List<DownloadItem>)

    @Query("DELETE FROM download_items WHERE id = :id")
    suspend fun delete(id: Long): Int

    @Query("DELETE FROM download_items")
    suspend fun deleteAll()

    @Query("SELECT * FROM download_items WHERE id = :id")
    fun getById(id: Long): LiveData<DownloadItem?>

    @Query("SELECT * FROM download_items ORDER BY queuePosition ASC, createdAt ASC")
    fun getAll(): LiveData<List<DownloadItem>>

    @Query("SELECT * FROM download_items ORDER BY queuePosition ASC, createdAt ASC")
    fun getAllFlow(): Flow<List<DownloadItem>>

    @Query("SELECT * FROM download_items WHERE status IN (:statuses) ORDER BY queuePosition ASC")
    fun getByStatuses(statuses: List<DownloadStatus>): LiveData<List<DownloadItem>>

    @Query("SELECT * FROM download_items WHERE status = :status ORDER BY queuePosition ASC")
    fun getByStatus(status: DownloadStatus): LiveData<List<DownloadItem>>

    @Query("SELECT COUNT(*) FROM download_items WHERE status = :status")
    suspend fun countByStatus(status: DownloadStatus): Int

    @Query("SELECT MAX(queuePosition) FROM download_items")
    suspend fun getMaxQueuePosition(): Int?

    @Query("UPDATE download_items SET status = :status WHERE id = :id")
    suspend fun updateStatus(id: Long, status: DownloadStatus): Int

    @Query("UPDATE download_items SET progress = :progress, downloadedBytes = :downloadedBytes, totalBytes = :totalBytes, downloadSpeed = :speed, eta = :eta WHERE id = :id")
    suspend fun updateProgress(id: Long, progress: Float, downloadedBytes: Long, totalBytes: Long, speed: String, eta: String): Int

    @Query("UPDATE download_items SET filePath = :filePath, fileName = :fileName, status = :status, completedAt = :completedAt WHERE id = :id")
    suspend fun markCompleted(id: Long, filePath: String, fileName: String, status: DownloadStatus, completedAt: Long): Int

    @Query("UPDATE download_items SET errorMessage = :error, status = :status WHERE id = :id")
    suspend fun markFailed(id: Long, error: String, status: DownloadStatus): Int

    @Query("UPDATE download_items SET startedAt = :startedAt WHERE id = :id")
    suspend fun markStarted(id: Long, startedAt: Long): Int

    @Query("UPDATE download_items SET queuePosition = :position WHERE id = :id")
    suspend fun updateQueuePosition(id: Long, position: Int): Int

    @Query("SELECT * FROM download_items WHERE status = 'DOWNLOADING' OR status = 'PENDING' ORDER BY queuePosition ASC LIMIT 10")
    fun getActiveDownloads(): LiveData<List<DownloadItem>>
}