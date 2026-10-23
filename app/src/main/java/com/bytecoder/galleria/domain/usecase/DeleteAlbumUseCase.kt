package com.bytecoder.galleria.domain.usecase

import com.bytecoder.galleria.domain.repository.MediaCollectionRepository

class DeleteAlbumUseCase(private val repository: MediaCollectionRepository) {
    suspend operator fun invoke(name: String) = repository.deleteAlbum(name)
}
