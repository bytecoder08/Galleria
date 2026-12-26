package com.bytecoder.galleria.feature.recent

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bytecoder.galleria.core.clipboard.MediaClipboard
import com.bytecoder.galleria.domain.model.MediaItem
import com.bytecoder.galleria.domain.repository.ListDisplayPreferencesRepository
import com.bytecoder.galleria.domain.usecase.GetRecentMediaUseCase
import com.bytecoder.galleria.domain.usecase.SetMediaStateUseCase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class RecentViewModel(
    private val getRecentMediaUseCase: GetRecentMediaUseCase,
    private val displayPreferences: ListDisplayPreferencesRepository,
    private val setMediaStateUseCase: SetMediaStateUseCase? = null,
    private val mediaClipboard: MediaClipboard? = null,
) : ViewModel() {
    private val _uiState = MutableStateFlow(RecentUiState(isLoading = true))
    val uiState: StateFlow<RecentUiState> = _uiState.asStateFlow()
    private var observeMediaJob: Job? = null
    private var latestMedia: List<MediaItem> = emptyList()
    private var sortOrder: String = "Newest first"

    fun initialColumns(): Int = displayPreferences.viewColumns("recent")
    fun initialSort(): String = displayPreferences.sort("recent")
    fun saveColumns(columns: Int) = displayPreferences.saveViewColumns("recent", columns)
    fun saveSort(order: String) = displayPreferences.saveSort("recent", order)

    init {
        refresh()
    }

    fun onEvent(event: RecentEvent) {
        when (event) {
            RecentEvent.Refresh -> refresh()
            is RecentEvent.SortChanged -> {
                sortOrder = event.order
                _uiState.value = _uiState.value.copy(media = sortMedia(latestMedia))
            }
            is RecentEvent.MediaClicked -> Unit
            is RecentEvent.ApplyMediaState -> {
                viewModelScope.launch {
                    event.ids.forEach { id ->
                        setMediaStateUseCase?.invoke(id, event.state, true)
                    }
                }
            }
            is RecentEvent.CopyToClipboard -> {
                mediaClipboard?.copy(event.uris)
            }
            is RecentEvent.CutToClipboard -> {
                mediaClipboard?.cut(event.uris)
            }
        }
    }

    private fun refresh() {
        observeMediaJob?.cancel()
        observeMediaJob = viewModelScope.launch {
            _uiState.value = RecentUiState(isLoading = true)
            try {
                getRecentMediaUseCase()
                    .collectLatest { media ->
                        latestMedia = media
                        _uiState.value = RecentUiState(media = sortMedia(media))
                    }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Throwable) {
                _uiState.value = RecentUiState(
                    errorMessage = error.message ?: "Media access is unavailable",
                )
            }
        }
    }

    private fun sortMedia(media: List<MediaItem>): List<MediaItem> = when (sortOrder) {
        "Oldest first" -> media.sortedBy { it.dateAddedSeconds }
        "Largest size" -> media.sortedByDescending { it.sizeBytes }
        "Smallest size" -> media.sortedBy { it.sizeBytes }
        "Name (A → Z)" -> media.sortedBy { it.displayName.lowercase() }
        "Name (Z → A)" -> media.sortedByDescending { it.displayName.lowercase() }
        else -> media.sortedByDescending { it.dateAddedSeconds }
    }
}
