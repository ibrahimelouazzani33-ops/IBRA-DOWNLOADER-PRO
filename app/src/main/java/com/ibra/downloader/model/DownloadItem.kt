package com.ibra.downloader.model

import android.os.Parcel
import android.os.Parcelable
import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

/**
 * Represents a download item in the queue
 * Supports up to 10 simultaneous downloads with full control
 */
@Entity(tableName = "download_items")
@Serializable
data class DownloadItem(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,

    // Original URL
    val url: String = "",

    // Extracted video info
    val title: String = "Unknown Title",
    val thumbnailUrl: String = "",
    val duration: Long = 0,
    val uploader: String = "",
    val platform: String = "",

    // Selected quality
    val selectedQuality: String = "best",
    val selectedFormat: String = "mp4",

    // Download state
    val status: DownloadStatus = DownloadStatus.PENDING,
    val progress: Float = 0f, // 0.0 to 1.0
    val downloadedBytes: Long = 0,
    val totalBytes: Long = 0,
    val downloadSpeed: String = "0 B/s",
    val eta: String = "--:--",

    // File info
    val filePath: String = "",
    val fileName: String = "",

    // Metadata
    val createdAt: Long = System.currentTimeMillis(),
    val startedAt: Long = 0,
    val completedAt: Long = 0,
    val errorMessage: String = "",

    // Queue position
    val queuePosition: Int = 0
) : Parcelable {

    constructor(parcel: Parcel) : this(
        id = parcel.readLong(),
        url = parcel.readString() ?: "",
        title = parcel.readString() ?: "",
        thumbnailUrl = parcel.readString() ?: "",
        duration = parcel.readLong(),
        uploader = parcel.readString() ?: "",
        platform = parcel.readString() ?: "",
        selectedQuality = parcel.readString() ?: "",
        selectedFormat = parcel.readString() ?: "",
        status = DownloadStatus.valueOf(parcel.readString() ?: "PENDING"),
        progress = parcel.readFloat(),
        downloadedBytes = parcel.readLong(),
        totalBytes = parcel.readLong(),
        downloadSpeed = parcel.readString() ?: "",
        eta = parcel.readString() ?: "",
        filePath = parcel.readString() ?: "",
        fileName = parcel.readString() ?: "",
        createdAt = parcel.readLong(),
        startedAt = parcel.readLong(),
        completedAt = parcel.readLong(),
        errorMessage = parcel.readString() ?: "",
        queuePosition = parcel.readInt()
    )

    override fun writeToParcel(parcel: Parcel, flags: Int) {
        parcel.writeLong(id)
        parcel.writeString(url)
        parcel.writeString(title)
        parcel.writeString(thumbnailUrl)
        parcel.writeLong(duration)
        parcel.writeString(uploader)
        parcel.writeString(platform)
        parcel.writeString(selectedQuality)
        parcel.writeString(selectedFormat)
        parcel.writeString(status.name)
        parcel.writeFloat(progress)
        parcel.writeLong(downloadedBytes)
        parcel.writeLong(totalBytes)
        parcel.writeString(downloadSpeed)
        parcel.writeString(eta)
        parcel.writeString(filePath)
        parcel.writeString(fileName)
        parcel.writeLong(createdAt)
        parcel.writeLong(startedAt)
        parcel.writeLong(completedAt)
        parcel.writeString(errorMessage)
        parcel.writeInt(queuePosition)
    }

    override fun describeContents(): Int = 0

    companion object {
        @JvmField
        val CREATOR: Parcelable.Creator<DownloadItem> = object : Parcelable.Creator<DownloadItem> {
            override fun createFromParcel(parcel: Parcel): DownloadItem = DownloadItem(parcel)
            override fun newArray(size: Int): Array<DownloadItem?> = arrayOfNulls(size)
        }
    }

    // Helper methods
    val isDownloading: Boolean get() = status == DownloadStatus.DOWNLOADING
    val isPaused: Boolean get() = status == DownloadStatus.PAUSED
    val isCompleted: Boolean get() = status == DownloadStatus.COMPLETED
    val isFailed: Boolean get() = status == DownloadStatus.FAILED
    val isPending: Boolean get() = status == DownloadStatus.PENDING
    val canPause: Boolean get() = status == DownloadStatus.DOWNLOADING
    val canResume: Boolean get() = status == DownloadStatus.PAUSED
    val canCancel: Boolean get() = status != DownloadStatus.COMPLETED
    val canRetry: Boolean get() = status == DownloadStatus.FAILED

    fun copyWithStatus(newStatus: DownloadStatus): DownloadItem = copy(
        status = newStatus,
        startedAt = if (newStatus == DownloadStatus.DOWNLOADING && startedAt == 0) System.currentTimeMillis() else startedAt,
        completedAt = if (newStatus == DownloadStatus.COMPLETED) System.currentTimeMillis() else completedAt
    )

    fun copyWithProgress(progress: Float, downloadedBytes: Long, totalBytes: Long, speed: String, eta: String): DownloadItem = copy(
        progress = progress,
        downloadedBytes = downloadedBytes,
        totalBytes = totalBytes,
        downloadSpeed = speed,
        eta = eta
    )
}

/**
 * Download status enumeration
 */
enum class DownloadStatus {
    PENDING("في الانتظار"),
    DOWNLOADING("جاري التحميل"),
    PAUSED("متوقف مؤقتاً"),
    COMPLETED("مكتمل"),
    FAILED("فشل"),
    CANCELLED("ملغي");

    private val displayName: String

    constructor(displayName: String) {
        this.displayName = displayName
    }

    override fun toString(): String = displayName
}

/**
 * Video quality options
 */
@Serializable
data class QualityOption(
    val formatId: String,
    val displayName: String,
    val resolution: String,
    val ext: String,
    val vcodec: String,
    val acodec: String,
    val filesize: Long?,
    val fps: Int?,
    val isAudioOnly: Boolean = false
) {
    val isVideo: Boolean get() = !isAudioOnly
    val qualityLabel: String get() = if (isAudioOnly) "صوت ($ext)" else "$resolution ($ext)"
}

/**
 * Extracted video information from yt-dlp
 */
@Serializable
data class VideoInfo(
    val id: String,
    val title: String,
    val description: String?,
    val thumbnail: String?,
    val duration: Long?,
    val uploader: String?,
    val uploaderUrl: String?,
    val viewCount: Long?,
    val likeCount: Long?,
    val uploadDate: String?,
    val formats: List<QualityOption>,
    val webpageUrl: String,
    val platform: String
) {
    val availableQualities: List<QualityOption>
        get() = formats.filter { it.filesize != null && it.filesize!! > 0 }
            .sortedByDescending { it.filesize ?: 0L }

    val bestVideo: QualityOption?
        get() = availableQualities.filter { it.isVideo }.maxByOrNull { it.filesize ?: 0L }

    val bestAudio: QualityOption?
        get() = availableQualities.filter { it.isAudioOnly }.maxByOrNull { it.filesize ?: 0L }
}