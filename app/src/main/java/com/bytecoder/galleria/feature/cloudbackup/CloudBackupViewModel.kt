package com.bytecoder.galleria.feature.cloudbackup

import android.content.Context
import android.content.Intent
import android.content.IntentSender
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.bytecoder.galleria.core.di.AppContainer
import com.bytecoder.galleria.data.worker.CloudBackupWorker
import com.bytecoder.galleria.domain.model.BackupAccount
import com.bytecoder.galleria.domain.model.BackupPreferences
import com.bytecoder.galleria.domain.model.BackupProgress
import com.bytecoder.galleria.domain.model.BackupRecord
import com.bytecoder.galleria.domain.model.BackupSummary
import com.bytecoder.galleria.domain.repository.AuthResult
import com.bytecoder.galleria.domain.repository.BackupPreferencesRepository
import com.bytecoder.galleria.domain.repository.CloudAuthRepository
import com.bytecoder.galleria.domain.model.MediaState
import com.bytecoder.galleria.domain.usecase.ClearBackupQueueUseCase
import com.bytecoder.galleria.domain.usecase.DeleteCloudAlbumUseCase
import com.bytecoder.galleria.domain.usecase.DeleteCloudBackupUseCase
import com.bytecoder.galleria.domain.usecase.ObserveBackupHistoryUseCase
import com.bytecoder.galleria.domain.usecase.ObserveBackupProgressUseCase
import com.bytecoder.galleria.domain.usecase.ObserveBackupSummaryUseCase
import com.bytecoder.galleria.domain.usecase.PauseBackupUseCase
import com.bytecoder.galleria.domain.usecase.RemoveBackupRecordsFromListUseCase
import com.bytecoder.galleria.domain.usecase.RestoreAllBackupsUseCase
import com.bytecoder.galleria.domain.usecase.RestoreBackupAlbumUseCase
import com.bytecoder.galleria.domain.usecase.RestoreBackupRecordUseCase
import com.bytecoder.galleria.domain.usecase.ResumeBackupUseCase
import com.bytecoder.galleria.domain.usecase.RetryFailedBackupsUseCase
import com.bytecoder.galleria.domain.usecase.RetrySelectedBackupsUseCase
import com.bytecoder.galleria.domain.usecase.RunCloudBackupUseCase
import com.bytecoder.galleria.domain.usecase.SetMediaStateUseCase
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class RestoreStatusState(
    val isRestoring: Boolean = false,
    val label: String = "",
    val completed: Int = 0,
    val total: Int = 0,
) {
    val progressFraction: Float
        get() = if (total > 0) {
            (completed.toFloat() / total.toFloat()).takeIf { it.isFinite() }?.coerceIn(0f, 1f) ?: 0f
        } else {
            0f
        }
}

