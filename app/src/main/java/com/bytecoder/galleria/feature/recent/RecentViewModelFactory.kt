package com.bytecoder.galleria.feature.recent

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.bytecoder.galleria.domain.repository.ListDisplayPreferencesRepository
import com.bytecoder.galleria.domain.usecase.GetRecentMediaUseCase
import com.bytecoder.galleria.domain.usecase.SetMediaStateUseCase

class RecentViewModelFactory(
    private val getRecentMediaUseCase: GetRecentMediaUseCase,
    private val displayPreferences: ListDisplayPreferencesRepository,
    private val setMediaStateUseCase: SetMediaStateUseCase? = null,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        require(modelClass.isAssignableFrom(RecentViewModel::class.java))
        return RecentViewModel(getRecentMediaUseCase, displayPreferences, setMediaStateUseCase) as T
    }
}
