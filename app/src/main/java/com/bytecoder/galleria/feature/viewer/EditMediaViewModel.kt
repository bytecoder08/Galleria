package com.bytecoder.galleria.feature.viewer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.bytecoder.galleria.domain.model.MediaItem
import com.bytecoder.galleria.domain.usecase.ExportEditedImageUseCase
import com.bytecoder.galleria.domain.usecase.GetMediaItemUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class EditMediaUiState(
    val item: MediaItem? = null,
    val brightness: Float = 0.5f,
    val contrast: Float = 0.5f,
    val rotationDegrees: Int = 0,
    val flipHorizontal: Boolean = false,
    val isLoading: Boolean = true,
    val isSaving: Boolean = false,
    val saved: Boolean = false,
    val errorMessage: String? = null,
)

sealed interface EditMediaEvent {
    data class BrightnessChanged(val value: Float) : EditMediaEvent
    data class ContrastChanged(val value: Float) : EditMediaEvent
    data object RotateLeft : EditMediaEvent
    data object RotateRight : EditMediaEvent
    data object ToggleFlipHorizontal : EditMediaEvent
    data object Reset : EditMediaEvent
    data object Save : EditMediaEvent
}

class EditMediaViewModel(
    mediaId: Long,
    getMediaItem: GetMediaItemUseCase,
    private val exportEditedImage: ExportEditedImageUseCase,
) : ViewModel() {
    private val _uiState = MutableStateFlow(EditMediaUiState())
    val uiState: StateFlow<EditMediaUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            getMediaItem(mediaId).collect { item ->
                _uiState.value = _uiState.value.copy(item = item, isLoading = false)
            }
        }
    }

    fun onEvent(event: EditMediaEvent) {
        when (event) {
            is EditMediaEvent.BrightnessChanged -> _uiState.value = _uiState.value.copy(brightness = event.value, saved = false, errorMessage = null)
            is EditMediaEvent.ContrastChanged -> _uiState.value = _uiState.value.copy(contrast = event.value, saved = false, errorMessage = null)
            EditMediaEvent.RotateLeft -> _uiState.value = _uiState.value.copy(rotationDegrees = (_uiState.value.rotationDegrees - 90) % 360, saved = false, errorMessage = null)
            EditMediaEvent.RotateRight -> _uiState.value = _uiState.value.copy(rotationDegrees = (_uiState.value.rotationDegrees + 90) % 360, saved = false, errorMessage = null)
            EditMediaEvent.ToggleFlipHorizontal -> _uiState.value = _uiState.value.copy(flipHorizontal = !_uiState.value.flipHorizontal, saved = false, errorMessage = null)
            EditMediaEvent.Reset -> _uiState.value = _uiState.value.copy(brightness = 0.5f, contrast = 0.5f, rotationDegrees = 0, flipHorizontal = false, saved = false, errorMessage = null)
            EditMediaEvent.Save -> save()
        }
    }

    private fun save() {
        val current = _uiState.value
        val item = current.item ?: return
        if (current.isSaving) return
        _uiState.value = current.copy(isSaving = true, errorMessage = null)
        viewModelScope.launch {
            val output = exportEditedImage(item.uri, current.brightness, current.contrast, current.rotationDegrees, current.flipHorizontal)
            _uiState.value = _uiState.value.copy(
                isSaving = false,
                saved = output != null,
                errorMessage = if (output == null) "The edited copy could not be saved. Check storage access and try again." else null,
            )
        }
    }
}

class EditMediaViewModelFactory(
    private val mediaId: Long,
    private val getMediaItem: GetMediaItemUseCase,
    private val exportEditedImage: ExportEditedImageUseCase,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T = EditMediaViewModel(mediaId, getMediaItem, exportEditedImage) as T
}
