package com.bytecoder.galleria.feature.albums

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.bytecoder.galleria.core.clipboard.MediaClipboard
import com.bytecoder.galleria.domain.model.MediaItem
import com.bytecoder.galleria.domain.model.MediaState
import com.bytecoder.galleria.domain.usecase.GetAlbumMediaUseCase
import com.bytecoder.galleria.domain.usecase.GetCollectionMediaUseCase
import com.bytecoder.galleria.domain.usecase.SetMediaStateUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

data class AlbumDetailUiState(
    val isLoading: Boolean = true,
    val media: List<MediaItem> = emptyList(),
    val errorMessage: String? = null,
)

class AlbumDetailViewModel(
    private val albumName: String,
    private val getCollectionMedia: GetCollectionMediaUseCase,
    private val getAlbumMedia: GetAlbumMediaUseCase,
    private val setMediaStateUseCase: SetMediaStateUseCase? = null,
    private val mediaClipboard: MediaClipboard? = null,
) : ViewModel() {
    private val _uiState = MutableStateFlow(AlbumDetailUiState())
    val uiState: StateFlow<AlbumDetailUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            kotlinx.coroutines.flow.combine(getCollectionMedia(albumName), getAlbumMedia(albumName)) { deviceMedia, customMedia ->
                if (deviceMedia.isNotEmpty()) deviceMedia else customMedia
            }.catch { error ->
                _uiState.value = AlbumDetailUiState(isLoading = false, errorMessage = error.message)
            }.collect { media ->
                _uiState.value = AlbumDetailUiState(isLoading = false, media = media)
            }
        }
    }

    fun applyMediaState(ids: Set<Long>, state: MediaState) {
        viewModelScope.launch {
            ids.forEach { id ->
                setMediaStateUseCase?.invoke(id, state, true)
            }
        }
    }

    fun copyToClipboard(uris: List<Uri>) {
        mediaClipboard?.copy(uris)
    }

    fun cutToClipboard(uris: List<Uri>) {
        mediaClipboard?.cut(uris)
    }
}

class AlbumDetailViewModelFactory(
    private val albumName: String,
    private val getCollectionMedia: GetCollectionMediaUseCase,
    private val getAlbumMedia: GetAlbumMediaUseCase,
    private val setMediaStateUseCase: SetMediaStateUseCase? = null,
    private val mediaClipboard: MediaClipboard? = null,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T =
        AlbumDetailViewModel(albumName, getCollectionMedia, getAlbumMedia, setMediaStateUseCase, mediaClipboard) as T
}
