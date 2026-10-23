package com.bytecoder.galleria.feature.viewer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bytecoder.galleria.domain.model.MediaState
import com.bytecoder.galleria.domain.usecase.GetMediaItemUseCase
import com.bytecoder.galleria.domain.usecase.GetMediaStateCollectionUseCase
import com.bytecoder.galleria.domain.usecase.SetMediaStateUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

class ViewerViewModel(
    mediaId: Long,
    getMediaItem: GetMediaItemUseCase,
    getMediaStateCollection: GetMediaStateCollectionUseCase,
    private val setMediaState: SetMediaStateUseCase,
) : ViewModel() {
    private val _uiState = MutableStateFlow(ViewerUiState())
    val uiState: StateFlow<ViewerUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            combine(
                getMediaItem(mediaId),
                getMediaStateCollection(MediaState.FAVORITE),
            ) { item, favorites -> item to favorites.any { it.id == mediaId } }
                .catch { error -> _uiState.value = ViewerUiState(isLoading = false, errorMessage = error.message) }
                .collect { (item, isFavorite) -> _uiState.value = ViewerUiState(item = item, isLoading = false, isFavorite = isFavorite) }
        }
    }

    fun onEvent(event: ViewerEvent) {
        val item = _uiState.value.item ?: return
        viewModelScope.launch {
            when (event) {
                ViewerEvent.ToggleFavorite -> setMediaState(item.id, MediaState.FAVORITE, !_uiState.value.isFavorite)
                ViewerEvent.Archive -> setMediaState(item.id, MediaState.ARCHIVED, true)
                ViewerEvent.MoveToRecycleBin -> setMediaState(item.id, MediaState.RECYCLE_BIN, true)
                ViewerEvent.Share -> Unit
            }
        }
    }
}
