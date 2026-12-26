package com.bytecoder.galleria.domain.model

import android.net.Uri
import androidx.compose.runtime.Immutable

@Immutable
data class MediaItem(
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
