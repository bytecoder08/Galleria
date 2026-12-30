package com.bytecoder.galleria.data.repository

import android.content.ContentResolver
import android.content.ContentValues
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import com.bytecoder.galleria.data.datasource.local.BackupDao
import com.bytecoder.galleria.data.datasource.local.BackupRecordEntity
import com.bytecoder.galleria.data.datasource.local.CloudFolderDao
import com.bytecoder.galleria.data.datasource.local.CloudFolderEntity
import com.bytecoder.galleria.data.datasource.remote.DriveApiException
import com.bytecoder.galleria.data.datasource.remote.GoogleDriveApiClient
import com.bytecoder.galleria.data.mapper.BackupRecordMapper
import com.bytecoder.galleria.domain.model.BackupProgress
import com.bytecoder.galleria.domain.model.BackupRecord
import com.bytecoder.galleria.domain.model.BackupStatus
import com.bytecoder.galleria.domain.model.BackupSummary
import com.bytecoder.galleria.domain.model.MediaItem
import com.bytecoder.galleria.domain.repository.BackupPreferencesRepository
import com.bytecoder.galleria.domain.repository.CloudAuthRepository
import com.bytecoder.galleria.domain.repository.CloudBackupRepository
import com.bytecoder.galleria.domain.repository.MediaCollectionRepository
import com.bytecoder.galleria.domain.repository.MediaRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.IOException
import java.io.InputStream
import java.util.concurrent.atomic.AtomicBoolean

