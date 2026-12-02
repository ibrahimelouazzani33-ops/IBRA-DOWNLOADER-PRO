package com.ibra.downloader.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.ibra.downloader.model.DownloadItem
import com.ibra.downloader.model.DownloadStatus

@Database(entities = [DownloadItem::class], version = 1, exportSchema = false)
@TypeConverters(Converters::class)
abstract class DownloaderDatabase : RoomDatabase() {
    abstract fun downloadDao(): DownloadDao

    companion object {
        @Volatile
        private var INSTANCE: DownloaderDatabase? = null

        fun getDatabase(context: Context): DownloaderDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    DownloaderDatabase::class.java,
                    "ibra_downloader_db"
                ).fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}

class Converters {
    @androidx.room.TypeConverter
    fun fromDownloadStatus(value: String): DownloadStatus {
        return DownloadStatus.valueOf(value)
    }

    @androidx.room.TypeConverter
    fun fromDownloadStatus(status: DownloadStatus): String {
        return status.name
    }
}