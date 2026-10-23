package com.bytecoder.galleria.domain.usecase

import com.bytecoder.galleria.domain.model.StorageSummary
import com.bytecoder.galleria.domain.repository.StorageRepository
import kotlinx.coroutines.flow.Flow

class GetStorageSummaryUseCase(private val repository: StorageRepository) {
    operator fun invoke(): Flow<StorageSummary> = repository.observeStorageSummary()
}
