package com.bytecoder.galleria.feature.albums

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.bytecoder.galleria.domain.model.MediaCollection
import com.bytecoder.galleria.domain.usecase.GetAlbumsUseCase
import com.bytecoder.galleria.domain.usecase.DeleteAlbumUseCase
import com.bytecoder.galleria.domain.usecase.RenameAlbumUseCase
import com.bytecoder.galleria.domain.repository.ListDisplayPreferencesRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

data class AlbumsUiState(
    val isLoading: Boolean = true,
    val albums: List<MediaCollection> = emptyList(),
    val errorMessage: String? = null,
)

class AlbumsViewModel(
    private val getAlbums: GetAlbumsUseCase,
    private val deleteAlbum: DeleteAlbumUseCase,
    private val renameAlbum: RenameAlbumUseCase,
    private val displayPreferences: ListDisplayPreferencesRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow(AlbumsUiState())
    val uiState: StateFlow<AlbumsUiState> = _uiState.asStateFlow()

    fun initialColumns(): Int = displayPreferences.viewColumns("albums", 3)
    fun initialSort(): String = displayPreferences.sort("albums")
    fun saveColumns(columns: Int) = displayPreferences.saveViewColumns("albums", columns)
    fun saveSort(order: String) = displayPreferences.saveSort("albums", order)

    init {
        viewModelScope.launch {
            getAlbums().catch { error ->
                _uiState.value = AlbumsUiState(isLoading = false, errorMessage = error.message)
            }.collect { albums ->
                _uiState.value = AlbumsUiState(isLoading = false, albums = albums)
            }
        }
    }

    fun delete(title: String) {
        viewModelScope.launch { deleteAlbum(title) }
    }

    fun rename(oldTitle: String, newTitle: String) {
        if (newTitle.isBlank() || oldTitle == newTitle) return
        viewModelScope.launch { renameAlbum(oldTitle, newTitle.trim()) }
    }
}

class AlbumsViewModelFactory(
    private val getAlbums: GetAlbumsUseCase,
    private val deleteAlbum: DeleteAlbumUseCase,
    private val renameAlbum: RenameAlbumUseCase,
    private val displayPreferences: ListDisplayPreferencesRepository,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T = AlbumsViewModel(getAlbums, deleteAlbum, renameAlbum, displayPreferences) as T
}
