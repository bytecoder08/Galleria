package com.bytecoder.galleria.domain.usecase

import com.bytecoder.galleria.domain.model.MediaItem
import com.bytecoder.galleria.domain.repository.MediaRepository
import kotlinx.coroutines.flow.Flow

class GetCollectionMediaUseCase(private val repository: MediaRepository) {
    operator fun invoke(collectionName: String): Flow<List<MediaItem>> =
        repository.observeMediaInCollection(collectionName)

    fun inFolder(folderPath: String): Flow<List<MediaItem>> = repository.observeMediaInFolder(folderPath)
}
