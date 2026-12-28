package com.bytecoder.galleria.data.datasource.local

import android.net.Uri

data class MediaCollectionRecord(
    val id: String,
    val title: String,
    val itemCount: Int,
    val thumbnailUri: Uri?,
    val path: String = "",
    val thumbnailIsVideo: Boolean = false,
)
