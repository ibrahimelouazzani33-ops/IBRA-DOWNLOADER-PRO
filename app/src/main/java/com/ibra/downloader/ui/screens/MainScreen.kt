package com.ibra.downloader.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp
import com.ibra.downloader.R
import com.ibra.downloader.engine.DownloadManager
import com.ibra.downloader.model.DownloadItem
import com.ibra.downloader.model.DownloadStatus
import com.ibra.downloader.ui.theme.NeonColors
import com.ibra.downloader.util.AudioSynthesizer
import com.ibra.downloader.util.ClipboardHelper
import com.ibra.downloader.util.FormatUtils
import com.ibra.downloader.util.NeonColors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(onSettings: () -> Unit) {
    val context = LocalContext.current
    val downloadManager = remember { DownloadManager(context.applicationContext as android.app.Application) }
    val audioSynthesizer = remember { AudioSynthesizer() }
    val soundEnabled = remember { mutableStateOf(true) }
    val urlInput = remember { mutableStateOf("") }
    val showSnackbar = remember { mutableStateOf<String?>(null) }

    // Observe queue state
    val queueItems by downloadManager.queueState.collectAsStateWithLifecycle()

    LaunchedEffect(queueItems) {
        // Update UI when queue changes
    }

    // Smart paste from clipboard
    val pasteFromClipboard = {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        if (clipboard.hasPrimaryClip()) {
            val clip = clipboard.primaryClip?.getItemAt(0)?.text?.trim()
            if (clip.isNotBlank() && (clip.startsWith("http://") || clip.startsWith("https://"))) {
                urlInput.value = clip
                if (soundEnabled.value) audioSynthesizer.playClick()
                showSnackbar.value = "تم اللصق من الحافظة"
            } else {
                if (soundEnabled.value) audioSynthesizer.playError()
                showSnackbar.value = "لا يوجد رابط صالح في الحافظة"
            }
        }
    }

    // Add URL to queue
    val addToQueue = {
        val url = urlInput.value.trim()
        if (url.isBlank()) {
            if (soundEnabled.value) audioSynthesizer.playError()
            showSnackbar.value = "يرجى إدخال رابط صالح"
            return@addToQueue
        }
        if (!url.startsWith("http://") && !url.startsWith("https://")) {
            if (soundEnabled.value) audioSynthesizer.playError()
            showSnackbar.value = "الرابط يجب أن يبدأ بـ http:// أو https://"
            return@addToQueue
        }

        CoroutineScope(Dispatchers.IO).launch {
            // Extract video info
            val result = downloadManager.extractVideoInfo(url)
            CoroutineScope(Dispatchers.Main).launch {
                when (result) {
                    is androidx.compose.runtime.Result.Success -> {
                        val videoInfo = result.getOrNull()
                        if (videoInfo != null) {
                            val item = DownloadItem(
                                url = url,
                                title = videoInfo.title,
                                thumbnailUrl = videoInfo.thumbnail ?: "",
                                duration = videoInfo.duration ?: 0,
                                uploader = videoInfo.uploader ?: "",
                                platform = videoInfo.platform,
                                selectedQuality = "best",
                                queuePosition = queueItems.size
                            )
                            downloadManager.addDownload(item)
                            urlInput.value = ""
                            if (soundEnabled.value) audioSynthesizer.playSuccess()
                            showSnackbar.value = "تمت الإضافة للطابور: ${videoInfo.title.take(30)}..."
                        }
                    }
                    is androidx.compose.runtime.Result.Failure -> {
                        // Even if extraction fails, add to queue with basic info
                        val item = DownloadItem(
                            url = url,
                            title = "Loading...",
                            selectedQuality = "best",
                            queuePosition = queueItems.size
                        )
                        downloadManager.addDownload(item)
                        urlInput.value = ""
                        if (soundEnabled.value) audioSynthesizer.playSuccess()
                        showSnackbar.value = "تمت الإضافة للطابور (جاري تحليل الرابط...)"
                    }
                }
            }
        }
    }

    // Start all downloads
    val startAllDownloads = {
        if (queueItems.any { it.isPending || it.isPaused }) {
            downloadManager.startAllDownloads()
            if (soundEnabled.value) audioSynthesizer.playClick()
            showSnackbar.value = "بدأ التحميل..."
        }
    }

    // Clear completed
    val clearCompleted = {
        CoroutineScope(Dispatchers.IO).launch {
            downloadManager.clearCompleted()
        }
        if (soundEnabled.value) audioSynthesizer.playClick()
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Top
    ) {
        // Neon animated background
        Box(modifier = Modifier.fillMaxSize()) {
            com.ibra.downloader.util.NeonCanvas(modifier = Modifier.fillMaxSize())
        }

        // Top App Bar
        TopAppBar(
            title = { Text("IBRA-DOWNLOADER PRO", fontWeight = FontWeight.Bold, color = NeonColors.Cyan) },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = NeonColors.Dark.copy(alpha = 0.9f),
                titleContentColor = NeonColors.Cyan
            ),
            actions = {
                // Sound toggle
                IconButton(onClick = {
                    soundEnabled.value = !soundEnabled.value
                    if (soundEnabled.value) audioSynthesizer.playClick()
                }) {
                    Icon(
                        imageVector = if (soundEnabled.value) Icons.Default.VolumeUp else Icons.Default.VolumeOff,
                        contentDescription = if (soundEnabled.value) "الصوت مفعل" else "الصوت مكتوم",
                        tint = if (soundEnabled.value) NeonColors.Green else NeonColors.Muted
                    )
                }
                // Settings
                IconButton(onClick = {
                    if (soundEnabled.value) audioSynthesizer.playClick()
                    onSettings()
                }) {
                    Icon(Icons.Default.Settings, contentDescription = "الإعدادات", tint = NeonColors.Cyan)
                }
            }
        )

        // URL Input Section
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            colors = androidx.compose.material3.CardDefaults.cardColors(
                containerColor = NeonColors.SurfaceCard.copy(alpha = 0.9f)
            ),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextField(
                        value = urlInput.value,
                        onValueChange = { urlInput.value = it },
                        label = { Text("أضف رابط الفيديو أو الصوت هنا…", color = NeonColors.Muted) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp),
                        colors = androidx.compose.material3.TextFieldDefaults.textFieldColors(
                            containerColor = NeonColors.Dark,
                            focusedContainerColor = NeonColors.Dark,
                            unfocusedContainerColor = NeonColors.Dark,
                            textColor = NeonColors.White,
                            labelColor = NeonColors.Muted,
                            focusedLabelColor = NeonColors.Cyan,
                            cursorColor = NeonColors.Cyan,
                            focusedIndicatorColor = NeonColors.Cyan,
                            unfocusedIndicatorColor = NeonColors.DividerNeon
                        ),
                        singleLine = true,
                        keyboardOptions = androidx.compose.ui.text.input.KeyboardOptions(
                            keyboardType = androidx.compose.ui.text.input.KeyboardType.Url
                        )
                    )

                    IconButton(onClick = pasteFromClipboard) {
                        Icon(Icons.Default.ContentPaste, contentDescription = "لصق سريع", tint = NeonColors.Pink)
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = addToQueue,
                        modifier = Modifier.weight(1f).height(48.dp),
                        colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                            containerColor = NeonColors.Cyan,
                            contentColor = Color.Black
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("إضافة للطابور", fontWeight = FontWeight.Bold)
                    }

                    Button(
                        onClick = startAllDownloads,
                        enabled = queueItems.any { it.isPending || it.isPaused },
                        modifier = Modifier.weight(1f).height(48.dp),
                        colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                            containerColor = NeonColors.Green,
                            contentColor = Color.Black,
                            disabledContainerColor = NeonColors.DividerNeon
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("تحميل الكل", fontWeight = FontWeight.Bold)
                    }

                    if (queueItems.any { it.isCompleted || it.isFailed }) {
                        Button(
                            onClick = clearCompleted,
                            modifier = Modifier.height(48.dp),
                            colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                                containerColor = NeonColors.Orange,
                                contentColor = Color.Black
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("مسح المكتملة", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Queue List
        Box(modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
        ) {
            if (queueItems.isEmpty()) {
                // Empty state
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Default.DownloadForOffline, contentDescription = "", tint = NeonColors.Muted, size = 80.dp)
                    androidx.compose.foundation.layout.Spacer(modifier = androidx.compose.foundation.layout.padding(16.dp))
                    Text("الطابور فارغ", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = NeonColors.White)
                    androidx.compose.foundation.layout.Spacer(modifier = androidx.compose.foundation.layout.padding(8.dp))
                    Text("أضف روابط لبدء التحميل", fontSize = 16.sp, color = NeonColors.Muted)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(queueItems) { item ->
                        DownloadItemCard(
                            item = item,
                            onPause = { downloadManager.pauseDownload(item) },
                            onResume = { downloadManager.resumeDownload(item) },
                            onCancel = { downloadManager.cancelDownload(item) },
                            onRetry = { downloadManager.retryDownload(item) },
                            onOpen = { openFile(context, item) },
                            onShare = { shareFile(context, item) },
                            soundEnabled = soundEnabled.value,
                            audioSynthesizer = audioSynthesizer
                        )
                    }
                }
            }
        }

        // Snackbar
        showSnackbar.value?.let { message ->
            androidx.compose.material3.SnackbarHost(Modifier.padding(16.dp)) { data ->
                androidx.compose.material3.Snackbar(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp),
                    action = { showSnackbar.value = null },
                    dismissAction = { showSnackbar.value = null },
                    visuals = { data.visuals },
                    colors = androidx.compose.material3.SnackbarDefaults.snackbarColors(
                        containerColor = NeonColors.SurfaceCard,
                        contentColor = NeonColors.White,
                        actionContentColor = NeonColors.Cyan
                    )
                ) {
                    Text(message, color = NeonColors.White)
                }
            }
        }
    }
}

