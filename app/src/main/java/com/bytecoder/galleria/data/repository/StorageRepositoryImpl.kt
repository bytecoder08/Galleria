package com.bytecoder.galleria.data.repository

import com.bytecoder.galleria.data.datasource.local.MediaStoreStorageDataSource
import com.bytecoder.galleria.data.mapper.StorageSummaryMapper
import com.bytecoder.galleria.domain.model.StorageSummary
import com.bytecoder.galleria.domain.repository.StorageRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class StorageRepositoryImpl(
    private val dataSource: MediaStoreStorageDataSource,
    private val mapper: StorageSummaryMapper,
) : StorageRepository {
    override fun observeStorageSummary(): Flow<StorageSummary> = dataSource.observeSummary().map(mapper::toDomain)
}
