package com.bytecoder.galleria.domain.usecase

import com.bytecoder.galleria.domain.repository.MediaRepository
import com.bytecoder.galleria.domain.repository.MediaStateRepository
import com.bytecoder.galleria.domain.model.MediaState
import kotlinx.coroutines.flow.combine
import com.bytecoder.galleria.domain.model.MediaItem
import kotlinx.coroutines.flow.Flow

class GetRecentMediaUseCase(
    private val mediaRepository: MediaRepository,
    private val mediaStateRepository: MediaStateRepository,
) {
    operator fun invoke(): Flow<List<MediaItem>> = combine(mediaRepository.observeRecentMedia(), mediaStateRepository.observeStates()) { media, states ->
        val hidden = states[MediaState.ARCHIVED.name.lowercase()].orEmpty() + states[MediaState.RECYCLE_BIN.name.lowercase()].orEmpty()
        media.filterNot { it.id in hidden }
    }
}
