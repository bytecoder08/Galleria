package com.bytecoder.galleria.domain.model

import android.net.Uri
import androidx.compose.runtime.Immutable

@Immutable
data class MediaCollection(
    val id: String,
    val title: String,
    val subtitle: String,
    val itemCount: Int,
    val thumbnailUri: Uri?,
    val path: String = "",
    val thumbnailIsVideo: Boolean = false,
)
