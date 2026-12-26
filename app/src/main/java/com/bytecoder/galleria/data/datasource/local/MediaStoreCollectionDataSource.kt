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

class MediaStoreCollectionDataSource(private val contentResolver: ContentResolver) {
    fun observeAlbums(): Flow<List<MediaCollectionRecord>> = observe(::queryAlbums)

    fun observeFolders(parentPath: String? = null): Flow<List<MediaCollectionRecord>> = observe { queryFolders(parentPath) }

    private fun observe(query: suspend () -> List<MediaCollectionRecord>): Flow<List<MediaCollectionRecord>> = callbackFlow {
        val uri = MediaStore.Files.getContentUri("external")
        var refreshJob: Job? = null
        suspend fun emitLatest() = trySend(query())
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

    private suspend fun queryAlbums(): List<MediaCollectionRecord> = queryGroupedBy(
        groupColumn = MediaStore.Images.ImageColumns.BUCKET_DISPLAY_NAME,
        kind = "album",
    )

    private suspend fun queryFolders(parentPath: String?): List<MediaCollectionRecord> = withContext(Dispatchers.IO) {
        val uri = MediaStore.Files.getContentUri("external")
        val projection = arrayOf(
            MediaStore.Files.FileColumns._ID,
            MediaStore.MediaColumns.RELATIVE_PATH,
            MediaStore.Files.FileColumns.MEDIA_TYPE,
        )
        val selection = "${MediaStore.Files.FileColumns.MEDIA_TYPE} IN (?, ?) AND ${MediaStore.MediaColumns.RELATIVE_PATH} IS NOT NULL"
        val args = arrayOf(
            MediaStore.Files.FileColumns.MEDIA_TYPE_IMAGE.toString(),
            MediaStore.Files.FileColumns.MEDIA_TYPE_VIDEO.toString(),
        )
        val normalizedParent = parentPath.orEmpty().trim('/').trim()
        val groups = linkedMapOf<String, MutableList<Long>>()
        runCatching {
            contentResolver.query(uri, projection, selection, args, "${MediaStore.MediaColumns.RELATIVE_PATH} COLLATE NOCASE ASC")?.use { cursor ->
                val idColumn = cursor.getColumnIndex(MediaStore.Files.FileColumns._ID)
                val pathColumn = cursor.getColumnIndex(MediaStore.MediaColumns.RELATIVE_PATH)
                if (idColumn >= 0 && pathColumn >= 0) {
                    while (cursor.moveToNext()) {
                        val mediaPath = cursor.getString(pathColumn)?.trim('/').orEmpty()
                        if (mediaPath.isBlank()) continue
                        val prefix = if (normalizedParent.isBlank()) "" else "$normalizedParent/"
                        if (!mediaPath.startsWith(prefix, ignoreCase = false)) continue
                        val remainder = mediaPath.removePrefix(prefix)
                        val childName = remainder.substringBefore('/').trim()
                        if (childName.isBlank()) continue
                        val childPath = if (normalizedParent.isBlank()) childName else "$normalizedParent/$childName"
                        groups.getOrPut(childPath) { mutableListOf() }.add(cursor.getLong(idColumn))
                    }
                }
            }
        }
        groups.map { (path, ids) ->
            val title = path.substringAfterLast('/')
            val firstUri = ids.firstOrNull()?.let { android.content.ContentUris.withAppendedId(uri, it) }
            MediaCollectionRecord(
                id = "folder:${path.lowercase()}",
                title = title,
                itemCount = ids.size,
                thumbnailUri = firstUri,
                path = path,
            )
        }
    }

    private suspend fun queryGroupedBy(groupColumn: String, kind: String): List<MediaCollectionRecord> = withContext(Dispatchers.IO) {
        val uri = MediaStore.Files.getContentUri("external")
        val projection = arrayOf(
            MediaStore.Files.FileColumns._ID,
            groupColumn,
            MediaStore.Files.FileColumns.MEDIA_TYPE,
        )
        val selection = "${MediaStore.Files.FileColumns.MEDIA_TYPE} IN (?, ?) AND $groupColumn IS NOT NULL"
        val args = arrayOf(
            MediaStore.Files.FileColumns.MEDIA_TYPE_IMAGE.toString(),
            MediaStore.Files.FileColumns.MEDIA_TYPE_VIDEO.toString(),
        )
        val grouped = linkedMapOf<String, MutableList<Long>>()
        runCatching {
            contentResolver.query(uri, projection, selection, args, "$groupColumn COLLATE NOCASE ASC")?.use { cursor ->
                val idColumn = cursor.getColumnIndex(MediaStore.Files.FileColumns._ID)
                val groupIndex = cursor.getColumnIndex(groupColumn)
                if (idColumn >= 0 && groupIndex >= 0) {
                    while (cursor.moveToNext()) {
                        val title = cursor.getString(groupIndex)?.trim().orEmpty()
                        if (title.isNotEmpty()) grouped.getOrPut(title) { mutableListOf() }.add(cursor.getLong(idColumn))
                    }
                }
            }
        }
        grouped.map { (title, ids) ->
            val firstUri = ids.firstOrNull()?.let { android.content.ContentUris.withAppendedId(uri, it) }
            MediaCollectionRecord(
                id = "$kind:${title.lowercase()}",
                title = title,
                itemCount = ids.size,
                thumbnailUri = firstUri,
            )
        }
    }
}
