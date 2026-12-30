package com.bytecoder.galleria.data.repository

import com.bytecoder.galleria.data.datasource.local.AlbumMembershipPreferencesDataSource
import com.bytecoder.galleria.data.datasource.local.CustomAlbumPreferencesDataSource
import com.bytecoder.galleria.data.datasource.local.MediaCollectionRecord
import com.bytecoder.galleria.data.datasource.local.MediaStoreCollectionDataSource
import com.bytecoder.galleria.data.mapper.MediaCollectionMapper
import com.bytecoder.galleria.domain.model.MediaCollection
import com.bytecoder.galleria.domain.model.MediaState
import com.bytecoder.galleria.domain.repository.MediaCollectionRepository
import com.bytecoder.galleria.domain.repository.MediaRepository
import com.bytecoder.galleria.domain.repository.MediaStateRepository
import com.bytecoder.galleria.domain.repository.VaultRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.shareIn

class MediaCollectionRepositoryImpl(
    private val dataSource: MediaStoreCollectionDataSource,
    private val mapper: MediaCollectionMapper,
    private val customAlbums: CustomAlbumPreferencesDataSource,
    private val membershipDataSource: AlbumMembershipPreferencesDataSource,
    mediaRepository: MediaRepository,
    mediaStateRepository: MediaStateRepository? = null,
    vaultRepository: VaultRepository? = null,
    scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
) : MediaCollectionRepository {
    private val statesFlow = mediaStateRepository?.observeStates() ?: flowOf(emptyMap())
    private val vaultFlow = vaultRepository?.observeMediaIds() ?: flowOf(emptySet())

    private val sharedAlbums: Flow<List<MediaCollection>> =
        combine(
            combine(
                dataSource.observeAlbums(),
                customAlbums.albums,
                membershipDataSource.memberships,
                mediaRepository.observeRecentMedia(),
            ) { records, customNames, memberships, media ->
                AlbumSourceData(records, customNames, memberships, media)
            },
            statesFlow,
            vaultFlow,
        ) { source, states, vaultIds ->
            val hidden = states[MediaState.ARCHIVED.name.lowercase()].orEmpty() +
                states[MediaState.RECYCLE_BIN.name.lowercase()].orEmpty() +
                vaultIds
            val visibleMedia = source.media.filterNot { it.id in hidden }
            val visibleByAlbum = visibleMedia
                .filter { !it.collectionName.isNullOrBlank() }
                .groupBy { it.collectionName!!.trim().lowercase() }

            val albumCollections = source.records.map { record ->
                val visibleItems = visibleByAlbum[record.title.trim().lowercase()].orEmpty()
                val cover = visibleItems.firstOrNull()
                mapper.toDomain(
                    record.copy(
                        itemCount = visibleItems.size,
                        thumbnailUri = cover?.uri,
                        thumbnailIsVideo = cover?.mimeType?.startsWith("video/") == true,
                    ),
                    "album",
                )
            }

            val customCollections = source.customNames.map { name ->
                val ids = source.memberships[name.lowercase()].orEmpty()
                val visibleCustomItems = visibleMedia.filter { it.id in ids }
                val cover = visibleCustomItems.firstOrNull()
                mapper.toDomain(
                    MediaCollectionRecord(
                        id = "custom:${name.lowercase()}",
                        title = name,
                        itemCount = visibleCustomItems.size,
                        thumbnailUri = cover?.uri,
                        thumbnailIsVideo = cover?.mimeType?.startsWith("video/") == true,
                    ),
                    "album",
                )
            }

            val memories = visibleMedia.take(30)
            val people = visibleMedia.filter { it.height > 0 && it.height >= it.width }
            val places = visibleMedia.filter { it.mimeType?.startsWith("image/") == true }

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

    private data class AlbumSourceData(
        val records: List<MediaCollectionRecord>,
        val customNames: List<String>,
        val memberships: Map<String, Set<Long>>,
        val media: List<com.bytecoder.galleria.domain.model.MediaItem>,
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
