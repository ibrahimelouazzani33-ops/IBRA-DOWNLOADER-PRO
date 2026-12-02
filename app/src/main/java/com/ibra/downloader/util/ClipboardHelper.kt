package com.ibra.downloader.util

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast

/**
 * Clipboard helper for smart paste functionality
 */
object ClipboardHelper {

    /**
     * Get text from clipboard
     */
    fun getText(context: Context): String? {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        return if (clipboard.hasPrimaryClip()) {
            clipboard.primaryClip?.getItemAt(0)?.text?.trim()
        } else null
    }

    /**
     * Check if clipboard contains a valid URL
     */
    fun hasValidUrl(context: Context): Boolean {
        val text = getText(context)
        return text != null && (text.startsWith("http://") || text.startsWith("https://"))
    }

    /**
     * Get URL from clipboard if valid
     */
    fun getUrl(context: Context): String? {
        val text = getText(context)
        return if (text != null && (text.startsWith("http://") || text.startsWith("https://"))) {
            text
        } else null
    }

    /**
     * Copy text to clipboard
     */
    fun copyToClipboard(context: Context, text: String, label: String = "Copied"): Boolean {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clip = ClipData.newPlainText(label, text)
        clipboard.primaryClip = clip
        return true
    }

    /**
     * Show toast message
     */
    fun showToast(context: Context, message: String, duration: Int = Toast.LENGTH_SHORT) {
        Toast.makeText(context, message, duration).show()
    }
}