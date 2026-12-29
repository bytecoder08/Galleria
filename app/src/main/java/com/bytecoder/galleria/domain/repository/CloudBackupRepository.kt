package com.bytecoder.galleria.domain.repository

import com.bytecoder.galleria.domain.model.BackupProgress
import com.bytecoder.galleria.domain.model.BackupRecord
import com.bytecoder.galleria.domain.model.BackupSummary
import com.bytecoder.galleria.domain.model.MediaItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

enum class RestoreItemOutcome {
    RESTORED,
    SKIPPED_ALREADY_EXISTS,
}

data class RestoreBatchResult(
    val restored: Int = 0,
    val skipped: Int = 0,
    val failed: Int = 0,
    val firstError: String? = null,
)

interface CloudBackupRepository {
    val progress: StateFlow<BackupProgress>
    fun observeHistory(): Flow<List<BackupRecord>>
    fun observeSummary(): Flow<BackupSummary>
    suspend fun queueMediaItems(items: List<MediaItem>, fallbackAlbumName: String? = null): Int
    suspend fun queueAlbum(albumName: String): Int
    suspend fun queueFolder(folderPath: String): Int
    suspend fun discoverAndQueueNewMedia(): Int
    suspend fun processQueue(): Boolean
    suspend fun pauseBackup()
    suspend fun resumeBackup()
    suspend fun retryFailed(): Int
    suspend fun restoreRecord(
        record: BackupRecord,
        onProgress: (Long, Long) -> Unit = { _, _ -> },
    ): Result<RestoreItemOutcome>
    suspend fun restoreAlbum(
        albumName: String,
        onProgress: (Int, Int, String) -> Unit = { _, _, _ -> },
    ): Result<RestoreBatchResult>
    suspend fun restoreAll(
        onProgress: (Int, Int, String) -> Unit = { _, _, _ -> },
    ): Result<RestoreBatchResult>
    fun cancelRestore()
    suspend fun deleteCloudCopy(record: BackupRecord): Result<Unit>
    suspend fun deleteCloudAlbum(albumName: String): Result<Int>
    suspend fun removeRecordsFromList(localMediaIds: List<Long>): Int
    suspend fun retrySelected(localMediaIds: List<Long>): Int
    suspend fun clearPendingQueue(): Int
    suspend fun isBackedUp(localMediaId: Long, lastModifiedSeconds: Long): Boolean
}
