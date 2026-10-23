package com.bytecoder.galleria.data.repository

import com.bytecoder.galleria.data.datasource.local.MediaStoreCollectionDataSource
import com.bytecoder.galleria.data.datasource.local.CustomAlbumPreferencesDataSource
import com.bytecoder.galleria.data.datasource.local.AlbumMembershipPreferencesDataSource
import com.bytecoder.galleria.data.datasource.local.MediaCollectionRecord
import com.bytecoder.galleria.data.mapper.MediaCollectionMapper
import com.bytecoder.galleria.domain.model.MediaCollection
import com.bytecoder.galleria.domain.repository.MediaCollectionRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged

class MediaCollectionRepositoryImpl(
    private val dataSource: MediaStoreCollectionDataSource,
    private val mapper: MediaCollectionMapper,
    private val customAlbums: CustomAlbumPreferencesDataSource,
    private val membershipDataSource: AlbumMembershipPreferencesDataSource,
    private val mediaRepository: com.bytecoder.galleria.domain.repository.MediaRepository,
) : MediaCollectionRepository {
    override fun observeAlbums(): Flow<List<MediaCollection>> =
        combine(dataSource.observeAlbums(), customAlbums.albums, membershipDataSource.memberships, mediaRepository.observeRecentMedia()) { records, customNames, memberships, media ->
            records.map { mapper.toDomain(it, "album") } + customNames.map { name ->
                val ids = memberships[name.lowercase()].orEmpty()
                val cover = media.firstOrNull { it.id in ids }?.uri
                mapper.toDomain(
                    MediaCollectionRecord(id = "custom:${name.lowercase()}", title = name, itemCount = ids.size, thumbnailUri = cover),
                    "album",
                )
            }
        }.map { collections -> collections.distinctBy { it.id }.sortedBy { it.title.lowercase() } }
            .distinctUntilChanged()

    override fun observeFolders(parentPath: String?): Flow<List<MediaCollection>> =
        dataSource.observeFolders(parentPath).map { records -> records.map { mapper.toDomain(it, "folder") } }.distinctUntilChanged()

    override suspend fun createAlbum(name: String) = customAlbums.createAlbum(name)
    override suspend fun renameAlbum(oldName: String, newName: String) {
        customAlbums.renameAlbum(oldName, newName)
        membershipDataSource.renameAlbum(oldName, newName)
    }

    override suspend fun deleteAlbum(name: String) {
        customAlbums.deleteAlbum(name)
        membershipDataSource.deleteAlbum(name)
    }
}
