package com.bytecoder.galleria.feature.recent

import android.net.Uri
import com.bytecoder.galleria.domain.model.MediaItem
import com.bytecoder.galleria.domain.model.MediaState

sealed interface RecentEvent {
    data object Refresh : RecentEvent
    data class SortChanged(val order: String) : RecentEvent
    data class MediaClicked(val media: MediaItem) : RecentEvent
    data class ApplyMediaState(val ids: Set<Long>, val state: MediaState) : RecentEvent
    data class CopyToClipboard(val uris: List<Uri>) : RecentEvent
    data class CutToClipboard(val uris: List<Uri>) : RecentEvent
}
