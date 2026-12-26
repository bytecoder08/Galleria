package com.bytecoder.galleria.feature.vault

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.bytecoder.galleria.core.clipboard.MediaClipboard
import com.bytecoder.galleria.domain.model.MediaItem
import com.bytecoder.galleria.domain.model.MediaState
import com.bytecoder.galleria.domain.usecase.AddMediaToVaultUseCase
import com.bytecoder.galleria.domain.usecase.GetRecentMediaUseCase
import com.bytecoder.galleria.domain.usecase.ObserveVaultMediaUseCase
import com.bytecoder.galleria.domain.usecase.RemoveMediaFromVaultUseCase
import com.bytecoder.galleria.domain.usecase.SetMediaStateUseCase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class VaultUiState(
    val mediaIds: Set<Long> = emptySet(),
    val media: List<MediaItem> = emptyList(),
    val allMedia: List<MediaItem> = emptyList(),
    val isLoading: Boolean = true,
)

class VaultViewModel(
    observeVaultMedia: ObserveVaultMediaUseCase,
    observeAllDeviceMedia: Flow<List<MediaItem>>,
    getRecentMedia: GetRecentMediaUseCase,
    private val addMediaToVault: AddMediaToVaultUseCase,
    private val removeMediaFromVault: RemoveMediaFromVaultUseCase,
    private val setMediaStateUseCase: SetMediaStateUseCase? = null,
    private val mediaClipboard: MediaClipboard? = null,
) : ViewModel() {
    val uiState: StateFlow<VaultUiState> = combine(
        observeVaultMedia(),
        observeAllDeviceMedia,
        getRecentMedia(),
    ) { ids, deviceMedia, visibleRecent ->
        VaultUiState(
            mediaIds = ids,
            media = deviceMedia.filter { it.id in ids },
            allMedia = visibleRecent,
            isLoading = false,
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        VaultUiState(),
    )

    fun addMedia(mediaId: Long) { viewModelScope.launch { addMediaToVault(mediaId) } }
    fun addMedia(ids: Set<Long>) { viewModelScope.launch { ids.forEach { id -> addMediaToVault(id) } } }

    fun removeMedia(mediaId: Long) { viewModelScope.launch { removeMediaFromVault(mediaId) } }
    fun removeMedia(ids: Set<Long>) { viewModelScope.launch { ids.forEach { id -> removeMediaFromVault(id) } } }

    fun applyMediaState(ids: Set<Long>, state: MediaState) {
        viewModelScope.launch {
            ids.forEach { id -> setMediaStateUseCase?.invoke(id, state, true) }
        }
    }

    fun copyToClipboard(uris: List<Uri>) {
        mediaClipboard?.copy(uris)
    }

    fun cutToClipboard(uris: List<Uri>) {
        mediaClipboard?.cut(uris)
    }
}

class VaultViewModelFactory(
    private val observeVaultMedia: ObserveVaultMediaUseCase,
    private val observeAllDeviceMedia: Flow<List<MediaItem>>,
    private val getRecentMedia: GetRecentMediaUseCase,
    private val addMediaToVault: AddMediaToVaultUseCase,
    private val removeMediaFromVault: RemoveMediaFromVaultUseCase,
    private val setMediaStateUseCase: SetMediaStateUseCase? = null,
    private val mediaClipboard: MediaClipboard? = null,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T = VaultViewModel(
        observeVaultMedia,
        observeAllDeviceMedia,
        getRecentMedia,
        addMediaToVault,
        removeMediaFromVault,
        setMediaStateUseCase,
        mediaClipboard,
    ) as T
}
