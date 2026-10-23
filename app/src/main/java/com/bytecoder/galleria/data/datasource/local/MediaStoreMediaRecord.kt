package com.bytecoder.galleria.data.datasource.local

import android.net.Uri

/** Raw media row returned by MediaStore. Kept in the data layer. */
data class MediaStoreMediaRecord(
    val id: Long,
    val uri: Uri,
    val displayName: String,
    val mimeType: String?,
    val dateAddedSeconds: Long,
    val width: Int,
    val height: Int,
    val sizeBytes: Long = 0L,
    val dateModifiedSeconds: Long = 0L,
    val collectionName: String? = null,
    val durationMs: Long = 0L,
)
