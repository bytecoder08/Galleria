package com.bytecoder.galleria.data.datasource.local

import android.content.ContentResolver
import android.content.ContentUris
import android.content.ContentValues
import android.net.Uri
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MediaFileOperationsDataSource(private val resolver: ContentResolver) {
    suspend fun copyToFolder(source: Uri, destinationRelativePath: String): Uri? = withContext(Dispatchers.IO) {
        runCatching {
            val metadata = readMetadata(source) ?: return@runCatching null
            val outputCollection = when {
                metadata.mimeType.startsWith("image/") -> MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
                metadata.mimeType.startsWith("video/") -> MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
                else -> MediaStore.Files.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
            }
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, uniqueName(metadata.name, destinationRelativePath))
                put(MediaStore.MediaColumns.MIME_TYPE, metadata.mimeType)
                put(MediaStore.MediaColumns.RELATIVE_PATH, normalizedPath(destinationRelativePath))
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
            val target = resolver.insert(outputCollection, values) ?: return@runCatching null
            val copied = resolver.openInputStream(source)?.use { input ->
                resolver.openOutputStream(target, "w")?.use { output -> input.copyTo(output) } != null
            } == true
            if (!copied) {
                resolver.delete(target, null, null)
                return@runCatching null
            }
            resolver.update(target, ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }, null, null)
            target
        }.getOrNull()
    }

    suspend fun moveToFolder(source: Uri, destinationRelativePath: String): Uri? = withContext(Dispatchers.IO) {
        val copied = copyToFolder(source, destinationRelativePath) ?: return@withContext null
        if (resolver.delete(source, null, null) > 0) copied else {
            resolver.delete(copied, null, null)
            null
        }
    }

    private data class Metadata(val name: String, val mimeType: String)

    private fun readMetadata(uri: Uri): Metadata? = resolver.query(
        uri,
        arrayOf(MediaStore.MediaColumns.DISPLAY_NAME, MediaStore.MediaColumns.MIME_TYPE),
        null,
        null,
        null,
    )?.use { cursor ->
        if (!cursor.moveToFirst()) return@use null
        Metadata(
            name = cursor.getString(0) ?: "Galleria_media",
            mimeType = cursor.getString(1) ?: "application/octet-stream",
        )
    }

    private fun uniqueName(name: String, destination: String): String {
        val dot = name.lastIndexOf('.')
        val base = if (dot > 0) name.substring(0, dot) else name
        val extension = if (dot > 0) name.substring(dot) else ""
        return "${base}_${System.currentTimeMillis()}$extension"
    }

    private fun normalizedPath(path: String): String = path.trim('/').let { if (it.isBlank()) "Pictures/" else "$it/" }
}
