package com.bytecoder.galleria.domain.usecase

import com.bytecoder.galleria.domain.model.AppSettings
import com.bytecoder.galleria.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow

class GetSettingsUseCase(private val repository: SettingsRepository) {
    operator fun invoke(): Flow<AppSettings> = repository.observeSettings()
}
