package com.bytecoder.galleria.feature.vault

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.bytecoder.galleria.domain.usecase.ObserveVaultMediaUseCase
import com.bytecoder.galleria.domain.usecase.GetRecentMediaUseCase
import com.bytecoder.galleria.domain.usecase.AddMediaToVaultUseCase
import com.bytecoder.galleria.domain.usecase.RemoveMediaFromVaultUseCase
import com.bytecoder.galleria.domain.model.MediaItem
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class VaultUiState(val mediaIds: Set<Long> = emptySet(), val media: List<MediaItem> = emptyList(), val allMedia: List<MediaItem> = emptyList(), val isLoading: Boolean = true)

class VaultViewModel(
    observeVaultMedia: ObserveVaultMediaUseCase,
    getRecentMedia: GetRecentMediaUseCase,
    private val addMediaToVault: AddMediaToVaultUseCase,
    private val removeMediaFromVault: RemoveMediaFromVaultUseCase,
) : ViewModel() {
    val uiState: StateFlow<VaultUiState> = combine(observeVaultMedia(), getRecentMedia()) { ids, media ->
        VaultUiState(mediaIds = ids, media = media.filter { it.id in ids }, allMedia = media, isLoading = false)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        VaultUiState(),
    )

    fun addMedia(mediaId: Long) { viewModelScope.launch { addMediaToVault(mediaId) } }
    fun removeMedia(mediaId: Long) { viewModelScope.launch { removeMediaFromVault(mediaId) } }
}

class VaultViewModelFactory(
    private val observeVaultMedia: ObserveVaultMediaUseCase,
    private val getRecentMedia: GetRecentMediaUseCase,
    private val addMediaToVault: AddMediaToVaultUseCase,
    private val removeMediaFromVault: RemoveMediaFromVaultUseCase,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T = VaultViewModel(observeVaultMedia, getRecentMedia, addMediaToVault, removeMediaFromVault) as T
}
