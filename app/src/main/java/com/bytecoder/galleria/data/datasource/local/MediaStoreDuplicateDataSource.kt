package com.bytecoder.galleria.data.datasource.local

import android.content.ContentResolver
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.security.MessageDigest

class MediaStoreDuplicateDataSource(private val contentResolver: ContentResolver) {
    fun observeDuplicates(): Flow<DuplicateSummaryRecord> = callbackFlow {
        val uri = MediaStore.Files.getContentUri("external")
        var refreshJob: Job? = null
        suspend fun emitLatest() = trySend(analyze())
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

    private suspend fun analyze(): DuplicateSummaryRecord = withContext(Dispatchers.IO) {
        val uri = MediaStore.Files.getContentUri("external")
        val projection = arrayOf(MediaStore.Files.FileColumns._ID, MediaStore.Files.FileColumns.SIZE)
        val selection = "${MediaStore.Files.FileColumns.MEDIA_TYPE} IN (?, ?)"
        val args = arrayOf(
            MediaStore.Files.FileColumns.MEDIA_TYPE_IMAGE.toString(),
            MediaStore.Files.FileColumns.MEDIA_TYPE_VIDEO.toString(),
        )
        val hashes = mutableMapOf<String, MutableList<Long>>()
        runCatching {
            contentResolver.query(uri, projection, selection, args, null)?.use { cursor ->
                val idColumn = cursor.getColumnIndex(MediaStore.Files.FileColumns._ID)
                if (idColumn >= 0) {
                    while (cursor.moveToNext()) {
                        val id = cursor.getLong(idColumn)
                        val itemUri = android.content.ContentUris.withAppendedId(uri, id)
                        runCatching {
                            contentResolver.openInputStream(itemUri)?.use { input ->
                                val digest = MessageDigest.getInstance("SHA-256")
                                val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                                var read: Int
                                while (input.read(buffer).also { read = it } >= 0) {
                                    if (read > 0) digest.update(buffer, 0, read)
                                }
                                val hash = digest.digest().joinToString("") { byte -> "%02x".format(byte) }
                                hashes.getOrPut(hash) { mutableListOf() }.add(id)
                            }
                        }
                    }
                }
            }
        }
        val duplicateGroups = hashes.values.filter { it.size > 1 }
        val duplicateFiles = duplicateGroups.sumOf { it.size }
        DuplicateSummaryRecord(
            duplicateFileCount = duplicateFiles,
            duplicateGroupCount = duplicateGroups.size,
            reclaimableBytes = 0L,
        )
    }
}
