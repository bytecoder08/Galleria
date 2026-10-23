package com.bytecoder.galleria.data.repository

import com.bytecoder.galleria.data.datasource.local.SettingsPreferencesDataSource
import com.bytecoder.galleria.data.mapper.SettingsMapper
import com.bytecoder.galleria.domain.model.AppSettings
import com.bytecoder.galleria.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class SettingsRepositoryImpl(
    private val dataSource: SettingsPreferencesDataSource,
    private val mapper: SettingsMapper,
) : SettingsRepository {
    override fun observeSettings(): Flow<AppSettings> = dataSource.settings.map(mapper::toDomain)
    override suspend fun update(settings: AppSettings) = dataSource.update(mapper.toRecord(settings))
}
