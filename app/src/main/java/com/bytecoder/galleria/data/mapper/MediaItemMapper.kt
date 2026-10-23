package com.bytecoder.galleria.data.mapper

import com.bytecoder.galleria.data.datasource.local.MediaStoreMediaRecord
import com.bytecoder.galleria.domain.model.MediaItem

class MediaItemMapper {
    fun toDomain(record: MediaStoreMediaRecord): MediaItem = MediaItem(
        id = record.id,
        uri = record.uri,
        displayName = record.displayName,
        mimeType = record.mimeType,
        dateAddedSeconds = record.dateAddedSeconds,
        width = record.width,
        height = record.height,
        sizeBytes = record.sizeBytes,
        dateModifiedSeconds = record.dateModifiedSeconds,
        collectionName = record.collectionName,
        durationMs = record.durationMs,
    )
}
