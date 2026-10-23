package com.bytecoder.galleria.core.navigation

import com.bytecoder.galleria.domain.model.MediaItem

/** In-memory source context for the currently opened viewer. */
class ViewerSession {
    var items: List<MediaItem> = emptyList()
        private set

    fun open(items: List<MediaItem>) {
        this.items = items
    }
}
