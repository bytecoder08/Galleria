package com.bytecoder.galleria.domain.usecase

import com.bytecoder.galleria.domain.model.MediaItem
import com.bytecoder.galleria.domain.model.MediaState
import com.bytecoder.galleria.domain.repository.MediaStateRepository
import kotlinx.coroutines.flow.Flow

class GetMediaStateCollectionUseCase(private val repository: MediaStateRepository) {
    operator fun invoke(state: MediaState): Flow<List<MediaItem>> = repository.observeCollection(state)
}
