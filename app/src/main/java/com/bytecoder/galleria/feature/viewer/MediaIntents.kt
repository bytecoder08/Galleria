package com.bytecoder.galleria.feature.viewer


import com.bytecoder.galleria.core.ui.util.AppToast
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.widget.Toast
import com.bytecoder.galleria.domain.model.MediaItem

/**
 * Opens the native Android Sharesheet with a ClipData preview thumbnail and URI read permission.
 */
fun shareMediaWithSystemSheet(context: Context, item: MediaItem) {
    runCatching {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = item.mimeType ?: "*/*"
            putExtra(Intent.EXTRA_STREAM, item.uri)
            clipData = ClipData.newRawUri(item.displayName, item.uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(shareIntent, "Share ${item.displayName}").apply {
            clipData = ClipData.newRawUri(item.displayName, item.uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(chooser)
    }.onFailure {
        AppToast.show(context, "Unable to open share menu", Toast.LENGTH_SHORT)
    }
}

/**
 * Opens the native Android Sharesheet for one or more media items with ClipData URI permissions.
 */
fun shareMultipleMediaWithSystemSheet(context: Context, items: List<MediaItem>) {
    if (items.isEmpty()) return
    if (items.size == 1) {
        shareMediaWithSystemSheet(context, items.first())
        return
    }
    runCatching {
        val allImages = items.all { it.mimeType?.startsWith("image/") == true }
        val allVideos = items.all { it.mimeType?.startsWith("video/") == true }
        val mimeType = when {
            allImages -> "image/*"
            allVideos -> "video/*"
            else -> "*/*"
        }
        val clip = ClipData.newRawUri(items.first().displayName, items.first().uri).apply {
            for (i in 1 until items.size) {
                addItem(ClipData.Item(items[i].uri))
            }
        }
        val shareIntent = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
            type = mimeType
            putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(items.map { it.uri }))
            clipData = clip
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(shareIntent, "Share ${items.size} items").apply {
            clipData = clip
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(chooser)
    }.onFailure {
        AppToast.show(context, "Unable to open share menu", Toast.LENGTH_SHORT)
    }
}

/**
 * Opens the system "Use as" chooser (wallpaper, contact photo, other apps).
 */
fun useMediaAsWithSystemChooser(context: Context, item: MediaItem) {
    runCatching {
        val attachIntent = Intent(Intent.ACTION_ATTACH_DATA).apply {
            setDataAndType(item.uri, item.mimeType ?: "image/*")
            putExtra("mimeType", item.mimeType ?: "image/*")
            clipData = ClipData.newRawUri(item.displayName, item.uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(attachIntent, "Use as").apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(chooser)
    }.onFailure {
        AppToast.show(context, "No compatible app found", Toast.LENGTH_SHORT)
    }
}
