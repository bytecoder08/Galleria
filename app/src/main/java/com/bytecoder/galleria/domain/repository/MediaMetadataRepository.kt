package com.bytecoder.galleria.domain.repository

import android.net.Uri
import com.bytecoder.galleria.domain.model.MediaMetadata

interface MediaMetadataRepository {
    suspend fun read(uri: Uri): MediaMetadata
}
