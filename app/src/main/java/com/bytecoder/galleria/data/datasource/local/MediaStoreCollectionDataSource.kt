package com.bytecoder.galleria.data.datasource.local

import android.content.ContentResolver
import android.content.ContentUris
import android.database.ContentObserver
import android.net.Uri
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

private data class ThumbnailRef(val uri: Uri, val isVideo: Boolean)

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
            MediaStore.Files.FileColumns.MIME_TYPE,
        )
        val selection = "${MediaStore.Files.FileColumns.MEDIA_TYPE} IN (?, ?) AND ${MediaStore.MediaColumns.RELATIVE_PATH} IS NOT NULL"
        val args = arrayOf(
            MediaStore.Files.FileColumns.MEDIA_TYPE_IMAGE.toString(),
            MediaStore.Files.FileColumns.MEDIA_TYPE_VIDEO.toString(),
        )
        val normalizedParent = parentPath.orEmpty().trim('/').trim()
        val counts = linkedMapOf<String, Int>()
        val covers = linkedMapOf<String, ThumbnailRef>()

        runCatching {
            contentResolver.query(
                uri,
                projection,
                selection,
                args,
                "${MediaStore.Files.FileColumns.DATE_ADDED} DESC",
            )?.use { cursor ->
                val idColumn = cursor.getColumnIndex(MediaStore.Files.FileColumns._ID)
                val pathColumn = cursor.getColumnIndex(MediaStore.MediaColumns.RELATIVE_PATH)
                val mediaTypeColumn = cursor.getColumnIndex(MediaStore.Files.FileColumns.MEDIA_TYPE)
                val mimeColumn = cursor.getColumnIndex(MediaStore.Files.FileColumns.MIME_TYPE)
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
                        counts[childPath] = (counts[childPath] ?: 0) + 1
                        if (childPath !in covers) {
                            val id = cursor.getLong(idColumn)
                            val mediaType = mediaTypeColumn.takeIf { it >= 0 && !cursor.isNull(it) }?.let(cursor::getInt)
                            val mimeType = mimeColumn.takeIf { it >= 0 && !cursor.isNull(it) }?.let(cursor::getString)
                            covers[childPath] = buildTypedThumbnailRef(id, mediaType, mimeType)
                        }
                    }
                }
            }
        }
        counts.entries
            .sortedBy { it.key.lowercase() }
            .map { (path, count) ->
                val title = path.substringAfterLast('/')
                val cover = covers[path]
                MediaCollectionRecord(
                    id = "folder:${path.lowercase()}",
                    title = title,
                    itemCount = count,
                    thumbnailUri = cover?.uri,
                    path = path,
                    thumbnailIsVideo = cover?.isVideo == true,
                )
            }
    }

    private suspend fun queryGroupedBy(groupColumn: String, kind: String): List<MediaCollectionRecord> = withContext(Dispatchers.IO) {
        val uri = MediaStore.Files.getContentUri("external")
        val projection = arrayOf(
            MediaStore.Files.FileColumns._ID,
            groupColumn,
            MediaStore.Files.FileColumns.MEDIA_TYPE,
            MediaStore.Files.FileColumns.MIME_TYPE,
            MediaStore.MediaColumns.RELATIVE_PATH,
        )
        val selection = "${MediaStore.Files.FileColumns.MEDIA_TYPE} IN (?, ?) AND $groupColumn IS NOT NULL"
        val args = arrayOf(
            MediaStore.Files.FileColumns.MEDIA_TYPE_IMAGE.toString(),
            MediaStore.Files.FileColumns.MEDIA_TYPE_VIDEO.toString(),
        )
        val counts = linkedMapOf<String, Int>()
        val covers = linkedMapOf<String, ThumbnailRef>()
        val paths = linkedMapOf<String, String>()

        runCatching {
            contentResolver.query(
                uri,
                projection,
                selection,
                args,
                "${MediaStore.Files.FileColumns.DATE_ADDED} DESC",
            )?.use { cursor ->
                val idColumn = cursor.getColumnIndex(MediaStore.Files.FileColumns._ID)
                val groupIndex = cursor.getColumnIndex(groupColumn)
                val mediaTypeColumn = cursor.getColumnIndex(MediaStore.Files.FileColumns.MEDIA_TYPE)
                val mimeColumn = cursor.getColumnIndex(MediaStore.Files.FileColumns.MIME_TYPE)
                val pathColumn = cursor.getColumnIndex(MediaStore.MediaColumns.RELATIVE_PATH)
                if (idColumn >= 0 && groupIndex >= 0) {
                    while (cursor.moveToNext()) {
                        val title = cursor.getString(groupIndex)?.trim().orEmpty()
                        if (title.isEmpty()) continue
                        counts[title] = (counts[title] ?: 0) + 1
                        if (title !in covers) {
                            val id = cursor.getLong(idColumn)
                            val mediaType = mediaTypeColumn.takeIf { it >= 0 && !cursor.isNull(it) }?.let(cursor::getInt)
                            val mimeType = mimeColumn.takeIf { it >= 0 && !cursor.isNull(it) }?.let(cursor::getString)
                            covers[title] = buildTypedThumbnailRef(id, mediaType, mimeType)
                        }
                        if (title !in paths && pathColumn >= 0 && !cursor.isNull(pathColumn)) {
                            val relPath = cursor.getString(pathColumn)?.replace('\\', '/')?.trim('/').orEmpty()
                            if (relPath.isNotBlank()) {
                                paths[title] = relPath
                            }
                        }
                    }
                }
            }
        }
        counts.entries
            .sortedBy { it.key.lowercase() }
            .map { (title, count) ->
                val cover = covers[title]
                MediaCollectionRecord(
                    id = "$kind:${title.lowercase()}",
                    title = title,
                    itemCount = count,
                    thumbnailUri = cover?.uri,
                    path = paths[title].orEmpty(),
                    thumbnailIsVideo = cover?.isVideo == true,
                )
            }
    }

    /**
     * Returns typed Images/Video MediaStore URIs so Coil & ContentResolver.loadThumbnail
     * work reliably across Android 10+ including for video covers.
     */
    private fun buildTypedThumbnailRef(id: Long, mediaType: Int?, mimeType: String?): ThumbnailRef {
        val isVideo = mediaType == MediaStore.Files.FileColumns.MEDIA_TYPE_VIDEO ||
            mimeType?.startsWith("video/") == true
        val baseUri = if (isVideo) {
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        } else {
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        }
        return ThumbnailRef(uri = ContentUris.withAppendedId(baseUri, id), isVideo = isVideo)
    }
}
