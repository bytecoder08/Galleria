package com.bytecoder.galleria.domain.usecase

import com.bytecoder.galleria.domain.model.MediaCollection
import com.bytecoder.galleria.domain.repository.MediaCollectionRepository
import kotlinx.coroutines.flow.Flow

class GetFoldersUseCase(private val repository: MediaCollectionRepository) {
    operator fun invoke(parentPath: String? = null): Flow<List<MediaCollection>> = repository.observeFolders(parentPath)
}