class CloudBackupRepositoryImpl(
    private val contentResolver: ContentResolver,
    private val backupDao: BackupDao,
    private val cloudFolderDao: CloudFolderDao,
    private val driveApiClient: GoogleDriveApiClient,
    private val authRepository: CloudAuthRepository,
    private val preferencesRepository: BackupPreferencesRepository,
    private val mediaRepository: MediaRepository,
    private val mediaCollectionRepository: MediaCollectionRepository,
    private val mapper: BackupRecordMapper,
) : CloudBackupRepository {

    private val queueMutex = Mutex()
    private val restoreMutex = Mutex()
    private val pauseRequested = AtomicBoolean(false)
    private val cancelRestoreRequested = AtomicBoolean(false)

    private val _progress = MutableStateFlow(BackupProgress())
    override val progress: StateFlow<BackupProgress> = _progress.asStateFlow()

    override fun observeHistory(): Flow<List<BackupRecord>> =
        backupDao.observeAll().map { entities -> entities.map(mapper::toDomain) }

    override fun observeSummary(): Flow<BackupSummary> =
        backupDao.observeAll().map { entities ->
            var photos = 0
            var videos = 0
            var pending = 0
            var failed = 0
            var totalBytes = 0L
            var lastBackup = 0L
            for (entity in entities) {
                when (entity.status) {
                    BackupStatus.COMPLETED.name -> {
                        if (entity.isVideo) videos++ else photos++
                        totalBytes += entity.sizeBytes
                        if (entity.backupTimestampMillis > lastBackup) {
                            lastBackup = entity.backupTimestampMillis
                        }
                    }
                    BackupStatus.PENDING.name,
                    BackupStatus.QUEUED.name,
                    BackupStatus.UPLOADING.name,
                    BackupStatus.PAUSED.name -> pending++
                    BackupStatus.FAILED.name -> failed++
                }
            }
            BackupSummary(
                photoCount = photos,
                videoCount = videos,
                pendingCount = pending,
                failedCount = failed,
                totalBackedUpBytes = totalBytes,
                lastBackupTimestampMillis = lastBackup,
            )
        }

    override suspend fun isBackedUp(localMediaId: Long, lastModifiedSeconds: Long): Boolean =
        withContext(Dispatchers.IO) {
            val existing = backupDao.getByLocalMediaId(localMediaId) ?: return@withContext false
            existing.status == BackupStatus.COMPLETED.name &&
                !existing.driveFileId.isNullOrBlank() &&
                existing.lastModifiedSeconds == lastModifiedSeconds
        }

    override suspend fun queueMediaItems(items: List<MediaItem>, fallbackAlbumName: String?): Int =
        withContext(Dispatchers.IO) {
            if (items.isEmpty()) return@withContext 0
            val prefs = preferencesRepository.current()
            val accountEmail = authRepository.account.value.email
            val toUpsert = mutableListOf<BackupRecordEntity>()

            for (item in items) {
                val isVideo = item.mimeType?.startsWith("video/") == true
                val isScreenshot = item.displayName.contains("screenshot", ignoreCase = true) ||
                    item.collectionName?.contains("screenshot", ignoreCase = true) == true
                if (isVideo && !prefs.backupVideos) continue
                if (!isVideo && !isScreenshot && !prefs.backupPhotos) continue
                if (isScreenshot && !prefs.backupScreenshots) continue

                val existing = backupDao.getByLocalMediaId(item.id)
                // Duplicate detection: skip if already backed up and file has not been modified.
                if (existing != null &&
                    existing.status == BackupStatus.COMPLETED.name &&
                    !existing.driveFileId.isNullOrBlank() &&
                    existing.lastModifiedSeconds == item.dateModifiedSeconds
                ) {
                    continue
                }
                // Skip if already actively queued/uploading with same modified timestamp.
                if (existing != null &&
                    (existing.status == BackupStatus.QUEUED.name || existing.status == BackupStatus.UPLOADING.name) &&
                    existing.lastModifiedSeconds == item.dateModifiedSeconds
                ) {
                    continue
                }

                val album = item.collectionName?.trim().takeUnless { it.isNullOrBlank() }
                    ?: fallbackAlbumName?.trim().takeUnless { it.isNullOrBlank() }
                    ?: "Other Albums"
                val mimeType = item.mimeType?.takeIf { it.isNotBlank() }
                    ?: if (isVideo) "video/mp4" else "image/jpeg"
                val sizeBytes = if (item.sizeBytes > 0L) item.sizeBytes else queryFileSize(item.uri)
                val folderPath = queryRelativePath(item.uri)

                toUpsert += BackupRecordEntity(
                    localMediaId = item.id,
                    localUri = item.uri.toString(),
                    driveFileId = existing?.takeIf { it.lastModifiedSeconds == item.dateModifiedSeconds }?.driveFileId,
                    fileName = item.displayName,
                    mimeType = mimeType,
                    sizeBytes = sizeBytes,
                    albumName = album,
                    folderPath = folderPath,
                    backupTimestampMillis = 0L,
                    status = BackupStatus.QUEUED.name,
                    lastModifiedSeconds = item.dateModifiedSeconds,
                    uploadedBytes = if (existing?.lastModifiedSeconds == item.dateModifiedSeconds) existing.uploadedBytes else 0L,
                    uploadSessionUri = if (existing?.lastModifiedSeconds == item.dateModifiedSeconds) existing.uploadSessionUri else null,
                    errorMessage = null,
                    accountEmail = accountEmail,
                    isVideo = isVideo,
                    dateAddedSeconds = item.dateAddedSeconds,
                )
            }

            if (toUpsert.isNotEmpty()) {
                backupDao.upsertAll(toUpsert)
            }
            toUpsert.size
        }

    override suspend fun queueAlbum(albumName: String): Int = withContext(Dispatchers.IO) {
        val items = mediaRepository.observeMediaInCollection(albumName).first()
        queueMediaItems(items, fallbackAlbumName = albumName)
    }

    override suspend fun queueFolder(folderPath: String): Int = withContext(Dispatchers.IO) {
        val rootPath = folderPath.trim('/')
        val visited = mutableSetOf<String>()
        val pending = ArrayDeque<String>()
        pending.add(rootPath)
        var totalQueued = 0

        while (pending.isNotEmpty()) {
            val currentPath = pending.removeFirst()
            if (!visited.add(currentPath)) continue

            val directItems = mediaRepository.observeMediaInFolder(currentPath).first()
            val folderLabel = currentPath.ifBlank { "Other Albums" }
            if (directItems.isNotEmpty()) {
                totalQueued += queueMediaItems(directItems, fallbackAlbumName = folderLabel)
            }

            val subfolders = mediaCollectionRepository.observeFolders(currentPath.ifBlank { null }).first()
            for (sub in subfolders) {
                val childPath = sub.path.trim('/')
                if (childPath.isNotBlank() && childPath !in visited) {
                    pending.add(childPath)
                }
            }
        }
        totalQueued
    }

    override suspend fun discoverAndQueueNewMedia(): Int = withContext(Dispatchers.IO) {
        val prefs = preferencesRepository.current()
        val allMedia = mediaRepository.observeRecentMedia().first()
        val filtered = when (prefs.autoBackupScope) {
            com.bytecoder.galleria.domain.model.BackupPreferences.SCOPE_ALL_MEDIA -> allMedia
            else -> {
                if (prefs.selectedAlbums.isEmpty()) {
                    emptyList()
                } else {
                    val allowedLower = prefs.selectedAlbums.map { it.lowercase() }.toSet()
                    allMedia.filter { item ->
                        item.collectionName?.lowercase() in allowedLower
                    }
                }
            }
        }
        queueMediaItems(filtered)
    }

    override suspend fun pauseBackup() {
        pauseRequested.set(true)
        backupDao.pauseActiveItems()
        _progress.value = _progress.value.copy(isRunning = false, isPaused = true)
    }

    override suspend fun resumeBackup() {
        pauseRequested.set(false)
        backupDao.resumePausedItems()
        _progress.value = _progress.value.copy(isPaused = false)
    }

    override suspend fun retryFailed(): Int {
        pauseRequested.set(false)
        return backupDao.requeueFailedItems()
    }

    override suspend fun processQueue(): Boolean = queueMutex.withLock {
        val prefs = preferencesRepository.current()
        if (!prefs.enabled) {
            _progress.value = _progress.value.copy(isRunning = false)
            return@withLock true
        }
        if (pauseRequested.get()) {
            _progress.value = _progress.value.copy(isRunning = false, isPaused = true)
            return@withLock true
        }
        if (!authRepository.account.value.isConnected) {
            _progress.value = _progress.value.copy(isRunning = false)
            return@withLock false
        }

        backupDao.resetInterruptedUploads()
        val queue = backupDao.getPendingOrQueued()
        if (queue.isEmpty()) {
            _progress.value = BackupProgress()
            return@withLock true
        }

        val accessToken = authRepository.getValidAccessToken()
        if (accessToken.isNullOrBlank()) {
            authRepository.markNeedsReauth()
            _progress.value = _progress.value.copy(isRunning = false)
            return@withLock false
        }

        var completed = 0
        var failed = 0
        var shouldRetryWorker = false
        val total = queue.size

        _progress.value = BackupProgress(
            isRunning = true,
            isPaused = false,
            completedCount = 0,
            failedCount = 0,
            pendingCount = total,
            totalCount = total,
        )

        for (item in queue) {
            if (pauseRequested.get() || !preferencesRepository.current().enabled) {
                backupDao.pauseActiveItems()
                _progress.value = _progress.value.copy(isRunning = false, isPaused = pauseRequested.get())
                return@withLock true
            }

            _progress.value = _progress.value.copy(
                isRunning = true,
                currentFileName = item.fileName,
                currentUploadedBytes = item.uploadedBytes,
                currentTotalBytes = item.sizeBytes,
                completedCount = completed,
                failedCount = failed,
                pendingCount = (total - completed - failed).coerceAtLeast(0),
            )

            try {
                uploadSingleRecord(accessToken, item)
                completed++
            } catch (e: DriveApiException.Unauthorized) {
                authRepository.markNeedsReauth()
                backupDao.update(item.copy(status = BackupStatus.FAILED.name, errorMessage = e.message))
                failed++
                _progress.value = _progress.value.copy(
                    isRunning = false,
                    completedCount = completed,
                    failedCount = failed,
                    pendingCount = (total - completed - failed).coerceAtLeast(0),
                )
                return@withLock false
            } catch (e: DriveApiException.QuotaExceeded) {
                backupDao.update(item.copy(status = BackupStatus.FAILED.name, errorMessage = e.message))
                failed++
                // Stop queue immediately on storage full.
                _progress.value = _progress.value.copy(
                    isRunning = false,
                    completedCount = completed,
                    failedCount = failed,
                    pendingCount = (total - completed - failed).coerceAtLeast(0),
                )
                return@withLock false
            } catch (e: DriveApiException.RateLimited) {
                backupDao.update(item.copy(status = BackupStatus.QUEUED.name, errorMessage = e.message))
                shouldRetryWorker = true
                break
            } catch (e: IOException) {
                backupDao.update(item.copy(status = BackupStatus.FAILED.name, errorMessage = e.localizedMessage ?: "Network interrupted."))
                failed++
                shouldRetryWorker = true
            } catch (e: Exception) {
                backupDao.update(item.copy(status = BackupStatus.FAILED.name, errorMessage = e.localizedMessage ?: "Upload failed."))
                failed++
            }
        }

        _progress.value = BackupProgress(
            isRunning = false,
            isPaused = false,
            currentFileName = null,
            completedCount = completed,
            failedCount = failed,
            pendingCount = 0,
            totalCount = total,
        )
        !shouldRetryWorker
    }

    private suspend fun uploadSingleRecord(accessToken: String, record: BackupRecordEntity) {
        val uri = Uri.parse(record.localUri)
        val totalBytes = if (record.sizeBytes > 0L) record.sizeBytes else queryFileSize(uri)
        if (totalBytes <= 0L) {
            throw IllegalStateException("Local file is missing or empty.")
        }

        val albumFolderId = resolveAlbumFolderId(accessToken, record.albumName)
        var sessionUri = record.uploadSessionUri
        var uploadedBytes = 0L

        if (!sessionUri.isNullOrBlank()) {
            try {
                uploadedBytes = driveApiClient.queryUploadedBytes(sessionUri, totalBytes)
            } catch (_: DriveApiException.SessionExpired) {
                sessionUri = null
                uploadedBytes = 0L
            }
        }

        if (sessionUri.isNullOrBlank()) {
            sessionUri = driveApiClient.initiateResumableUpload(
                accessToken = accessToken,
                fileName = record.fileName,
                mimeType = record.mimeType,
                totalBytes = totalBytes,
                parentFolderId = albumFolderId,
            )
            uploadedBytes = 0L
        }

        var currentRecord = record.copy(
            status = BackupStatus.UPLOADING.name,
            sizeBytes = totalBytes,
            uploadedBytes = uploadedBytes,
            uploadSessionUri = sessionUri,
            errorMessage = null,
        )
        backupDao.update(currentRecord)

        val stream = contentResolver.openInputStream(uri)
            ?: throw IllegalStateException("Cannot read local file. It may have been deleted or permission was revoked.")

        stream.use { input ->
            skipFully(input, uploadedBytes)
            val buffer = ByteArray(GoogleDriveApiClient.UPLOAD_CHUNK_BYTES)
            var offset = uploadedBytes

            while (offset < totalBytes) {
                if (pauseRequested.get() || !preferencesRepository.current().enabled) {
                    backupDao.update(
                        currentRecord.copy(
                            status = BackupStatus.PAUSED.name,
                            uploadedBytes = offset,
                            uploadSessionUri = sessionUri,
                        ),
                    )
                    return
                }

                val remaining = (totalBytes - offset).coerceAtMost(buffer.size.toLong()).toInt()
                val bytesRead = readChunk(input, buffer, remaining)
                if (bytesRead <= 0) break

                val result = driveApiClient.uploadChunk(
                    sessionUri = sessionUri,
                    buffer = buffer,
                    bytesRead = bytesRead,
                    startOffset = offset,
                    totalBytes = totalBytes,
                )

                offset = result.uploadedBytes
                _progress.value = _progress.value.copy(
                    currentUploadedBytes = offset,
                    currentTotalBytes = totalBytes,
                )

                if (result.completed != null) {
                    backupDao.update(
                        currentRecord.copy(
                            driveFileId = result.completed.fileId,
                            status = BackupStatus.COMPLETED.name,
                            uploadedBytes = totalBytes,
                            uploadSessionUri = null,
                            backupTimestampMillis = System.currentTimeMillis(),
                            errorMessage = null,
                        ),
                    )
                    return
                } else {
                    currentRecord = currentRecord.copy(uploadedBytes = offset)
                    backupDao.update(currentRecord)
                }
            }
        }
    }

    private suspend fun resolveAlbumFolderId(accessToken: String, albumName: String): String {
        val rootKey = "root:${GoogleDriveApiClient.ROOT_BACKUP_FOLDER_NAME.lowercase()}"
        val rootId = cloudFolderDao.getByKey(rootKey)?.driveFolderId
            ?: driveApiClient.findOrCreateFolder(
                accessToken = accessToken,
                name = GoogleDriveApiClient.ROOT_BACKUP_FOLDER_NAME,
                parentId = null,
            ).also { id ->
                cloudFolderDao.upsert(
                    CloudFolderEntity(
                        folderKey = rootKey,
                        driveFolderId = id,
                        parentFolderKey = null,
                        displayName = GoogleDriveApiClient.ROOT_BACKUP_FOLDER_NAME,
                    ),
                )
            }

        val cleanAlbum = albumName.trim().ifBlank { "Other Albums" }
        val albumKey = "album:${cleanAlbum.lowercase()}"
        return cloudFolderDao.getByKey(albumKey)?.driveFolderId
            ?: driveApiClient.findOrCreateFolder(
                accessToken = accessToken,
                name = cleanAlbum,
                parentId = rootId,
            ).also { id ->
                cloudFolderDao.upsert(
                    CloudFolderEntity(
                        folderKey = albumKey,
                        driveFolderId = id,
                        parentFolderKey = rootKey,
                        displayName = cleanAlbum,
                    ),
                )
            }
    }

    override fun cancelRestore() {
        cancelRestoreRequested.set(true)
    }

    override suspend fun restoreRecord(
        record: BackupRecord,
        onProgress: (Long, Long) -> Unit,
    ): Result<com.bytecoder.galleria.domain.repository.RestoreItemOutcome> = withContext(Dispatchers.IO) {
        if (!restoreMutex.tryLock()) {
            return@withContext Result.failure(IllegalStateException("A restore operation is already in progress."))
        }
        try {
            cancelRestoreRequested.set(false)
            val result = restoreRecordInternal(record, notifyMediaStore = true, onProgress = onProgress)
            result
        } finally {
            restoreMutex.unlock()
        }
    }

    private suspend fun restoreRecordInternal(
        record: BackupRecord,
        notifyMediaStore: Boolean,
        onProgress: (Long, Long) -> Unit,
    ): Result<com.bytecoder.galleria.domain.repository.RestoreItemOutcome> {
        if (cancelRestoreRequested.get()) {
            return Result.failure(kotlinx.coroutines.CancellationException("Restore cancelled."))
        }
        val driveFileId = record.driveFileId
            ?: return Result.failure(IllegalStateException("This item does not have a Google Drive file ID."))

        val safeIsVideo = record.isVideo || record.mimeType.startsWith("video/", ignoreCase = true)
        val collectionUri = if (safeIsVideo) {
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        } else {
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        }
        val safeMime = when {
            safeIsVideo && record.mimeType.startsWith("video/", ignoreCase = true) -> record.mimeType
            !safeIsVideo && record.mimeType.startsWith("image/", ignoreCase = true) -> record.mimeType
            safeIsVideo -> "video/mp4"
            else -> "image/jpeg"
        }
        val safeFileName = record.fileName
            .replace(Regex("[\\\\/:*?\"<>|]"), "_")
            .trim()
            .ifBlank { if (safeIsVideo) "restored_video.mp4" else "restored_photo.jpg" }
        val safeAlbum = record.albumName
            .substringAfterLast('/')
            .substringAfterLast('\\')
            .replace(Regex("[\\\\/:*?\"<>|]"), "_")
            .trim()
            .ifBlank { "Restored" }
        val baseDir = if (safeIsVideo) Environment.DIRECTORY_MOVIES else Environment.DIRECTORY_PICTURES
        val fallbackRelativePath = "$baseDir/Galleria Restored/$safeAlbum"
        val originalFolderPath = record.folderPath.replace('\\', '/').trim('/').trim()
        val preferredRelativePath = originalFolderPath.ifBlank { fallbackRelativePath }

        // Duplicate prevention: skip only if a completed (IS_PENDING = 0) matching copy exists.
        if (isAlreadyRestoredLocally(collectionUri, preferredRelativePath, safeFileName, record)) {
            onProgress(record.sizeBytes, record.sizeBytes)
            return Result.success(com.bytecoder.galleria.domain.repository.RestoreItemOutcome.SKIPPED_ALREADY_EXISTS)
        }

        // Fast storage check before opening network download or MediaStore entry.
        val requiredSpace = record.sizeBytes + STORAGE_SAFETY_MARGIN_BYTES
        val availableSpace = getAvailableStorageBytes()
        if (availableSpace > 0L && record.sizeBytes > 0L && availableSpace < requiredSpace) {
            return Result.failure(IOException("Insufficient storage space to restore $safeFileName."))
        }

        val token = authRepository.getValidAccessToken()
            ?: return Result.failure(DriveApiException.Unauthorized())

        fun tryInsert(relPath: String): Pair<Uri, String>? {
            val normalizedRel = "${relPath.trimEnd('/')}/"
            val targetName = resolveRestoreFileName(collectionUri, normalizedRel, safeFileName)
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, targetName)
                put(MediaStore.MediaColumns.MIME_TYPE, safeMime)
                put(MediaStore.MediaColumns.RELATIVE_PATH, normalizedRel)
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
            val uri = runCatching { contentResolver.insert(collectionUri, values) }.getOrNull() ?: return null
            return uri to targetName
        }

        val inserted = tryInsert(preferredRelativePath)
            ?: if (preferredRelativePath != fallbackRelativePath) {
                tryInsert(fallbackRelativePath)
            } else {
                null
            }
            ?: return Result.failure(IOException("Could not create MediaStore entry for $safeFileName."))
        val targetUri = inserted.first

        return try {
            var writtenBytes = 0L
            contentResolver.openOutputStream(targetUri, "w")?.use { output ->
                driveApiClient.downloadFile(
                    accessToken = token,
                    driveFileId = driveFileId,
                    expectedBytes = record.sizeBytes,
                    outputStream = output,
                    isCancelled = { cancelRestoreRequested.get() },
                    onProgress = { done, total ->
                        writtenBytes = done
                        onProgress(done, total)
                    },
                )
            } ?: throw IOException("Could not open output stream for $safeFileName.")

            if (writtenBytes == 0L && record.sizeBytes > 0L) {
                throw IOException("Downloaded 0 bytes for $safeFileName.")
            }

            val completedValues = ContentValues().apply {
                put(MediaStore.MediaColumns.IS_PENDING, 0)
            }
            val updatedRows = contentResolver.update(targetUri, completedValues, null, null)
            if (updatedRows == 0) {
                throw IOException("Could not finalize restored file $safeFileName.")
            }

            if (notifyMediaStore) {
                notifyGalleryRefresh()
            }
            Result.success(com.bytecoder.galleria.domain.repository.RestoreItemOutcome.RESTORED)
        } catch (ce: kotlinx.coroutines.CancellationException) {
            runCatching { contentResolver.delete(targetUri, null, null) }
            throw ce
        } catch (e: DriveApiException.Unauthorized) {
            runCatching { contentResolver.delete(targetUri, null, null) }
            authRepository.markNeedsReauth()
            Result.failure(e)
        } catch (e: Exception) {
            runCatching { contentResolver.delete(targetUri, null, null) }
            Result.failure(e)
        }
    }

    private fun notifyGalleryRefresh() {
        runCatching {
            contentResolver.notifyChange(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, null)
            contentResolver.notifyChange(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, null)
            contentResolver.notifyChange(MediaStore.Files.getContentUri("external"), null)
        }
    }

    private fun getAvailableStorageBytes(): Long = runCatching {
        val stat = android.os.StatFs(Environment.getDataDirectory().path)
        stat.availableBlocksLong * stat.blockSizeLong
    }.getOrDefault(0L)

    private fun isAlreadyRestoredLocally(
        collectionUri: Uri,
        relativePath: String,
        safeFileName: String,
        record: BackupRecord,
    ): Boolean {
        // 1. Check Galleria Restored/<Album>/ by exact DISPLAY_NAME + SIZE, ignoring incomplete IS_PENDING=1 rows.
        val restoredCopyExists = runCatching {
            val projection = arrayOf(
                MediaStore.MediaColumns._ID,
                MediaStore.MediaColumns.SIZE,
                MediaStore.MediaColumns.IS_PENDING,
            )
            val selection = "${MediaStore.MediaColumns.DISPLAY_NAME} = ? AND ${MediaStore.MediaColumns.RELATIVE_PATH} = ? AND ${MediaStore.MediaColumns.IS_PENDING} = 0"
            val args = arrayOf(safeFileName, "${relativePath.trimEnd('/')}/")
            contentResolver.query(collectionUri, projection, selection, args, null)?.use { cursor ->
                while (cursor.moveToNext()) {
                    val size = cursor.getLong(1)
                    if (record.sizeBytes <= 0L && size > 0L) return@use true
                    if (record.sizeBytes > 0L && size == record.sizeBytes) return@use true
                }
                false
            } ?: false
        }.getOrDefault(false)
        if (restoredCopyExists) return true

        // 2. Check original local URI only if it still exists and matches non-zero file size.
        return runCatching {
            if (record.sizeBytes <= 0L) return@runCatching false
            val origUri = Uri.parse(record.localUri)
            contentResolver.query(
                origUri,
                arrayOf(MediaStore.MediaColumns.SIZE),
                null,
                null,
                null,
            )?.use { cursor ->
                cursor.moveToFirst() && cursor.getLong(0) == record.sizeBytes
            } ?: false
        }.getOrDefault(false)
    }

    override suspend fun restoreAlbum(
        albumName: String,
        onProgress: (Int, Int, String) -> Unit,
    ): Result<com.bytecoder.galleria.domain.repository.RestoreBatchResult> = withContext(Dispatchers.IO) {
        if (!restoreMutex.tryLock()) {
            return@withContext Result.failure(IllegalStateException("A restore operation is already in progress."))
        }
        try {
            cancelRestoreRequested.set(false)
            val items = backupDao.getCompletedByAlbum(albumName).map(mapper::toDomain)
            Result.success(restoreBatch(items, onProgress))
        } finally {
            restoreMutex.unlock()
        }
    }

    override suspend fun restoreAll(
        onProgress: (Int, Int, String) -> Unit,
    ): Result<com.bytecoder.galleria.domain.repository.RestoreBatchResult> = withContext(Dispatchers.IO) {
        if (!restoreMutex.tryLock()) {
            return@withContext Result.failure(IllegalStateException("A restore operation is already in progress."))
        }
        try {
            cancelRestoreRequested.set(false)
            val items = backupDao.getAllCompleted().map(mapper::toDomain)
            Result.success(restoreBatch(items, onProgress))
        } finally {
            restoreMutex.unlock()
        }
    }

    private suspend fun restoreBatch(
        items: List<BackupRecord>,
        onProgress: (Int, Int, String) -> Unit,
    ): com.bytecoder.galleria.domain.repository.RestoreBatchResult {
        var restored = 0
        var skipped = 0
        var failed = 0
        var firstError: String? = null
        try {
            items.forEachIndexed { index, record ->
                if (cancelRestoreRequested.get()) {
                    if (firstError == null) firstError = "Cancelled by user"
                    return@forEachIndexed
                }
                onProgress(index + 1, items.size, record.fileName)
                val result = try {
                    restoreRecordInternal(record, notifyMediaStore = false, onProgress = { _, _ -> })
                } catch (_: kotlinx.coroutines.CancellationException) {
                    if (firstError == null) firstError = "Cancelled"
                    return@forEachIndexed
                }
                result.onSuccess { outcome ->
                    when (outcome) {
                        com.bytecoder.galleria.domain.repository.RestoreItemOutcome.RESTORED -> restored++
                        com.bytecoder.galleria.domain.repository.RestoreItemOutcome.SKIPPED_ALREADY_EXISTS -> skipped++
                    }
                }.onFailure { error ->
                    failed++
                    if (firstError == null) {
                        firstError = "${record.fileName}: ${error.localizedMessage ?: "Restore failed"}"
                    }
                    // Fail fast on auth expiration or offline network so the app doesn't stall across 100 files.
                    if (error is DriveApiException.Unauthorized ||
                        error is java.net.UnknownHostException ||
                        error is java.net.ConnectException
                    ) {
                        cancelRestoreRequested.set(true)
                    }
                }
            }
        } finally {
            // Fire ONE single MediaStore notification for the whole batch — eliminates observer storm & freezing.
            if (restored > 0) {
                notifyGalleryRefresh()
            }
        }
        return com.bytecoder.galleria.domain.repository.RestoreBatchResult(
            restored = restored,
            skipped = skipped,
            failed = failed,
            firstError = firstError,
        )
    }

    private companion object {
        const val STORAGE_SAFETY_MARGIN_BYTES = 50L * 1024L * 1024L // 50 MB buffer
    }

    override suspend fun deleteCloudCopy(record: BackupRecord): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val driveFileId = record.driveFileId
                if (!driveFileId.isNullOrBlank()) {
                    val token = authRepository.getValidAccessToken()
                        ?: throw DriveApiException.Unauthorized()
                    driveApiClient.trashFile(token, driveFileId)
                }
                // Only remove cloud backup record; NEVER touch local original media.
                backupDao.deleteByLocalMediaId(record.localMediaId)
            }
        }

    override suspend fun deleteCloudAlbum(albumName: String): Result<Int> =
        withContext(Dispatchers.IO) {
            runCatching {
                val token = authRepository.getValidAccessToken()
                    ?: throw DriveApiException.Unauthorized()
                val items = backupDao.getCompletedByAlbum(albumName)
                var trashed = 0
                for (item in items) {
                    val fileId = item.driveFileId
                    if (!fileId.isNullOrBlank()) {
                        driveApiClient.trashFile(token, fileId)
                        trashed++
                    }
                }
                backupDao.deleteCompletedByAlbum(albumName)
                trashed
            }
        }

    override suspend fun removeRecordsFromList(localMediaIds: List<Long>): Int =
        withContext(Dispatchers.IO) {
            if (localMediaIds.isEmpty()) 0 else backupDao.deleteByLocalMediaIds(localMediaIds)
        }

    override suspend fun retrySelected(localMediaIds: List<Long>): Int =
        withContext(Dispatchers.IO) {
            if (localMediaIds.isEmpty()) return@withContext 0
            pauseRequested.set(false)
            backupDao.requeueByLocalMediaIds(localMediaIds)
        }

    override suspend fun clearPendingQueue(): Int = withContext(Dispatchers.IO) {
        pauseRequested.set(true)
        val removed = backupDao.clearPendingQueue()
        _progress.value = BackupProgress()
        pauseRequested.set(false)
        removed
    }

    private fun queryFileSize(uri: Uri): Long =
        runCatching {
            contentResolver.openAssetFileDescriptor(uri, "r")?.use { it.length } ?: 0L
        }.getOrDefault(0L)

    private fun queryRelativePath(uri: Uri): String =
        runCatching {
            contentResolver.query(
                uri,
                arrayOf(MediaStore.MediaColumns.RELATIVE_PATH),
                null,
                null,
                null,
            )?.use { cursor ->
                if (cursor.moveToFirst() && !cursor.isNull(0)) {
                    cursor.getString(0)?.replace('\\', '/')?.trim('/')?.trim().orEmpty()
                } else {
                    ""
                }
            }.orEmpty()
        }.getOrDefault("")

    private fun resolveRestoreFileName(
        collectionUri: Uri,
        normalizedRelativePath: String,
        originalName: String,
    ): String {
        fun exists(name: String): Boolean = runCatching {
            val selection = "${MediaStore.MediaColumns.DISPLAY_NAME} = ? AND ${MediaStore.MediaColumns.RELATIVE_PATH} = ?"
            val args = arrayOf(name, normalizedRelativePath)
            contentResolver.query(collectionUri, arrayOf(MediaStore.MediaColumns._ID), selection, args, null)?.use { cursor ->
                cursor.moveToFirst()
            } ?: false
        }.getOrDefault(false)

        if (!exists(originalName)) return originalName
        val dot = originalName.lastIndexOf('.')
        val base = if (dot > 0) originalName.substring(0, dot) else originalName
        val ext = if (dot > 0) originalName.substring(dot) else ""
        var index = 1
        while (index <= 9999) {
            val candidate = "${base}_$index$ext"
            if (!exists(candidate)) return candidate
            index++
        }
        return "${base}_${System.currentTimeMillis()}$ext"
    }

    private fun skipFully(input: InputStream, bytesToSkip: Long) {
        var remaining = bytesToSkip
        while (remaining > 0L) {
            val skipped = input.skip(remaining)
            if (skipped <= 0L) {
                if (input.read() == -1) break
                remaining--
            } else {
                remaining -= skipped
            }
        }
    }

    private fun readChunk(input: InputStream, buffer: ByteArray, maxBytes: Int): Int {
        var totalRead = 0
        while (totalRead < maxBytes) {
            val read = input.read(buffer, totalRead, maxBytes - totalRead)
            if (read == -1) break
            totalRead += read
        }
        return totalRead
    }
}
