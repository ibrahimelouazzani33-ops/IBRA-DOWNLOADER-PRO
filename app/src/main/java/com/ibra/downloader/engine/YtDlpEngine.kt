package com.ibra.downloader.engine

import android.content.Context
import android.util.Log
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.ibra.downloader.model.QualityOption
import com.ibra.downloader.model.VideoInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader
import java.lang.reflect.Type
import java.util.concurrent.TimeUnit

/**
 * yt-dlp Engine for video extraction and downloading
 * Supports 1500+ sites including YouTube, TikTok, Instagram, Facebook, X/Twitter, etc.
 */
class YtDlpEngine(private val context: Context) {

    private val TAG = "YtDlpEngine"
    private val gson = Gson()
    private val ytDlpBinary: File by lazy { getYtDlpBinary() }

    /**
     * Extract video information from URL without downloading
     */
    suspend fun extractInfo(url: String): Result<VideoInfo> = withContext(Dispatchers.IO) {
        try {
            val command = buildExtractCommand(url)
            val output = executeCommand(command)
            parseVideoInfo(output, url)
        } catch (e: Exception) {
            Log.e(TAG, "Extract info failed", e)
            Result.failure(e)
        }
    }

    /**
     * Download video with progress callback
     */
    suspend fun download(
        url: String,
        quality: String,
        outputPath: String,
        fileName: String,
        progressCallback: (Float, Long, Long, String, String) -> Unit
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val command = buildDownloadCommand(url, quality, outputPath, fileName)
            executeCommandWithProgress(command, progressCallback)
            Result.success("$outputPath/$fileName")
        } catch (e: Exception) {
            Log.e(TAG, "Download failed", e)
            Result.failure(e)
        }
    }

    /**
     * Build yt-dlp command for info extraction (JSON output)
     */
    private fun buildExtractCommand(url: String): List<String> {
        return listOf(
            ytDlpBinary.absolutePath,
            "--dump-json",
            "--no-warnings",
            "--no-playlist",
            "--flat-playlist",
            "--skip-download",
            url
        )
    }

    /**
     * Build yt-dlp command for downloading
     */
    private fun buildDownloadCommand(
        url: String,
        quality: String,
        outputPath: String,
        fileName: String
    ): List<String> {
        val formatSpec = when (quality) {
            "best" -> "bestvideo+bestaudio/best"
            "4k" -> "bestvideo[height<=2160]+bestaudio/best[height<=2160]"
            "1080p" -> "bestvideo[height<=1080]+bestaudio/best[height<=1080]"
            "720p" -> "bestvideo[height<=720]+bestaudio/best[height<=720]"
            "480p" -> "bestvideo[height<=480]+bestaudio/best[height<=480]"
            "audio" -> "bestaudio/best"
            else -> "bestvideo+bestaudio/best"
        }

        val outputTemplate = "$outputPath/$fileName.%(ext)s"

        return listOf(
            ytDlpBinary.absolutePath,
            "-f", formatSpec,
            "--merge-output-format", "mp4",
            "--output", outputTemplate,
            "--no-warnings",
            "--newline",
            "--progress-template", "download:%(progress._percent_str)s|%(progress._downloaded_bytes_str)s|%(progress._total_bytes_str)s|%(progress._speed_str)s|%(progress._eta_str)s",
            "--no-playlist",
            url
        )
    }

    /**
     * Execute command and return output
     */
    private fun executeCommand(command: List<String>): String {
        val processBuilder = ProcessBuilder(command)
        processBuilder.redirectErrorStream(true)
        val process = processBuilder.start()

        val output = StringBuilder()
        val reader = BufferedReader(InputStreamReader(process.inputStream))
        var line: String?
        while (reader.readLine().also { line = it } != null) {
            output.append(line).append("\n")
        }

        val exitCode = process.waitFor(5, TimeUnit.MINUTES)
        if (!exitCode || process.exitValue() != 0) {
            throw RuntimeException("yt-dlp exited with code ${process.exitValue()}: $output")
        }

        return output.toString()
    }

    /**
     * Execute command with progress parsing
     */
    private fun executeCommandWithProgress(
        command: List<String>,
        callback: (Float, Long, Long, String, String) -> Unit
    ) {
        val processBuilder = ProcessBuilder(command)
        processBuilder.redirectErrorStream(true)
        val process = processBuilder.start()

        val reader = BufferedReader(InputStreamReader(process.inputStream))
        var line: String?

        while (reader.readLine().also { line = it } != null) {
            // Parse progress line: download:XX.X%|XX.XMiB|XX.XMiB|XX.XMiB/s|HH:MM:SS
            if (line.startsWith("download:")) {
                val parts = line.substringAfter("download:").split("|")
                if (parts.size >= 5) {
                    val percentStr = parts[0].replace("%", "").trim()
                    val downloadedStr = parts[1].trim()
                    val totalStr = parts[2].trim()
                    val speed = parts[3].trim()
                    val eta = parts[4].trim()

                    val percent = percentStr.toFloatOrNull() ?: 0f
                    val downloaded = parseBytes(downloadedStr)
                    val total = parseBytes(totalStr)

                    callback(percent / 100f, downloaded, total, speed, eta)
                }
            }
        }

        val exitCode = process.waitFor(30, TimeUnit.MINUTES)
        if (!exitCode || process.exitValue() != 0) {
            throw RuntimeException("yt-dlp download exited with code ${process.exitValue()}")
        }
    }

    /**
     * Parse video info from JSON output
     */
    private fun parseVideoInfo(jsonOutput: String, originalUrl: String): Result<VideoInfo> {
        try {
            val type: Type = TypeToken.getParameterized(VideoInfo::class.java, VideoInfo::class.java).type
            val videoInfo = gson.fromJson<VideoInfo>(jsonOutput.trim(), type)
            return Result.success(videoInfo.copy(webpageUrl = originalUrl))
        } catch (e: Exception) {
            Log.e(TAG, "Failed to parse video info", e)
            return Result.failure(e)
        }
    }

    /**
     * Get or download yt-dlp binary
     */
    private fun getYtDlpBinary(): File {
        val filesDir = context.filesDir
        val binary = File(filesDir, "yt-dlp")

        if (binary.exists() && binary.canExecute()) {
            return binary
        }

        // Copy from assets or download
        try {
            val inputStream = context.assets.open("yt-dlp")
            val outputStream = java.io.FileOutputStream(binary)
            inputStream.copyTo(outputStream)
            inputStream.close()
            outputStream.close()
            binary.setExecutable(true)
            return binary
        } catch (e: Exception) {
            Log.e(TAG, "Failed to get yt-dlp binary", e)
            // Fallback: create a minimal script that calls python -m yt_dlp
            createPythonWrapper(binary)
            return binary
        }
    }

    /**
     * Create Python wrapper script for yt-dlp
     */
    private fun createPythonWrapper(binary: File) {
        val scriptContent = """#!/system/bin/sh
# yt-dlp wrapper for Android
exec python3 -m yt_dlp "\$@"
""".trimIndent()

        binary.writeText(scriptContent)
        binary.setExecutable(true)
    }

    /**
     * Parse human-readable bytes to Long
     */
    private fun parseBytes(str: String): Long {
        val trimmed = str.trim().uppercase()
        return try {
            when {
                trimmed.endsWith("KIB") -> (trimmed.removeSuffix("KiB").toDouble() * 1024).toLong()
                trimmed.endsWith("MIB") -> (trimmed.removeSuffix("MiB").toDouble() * 1024 * 1024).toLong()
                trimmed.endsWith("GIB") -> (trimmed.removeSuffix("GiB").toDouble() * 1024 * 1024 * 1024).toLong()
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
     * Check if yt-dlp is available
     */
    suspend fun isAvailable(): Boolean = withContext(Dispatchers.IO) {
        try {
            val process = ProcessBuilder(ytDlpBinary.absolutePath, "--version").start()
            process.waitFor(10, TimeUnit.SECONDS)
            process.exitValue() == 0
        } catch (e: Exception) {
            false
        }
    }
}