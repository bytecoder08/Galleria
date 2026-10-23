package com.bytecoder.galleria.domain.usecase

import android.net.Uri
import com.bytecoder.galleria.domain.repository.MediaRepository

class PermanentlyDeleteMediaUseCase(private val repository: MediaRepository) {
    suspend operator fun invoke(uri: Uri): Boolean = repository.deleteMedia(uri)
}
