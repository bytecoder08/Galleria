package com.bytecoder.galleria.feature.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.bytecoder.galleria.domain.model.MediaItem
import com.bytecoder.galleria.domain.model.MediaState
import com.bytecoder.galleria.domain.usecase.GetMediaStateCollectionUseCase
import com.bytecoder.galleria.domain.usecase.SetMediaStateUseCase
import com.bytecoder.galleria.domain.usecase.PermanentlyDeleteMediaUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

data class LibraryUiState(
    val isLoading: Boolean = true,
    val media: List<MediaItem> = emptyList(),
    val errorMessage: String? = null,
)

class LibraryViewModel(
    state: MediaState,
    getCollection: GetMediaStateCollectionUseCase,
    private val setMediaState: SetMediaStateUseCase,
    private val permanentlyDeleteMedia: PermanentlyDeleteMediaUseCase,
) : ViewModel() {
    private val _uiState = MutableStateFlow(LibraryUiState())
    val uiState: StateFlow<LibraryUiState> = _uiState.asStateFlow()

    fun restore(itemId: Long) {
        viewModelScope.launch { setMediaState(itemId, MediaState.RECYCLE_BIN, false) }
    }

    fun clearRecycleBinStates(ids: Collection<Long>) {
        viewModelScope.launch {
            ids.forEach { id -> setMediaState(id, MediaState.RECYCLE_BIN, false) }
        }
    }

    fun permanentlyDelete(id: Long, uri: android.net.Uri) {
        viewModelScope.launch {
            if (permanentlyDeleteMedia(uri)) {
                setMediaState(id, MediaState.RECYCLE_BIN, false)
            }
        }
    }

    fun emptyRecycleBin() {
        val currentMedia = _uiState.value.media
        viewModelScope.launch {
            currentMedia.forEach { item ->
                if (permanentlyDeleteMedia(item.uri)) {
                    setMediaState(item.id, MediaState.RECYCLE_BIN, false)
                }
            }
        }
    }

    init {
        viewModelScope.launch {
            getCollection(state).catch { error ->
                _uiState.value = LibraryUiState(isLoading = false, errorMessage = error.message)
            }.collect { media ->
                _uiState.value = LibraryUiState(isLoading = false, media = media)
            }
        }
    }
}

class LibraryViewModelFactory(
    private val state: MediaState,
    private val getCollection: GetMediaStateCollectionUseCase,
    private val setMediaState: SetMediaStateUseCase,
    private val permanentlyDeleteMedia: PermanentlyDeleteMediaUseCase,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T = LibraryViewModel(state, getCollection, setMediaState, permanentlyDeleteMedia) as T
}
