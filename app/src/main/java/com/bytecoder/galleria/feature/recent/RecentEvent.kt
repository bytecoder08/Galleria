package com.bytecoder.galleria.feature.recent

sealed interface RecentEvent {
    data object Refresh : RecentEvent
    data class SortChanged(val order: String) : RecentEvent
    data class MediaClicked(val media: com.bytecoder.galleria.domain.model.MediaItem) : RecentEvent
}
