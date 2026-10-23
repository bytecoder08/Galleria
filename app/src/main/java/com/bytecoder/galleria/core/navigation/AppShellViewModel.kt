package com.bytecoder.galleria.core.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.bytecoder.galleria.domain.model.LocalProfile
import com.bytecoder.galleria.domain.repository.ProfileRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

/** Shared shell state consumed by the main top bar and profile menu. */
class AppShellViewModel(profileRepository: ProfileRepository) : ViewModel() {
    val profile: StateFlow<LocalProfile> = profileRepository.observeProfile().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = LocalProfile(),
    )
}

class AppShellViewModelFactory(
    private val profileRepository: ProfileRepository,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T = AppShellViewModel(profileRepository) as T
}