class CloudBackupViewModel(
    private val appContext: Context,
    private val authRepository: CloudAuthRepository,
    private val preferencesRepository: BackupPreferencesRepository,
    observeHistory: ObserveBackupHistoryUseCase,
    observeSummary: ObserveBackupSummaryUseCase,
    observeProgress: ObserveBackupProgressUseCase,
    private val runCloudBackup: RunCloudBackupUseCase,
    private val pauseBackup: PauseBackupUseCase,
    private val resumeBackup: ResumeBackupUseCase,
    private val retryFailed: RetryFailedBackupsUseCase,
    private val restoreRecord: RestoreBackupRecordUseCase,
    private val restoreAlbum: RestoreBackupAlbumUseCase,
    private val restoreAll: RestoreAllBackupsUseCase,
    private val deleteCloudCopy: DeleteCloudBackupUseCase,
    private val deleteCloudAlbum: DeleteCloudAlbumUseCase,
    private val clearBackupQueue: ClearBackupQueueUseCase,
    private val removeRecordsFromList: RemoveBackupRecordsFromListUseCase,
    private val retrySelectedBackups: RetrySelectedBackupsUseCase,
    private val setMediaState: SetMediaStateUseCase,
    private val onCancelRestore: () -> Unit = {},
) : ViewModel() {

    val account: StateFlow<BackupAccount> = authRepository.account
    val preferences: StateFlow<BackupPreferences> = preferencesRepository.preferences
    val progress: StateFlow<BackupProgress> = observeProgress()

    val summary: StateFlow<BackupSummary> = observeSummary()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), BackupSummary())

    val history: StateFlow<List<BackupRecord>> = observeHistory()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _restoreState = MutableStateFlow(RestoreStatusState())
    val restoreState: StateFlow<RestoreStatusState> = _restoreState.asStateFlow()

    private val _authResolution = MutableSharedFlow<IntentSender>(extraBufferCapacity = 1)
    val authResolution: SharedFlow<IntentSender> = _authResolution.asSharedFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    fun connectGoogleDrive() {
        viewModelScope.launch {
            when (val result = authRepository.requestAuthorization()) {
                is AuthResult.Authorized -> {
                    _messages.tryEmit(
                        if (result.email.isNotBlank()) "Connected to ${result.email}"
                        else "Connected to Google Drive",
                    )
                }
                is AuthResult.ResolutionRequired -> {
                    _authResolution.tryEmit(result.intentSender)
                }
                is AuthResult.Failed -> {
                    _messages.tryEmit(result.message)
                }
            }
        }
    }

    fun onAuthorizationResult(data: Intent?) {
        viewModelScope.launch {
            when (val result = authRepository.onAuthorizationResult(data)) {
                is AuthResult.Authorized -> {
                    _messages.tryEmit(
                        if (result.email.isNotBlank()) "Connected to ${result.email}"
                        else "Connected to Google Drive",
                    )
                }
                is AuthResult.ResolutionRequired -> _authResolution.tryEmit(result.intentSender)
                is AuthResult.Failed -> _messages.tryEmit(result.message)
            }
        }
    }

    fun disconnectGoogleDrive() {
        viewModelScope.launch {
            pauseBackup()
            authRepository.disconnect()
            preferencesRepository.update { it.copy(autoBackup = false) }
            CloudBackupWorker.syncPeriodicSchedule(appContext, preferencesRepository.current())
            _messages.tryEmit("Disconnected from Google Drive. Existing cloud backups were kept.")
        }
    }

    fun updatePreferences(transform: (BackupPreferences) -> BackupPreferences) {
        preferencesRepository.update(transform)
        val updated = preferencesRepository.current()
        CloudBackupWorker.syncPeriodicSchedule(appContext, updated)
        if (!updated.enabled) {
            viewModelScope.launch { pauseBackup() }
        }
    }

    fun backUpNow() {
        val prefs = preferencesRepository.current()
        if (!prefs.enabled) {
            _messages.tryEmit("Turn on Cloud Backup first.")
            return
        }
        if (!account.value.isConnected) {
            _messages.tryEmit("Connect your Google Drive account first.")
            return
        }
        val discoverNew = prefs.autoBackup
        if (!discoverNew && summary.value.pendingCount == 0 && summary.value.failedCount == 0) {
            _messages.tryEmit("No items queued yet. Select photos, videos, albums, or folders to back up — or turn on Automatic backup.")
            return
        }
        viewModelScope.launch {
            resumeBackup()
            val ok = runCloudBackup(discoverNew = discoverNew)
            if (!ok) {
                _messages.tryEmit("Backup paused or encountered errors. Check status for details.")
            }
        }
    }

    fun clearPendingQueue() {
        viewModelScope.launch {
            val removed = clearBackupQueue()
            _messages.tryEmit(
                if (removed > 0) "Cleared $removed pending item(s) from the backup queue."
                else "No pending items in the queue.",
            )
        }
    }

    fun pause() {
        viewModelScope.launch {
            pauseBackup()
            _messages.tryEmit("Backup paused.")
        }
    }

    fun resume() {
        viewModelScope.launch {
            resumeBackup()
            if (preferencesRepository.current().enabled) {
                CloudBackupWorker.enqueueImmediate(appContext, preferencesRepository.current())
                runCloudBackup(discoverNew = false)
            }
        }
    }

    fun retryAllFailed() {
        viewModelScope.launch {
            val count = retryFailed()
            if (count == 0) {
                _messages.tryEmit("No failed uploads to retry.")
            } else {
                _messages.tryEmit("Retrying $count failed upload(s).")
                if (preferencesRepository.current().enabled) {
                    runCloudBackup(discoverNew = false)
                }
            }
        }
    }

    fun restoreSingle(record: BackupRecord) {
        if (_restoreState.value.isRestoring) {
            _messages.tryEmit("A restore is already in progress.")
            return
        }
        viewModelScope.launch {
            try {
                _restoreState.value = RestoreStatusState(isRestoring = true, label = record.fileName, completed = 0, total = 1)
                val result = restoreRecord(record)
                result.onSuccess { outcome ->
                    val msg = when (outcome) {
                        com.bytecoder.galleria.domain.repository.RestoreItemOutcome.RESTORED -> {
                            val dest = record.folderPath.trim('/').ifBlank { "Galleria Restored/${record.albumName}" }
                            "Restored ${record.fileName} to $dest"
                        }
                        com.bytecoder.galleria.domain.repository.RestoreItemOutcome.SKIPPED_ALREADY_EXISTS ->
                            "${record.fileName} is already on your device (skipped duplicate)."
                    }
                    _messages.tryEmit(msg)
                }.onFailure { e ->
                    _messages.tryEmit(e.localizedMessage ?: "Failed to restore ${record.fileName}")
                }
            } catch (ce: kotlinx.coroutines.CancellationException) {
                _messages.tryEmit("Restore cancelled.")
                throw ce
            } catch (t: Throwable) {
                _messages.tryEmit(t.localizedMessage ?: "Restore error occurred")
            } finally {
                _restoreState.value = RestoreStatusState()
            }
        }
    }

    fun restoreCloudAlbum(albumName: String) {
        if (_restoreState.value.isRestoring) {
            _messages.tryEmit("A restore is already in progress.")
            return
        }
        viewModelScope.launch {
            try {
                _restoreState.value = RestoreStatusState(isRestoring = true, label = albumName)
                var lastEmitMs = 0L
                val result = restoreAlbum(albumName) { done, total, name ->
                    val now = System.currentTimeMillis()
                    if (now - lastEmitMs >= 150L || done == total) {
                        lastEmitMs = now
                        _restoreState.value = RestoreStatusState(isRestoring = true, label = name, completed = done, total = total)
                    }
                }
                result.onSuccess { batch ->
                    _messages.tryEmit(formatRestoreBatchMessage(batch, "from $albumName"))
                }.onFailure { e ->
                    _messages.tryEmit(e.localizedMessage ?: "Failed to restore album $albumName")
                }
            } catch (ce: kotlinx.coroutines.CancellationException) {
                _messages.tryEmit("Restore cancelled.")
                throw ce
            } catch (t: Throwable) {
                _messages.tryEmit(t.localizedMessage ?: "Restore error occurred")
            } finally {
                _restoreState.value = RestoreStatusState()
            }
        }
    }

    fun restoreAllCloudBackups() {
        if (_restoreState.value.isRestoring) {
            _messages.tryEmit("A restore is already in progress.")
            return
        }
        viewModelScope.launch {
            try {
                _restoreState.value = RestoreStatusState(isRestoring = true, label = "Preparing restore...")
                var lastEmitMs = 0L
                val result = restoreAll { done, total, name ->
                    val now = System.currentTimeMillis()
                    if (now - lastEmitMs >= 150L || done == total) {
                        lastEmitMs = now
                        _restoreState.value = RestoreStatusState(isRestoring = true, label = name, completed = done, total = total)
                    }
                }
                result.onSuccess { batch ->
                    _messages.tryEmit(formatRestoreBatchMessage(batch, "to original folders"))
                }.onFailure { e ->
                    _messages.tryEmit(e.localizedMessage ?: "Restore failed")
                }
            } catch (ce: kotlinx.coroutines.CancellationException) {
                _messages.tryEmit("Restore cancelled.")
                throw ce
            } catch (t: Throwable) {
                _messages.tryEmit(t.localizedMessage ?: "Restore error occurred")
            } finally {
                _restoreState.value = RestoreStatusState()
            }
        }
    }

    fun cancelActiveRestore() {
        onCancelRestore()
        _messages.tryEmit("Cancelling restore…")
    }

    private fun formatRestoreBatchMessage(
        batch: com.bytecoder.galleria.domain.repository.RestoreBatchResult,
        suffix: String,
    ): String = buildString {
        if (batch.restored == 0 && batch.failed == 0 && batch.skipped > 0) {
            append("All ${batch.skipped} item(s) are already on your device.")
            return@buildString
        }
        append("Restored ${batch.restored} item(s) $suffix")
        if (batch.skipped > 0) append(" · ${batch.skipped} skipped")
        if (batch.failed > 0) {
            append(" · ${batch.failed} failed")
            batch.firstError?.let { append(" ($it)") }
        }
    }

    fun deleteCloudFile(record: BackupRecord) {
        viewModelScope.launch {
            val result = deleteCloudCopy(record)
            result.onSuccess {
                _messages.tryEmit("Moved ${record.fileName} to Google Drive Trash. Local copy kept.")
            }.onFailure { e ->
                _messages.tryEmit(e.localizedMessage ?: "Failed to move file to Google Drive Trash")
            }
        }
    }

    fun deleteAlbumFromCloud(albumName: String) {
        viewModelScope.launch {
            val result = deleteCloudAlbum(albumName)
            result.onSuccess { count ->
                _messages.tryEmit("Moved $count file(s) from $albumName to Google Drive Trash.")
            }.onFailure { e ->
                _messages.tryEmit(e.localizedMessage ?: "Failed to move cloud album to Trash")
            }
        }
    }

    fun removeSelectedFromList(records: List<BackupRecord>) {
        if (records.isEmpty()) return
        viewModelScope.launch {
            val removed = removeRecordsFromList(records.map { it.localMediaId })
            _messages.tryEmit("Removed $removed item(s) from backup history. Local and Drive files were kept.")
        }
    }

    fun moveSelectedToCloudTrash(records: List<BackupRecord>) {
        val cloudItems = records.filter { !it.driveFileId.isNullOrBlank() }
        if (cloudItems.isEmpty()) {
            _messages.tryEmit("None of the selected items are uploaded to Google Drive.")
            return
        }
        viewModelScope.launch {
            var trashed = 0
            var failed = 0
            for (record in cloudItems) {
                val res = deleteCloudCopy(record)
                if (res.isSuccess) trashed++ else failed++
            }
            val msg = if (failed == 0) {
                "Moved $trashed item(s) to Google Drive Trash. Local copies kept."
            } else {
                "Moved $trashed to Google Drive Trash ($failed failed)."
            }
            _messages.tryEmit(msg)
        }
    }

    fun moveSelectedToLocalRecycleBin(records: List<BackupRecord>) {
        if (records.isEmpty()) return
        viewModelScope.launch {
            records.forEach { record ->
                setMediaState(record.localMediaId, MediaState.RECYCLE_BIN, true)
            }
            _messages.tryEmit("Moved ${records.size} item(s) to Galleria Recycle Bin. Cloud backups kept.")
        }
    }

    fun restoreSelected(records: List<BackupRecord>) {
        if (_restoreState.value.isRestoring) {
            _messages.tryEmit("A restore is already in progress.")
            return
        }
        val cloudItems = records.filter { !it.driveFileId.isNullOrBlank() }
        if (cloudItems.isEmpty()) {
            _messages.tryEmit("None of the selected items have a completed Google Drive backup.")
            return
        }
        viewModelScope.launch {
            try {
                var restored = 0
                var skipped = 0
                var failed = 0
                var firstError: String? = null
                _restoreState.value = RestoreStatusState(isRestoring = true, label = "Restoring...", completed = 0, total = cloudItems.size)
                cloudItems.forEachIndexed { index, record ->
                    _restoreState.value = RestoreStatusState(isRestoring = true, label = record.fileName, completed = index + 1, total = cloudItems.size)
                    val res = restoreRecord(record)
                    res.onSuccess { outcome ->
                        when (outcome) {
                            com.bytecoder.galleria.domain.repository.RestoreItemOutcome.RESTORED -> restored++
                            com.bytecoder.galleria.domain.repository.RestoreItemOutcome.SKIPPED_ALREADY_EXISTS -> skipped++
                        }
                    }.onFailure { e ->
                        failed++
                        if (firstError == null) firstError = "${record.fileName}: ${e.localizedMessage ?: "Failed"}"
                    }
                }
                _messages.tryEmit(
                    formatRestoreBatchMessage(
                        com.bytecoder.galleria.domain.repository.RestoreBatchResult(restored, skipped, failed, firstError),
                        "to original folders",
                    ),
                )
            } catch (ce: kotlinx.coroutines.CancellationException) {
                _messages.tryEmit("Restore cancelled.")
                throw ce
            } catch (t: Throwable) {
                _messages.tryEmit(t.localizedMessage ?: "Restore error occurred")
            } finally {
                _restoreState.value = RestoreStatusState()
            }
        }
    }

    fun retrySelected(records: List<BackupRecord>) {
        if (records.isEmpty()) return
        viewModelScope.launch {
            val count = retrySelectedBackups(records.map { it.localMediaId })
            if (count == 0) {
                _messages.tryEmit("No failed, paused, or cancelled items in selection.")
            } else {
                _messages.tryEmit("Retrying $count selected item(s).")
                if (preferencesRepository.current().enabled) {
                    runCloudBackup(discoverNew = false)
                }
            }
        }
    }
}

