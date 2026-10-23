package com.bytecoder.galleria.domain.usecase

import com.bytecoder.galleria.domain.model.DuplicateSummary
import com.bytecoder.galleria.domain.repository.DuplicateRepository
import kotlinx.coroutines.flow.Flow

class FindDuplicatesUseCase(private val repository: DuplicateRepository) {
    operator fun invoke(): Flow<DuplicateSummary> = repository.observeDuplicates()
}
