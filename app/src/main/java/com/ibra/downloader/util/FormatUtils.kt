package com.ibra.downloader.util

/**
 * Utility functions for formatting bytes, duration, and speed
 */
object FormatUtils {

    /**
     * Format bytes to human readable string
     */
    fun formatBytes(bytes: Long): String {
        return when {
            bytes >= 1024L * 1024 * 1024 -> String.format("%.2f GB", bytes / (1024.0 * 1024 * 1024))
            bytes >= 1024L * 1024 -> String.format("%.2f MB", bytes / (1024.0 * 1024))
            bytes >= 1024L -> String.format("%.2f KB", bytes / 1024.0)
            else -> "$bytes B"
        }
    }

    /**
     * Format duration in seconds to HH:MM:SS or MM:SS
     */
    fun formatDuration(seconds: Long): String {
        val hours = seconds / 3600
        val minutes = (seconds % 3600) / 60
        val secs = seconds % 60

        return if (hours > 0) {
            String.format("%d:%02d:%02d", hours, minutes, secs)
        } else {
            String.format("%02d:%02d", minutes, secs)
        }
    }

    /**
     * Format speed in bytes per second
     */
    fun formatSpeed(bytesPerSecond: Long): String {
        return "${formatBytes(bytesPerSecond)}/s"
    }

    /**
     * Format ETA in seconds
     */
    fun formatEta(seconds: Long): String {
        if (seconds <= 0) return "--:--"
        return formatDuration(seconds)
    }

    /**
     * Parse human readable bytes to Long
     */
    fun parseBytes(str: String): Long {
        val trimmed = str.trim().uppercase()
        return try {
            when {
                trimmed.endsWith("KIB") -> (trimmed.removeSuffix("KIB").toDouble() * 1024).toLong()
                trimmed.endsWith("MIB") -> (trimmed.removeSuffix("MIB").toDouble() * 1024 * 1024).toLong()
                trimmed.endsWith("GIB") -> (trimmed.removeSuffix("GIB").toDouble() * 1024 * 1024 * 1024).toLong()
                trimmed.endsWith("KB") -> (trimmed.removeSuffix("KB").toDouble() * 1000).toLong()
                trimmed.endsWith("MB") -> (trimmed.removeSuffix("MB").toDouble() * 1000 * 1000).toLong()
                trimmed.endsWith("GB") -> (trimmed.removeSuffix("GB").toDouble() * 1000 * 1000 * 1000).toLong()
                trimmed.endsWith("B") -> trimmed.removeSuffix("B").toLong()
                else -> trimmed.toLong()
            }
        } catch (e: Exception) {
            0L
        }
    }

    /**
     * Format file size for display
     */
    fun formatFileSize(bytes: Long?): String {
        return bytes?.let { formatBytes(it) } ?: "Unknown size"
    }

    /**
     * Format percentage
     */
    fun formatPercent(progress: Float): String {
        return String.format("%.1f%%", progress * 100)
    }

    /**
     * Clean filename for filesystem
     */
    fun cleanFileName(name: String): String {
        return name
            .replace(Regex("[\\\\/:*?\"<>|]"), "_")
            .replace(Regex("\\s+"), " ")
            .trim()
            .take(200)
    }
}