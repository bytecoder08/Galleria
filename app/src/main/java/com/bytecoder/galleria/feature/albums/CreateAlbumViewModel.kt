package com.bytecoder.galleria.feature.albums

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.bytecoder.galleria.domain.usecase.CreateAlbumUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class CreateAlbumUiState(
    val isSaving: Boolean = false,
    val createdName: String? = null,
    val errorMessage: String? = null,
)

class CreateAlbumViewModel(private val createAlbum: CreateAlbumUseCase) : ViewModel() {
    private val _uiState = MutableStateFlow(CreateAlbumUiState())
    val uiState: StateFlow<CreateAlbumUiState> = _uiState.asStateFlow()

    fun create(name: String) {
        val normalized = name.trim()
        if (normalized.isBlank() || _uiState.value.isSaving) return
        viewModelScope.launch {
            _uiState.value = CreateAlbumUiState(isSaving = true)
            runCatching { createAlbum(normalized) }
                .onSuccess { _uiState.value = CreateAlbumUiState(createdName = normalized) }
                .onFailure { error -> _uiState.value = CreateAlbumUiState(errorMessage = error.message ?: "Unable to create album") }
        }
    }

    fun reset() {
        _uiState.value = CreateAlbumUiState()
    }
}

class CreateAlbumViewModelFactory(private val createAlbum: CreateAlbumUseCase) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T = CreateAlbumViewModel(createAlbum) as T
}
