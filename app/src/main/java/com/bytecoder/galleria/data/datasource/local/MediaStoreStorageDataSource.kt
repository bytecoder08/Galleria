package com.bytecoder.galleria.data.datasource.local

import android.content.ContentResolver
import android.database.ContentObserver
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.os.StatFs
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MediaStoreStorageDataSource(private val contentResolver: ContentResolver) {
    fun observeSummary(): Flow<StorageSummaryRecord> = callbackFlow {
        val uri = MediaStore.Files.getContentUri("external")
        var refreshJob: Job? = null
        suspend fun emitLatest() = trySend(querySummary())
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                refreshJob?.cancel()
                refreshJob = launch { delay(250); emitLatest() }
            }
        }
        runCatching { contentResolver.registerContentObserver(uri, true, observer) }
        emitLatest()
        awaitClose {
            refreshJob?.cancel()
            runCatching { contentResolver.unregisterContentObserver(observer) }
        }
    }

    private suspend fun querySummary(): StorageSummaryRecord = withContext(Dispatchers.IO) {
        val stat = StatFs(Environment.getDataDirectory().path)
        val totalBytes = stat.blockCountLong * stat.blockSizeLong
        val freeBytes = stat.availableBlocksLong * stat.blockSizeLong
        val uri = MediaStore.Files.getContentUri("external")
        val projection = arrayOf(
            MediaStore.Files.FileColumns.MEDIA_TYPE,
            MediaStore.Files.FileColumns.MIME_TYPE,
            MediaStore.Files.FileColumns.SIZE,
        )
        var photoBytes = 0L
        var gifBytes = 0L
        var videoBytes = 0L
        var documentBytes = 0L
        var otherBytes = 0L
        var photoCount = 0
        var gifCount = 0
        var videoCount = 0
        var largeFileCount = 0
        val selection = "${MediaStore.Files.FileColumns.SIZE} > 0"
        runCatching {
            contentResolver.query(uri, projection, selection, null, null)?.use { cursor ->
                val typeColumn = cursor.getColumnIndex(MediaStore.Files.FileColumns.MEDIA_TYPE)
                val mimeColumn = cursor.getColumnIndex(MediaStore.Files.FileColumns.MIME_TYPE)
                val sizeColumn = cursor.getColumnIndex(MediaStore.Files.FileColumns.SIZE)
                while (cursor.moveToNext()) {
                    val type = if (typeColumn >= 0) cursor.getInt(typeColumn) else 0
                    val size = if (sizeColumn >= 0 && !cursor.isNull(sizeColumn)) cursor.getLong(sizeColumn).coerceAtLeast(0L) else 0L
                    if (size >= 50L * 1024L * 1024L) largeFileCount++
                    if (type == MediaStore.Files.FileColumns.MEDIA_TYPE_IMAGE) {
                        val mime = if (mimeColumn >= 0 && !cursor.isNull(mimeColumn)) cursor.getString(mimeColumn).orEmpty().lowercase() else ""
                        if (mime == "image/gif") {
                            gifCount++
                            gifBytes += size
                        } else {
                            photoCount++
                            photoBytes += size
                        }
                    } else if (type == MediaStore.Files.FileColumns.MEDIA_TYPE_VIDEO) {
                        videoCount++
                        videoBytes += size
                    } else {
                        val mime = if (mimeColumn >= 0 && !cursor.isNull(mimeColumn)) cursor.getString(mimeColumn).orEmpty().lowercase() else ""
                        if (mime.startsWith("text/") || mime.startsWith("application/pdf") || mime.startsWith("application/msword") || mime.startsWith("application/vnd.") || mime.contains("document") || mime.contains("spreadsheet")) {
                            documentBytes += size
                        } else {
                            otherBytes += size
                        }
                    }
                }
            }
        }
        StorageSummaryRecord(totalBytes, freeBytes, photoBytes, gifBytes, videoBytes, documentBytes, otherBytes, photoCount, gifCount, videoCount, largeFileCount)
    }
}
