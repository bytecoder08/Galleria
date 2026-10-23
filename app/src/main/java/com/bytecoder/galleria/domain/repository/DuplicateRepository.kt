package com.bytecoder.galleria.domain.repository

import com.bytecoder.galleria.domain.model.DuplicateSummary
import kotlinx.coroutines.flow.Flow

interface DuplicateRepository {
    fun observeDuplicates(): Flow<DuplicateSummary>
}
