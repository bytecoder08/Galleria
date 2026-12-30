package com.bytecoder.galleria.feature.cloudbackup


import com.bytecoder.galleria.core.ui.util.AppToast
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
        AppToast.show(context, "Connect Google Drive in Settings → Cloud Backup first.", Toast.LENGTH_LONG)
        return
    }
    if (!prefs.enabled) {
        AppToast.show(context, "Enable Cloud Backup in Settings → Cloud Backup first.", Toast.LENGTH_LONG)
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
            AppToast.show(
                context,
                "Queued $queued of ${items.size} ($breakdown$sizeLabel) for Google Drive backup",
                Toast.LENGTH_LONG,
            )
        } else {
            AppToast.show(context, "Selected item(s) are already backed up or excluded by settings", Toast.LENGTH_SHORT)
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
        AppToast.show(context, "Connect Google Drive in Settings → Cloud Backup first.", Toast.LENGTH_LONG)
        return
    }
    if (!prefs.enabled) {
        AppToast.show(context, "Enable Cloud Backup in Settings → Cloud Backup first.", Toast.LENGTH_LONG)
        return
    }
    scope.launch {
        val queued = appContainer.queueAlbumBackupUseCase(albumName)
        if (queued > 0) {
            CloudBackupWorker.enqueueImmediate(context, prefs)
            AppToast.show(context, "Queued $queued item(s) from $albumName for backup", Toast.LENGTH_SHORT)
        } else {
            AppToast.show(context, "All eligible items in $albumName are already backed up", Toast.LENGTH_SHORT)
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
        AppToast.show(context, "Connect Google Drive in Settings → Cloud Backup first.", Toast.LENGTH_LONG)
        return
    }
    if (!prefs.enabled) {
        AppToast.show(context, "Enable Cloud Backup in Settings → Cloud Backup first.", Toast.LENGTH_LONG)
        return
    }
    val displayName = folderPath.trim('/').substringAfterLast('/').ifBlank { folderPath }
    scope.launch {
        val queued = appContainer.queueFolderBackupUseCase(folderPath)
        if (queued > 0) {
            CloudBackupWorker.enqueueImmediate(context, prefs)
            AppToast.show(context, "Queued $queued item(s) from $displayName (including subfolders)", Toast.LENGTH_LONG)
        } else {
            AppToast.show(context, "All eligible items in $displayName are already backed up", Toast.LENGTH_SHORT)
        }
    }
}
