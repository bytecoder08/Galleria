package com.bytecoder.galleria.domain.usecase

import com.bytecoder.galleria.domain.model.MediaState
import com.bytecoder.galleria.domain.repository.MediaStateRepository

class SetMediaStateUseCase(private val repository: MediaStateRepository) {
    suspend operator fun invoke(mediaId: Long, state: MediaState, enabled: Boolean) = repository.setState(mediaId, state, enabled)
}
