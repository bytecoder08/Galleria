package com.bytecoder.galleria.feature.settings.storage

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.bytecoder.galleria.domain.model.StorageSummary
import com.bytecoder.galleria.domain.usecase.GetStorageSummaryUseCase
import com.bytecoder.galleria.domain.model.DuplicateSummary
import com.bytecoder.galleria.domain.usecase.FindDuplicatesUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

data class StorageAnalyzerUiState(
    val isLoading: Boolean = true,
    val summary: StorageSummary? = null,
    val duplicates: DuplicateSummary? = null,
    val errorMessage: String? = null,
)

class StorageAnalyzerViewModel(
    private val getStorageSummary: GetStorageSummaryUseCase,
    private val findDuplicates: FindDuplicatesUseCase,
) : ViewModel() {
    private val _uiState = MutableStateFlow(StorageAnalyzerUiState())
    val uiState: StateFlow<StorageAnalyzerUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            combine(getStorageSummary(), findDuplicates()) { summary, duplicates -> summary to duplicates }
                .catch { error ->
                _uiState.value = StorageAnalyzerUiState(isLoading = false, errorMessage = error.message)
            }.collect { (summary, duplicates) ->
                _uiState.value = StorageAnalyzerUiState(isLoading = false, summary = summary, duplicates = duplicates)
            }
        }
    }
}

class StorageAnalyzerViewModelFactory(
    private val getStorageSummary: GetStorageSummaryUseCase,
    private val findDuplicates: FindDuplicatesUseCase,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T = StorageAnalyzerViewModel(getStorageSummary, findDuplicates) as T
}
