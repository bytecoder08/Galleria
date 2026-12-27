package com.bytecoder.galleria.domain.repository

import com.bytecoder.galleria.domain.model.BackupPreferences
import kotlinx.coroutines.flow.StateFlow

interface BackupPreferencesRepository {
    val preferences: StateFlow<BackupPreferences>
    fun update(transform: (BackupPreferences) -> BackupPreferences)
    fun current(): BackupPreferences
}
