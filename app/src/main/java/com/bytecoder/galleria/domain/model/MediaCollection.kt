package com.bytecoder.galleria.domain.model

import android.net.Uri

data class MediaCollection(
    val id: String,
    val title: String,
    val subtitle: String,
    val itemCount: Int,
    val thumbnailUri: Uri?,
    val path: String = "",
)
