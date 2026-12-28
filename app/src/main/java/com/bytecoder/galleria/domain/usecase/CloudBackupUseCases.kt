package com.bytecoder.galleria.domain.usecase

import com.bytecoder.galleria.domain.model.BackupProgress
import com.bytecoder.galleria.domain.model.BackupRecord
import com.bytecoder.galleria.domain.model.BackupSummary
import com.bytecoder.galleria.domain.model.MediaItem
import com.bytecoder.galleria.domain.repository.CloudBackupRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

class ObserveBackupHistoryUseCase(private val repository: CloudBackupRepository) {
    operator fun invoke(): Flow<List<BackupRecord>> = repository.observeHistory()
}

class ObserveBackupSummaryUseCase(private val repository: CloudBackupRepository) {
    operator fun invoke(): Flow<BackupSummary> = repository.observeSummary()
}

class ObserveBackupProgressUseCase(private val repository: CloudBackupRepository) {
    operator fun invoke(): StateFlow<BackupProgress> = repository.progress
}

class QueueMediaBackupUseCase(private val repository: CloudBackupRepository) {
    suspend operator fun invoke(items: List<MediaItem>, fallbackAlbumName: String? = null): Int =
        repository.queueMediaItems(items, fallbackAlbumName)
}

class QueueAlbumBackupUseCase(private val repository: CloudBackupRepository) {
    suspend operator fun invoke(albumName: String): Int = repository.queueAlbum(albumName)
}

class QueueFolderBackupUseCase(private val repository: CloudBackupRepository) {
    suspend operator fun invoke(folderPath: String): Int = repository.queueFolder(folderPath)
}

class RunCloudBackupUseCase(private val repository: CloudBackupRepository) {
    suspend operator fun invoke(discoverNew: Boolean = false): Boolean {
        if (discoverNew) {
            repository.discoverAndQueueNewMedia()
        }
        return repository.processQueue()
    }
}

class PauseBackupUseCase(private val repository: CloudBackupRepository) {
    suspend operator fun invoke() = repository.pauseBackup()
}

class ResumeBackupUseCase(private val repository: CloudBackupRepository) {
    suspend operator fun invoke() = repository.resumeBackup()
}

class RetryFailedBackupsUseCase(private val repository: CloudBackupRepository) {
    suspend operator fun invoke(): Int = repository.retryFailed()
}

class RestoreBackupRecordUseCase(private val repository: CloudBackupRepository) {
    suspend operator fun invoke(
        record: BackupRecord,
        onProgress: (Long, Long) -> Unit = { _, _ -> },
    ): Result<com.bytecoder.galleria.domain.repository.RestoreItemOutcome> =
        repository.restoreRecord(record, onProgress)
}

class RestoreBackupAlbumUseCase(private val repository: CloudBackupRepository) {
    suspend operator fun invoke(
        albumName: String,
        onProgress: (Int, Int, String) -> Unit = { _, _, _ -> },
    ): Result<com.bytecoder.galleria.domain.repository.RestoreBatchResult> =
        repository.restoreAlbum(albumName, onProgress)
}

class RestoreAllBackupsUseCase(private val repository: CloudBackupRepository) {
    suspend operator fun invoke(
        onProgress: (Int, Int, String) -> Unit = { _, _, _ -> },
    ): Result<com.bytecoder.galleria.domain.repository.RestoreBatchResult> =
        repository.restoreAll(onProgress)
}

class DeleteCloudBackupUseCase(private val repository: CloudBackupRepository) {
    suspend operator fun invoke(record: BackupRecord): Result<Unit> =
        repository.deleteCloudCopy(record)
}

class DeleteCloudAlbumUseCase(private val repository: CloudBackupRepository) {
    suspend operator fun invoke(albumName: String): Result<Int> =
        repository.deleteCloudAlbum(albumName)
}

class ClearBackupQueueUseCase(private val repository: CloudBackupRepository) {
    suspend operator fun invoke(): Int = repository.clearPendingQueue()
}

class RemoveBackupRecordsFromListUseCase(private val repository: CloudBackupRepository) {
    suspend operator fun invoke(localMediaIds: List<Long>): Int =
        repository.removeRecordsFromList(localMediaIds)
}

class RetrySelectedBackupsUseCase(private val repository: CloudBackupRepository) {
    suspend operator fun invoke(localMediaIds: List<Long>): Int =
        repository.retrySelected(localMediaIds)
}
