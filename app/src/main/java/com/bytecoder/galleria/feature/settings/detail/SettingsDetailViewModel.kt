package com.bytecoder.galleria.feature.settings.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.bytecoder.galleria.domain.model.AppSettings
import com.bytecoder.galleria.domain.usecase.GetSettingsUseCase
import com.bytecoder.galleria.domain.usecase.UpdateSettingsUseCase
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.launch

class SettingsDetailViewModel(
    private val updateSettings: UpdateSettingsUseCase,
    getSettings: GetSettingsUseCase,
) : ViewModel() {
    val settings: StateFlow<AppSettings> = getSettings().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AppSettings(),
    )

    fun update(settings: AppSettings) {
        viewModelScope.launch { updateSettings(settings) }
    }
}

class SettingsDetailViewModelFactory(
    private val getSettings: GetSettingsUseCase,
    private val updateSettings: UpdateSettingsUseCase,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T = SettingsDetailViewModel(updateSettings, getSettings) as T
}
