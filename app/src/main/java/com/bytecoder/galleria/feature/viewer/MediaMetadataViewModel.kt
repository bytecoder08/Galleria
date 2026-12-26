package com.bytecoder.galleria.feature.viewer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.bytecoder.galleria.domain.model.MediaItem
import com.bytecoder.galleria.domain.model.MediaMetadata
import com.bytecoder.galleria.domain.usecase.GetMediaItemUseCase
import com.bytecoder.galleria.domain.usecase.GetMediaMetadataUseCase
import com.bytecoder.galleria.domain.usecase.SetWallpaperUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class MediaMetadataUiState(
    val isLoading: Boolean = true,
    val item: MediaItem? = null,
    val metadata: MediaMetadata = MediaMetadata(),
    val errorMessage: String? = null,
)

class MediaMetadataViewModel(
    mediaId: Long,
    getMediaItem: GetMediaItemUseCase,
    private val getMediaMetadata: GetMediaMetadataUseCase,
    private val setWallpaperUseCase: SetWallpaperUseCase? = null,
) : ViewModel() {
    private val _uiState = MutableStateFlow(MediaMetadataUiState())
    val uiState: StateFlow<MediaMetadataUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            getMediaItem(mediaId).collect { item ->
                val metadata = item?.let { getMediaMetadata(it.uri) } ?: MediaMetadata()
                _uiState.value = MediaMetadataUiState(isLoading = false, item = item, metadata = metadata)
            }
        }
    }

    fun setWallpaper(uriString: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val success = setWallpaperUseCase?.invoke(uriString) ?: false
            onResult(success)
        }
    }
}

class MediaMetadataViewModelFactory(
    private val mediaId: Long,
    private val getMediaItem: GetMediaItemUseCase,
    private val getMediaMetadata: GetMediaMetadataUseCase,
    private val setWallpaperUseCase: SetWallpaperUseCase? = null,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T =
        MediaMetadataViewModel(mediaId, getMediaItem, getMediaMetadata, setWallpaperUseCase) as T
}
