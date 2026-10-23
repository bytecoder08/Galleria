package com.bytecoder.galleria.data.repository

import com.bytecoder.galleria.data.datasource.local.MediaStoreDuplicateDataSource
import com.bytecoder.galleria.data.mapper.DuplicateSummaryMapper
import com.bytecoder.galleria.domain.model.DuplicateSummary
import com.bytecoder.galleria.domain.repository.DuplicateRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class DuplicateRepositoryImpl(
    private val dataSource: MediaStoreDuplicateDataSource,
    private val mapper: DuplicateSummaryMapper,
) : DuplicateRepository {
    override fun observeDuplicates(): Flow<DuplicateSummary> = dataSource.observeDuplicates().map(mapper::toDomain)
}
