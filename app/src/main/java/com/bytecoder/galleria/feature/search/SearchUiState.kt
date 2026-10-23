package com.bytecoder.galleria.feature.search

import com.bytecoder.galleria.domain.model.MediaItem
import com.bytecoder.galleria.domain.model.MediaCollection

data class SearchUiState(
    val query: String = "",
    val recentSearches: List<String> = emptyList(),
    val isLoading: Boolean = false,
    val results: List<MediaItem> = emptyList(),
    val albums: List<MediaCollection> = emptyList(),
    val folders: List<MediaCollection> = emptyList(),
    val errorMessage: String? = null,
)
