package com.bytecoder.galleria.domain.usecase

import com.bytecoder.galleria.domain.repository.MediaCollectionRepository

class RenameAlbumUseCase(private val repository: MediaCollectionRepository) {
    suspend operator fun invoke(oldName: String, newName: String) = repository.renameAlbum(oldName, newName)
}