class CloudBackupViewModelFactory(
    private val appContainer: AppContainer,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T =
        CloudBackupViewModel(
            appContext = appContainer.appContext,
            authRepository = appContainer.cloudAuthRepository,
            preferencesRepository = appContainer.backupPreferencesRepository,
            observeHistory = appContainer.observeBackupHistoryUseCase,
            observeSummary = appContainer.observeBackupSummaryUseCase,
            observeProgress = appContainer.observeBackupProgressUseCase,
            runCloudBackup = appContainer.runCloudBackupUseCase,
            pauseBackup = appContainer.pauseBackupUseCase,
            resumeBackup = appContainer.resumeBackupUseCase,
            retryFailed = appContainer.retryFailedBackupsUseCase,
            restoreRecord = appContainer.restoreBackupRecordUseCase,
            restoreAlbum = appContainer.restoreBackupAlbumUseCase,
            restoreAll = appContainer.restoreAllBackupsUseCase,
            deleteCloudCopy = appContainer.deleteCloudBackupUseCase,
            deleteCloudAlbum = appContainer.deleteCloudAlbumUseCase,
            clearBackupQueue = appContainer.clearBackupQueueUseCase,
            removeRecordsFromList = appContainer.removeBackupRecordsFromListUseCase,
            retrySelectedBackups = appContainer.retrySelectedBackupsUseCase,
            setMediaState = appContainer.setMediaStateUseCase,
            onCancelRestore = { appContainer.cloudBackupRepository.cancelRestore() },
        ) as T
}
