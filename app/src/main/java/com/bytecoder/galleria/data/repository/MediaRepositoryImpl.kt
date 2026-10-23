package com.bytecoder.galleria.data.repository

import com.bytecoder.galleria.data.datasource.local.MediaStoreDataSource
import com.bytecoder.galleria.data.mapper.MediaItemMapper
import com.bytecoder.galleria.domain.model.MediaItem
import com.bytecoder.galleria.domain.repository.MediaRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import android.net.Uri

class MediaRepositoryImpl(
    private val mediaStoreDataSource: MediaStoreDataSource,
    private val mediaItemMapper: MediaItemMapper,
) : MediaRepository {
    override fun observeRecentMedia(): Flow<List<MediaItem>> =
        mediaStoreDataSource.observeRecentMedia().map { records ->
            records.map(mediaItemMapper::toDomain)
        }.distinctUntilChanged()

    override fun observeMediaInCollection(collectionName: String): Flow<List<MediaItem>> =
        mediaStoreDataSource.observeMediaInCollection(collectionName).map { records ->
            records.map(mediaItemMapper::toDomain)
        }.distinctUntilChanged()

    override fun observeMediaInFolder(folderPath: String): Flow<List<MediaItem>> =
        mediaStoreDataSource.observeMediaInFolder(folderPath).map { records ->
            records.map(mediaItemMapper::toDomain)
        }.distinctUntilChanged()

    override fun searchMedia(query: String): Flow<List<MediaItem>> =
        mediaStoreDataSource.searchMedia(query).map { records ->
            records.map(mediaItemMapper::toDomain)
        }.distinctUntilChanged()

    override suspend fun deleteMedia(uri: Uri): Boolean = mediaStoreDataSource.deleteMedia(uri)
}
