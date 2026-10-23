package com.bytecoder.galleria.data.datasource.local

import android.content.ContentResolver
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MediaStoreDataSource(
    private val contentResolver: ContentResolver,
) {
    suspend fun deleteMedia(uri: android.net.Uri): Boolean = withContext(Dispatchers.IO) {
        contentResolver.delete(uri, null, null) > 0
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

        contentResolver.registerContentObserver(mediaUri, true, observer)
        emitLatest()
        awaitClose { refreshJob?.cancel(); contentResolver.unregisterContentObserver(observer) }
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
        contentResolver.registerContentObserver(mediaUri, true, observer)
        emitLatest()
        awaitClose { refreshJob?.cancel(); contentResolver.unregisterContentObserver(observer) }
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
        contentResolver.registerContentObserver(mediaUri, true, observer)
        emitLatest()
        awaitClose { refreshJob?.cancel(); contentResolver.unregisterContentObserver(observer) }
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
        contentResolver.registerContentObserver(mediaUri, true, observer)
        emitLatest()
        awaitClose { refreshJob?.cancel(); contentResolver.unregisterContentObserver(observer) }
    }

    private suspend fun getRecentMedia(): List<MediaStoreMediaRecord> = withContext(Dispatchers.IO) {
        val mediaUri = MediaStore.Files.getContentUri("external")
        val projection = arrayOf(
            MediaStore.Files.FileColumns._ID,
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
        val selection = "${MediaStore.Files.FileColumns.MEDIA_TYPE} IN (?, ?)"
        val selectionArgs = arrayOf(
            MediaStore.Files.FileColumns.MEDIA_TYPE_IMAGE.toString(),
            MediaStore.Files.FileColumns.MEDIA_TYPE_VIDEO.toString(),
        )
        val items = mutableListOf<MediaStoreMediaRecord>()

        contentResolver.query(
            mediaUri,
            projection,
            selection,
            selectionArgs,
            "${MediaStore.Files.FileColumns.DATE_ADDED} DESC",
        )?.use { cursor ->
            val idColumn = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns._ID)
            val nameColumn = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns.DISPLAY_NAME)
            val mimeColumn = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns.MIME_TYPE)
            val dateColumn = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns.DATE_ADDED)
            val widthColumn = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns.WIDTH)
            val heightColumn = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns.HEIGHT)
            val sizeColumn = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns.SIZE)
            val modifiedColumn = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns.DATE_MODIFIED)
            val durationColumn = cursor.getColumnIndex(MediaStore.Video.VideoColumns.DURATION)
            val collectionColumn = cursor.getColumnIndex(MediaStore.Images.ImageColumns.BUCKET_DISPLAY_NAME)

            while (cursor.moveToNext()) {
                val id = cursor.getLong(idColumn)
                items += MediaStoreMediaRecord(
                    id = id,
                    uri = android.content.ContentUris.withAppendedId(mediaUri, id),
                    displayName = cursor.getString(nameColumn) ?: "Untitled media",
                    mimeType = cursor.getString(mimeColumn),
                    dateAddedSeconds = cursor.getLong(dateColumn),
                    width = cursor.getInt(widthColumn),
                    height = cursor.getInt(heightColumn),
                    sizeBytes = cursor.getLong(sizeColumn),
                    dateModifiedSeconds = cursor.getLong(modifiedColumn),
                    durationMs = durationColumn.takeIf { it >= 0 && !cursor.isNull(it) }?.let(cursor::getLong) ?: 0L,
                    collectionName = collectionColumn.takeIf { it >= 0 }?.let(cursor::getString),
                )
            }
        }
        items
    }

    private suspend fun getMediaInCollection(collectionName: String): List<MediaStoreMediaRecord> =
        queryMedia("${MediaStore.Images.ImageColumns.BUCKET_DISPLAY_NAME} = ?", arrayOf(collectionName))

    private suspend fun getMediaInFolder(folderPath: String): List<MediaStoreMediaRecord> =
        queryMedia("${MediaStore.MediaColumns.RELATIVE_PATH} = ?", arrayOf("${folderPath.trim('/')}/"))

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
                if (selection == null) "" else " AND $selection"
            val mediaArgs = arrayOf(
                MediaStore.Files.FileColumns.MEDIA_TYPE_IMAGE.toString(),
                MediaStore.Files.FileColumns.MEDIA_TYPE_VIDEO.toString(),
                *(selectionArgs ?: emptyArray()),
            )
            val items = mutableListOf<MediaStoreMediaRecord>()
            contentResolver.query(mediaUri, projection, mediaSelection, mediaArgs, "${MediaStore.Files.FileColumns.DATE_ADDED} DESC")?.use { cursor ->
                val idColumn = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns._ID)
                val nameColumn = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns.DISPLAY_NAME)
                val mimeColumn = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns.MIME_TYPE)
                val dateColumn = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns.DATE_ADDED)
                val widthColumn = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns.WIDTH)
                val heightColumn = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns.HEIGHT)
                val sizeColumn = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns.SIZE)
                val modifiedColumn = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns.DATE_MODIFIED)
                val durationColumn = cursor.getColumnIndex(MediaStore.Video.VideoColumns.DURATION)
                val collectionColumn = cursor.getColumnIndex(MediaStore.Images.ImageColumns.BUCKET_DISPLAY_NAME)
                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idColumn)
                    items += MediaStoreMediaRecord(
                        id = id,
                        uri = android.content.ContentUris.withAppendedId(mediaUri, id),
                        displayName = cursor.getString(nameColumn) ?: "Untitled media",
                        mimeType = cursor.getString(mimeColumn),
                        dateAddedSeconds = cursor.getLong(dateColumn),
                        width = cursor.getInt(widthColumn),
                        height = cursor.getInt(heightColumn),
                        sizeBytes = cursor.getLong(sizeColumn),
                        dateModifiedSeconds = cursor.getLong(modifiedColumn),
                        durationMs = durationColumn.takeIf { it >= 0 && !cursor.isNull(it) }?.let(cursor::getLong) ?: 0L,
                        collectionName = collectionColumn.takeIf { it >= 0 }?.let(cursor::getString),
                    )
                }
            }
            items
        }
}
