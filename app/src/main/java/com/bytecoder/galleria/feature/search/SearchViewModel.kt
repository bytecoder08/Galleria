package com.bytecoder.galleria.feature.search

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.bytecoder.galleria.core.clipboard.MediaClipboard
import com.bytecoder.galleria.domain.model.MediaCollection
import com.bytecoder.galleria.domain.model.MediaItem
import com.bytecoder.galleria.domain.model.MediaState
import com.bytecoder.galleria.domain.usecase.ClearRecentSearchesUseCase
import com.bytecoder.galleria.domain.usecase.GetAlbumsUseCase
import com.bytecoder.galleria.domain.usecase.GetRecentSearchesUseCase
import com.bytecoder.galleria.domain.usecase.RemoveRecentSearchUseCase
import com.bytecoder.galleria.domain.usecase.SaveRecentSearchUseCase
import com.bytecoder.galleria.domain.usecase.SearchMediaUseCase
import com.bytecoder.galleria.domain.usecase.SetMediaStateUseCase
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class SearchViewModel(
    private val searchMedia: SearchMediaUseCase,
    private val getRecentSearches: GetRecentSearchesUseCase,
    private val saveRecentSearch: SaveRecentSearchUseCase,
    private val removeRecentSearch: RemoveRecentSearchUseCase,
    private val clearRecentSearches: ClearRecentSearchesUseCase,
    private val getAlbums: GetAlbumsUseCase,
    private val setMediaStateUseCase: SetMediaStateUseCase? = null,
    private val mediaClipboard: MediaClipboard? = null,
) : ViewModel() {
    private val _uiState = MutableStateFlow(SearchUiState())
    val uiState: StateFlow<SearchUiState> = _uiState.asStateFlow()
    private var searchJob: Job? = null
    private var latestResults: List<MediaItem> = emptyList()
    private var selectedType = "All"
    private var selectedDateRange = "Any time"
    private var selectedLocation = "Any location"
    private var selectedPerson = "Any person"
    private var selectedTag = "Any tag"

    init {
        _uiState.value = _uiState.value.copy(recentSearches = getRecentSearches())
        viewModelScope.launch {
            getAlbums().catch { }.collectLatest { albums ->
                _uiState.value = _uiState.value.copy(albums = albums)
            }
        }
    }

    fun applyMediaState(ids: Set<Long>, state: MediaState) {
        viewModelScope.launch {
            ids.forEach { id -> setMediaStateUseCase?.invoke(id, state, true) }
        }
    }

    fun copyToClipboard(uris: List<Uri>) {
        mediaClipboard?.copy(uris)
    }

    fun cutToClipboard(uris: List<Uri>) {
        mediaClipboard?.cut(uris)
    }

    fun onEvent(event: SearchEvent) {
        when (event) {
            is SearchEvent.QueryChanged -> updateQuery(event.value)
            is SearchEvent.RecentSearchSelected -> updateQuery(event.value)
            is SearchEvent.FiltersChanged -> {
                selectedType = event.type
                selectedDateRange = event.dateRange
                selectedLocation = event.location
                selectedPerson = event.person
                selectedTag = event.tag
                _uiState.value = _uiState.value.copy(results = filterResults(latestResults))
            }
            is SearchEvent.RecentSearchRemoved -> {
                removeRecentSearch(event.value)
                _uiState.value = _uiState.value.copy(recentSearches = getRecentSearches())
            }
            SearchEvent.RecentSearchesCleared -> {
                clearRecentSearches()
                _uiState.value = _uiState.value.copy(recentSearches = emptyList())
            }
        }
    }

    private fun updateQuery(query: String) {
        _uiState.value = _uiState.value.copy(query = query, errorMessage = null)
        searchJob?.cancel()
        if (query.isBlank()) {
            _uiState.value = _uiState.value.copy(isLoading = false, results = emptyList())
            return
        }
        searchJob = viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            searchMedia(query).catch { error ->
                _uiState.value = _uiState.value.copy(isLoading = false, errorMessage = error.message ?: "Search is unavailable")
            }.collectLatest { results ->
                latestResults = results
                if (query.isNotBlank()) {
                    saveRecentSearch(query)
                    _uiState.value = _uiState.value.copy(recentSearches = getRecentSearches())
                }
                _uiState.value = _uiState.value.copy(isLoading = false, results = filterResults(results))
            }
        }
    }

    private fun filterResults(results: List<MediaItem>): List<MediaItem> {
        val nowSeconds = System.currentTimeMillis() / 1000L
        val rangeSeconds = when (selectedDateRange) {
            "This month" -> 31L * 24L * 60L * 60L
            "This year" -> 366L * 24L * 60L * 60L
            else -> Long.MAX_VALUE
        }
        return results.filter { item ->
            val typeMatches = when (selectedType) {
                "Photos" -> item.mimeType?.startsWith("image/") == true
                "Videos" -> item.mimeType?.startsWith("video/") == true
                else -> true
            }
            val dateMatches = nowSeconds - item.dateAddedSeconds <= rangeSeconds
            val personMatches = when (selectedPerson) {
                "People albums", "Unidentified" -> item.height > 0 && item.height >= item.width
                else -> true
            }
            val tagMatches = when (selectedTag) {
                "Screenshots" -> item.displayName.contains("screenshot", ignoreCase = true) || item.uri.toString().contains("screenshot", ignoreCase = true)
                else -> true
            }
            typeMatches && dateMatches && personMatches && tagMatches
        }
    }
}

class SearchViewModelFactory(
    private val searchMedia: SearchMediaUseCase,
    private val getRecentSearches: GetRecentSearchesUseCase,
    private val saveRecentSearch: SaveRecentSearchUseCase,
    private val removeRecentSearch: RemoveRecentSearchUseCase,
    private val clearRecentSearches: ClearRecentSearchesUseCase,
    private val getAlbums: GetAlbumsUseCase,
    private val setMediaStateUseCase: SetMediaStateUseCase? = null,
    private val mediaClipboard: MediaClipboard? = null,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T = SearchViewModel(
        searchMedia, getRecentSearches, saveRecentSearch, removeRecentSearch, clearRecentSearches, getAlbums, setMediaStateUseCase, mediaClipboard
    ) as T
}
