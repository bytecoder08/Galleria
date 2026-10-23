package com.bytecoder.galleria.domain.usecase

import com.bytecoder.galleria.domain.model.MediaCollection
import com.bytecoder.galleria.domain.repository.MediaCollectionRepository
import kotlinx.coroutines.flow.Flow

class GetAlbumsUseCase(private val repository: MediaCollectionRepository) {
    operator fun invoke(): Flow<List<MediaCollection>> = repository.observeAlbums()
}
