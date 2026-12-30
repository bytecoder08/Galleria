package com.bytecoder.galleria.core.navigation

import com.bytecoder.galleria.domain.model.MediaItem
import com.bytecoder.galleria.domain.model.SmartAlbumCategory

/** In-memory source context for the currently opened viewer. */
class ViewerSession {
    var items: List<MediaItem> = emptyList()
        private set

    var sourceSmartAlbum: SmartAlbumCategory? = null
        private set

    fun open(items: List<MediaItem>, sourceSmartAlbum: SmartAlbumCategory? = null) {
        this.items = items
        this.sourceSmartAlbum = sourceSmartAlbum
    }
}
