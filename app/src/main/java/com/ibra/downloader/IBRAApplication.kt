package com.ibra.downloader

import android.app.Application
import android.util.Log
import androidx.work.Configuration
import androidx.work.WorkManager
import com.ibra.downloader.engine.YtDlpEngine

/**
 * Application class for initializing global components.
 * Sets up WorkManager configuration and ensures yt-dlp binary is ready.
 */
class IBRAApplication : Application(), Configuration.Provider {

    private val TAG = "IBRAApplication"

    override fun onCreate() {
        super.onCreate()
        Log.d(TAG, "Application started")
        // Initialize WorkManager with default config
        WorkManager.initialize(this, workManagerConfiguration)
        // Ensure yt-dlp binary is available (will be copied on first use)
        // This is a lazy operation performed by YtDlpEngine when needed.
    }

    override fun getWorkManagerConfiguration(): Configuration =
        Configuration.Builder()
            .setMinimumLoggingLevel(Log.INFO)
            .build()
}