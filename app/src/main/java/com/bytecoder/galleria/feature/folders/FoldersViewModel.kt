package com.bytecoder.galleria.feature.folders

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.bytecoder.galleria.domain.model.MediaCollection
import com.bytecoder.galleria.domain.usecase.GetFoldersUseCase
import com.bytecoder.galleria.domain.repository.ListDisplayPreferencesRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import kotlinx.coroutines.Job

data class FoldersUiState(
    val isLoading: Boolean = true,
    val folders: List<MediaCollection> = emptyList(),
    val errorMessage: String? = null,
)

class FoldersViewModel(
    private val getFolders: GetFoldersUseCase,
    private val displayPreferences: ListDisplayPreferencesRepository,
    private val parentPath: String? = null,
) : ViewModel() {
    private val _uiState = MutableStateFlow(FoldersUiState())
    val uiState: StateFlow<FoldersUiState> = _uiState.asStateFlow()
    private var loadJob: Job? = null
    private val folderSortOptions = setOf("Largest size", "Smallest size", "Name (A → Z)", "Name (Z → A)")
    fun initialSort(): String = displayPreferences.sort("folders", "Name (A → Z)").takeIf(folderSortOptions::contains) ?: "Name (A → Z)"
    fun saveSort(order: String) = displayPreferences.saveSort("folders", order)
    fun reload() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _uiState.value = FoldersUiState(isLoading = true)
            getFolders(parentPath).catch { error ->
                _uiState.value = FoldersUiState(isLoading = false, errorMessage = error.message ?: "Unable to read device folders")
            }.collect { folders ->
                _uiState.value = FoldersUiState(isLoading = false, folders = folders)
            }
        }
    }

    init {
        reload()
    }
}

class FoldersViewModelFactory(
    private val getFolders: GetFoldersUseCase,
    private val displayPreferences: ListDisplayPreferencesRepository,
    private val parentPath: String? = null,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T = FoldersViewModel(getFolders, displayPreferences, parentPath) as T
}
