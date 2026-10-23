package com.bytecoder.galleria.domain.usecase

import com.bytecoder.galleria.domain.model.MediaItem
import com.bytecoder.galleria.domain.repository.MediaRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class GetMediaItemUseCase(private val mediaRepository: MediaRepository) {
    operator fun invoke(mediaId: Long): Flow<MediaItem?> = mediaRepository.observeRecentMedia().map { media ->
        media.firstOrNull { it.id == mediaId }
    }
}
