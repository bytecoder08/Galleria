package com.bytecoder.galleria.data.datasource.local

import android.content.ContentResolver
import android.content.ContentValues
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import com.bytecoder.galleria.domain.repository.MoveMediaResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MediaFileOperationsDataSource(private val resolver: ContentResolver) {
    suspend fun copyToFolder(source: Uri, destinationRelativePath: String): Uri? = withContext(Dispatchers.IO) {
        runCatching {
            val metadata = readMetadata(source) ?: return@runCatching null
            val normalizedDest = normalizedPath(destinationRelativePath)
            val outputCollection = collectionForDestination(metadata.mimeType, normalizedDest)
            val targetName = resolveCollisionFreeName(outputCollection, metadata.name, normalizedDest)
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, targetName)
                put(MediaStore.MediaColumns.MIME_TYPE, metadata.mimeType)
                put(MediaStore.MediaColumns.RELATIVE_PATH, normalizedDest)
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
            val target = resolver.insert(outputCollection, values) ?: return@runCatching null
            val copiedBytes = resolver.openInputStream(source)?.use { input ->
                resolver.openOutputStream(target, "w")?.use { output -> input.copyTo(output) }
            }
            if (copiedBytes == null || copiedBytes < 0L) {
                resolver.delete(target, null, null)
                return@runCatching null
            }
            val finalized = resolver.update(
                target,
                ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) },
                null,
                null,
            )
            if (finalized <= 0) {
                resolver.delete(target, null, null)
                return@runCatching null
            }
            target
        }.getOrNull()
    }

    suspend fun moveToFolder(source: Uri, destinationRelativePath: String): Uri? =
        when (val result = moveToFolderWithResult(source, destinationRelativePath)) {
            is MoveMediaResult.Success -> result.uri
            else -> null
        }

    suspend fun moveToFolderWithResult(
        source: Uri,
        destinationRelativePath: String,
    ): MoveMediaResult = withContext(Dispatchers.IO) {
        val metadata = readMetadata(source) ?: return@withContext MoveMediaResult.Failed
        val normalizedDest = normalizedPath(destinationRelativePath)
        val currentDest = metadata.relativePath?.trim('/')?.let { if (it.isBlank()) null else "$it/" }
        if (currentDest != null && currentDest.equals(normalizedDest, ignoreCase = true)) {
            return@withContext MoveMediaResult.Success(source)
        }

        // Prefer in-place RELATIVE_PATH update on API 29+ (preserves metadata, ID, URI, and avoids copy+delete).
        val targetCollection = collectionForDestination(metadata.mimeType, normalizedDest)
        val targetName = resolveCollisionFreeName(
            targetCollection,
            metadata.name,
            normalizedDest,
        )
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.RELATIVE_PATH, normalizedDest)
            if (targetName != metadata.name) {
                put(MediaStore.MediaColumns.DISPLAY_NAME, targetName)
            }
        }
        val allowCrossTableFallback = try {
            val updated = resolver.update(source, values, null, null)
            if (updated > 0) {
                return@withContext MoveMediaResult.Success(source)
            }
            // Some OEMs return 0 instead of throwing when moving across primary directories (e.g., Camera <-> Download).
            isCrossTableMove(currentDest, normalizedDest)
        } catch (_: SecurityException) {
            // Do not duplicate files with copy+delete when we lack write permission.
            return@withContext MoveMediaResult.PermissionRequired(source)
        } catch (_: IllegalArgumentException) {
            // Moving between MediaStore.Images/Video (DCIM/Pictures/Movies) and MediaStore.Downloads
            // throws IllegalArgumentException on Android 10+; fall back to verified cross-table copy+delete.
            true
        } catch (_: Exception) {
            return@withContext MoveMediaResult.Failed
        }

        if (!allowCrossTableFallback) {
            return@withContext MoveMediaResult.Failed
        }

        // Cross-table fallback: copy to destination table, verify finalized, then delete source.
        val copied = copyToFolder(source, destinationRelativePath) ?: return@withContext MoveMediaResult.Failed
        val deleted = try {
            resolver.delete(source, null, null) > 0
        } catch (_: SecurityException) {
            // Keep copied file pending caller decision: request source delete or clean up copy on cancel.
            return@withContext MoveMediaResult.NeedsSourceDeletePermission(source, copied)
        } catch (_: Exception) {
            false
        }
        if (deleted) {
            MoveMediaResult.Success(copied)
        } else {
            runCatching { resolver.delete(copied, null, null) }
            MoveMediaResult.Failed
        }
    }

    private fun isCrossTableMove(currentDest: String?, normalizedDest: String): Boolean {
        val currentIsDownloads = currentDest != null && isDownloadsPath(currentDest)
        val targetIsDownloads = isDownloadsPath(normalizedDest)
        return currentIsDownloads != targetIsDownloads
    }

    private fun isDownloadsPath(normalizedPath: String): Boolean =
        normalizedPath.equals("Download/", ignoreCase = true) ||
            normalizedPath.startsWith("Download/", ignoreCase = true)

    private fun collectionForDestination(mimeType: String, normalizedDest: String): Uri = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && isDownloadsPath(normalizedDest) ->
            MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        mimeType.startsWith("image/") -> MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        mimeType.startsWith("video/") -> MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        else -> MediaStore.Files.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
    }

    private data class Metadata(val name: String, val mimeType: String, val relativePath: String?)

    private fun readMetadata(uri: Uri): Metadata? = runCatching {
        val projection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            arrayOf(
                MediaStore.MediaColumns.DISPLAY_NAME,
                MediaStore.MediaColumns.MIME_TYPE,
                MediaStore.MediaColumns.RELATIVE_PATH,
            )
        } else {
            arrayOf(
                MediaStore.MediaColumns.DISPLAY_NAME,
                MediaStore.MediaColumns.MIME_TYPE,
            )
        }
        resolver.query(uri, projection, null, null, null)?.use { cursor ->
            if (!cursor.moveToFirst()) return@use null
            Metadata(
                name = cursor.getString(0) ?: "Galleria_media",
                mimeType = cursor.getString(1) ?: "application/octet-stream",
                relativePath = if (projection.size > 2 && !cursor.isNull(2)) cursor.getString(2) else null,
            )
        }
    }.getOrNull()

    private fun resolveCollisionFreeName(
        collection: Uri,
        originalName: String,
        normalizedDest: String,
    ): String {
        if (!existsInFolder(collection, originalName, normalizedDest)) {
            return originalName
        }
        val dot = originalName.lastIndexOf('.')
        val base = if (dot > 0) originalName.substring(0, dot) else originalName
        val extension = if (dot > 0) originalName.substring(dot) else ""
        var counter = 1
        while (counter <= 9999) {
            val candidate = "${base}_$counter$extension"
            if (!existsInFolder(collection, candidate, normalizedDest)) {
                return candidate
            }
            counter++
        }
        return "${base}_${System.currentTimeMillis()}$extension"
    }

    private fun existsInFolder(collection: Uri, displayName: String, normalizedDest: String): Boolean =
        runCatching {
            val selection = "${MediaStore.MediaColumns.DISPLAY_NAME} = ? AND ${MediaStore.MediaColumns.RELATIVE_PATH} = ?"
            val args = arrayOf(displayName, normalizedDest)
            resolver.query(collection, arrayOf(MediaStore.MediaColumns._ID), selection, args, null)?.use { cursor ->
                cursor.moveToFirst()
            } ?: false
        }.getOrDefault(false)

    private fun normalizedPath(path: String): String =
        path.trim('/').let { if (it.isBlank()) "Pictures/" else "$it/" }
}
