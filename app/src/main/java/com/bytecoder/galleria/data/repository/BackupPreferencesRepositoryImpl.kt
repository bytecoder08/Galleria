package com.bytecoder.galleria.data.repository

import com.bytecoder.galleria.data.datasource.local.BackupPreferencesDataSource
import com.bytecoder.galleria.domain.model.BackupPreferences
import com.bytecoder.galleria.domain.repository.BackupPreferencesRepository
import kotlinx.coroutines.flow.StateFlow

class BackupPreferencesRepositoryImpl(
    private val dataSource: BackupPreferencesDataSource,
) : BackupPreferencesRepository {
    override val preferences: StateFlow<BackupPreferences> = dataSource.preferencesFlow
    override fun update(transform: (BackupPreferences) -> BackupPreferences) = dataSource.update(transform)
    override fun current(): BackupPreferences = dataSource.current()
}
