package com.bytecoder.galleria.feature.viewer

import com.bytecoder.galleria.domain.model.MediaItem

data class ViewerUiState(
    val item: MediaItem? = null,
    val isLoading: Boolean = true,
    val isFavorite: Boolean = false,
    val errorMessage: String? = null,
) {
    val title: String get() = item?.displayName ?: "Media"
}
