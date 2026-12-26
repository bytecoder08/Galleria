package com.bytecoder.galleria.feature.library

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.bytecoder.galleria.core.clipboard.MediaClipboard
import com.bytecoder.galleria.core.clipboard.PendingMediaOperation
import com.bytecoder.galleria.domain.model.MediaItem
import com.bytecoder.galleria.domain.model.MediaState
import com.bytecoder.galleria.domain.usecase.CopyMediaToFolderUseCase
import com.bytecoder.galleria.domain.usecase.GetCollectionMediaUseCase
import com.bytecoder.galleria.domain.usecase.MoveMediaToFolderUseCase
import com.bytecoder.galleria.domain.usecase.SetMediaStateUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

data class CollectionUiState(
    val isLoading: Boolean = true,
    val media: List<MediaItem> = emptyList(),
    val errorMessage: String? = null,
)

class CollectionViewModel(
    title: String,
    getCollectionMedia: GetCollectionMediaUseCase,
    private val setMediaStateUseCase: SetMediaStateUseCase? = null,
    private val mediaClipboard: MediaClipboard? = null,
    private val copyMediaToFolderUseCase: CopyMediaToFolderUseCase? = null,
    private val moveMediaToFolderUseCase: MoveMediaToFolderUseCase? = null,
    private val folderPath: String? = null,
) : ViewModel() {
    private val _uiState = MutableStateFlow(CollectionUiState())
    val uiState: StateFlow<CollectionUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            (folderPath?.let(getCollectionMedia::inFolder) ?: getCollectionMedia(title)).catch { error ->
                _uiState.value = CollectionUiState(isLoading = false, errorMessage = error.message)
            }.collect { media ->
                _uiState.value = CollectionUiState(isLoading = false, media = media)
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

    fun pasteClipboard(pending: PendingMediaOperation, targetFolderPath: String, onFinished: () -> Unit) {
        viewModelScope.launch {
            val results = pending.sources.map { source ->
                if (pending.cut) {
                    moveMediaToFolderUseCase?.invoke(source, targetFolderPath)
                } else {
                    copyMediaToFolderUseCase?.invoke(source, targetFolderPath)
                }
            }
            if (results.all { result -> result != null }) {
                mediaClipboard?.clear()
            }
            onFinished()
        }
    }
}

class CollectionViewModelFactory(
    private val title: String,
    private val getCollectionMedia: GetCollectionMediaUseCase,
    private val setMediaStateUseCase: SetMediaStateUseCase? = null,
    private val mediaClipboard: MediaClipboard? = null,
    private val copyMediaToFolderUseCase: CopyMediaToFolderUseCase? = null,
    private val moveMediaToFolderUseCase: MoveMediaToFolderUseCase? = null,
    private val folderPath: String? = null,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T =
        CollectionViewModel(
            title,
            getCollectionMedia,
            setMediaStateUseCase,
            mediaClipboard,
            copyMediaToFolderUseCase,
            moveMediaToFolderUseCase,
            folderPath,
        ) as T
}
