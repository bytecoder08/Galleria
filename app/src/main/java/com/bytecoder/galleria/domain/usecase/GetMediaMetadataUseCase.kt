package com.bytecoder.galleria.domain.usecase

import android.net.Uri
import com.bytecoder.galleria.domain.model.MediaMetadata
import com.bytecoder.galleria.domain.repository.MediaMetadataRepository

class GetMediaMetadataUseCase(private val repository: MediaMetadataRepository) {
    suspend operator fun invoke(uri: Uri): MediaMetadata = repository.read(uri)
}
