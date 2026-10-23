package com.bytecoder.galleria.domain.usecase

import com.bytecoder.galleria.domain.repository.VaultRepository
import kotlinx.coroutines.flow.Flow

class ObserveVaultMediaUseCase(private val repository: VaultRepository) {
    operator fun invoke(): Flow<Set<Long>> = repository.observeMediaIds()
}
