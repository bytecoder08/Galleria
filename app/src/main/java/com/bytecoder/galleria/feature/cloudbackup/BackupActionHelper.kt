package com.bytecoder.galleria.feature.cloudbackup

import android.content.Context
import android.widget.Toast
import com.bytecoder.galleria.core.di.AppContainer
import com.bytecoder.galleria.data.worker.CloudBackupWorker
import com.bytecoder.galleria.domain.model.MediaItem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * Shared UI-boundary helper for triggering manual single, multi-selection,
 * album, or folder backups with consistent validation and user feedback.
 */
fun queueMediaBackupWithFeedback(
    context: Context,
    scope: CoroutineScope,
    appContainer: AppContainer,
    items: List<MediaItem>,
    fallbackAlbumName: String? = null,
) {
    if (items.isEmpty()) return
    val prefs = appContainer.backupPreferencesRepository.current()
    if (!appContainer.cloudAuthRepository.account.value.isConnected) {
        Toast.makeText(context, "Connect Google Drive in Settings → Cloud Backup first.", Toast.LENGTH_LONG).show()
        return
    }
    if (!prefs.enabled) {
        Toast.makeText(context, "Enable Cloud Backup in Settings → Cloud Backup first.", Toast.LENGTH_LONG).show()
        return
    }
    val photoCount = items.count { it.mimeType?.startsWith("video/") != true }
    val videoCount = items.size - photoCount
    val totalBytes = items.sumOf { it.sizeBytes }
    val breakdown = buildList {
        if (photoCount > 0) add("$photoCount photo${if (photoCount == 1) "" else "s"}")
        if (videoCount > 0) add("$videoCount video${if (videoCount == 1) "" else "s"}")
    }.joinToString(", ")

    scope.launch {
        val queued = appContainer.queueMediaBackupUseCase(items, fallbackAlbumName)
        if (queued > 0) {
            CloudBackupWorker.enqueueImmediate(context, prefs)
            val sizeLabel = if (totalBytes > 0L) " • ${formatBytes(totalBytes)}" else ""
            Toast.makeText(
                context,
                "Queued $queued of ${items.size} ($breakdown$sizeLabel) for Google Drive backup",
                Toast.LENGTH_LONG,
            ).show()
        } else {
            Toast.makeText(context, "Selected item(s) are already backed up or excluded by settings", Toast.LENGTH_SHORT).show()
        }
    }
}

fun queueAlbumBackupWithFeedback(
    context: Context,
    scope: CoroutineScope,
    appContainer: AppContainer,
    albumName: String,
) {
    val prefs = appContainer.backupPreferencesRepository.current()
    if (!appContainer.cloudAuthRepository.account.value.isConnected) {
        Toast.makeText(context, "Connect Google Drive in Settings → Cloud Backup first.", Toast.LENGTH_LONG).show()
        return
    }
    if (!prefs.enabled) {
        Toast.makeText(context, "Enable Cloud Backup in Settings → Cloud Backup first.", Toast.LENGTH_LONG).show()
        return
    }
    scope.launch {
        val queued = appContainer.queueAlbumBackupUseCase(albumName)
        if (queued > 0) {
            CloudBackupWorker.enqueueImmediate(context, prefs)
            Toast.makeText(context, "Queued $queued item(s) from $albumName for backup", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(context, "All eligible items in $albumName are already backed up", Toast.LENGTH_SHORT).show()
        }
    }
}

fun queueFolderBackupWithFeedback(
    context: Context,
    scope: CoroutineScope,
    appContainer: AppContainer,
    folderPath: String,
) {
    val prefs = appContainer.backupPreferencesRepository.current()
    if (!appContainer.cloudAuthRepository.account.value.isConnected) {
        Toast.makeText(context, "Connect Google Drive in Settings → Cloud Backup first.", Toast.LENGTH_LONG).show()
        return
    }
    if (!prefs.enabled) {
        Toast.makeText(context, "Enable Cloud Backup in Settings → Cloud Backup first.", Toast.LENGTH_LONG).show()
        return
    }
    val displayName = folderPath.trim('/').substringAfterLast('/').ifBlank { folderPath }
    scope.launch {
        val queued = appContainer.queueFolderBackupUseCase(folderPath)
        if (queued > 0) {
            CloudBackupWorker.enqueueImmediate(context, prefs)
            Toast.makeText(context, "Queued $queued item(s) from $displayName (including subfolders)", Toast.LENGTH_LONG).show()
        } else {
            Toast.makeText(context, "All eligible items in $displayName are already backed up", Toast.LENGTH_SHORT).show()
        }
    }
}
