package com.bytecoder.galleria.feature.recent

import com.bytecoder.galleria.domain.model.MediaItem

data class RecentUiState(
    val isLoading: Boolean = false,
    val media: List<MediaItem> = emptyList(),
    val errorMessage: String? = null,
) {
}