@Composable
fun DownloadItemCard(
    item: DownloadItem,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onCancel: () -> Unit,
    onRetry: () -> Unit,
    onOpen: () -> Unit,
    onShare: () -> Unit,
    soundEnabled: Boolean,
    audioSynthesizer: AudioSynthesizer
) {
    val statusColor = when (item.status) {
        DownloadStatus.DOWNLOADING -> NeonColors.Cyan
        DownloadStatus.PAUSED -> NeonColors.Orange
        DownloadStatus.COMPLETED -> NeonColors.Green
        DownloadStatus.FAILED -> NeonColors.Red
        DownloadStatus.CANCELLED -> NeonColors.Muted
        else -> NeonColors.Blue
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = androidx.compose.material3.CardDefaults.cardColors(
            containerColor = NeonColors.SurfaceCard.copy(alpha = 0.95f)
        ),
        shape = RoundedCornerShape(16.dp),
        elevation = 4.dp
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Header: Thumbnail + Title + Status
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Thumbnail
                if (item.thumbnailUrl.isNotBlank()) {
                    androidx.compose.foundation.Image(
                        painter = androidx.compose.foundation.CoilImageRequest(
                            data = item.thumbnailUrl,
                            contentDescription = item.title
                        ),
                        contentDescription = item.title,
                        modifier = Modifier
                            .size(60.dp, 60.dp)
                            .clip(RoundedCornerShape(8.dp))
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(60.dp, 60.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(NeonColors.Dark)
                    ) {
                        Icon(Icons.Default.VideoLibrary, contentDescription = "", tint = NeonColors.Muted, modifier = Modifier.align(Alignment.Center))
                    }
                }

                androidx.compose.foundation.layout.Spacer(modifier = androidx.compose.foundation.layout.padding(12.dp))

                // Title and platform
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = item.title,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = NeonColors.White,
                        maxLines = 2,
                        overflow = androidx.compose.ui.text.TextOverflow.Ellipsis
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Platform badge
                        Text(
                            text = item.platform.uppercase(),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = NeonColors.Cyan
                        )

                        // Duration
                        if (item.duration > 0) {
                            Text(
                                text = FormatUtils.formatDuration(item.duration),
                                fontSize = 11.sp,
                                color = NeonColors.Muted
                            )
                        }
                    }
                }

                // Status badge
                Box(
                    modifier = Modifier
                        .padding(8.dp)
                        .background(statusColor.copy(alpha = 0.2f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = item.status.toString(),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = statusColor
                    )
                }
            }

            androidx.compose.foundation.layout.Spacer(modifier = androidx.compose.foundation.layout.padding(12.dp))

            // Progress bar
            if (item.isDownloading || item.isPaused || item.isCompleted) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    // Progress bar
                    androidx.compose.foundation.progress.ProgressBar(
                        progress = item.progress,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = statusColor,
                        trackColor = NeonColors.Dark
                    )

                    // Progress info
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${FormatUtils.formatBytes(item.downloadedBytes)} / ${FormatUtils.formatBytes(item.totalBytes)}",
                            fontSize = 12.sp,
                            color = NeonColors.Secondary
                        )
                        Text(
                            text = "${item.downloadSpeed} • ${item.eta}",
                            fontSize = 12.sp,
                            color = NeonColors.Muted
                        )
                    }
                }

                androidx.compose.foundation.layout.Spacer(modifier = androidx.compose.foundation.layout.padding(8.dp))
            }

            // Action buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                when (item.status) {
                    DownloadStatus.DOWNLOADING -> {
                        IconButton(
                            onClick = {
                                if (soundEnabled) audioSynthesizer.playClick()
                                onPause()
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Pause, contentDescription = "إيقاف", tint = NeonColors.Orange)
                        }

                        IconButton(
                            onClick = {
                                if (soundEnabled) audioSynthesizer.playClick()
                                onCancel()
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "إلغاء", tint = NeonColors.Red)
                        }
                    }
                    DownloadStatus.PAUSED -> {
                        IconButton(
                            onClick = {
                                if (soundEnabled) audioSynthesizer.playClick()
                                onResume()
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = "استئناف", tint = NeonColors.Green)
                        }

                        IconButton(
                            onClick = {
                                if (soundEnabled) audioSynthesizer.playClick()
                                onCancel()
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "إلغاء", tint = NeonColors.Red)
                        }
                    }
                    DownloadStatus.COMPLETED -> {
                        IconButton(
                            onClick = {
                                if (soundEnabled) audioSynthesizer.playClick()
                                onOpen()
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.OpenInNew, contentDescription = "فتح", tint = NeonColors.Cyan)
                        }

                        IconButton(
                            onClick = {
                                if (soundEnabled) audioSynthesizer.playClick()
                                onShare()
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Share, contentDescription = "مشاركة", tint = NeonColors.Pink)
                        }
                    }
                    DownloadStatus.FAILED -> {
                        IconButton(
                            onClick = {
                                if (soundEnabled) audioSynthesizer.playClick()
                                onRetry()
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = "إعادة محاولة", tint = NeonColors.Cyan)
                        }

                        IconButton(
                            onClick = {
                                if (soundEnabled) audioSynthesizer.playClick()
                                onCancel()
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = "حذف", tint = NeonColors.Red)
                        }
                    }
                    DownloadStatus.CANCELLED -> {
                        IconButton(
                            onClick = {
                                if (soundEnabled) audioSynthesizer.playClick()
                                onRetry()
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = "إعادة محاولة", tint = NeonColors.Cyan)
                        }
                    }
                    else -> { // PENDING
                        IconButton(
                            onClick = {
                                if (soundEnabled) audioSynthesizer.playClick()
                                onCancel()
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = "إزالة", tint = NeonColors.Muted)
                        }
                    }
                }

                // Error message if failed
                if (item.isFailed && item.errorMessage.isNotBlank()) {
                    Text(
                        text = item.errorMessage.take(50),
                        fontSize = 11.sp,
                        color = NeonColors.Red,
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .padding(8.dp)
                    )
                }
            }
        }
    }
}

