package com.bytecoder.galleria.feature.search

import com.bytecoder.galleria.domain.model.MediaCollection
import com.bytecoder.galleria.domain.model.MediaItem

data class SearchUiState(
    val query: String = "",
    val recentSearches: List<String> = emptyList(),
    val isLoading: Boolean = false,
    val results: List<MediaItem> = emptyList(),
    val albums: List<MediaCollection> = emptyList(),
    val errorMessage: String? = null,
)
