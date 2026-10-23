package com.bytecoder.galleria.feature.folders

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.bytecoder.galleria.domain.usecase.GetCollectionMediaUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

data class FolderInformationUiState(
    val isLoading: Boolean = true,
    val itemCount: Int = 0,
    val sizeBytes: Long = 0L,
    val lastModifiedSeconds: Long = 0L,
    val errorMessage: String? = null,
)

class FolderInformationViewModel(
    folderName: String,
    getCollectionMedia: GetCollectionMediaUseCase,
) : ViewModel() {
    private val _uiState = MutableStateFlow(FolderInformationUiState())
    val uiState: StateFlow<FolderInformationUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            getCollectionMedia.inFolder(folderName).catch { error ->
                _uiState.value = FolderInformationUiState(isLoading = false, errorMessage = error.message)
            }.collect { media ->
                _uiState.value = FolderInformationUiState(
                    isLoading = false,
                    itemCount = media.size,
                    sizeBytes = media.sumOf { it.sizeBytes },
                    lastModifiedSeconds = media.maxOfOrNull { it.dateModifiedSeconds } ?: 0L,
                )
            }
        }
    }
}

class FolderInformationViewModelFactory(
    private val folderName: String,
    private val getCollectionMedia: GetCollectionMediaUseCase,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T =
        FolderInformationViewModel(folderName, getCollectionMedia) as T
}