// Helper functions
fun openFile(context: Context, item: DownloadItem) {
    if (item.filePath.isNotBlank()) {
        val file = File(item.filePath)
        if (file.exists()) {
            val uri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                androidx.core.content.FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    file
                )
            } else {
                Uri.fromFile(file)
            }
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, getMimeType(item.filePath))
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            try {
                context.startActivity(intent)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }
}

fun shareFile(context: Context, item: DownloadItem) {
    if (item.filePath.isNotBlank()) {
        val file = File(item.filePath)
        if (file.exists()) {
            val uri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                androidx.core.content.FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    file
                )
            } else {
                Uri.fromFile(file)
            }
            val intent = Intent(Intent.ACTION_SEND).apply {
                putExtra(Intent.EXTRA_STREAM, uri)
                type = getMimeType(item.filePath)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            try {
                context.startActivity(Intent.createChooser(intent, "مشاركة عبر"))
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }
}

private fun getMimeType(filePath: String): String {
    return when (filePath.lowercase().substringAfterLast(".", "")) {
        "mp4", "mkv", "webm", "mov" -> "video/*"
        "mp3", "m4a", "aac", "ogg", "flac" -> "audio/*"
        else -> "*/*"
    }
}

// Missing imports
import androidx.compose.foundation.Image
import androidx.compose.foundation.CoilImageRequest
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.DownloadForOffline
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.VolumeUp as VolumeUpIcon
import androidx.compose.material.icons.filled.VolumeOff as VolumeOffIcon
import android.content.Intent
import androidx.core.content.FileProvider
import android.net.Uri