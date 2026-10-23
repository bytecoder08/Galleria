package com.bytecoder.galleria.domain.usecase

import com.bytecoder.galleria.domain.model.AppSettings
import com.bytecoder.galleria.domain.repository.SettingsRepository

class UpdateSettingsUseCase(private val repository: SettingsRepository) {
    suspend operator fun invoke(settings: AppSettings) = repository.update(settings)
}
