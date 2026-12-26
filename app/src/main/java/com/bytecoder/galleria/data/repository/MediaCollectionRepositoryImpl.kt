package com.bytecoder.galleria.data.repository

import com.bytecoder.galleria.data.datasource.local.AlbumMembershipPreferencesDataSource
import com.bytecoder.galleria.data.datasource.local.CustomAlbumPreferencesDataSource
import com.bytecoder.galleria.data.datasource.local.MediaCollectionRecord
import com.bytecoder.galleria.data.datasource.local.MediaStoreCollectionDataSource
import com.bytecoder.galleria.data.mapper.MediaCollectionMapper
import com.bytecoder.galleria.domain.model.MediaCollection
import com.bytecoder.galleria.domain.repository.MediaCollectionRepository
import com.bytecoder.galleria.domain.repository.MediaRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.shareIn

class MediaCollectionRepositoryImpl(
    private val dataSource: MediaStoreCollectionDataSource,
    private val mapper: MediaCollectionMapper,
    private val customAlbums: CustomAlbumPreferencesDataSource,
    private val membershipDataSource: AlbumMembershipPreferencesDataSource,
    mediaRepository: MediaRepository,
    scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
) : MediaCollectionRepository {
    private val sharedAlbums: Flow<List<MediaCollection>> =
        combine(
            dataSource.observeAlbums(),
            customAlbums.albums,
            membershipDataSource.memberships,
            mediaRepository.observeRecentMedia(),
        ) { records, customNames, memberships, media ->
            val albumCollections = records.map { mapper.toDomain(it, "album") }

            val customCollections = customNames.map { name ->
                val ids = memberships[name.lowercase()].orEmpty()
                val cover = media.firstOrNull { it.id in ids }?.uri
                mapper.toDomain(
                    MediaCollectionRecord(id = "custom:${name.lowercase()}", title = name, itemCount = ids.size, thumbnailUri = cover),
                    "album",
                )
            }

            val memories = media.take(30)
            val people = media.filter { it.height > 0 && it.height >= it.width }
            val places = media.filter { it.mimeType?.startsWith("image/") == true }

            val smartCollections = listOf(
                MediaCollection("ai:memories", "Memories", "Revisit special moments", memories.size, memories.firstOrNull()?.uri),
                MediaCollection("ai:people", "People", "Browse memories by person", people.size, people.firstOrNull()?.uri),
                MediaCollection("ai:places", "Places", "Browse memories by location", places.size, places.firstOrNull()?.uri),
            )

            (albumCollections + customCollections + smartCollections)
        }.map { collections -> collections.distinctBy { it.id }.sortedBy { it.title.lowercase() } }
            .distinctUntilChanged()
            .shareIn(
                scope = scope,
                started = SharingStarted.WhileSubscribed(stopTimeoutMillis = 5_000L),
                replay = 1,
            )

    override fun observeAlbums(): Flow<List<MediaCollection>> = sharedAlbums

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
