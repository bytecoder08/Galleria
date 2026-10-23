package com.bytecoder.galleria.domain.repository

import com.bytecoder.galleria.domain.model.StorageSummary
import kotlinx.coroutines.flow.Flow

interface StorageRepository {
    fun observeStorageSummary(): Flow<StorageSummary>
}
