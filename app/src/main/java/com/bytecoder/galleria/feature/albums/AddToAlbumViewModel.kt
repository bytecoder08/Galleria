package com.bytecoder.galleria.feature.albums

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.bytecoder.galleria.domain.model.MediaCollection
import com.bytecoder.galleria.domain.usecase.AddMediaToAlbumUseCase
import com.bytecoder.galleria.domain.usecase.GetAlbumsUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

data class AddToAlbumUiState(
    val isLoading: Boolean = true,
    val albums: List<MediaCollection> = emptyList(),
    val isSaving: Boolean = false,
    val addedAlbum: String? = null,
    val errorMessage: String? = null,
)

class AddToAlbumViewModel(
    getAlbums: GetAlbumsUseCase,
    private val addMediaToAlbum: AddMediaToAlbumUseCase,
) : ViewModel() {
    private val _uiState = MutableStateFlow(AddToAlbumUiState())
    val uiState: StateFlow<AddToAlbumUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            getAlbums().catch { error ->
                _uiState.value = AddToAlbumUiState(isLoading = false, errorMessage = error.message)
            }.collect { albums ->
                _uiState.value = _uiState.value.copy(isLoading = false, albums = albums)
            }
        }
    }

    fun add(mediaIds: Set<Long>, albumName: String) {
        if (mediaIds.isEmpty() || _uiState.value.isSaving) return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isSaving = true, errorMessage = null)
            runCatching { mediaIds.forEach { addMediaToAlbum(albumName, it) } }
                .onSuccess { _uiState.value = _uiState.value.copy(isSaving = false, addedAlbum = albumName) }
                .onFailure { error -> _uiState.value = _uiState.value.copy(isSaving = false, errorMessage = error.message ?: "Unable to add media") }
        }
    }
}

class AddToAlbumViewModelFactory(
    private val getAlbums: GetAlbumsUseCase,
    private val addMediaToAlbum: AddMediaToAlbumUseCase,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T = AddToAlbumViewModel(getAlbums, addMediaToAlbum) as T
}
