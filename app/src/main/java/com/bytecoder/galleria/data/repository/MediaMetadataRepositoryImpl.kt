package com.bytecoder.galleria.data.repository

import android.net.Uri
import com.bytecoder.galleria.data.datasource.local.MediaMetadataDataSource
import com.bytecoder.galleria.domain.model.MediaMetadata
import com.bytecoder.galleria.domain.repository.MediaMetadataRepository

class MediaMetadataRepositoryImpl(private val dataSource: MediaMetadataDataSource) : MediaMetadataRepository {
    override suspend fun read(uri: Uri): MediaMetadata = dataSource.read(uri)
}
