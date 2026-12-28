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

class MediaStoreDataSource(
    private val contentResolver: ContentResolver,
) {
    suspend fun deleteMedia(uri: android.net.Uri): Boolean = withContext(Dispatchers.IO) {
        runCatching { contentResolver.delete(uri, null, null) > 0 }.getOrDefault(false)
    }

    fun observeRecentMedia(): Flow<List<MediaStoreMediaRecord>> = callbackFlow {
        val mediaUri = MediaStore.Files.getContentUri("external")
        var refreshJob: Job? = null

        suspend fun emitLatest() {
            trySend(getRecentMedia())
        }

        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                refreshJob?.cancel()
                refreshJob = launch {
                    delay(250)
                    emitLatest()
                }
            }
        }

        runCatching { contentResolver.registerContentObserver(mediaUri, true, observer) }
        emitLatest()
        awaitClose {
            refreshJob?.cancel()
            runCatching { contentResolver.unregisterContentObserver(observer) }
        }
    }

    fun observeMediaInCollection(collectionName: String): Flow<List<MediaStoreMediaRecord>> = callbackFlow {
        val mediaUri = MediaStore.Files.getContentUri("external")
        var refreshJob: Job? = null
        suspend fun emitLatest() = trySend(getMediaInCollection(collectionName))
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                refreshJob?.cancel()
                refreshJob = launch { delay(250); emitLatest() }
            }
        }
        runCatching { contentResolver.registerContentObserver(mediaUri, true, observer) }
        emitLatest()
        awaitClose {
            refreshJob?.cancel()
            runCatching { contentResolver.unregisterContentObserver(observer) }
        }
    }

    fun observeMediaInFolder(folderPath: String): Flow<List<MediaStoreMediaRecord>> = callbackFlow {
        val mediaUri = MediaStore.Files.getContentUri("external")
        var refreshJob: Job? = null
        suspend fun emitLatest() = trySend(getMediaInFolder(folderPath))
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                refreshJob?.cancel()
                refreshJob = launch { delay(250); emitLatest() }
            }
        }
        runCatching { contentResolver.registerContentObserver(mediaUri, true, observer) }
        emitLatest()
        awaitClose {
            refreshJob?.cancel()
            runCatching { contentResolver.unregisterContentObserver(observer) }
        }
    }

    fun searchMedia(query: String): Flow<List<MediaStoreMediaRecord>> = callbackFlow {
        val mediaUri = MediaStore.Files.getContentUri("external")
        var refreshJob: Job? = null
        suspend fun emitLatest() = trySend(search(query))
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                refreshJob?.cancel()
                refreshJob = launch { delay(250); emitLatest() }
            }
        }
        runCatching { contentResolver.registerContentObserver(mediaUri, true, observer) }
        emitLatest()
        awaitClose {
            refreshJob?.cancel()
            runCatching { contentResolver.unregisterContentObserver(observer) }
        }
    }

    private suspend fun getRecentMedia(): List<MediaStoreMediaRecord> = queryMedia(null, null)

    private suspend fun getMediaInCollection(collectionName: String): List<MediaStoreMediaRecord> =
        queryMedia("${MediaStore.Images.ImageColumns.BUCKET_DISPLAY_NAME} = ?", arrayOf(collectionName))

    private suspend fun getMediaInFolder(folderPath: String): List<MediaStoreMediaRecord> =
        queryMedia("${MediaStore.MediaColumns.RELATIVE_PATH} = ?", arrayOf("${folderPath.trim('/')}/"))

    fun observeDownloads(): Flow<List<MediaStoreMediaRecord>> = callbackFlow {
        val mediaUri = MediaStore.Files.getContentUri("external")
        var refreshJob: Job? = null
        suspend fun emitLatest() = trySend(
            queryMedia(
                "${MediaStore.MediaColumns.RELATIVE_PATH} LIKE ? OR ${MediaStore.Images.ImageColumns.BUCKET_DISPLAY_NAME} IN (?, ?)",
                arrayOf("Download/%", "Download", "Downloads"),
            ),
        )
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                refreshJob?.cancel()
                refreshJob = launch { delay(250); emitLatest() }
            }
        }
        runCatching { contentResolver.registerContentObserver(mediaUri, true, observer) }
        emitLatest()
        awaitClose {
            refreshJob?.cancel()
            runCatching { contentResolver.unregisterContentObserver(observer) }
        }
    }

    private suspend fun search(query: String): List<MediaStoreMediaRecord> =
        if (query.isBlank()) emptyList()
        else queryMedia(
            "${MediaStore.Files.FileColumns.DISPLAY_NAME} LIKE ?",
            arrayOf("%${query.trim()}%"),
        )

    private suspend fun queryMedia(selection: String?, selectionArgs: Array<String>?): List<MediaStoreMediaRecord> =
        withContext(Dispatchers.IO) {
            val mediaUri = MediaStore.Files.getContentUri("external")
            val projection = arrayOf(
                MediaStore.Files.FileColumns._ID,
                MediaStore.Files.FileColumns.MEDIA_TYPE,
                MediaStore.Files.FileColumns.DISPLAY_NAME,
                MediaStore.Files.FileColumns.MIME_TYPE,
                MediaStore.Files.FileColumns.DATE_ADDED,
                MediaStore.Files.FileColumns.WIDTH,
                MediaStore.Files.FileColumns.HEIGHT,
                MediaStore.Files.FileColumns.SIZE,
                MediaStore.Files.FileColumns.DATE_MODIFIED,
                MediaStore.Video.VideoColumns.DURATION,
                MediaStore.Images.ImageColumns.BUCKET_DISPLAY_NAME,
            )
            val mediaSelection = "${MediaStore.Files.FileColumns.MEDIA_TYPE} IN (?, ?)" +
                if (selection == null) "" else " AND ($selection)"
            val mediaArgs = arrayOf(
                MediaStore.Files.FileColumns.MEDIA_TYPE_IMAGE.toString(),
                MediaStore.Files.FileColumns.MEDIA_TYPE_VIDEO.toString(),
                *(selectionArgs ?: emptyArray()),
            )
            val items = mutableListOf<MediaStoreMediaRecord>()
            runCatching {
                contentResolver.query(mediaUri, projection, mediaSelection, mediaArgs, "${MediaStore.Files.FileColumns.DATE_ADDED} DESC")?.use { cursor ->
                    val idColumn = cursor.getColumnIndex(MediaStore.Files.FileColumns._ID)
                    val mediaTypeColumn = cursor.getColumnIndex(MediaStore.Files.FileColumns.MEDIA_TYPE)
                    val nameColumn = cursor.getColumnIndex(MediaStore.Files.FileColumns.DISPLAY_NAME)
                    val mimeColumn = cursor.getColumnIndex(MediaStore.Files.FileColumns.MIME_TYPE)
                    val dateColumn = cursor.getColumnIndex(MediaStore.Files.FileColumns.DATE_ADDED)
                    val widthColumn = cursor.getColumnIndex(MediaStore.Files.FileColumns.WIDTH)
                    val heightColumn = cursor.getColumnIndex(MediaStore.Files.FileColumns.HEIGHT)
                    val sizeColumn = cursor.getColumnIndex(MediaStore.Files.FileColumns.SIZE)
                    val modifiedColumn = cursor.getColumnIndex(MediaStore.Files.FileColumns.DATE_MODIFIED)
                    val durationColumn = cursor.getColumnIndex(MediaStore.Video.VideoColumns.DURATION)
                    val collectionColumn = cursor.getColumnIndex(MediaStore.Images.ImageColumns.BUCKET_DISPLAY_NAME)
                    while (cursor.moveToNext()) {
                        val id = if (idColumn >= 0) cursor.getLong(idColumn) else continue
                        val mediaType = mediaTypeColumn.takeIf { it >= 0 && !cursor.isNull(it) }?.let(cursor::getInt)
                        val mimeType = mimeColumn.takeIf { it >= 0 && !cursor.isNull(it) }?.let(cursor::getString)
                        // Return typed Images/Video URIs so MediaStore.createDeleteRequest & system intents work on API 30+.
                        val typedBaseUri = when {
                            mediaType == MediaStore.Files.FileColumns.MEDIA_TYPE_IMAGE || mimeType?.startsWith("image/") == true ->
                                MediaStore.Images.Media.EXTERNAL_CONTENT_URI
                            mediaType == MediaStore.Files.FileColumns.MEDIA_TYPE_VIDEO || mimeType?.startsWith("video/") == true ->
                                MediaStore.Video.Media.EXTERNAL_CONTENT_URI
                            else -> mediaUri
                        }
                        items += MediaStoreMediaRecord(
                            id = id,
                            uri = android.content.ContentUris.withAppendedId(typedBaseUri, id),
                            displayName = nameColumn.takeIf { it >= 0 && !cursor.isNull(it) }?.let(cursor::getString) ?: "Untitled media",
                            mimeType = mimeType,
                            dateAddedSeconds = dateColumn.takeIf { it >= 0 && !cursor.isNull(it) }?.let(cursor::getLong) ?: 0L,
                            width = widthColumn.takeIf { it >= 0 && !cursor.isNull(it) }?.let(cursor::getInt) ?: 0,
                            height = heightColumn.takeIf { it >= 0 && !cursor.isNull(it) }?.let(cursor::getInt) ?: 0,
                            sizeBytes = sizeColumn.takeIf { it >= 0 && !cursor.isNull(it) }?.let(cursor::getLong) ?: 0L,
                            dateModifiedSeconds = modifiedColumn.takeIf { it >= 0 && !cursor.isNull(it) }?.let(cursor::getLong) ?: 0L,
                            durationMs = durationColumn.takeIf { it >= 0 && !cursor.isNull(it) }?.let(cursor::getLong) ?: 0L,
                            collectionName = collectionColumn.takeIf { it >= 0 && !cursor.isNull(it) }?.let(cursor::getString),
                        )
                    }
                }
            }
            items
        }
}
