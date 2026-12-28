package com.bytecoder.galleria.data.mapper

import com.bytecoder.galleria.data.datasource.local.MediaCollectionRecord
import com.bytecoder.galleria.domain.model.MediaCollection

class MediaCollectionMapper {
    fun toDomain(record: MediaCollectionRecord, kind: String): MediaCollection = MediaCollection(
        id = record.id,
        title = record.title,
        subtitle = "${record.itemCount} items · $kind",
        itemCount = record.itemCount,
        thumbnailUri = record.thumbnailUri,
        path = record.path,
        thumbnailIsVideo = record.thumbnailIsVideo,
    )
}
