package com.bytecoder.galleria.domain.usecase

import com.bytecoder.galleria.domain.repository.MediaStateRepository

class PurgeExpiredRecycleBinItemsUseCase(private val repository: MediaStateRepository) {
    suspend operator fun invoke() = repository.purgeExpiredRecycleBinItems()
}
