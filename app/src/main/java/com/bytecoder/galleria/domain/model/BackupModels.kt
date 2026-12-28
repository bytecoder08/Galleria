package com.bytecoder.galleria.domain.model

import androidx.compose.runtime.Immutable

enum class BackupStatus {
    PENDING,
    QUEUED,
    UPLOADING,
    COMPLETED,
    FAILED,
    PAUSED,
    CANCELLED,
}

@Immutable
data class BackupAccount(
    val email: String = "",
    val displayName: String = "",
    val photoUrl: String? = null,
    val isConnected: Boolean = false,
    val needsReauth: Boolean = false,
)

@Immutable
data class BackupPreferences(
    val enabled: Boolean = false,
    val autoBackup: Boolean = false,
    val autoBackupConfigured: Boolean = false,
    val autoBackupScope: String = SCOPE_SELECTED_ALBUMS,
    val selectedAlbums: Set<String> = emptySet(),
    val backupPhotos: Boolean = true,
    val backupVideos: Boolean = true,
    val backupScreenshots: Boolean = true,
    val includeNewAlbums: Boolean = true,
    val wifiOnly: Boolean = true,
    val allowMobileData: Boolean = false,
    val chargingOnly: Boolean = false,
    val onboardingSeen: Boolean = false,
) {
    companion object {
        const val SCOPE_ALL_MEDIA = "ALL_MEDIA"
        const val SCOPE_SELECTED_ALBUMS = "SELECTED_ALBUMS"
    }
}

@Immutable
data class BackupRecord(
    val localMediaId: Long,
    val localUri: String,
    val driveFileId: String? = null,
    val fileName: String,
    val mimeType: String,
    val sizeBytes: Long,
    val albumName: String,
    val folderPath: String = "",
    val backupTimestampMillis: Long = 0L,
    val status: BackupStatus = BackupStatus.PENDING,
    val lastModifiedSeconds: Long = 0L,
    val uploadedBytes: Long = 0L,
    val uploadSessionUri: String? = null,
    val errorMessage: String? = null,
    val accountEmail: String = "",
    val isVideo: Boolean = false,
    val dateAddedSeconds: Long = 0L,
)

@Immutable
data class BackupProgress(
    val isRunning: Boolean = false,
    val isPaused: Boolean = false,
    val currentFileName: String? = null,
    val currentUploadedBytes: Long = 0L,
    val currentTotalBytes: Long = 0L,
    val completedCount: Int = 0,
    val failedCount: Int = 0,
    val pendingCount: Int = 0,
    val totalCount: Int = 0,
) {
    val currentPercent: Int
        get() = if (currentTotalBytes > 0L) {
            ((currentUploadedBytes.toDouble() / currentTotalBytes.toDouble()) * 100.0).toInt().coerceIn(0, 100)
        } else 0
}

@Immutable
data class BackupSummary(
    val photoCount: Int = 0,
    val videoCount: Int = 0,
    val pendingCount: Int = 0,
    val failedCount: Int = 0,
    val totalBackedUpBytes: Long = 0L,
    val lastBackupTimestampMillis: Long = 0L,
)
