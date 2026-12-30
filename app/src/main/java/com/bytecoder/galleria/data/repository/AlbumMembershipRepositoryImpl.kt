package com.bytecoder.galleria.data.repository

import com.bytecoder.galleria.data.datasource.local.AlbumMembershipPreferencesDataSource
import com.bytecoder.galleria.domain.model.MediaItem
import com.bytecoder.galleria.domain.model.MediaState
import com.bytecoder.galleria.domain.repository.AlbumMembershipRepository
import com.bytecoder.galleria.domain.repository.MediaRepository
import com.bytecoder.galleria.domain.repository.MediaStateRepository
import com.bytecoder.galleria.domain.repository.VaultRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf

class AlbumMembershipRepositoryImpl(
    private val mediaRepository: MediaRepository,
    private val membershipDataSource: AlbumMembershipPreferencesDataSource,
    private val mediaStateRepository: MediaStateRepository? = null,
    private val vaultRepository: VaultRepository? = null,
) : AlbumMembershipRepository {
    override fun observeAlbumMedia(albumName: String): Flow<List<MediaItem>> {
        val statesFlow = mediaStateRepository?.observeStates() ?: flowOf(emptyMap())
        val vaultFlow = vaultRepository?.observeMediaIds() ?: flowOf(emptySet())
        return combine(
            mediaRepository.observeRecentMedia(),
            membershipDataSource.memberships,
            statesFlow,
            vaultFlow,
        ) { media, memberships, states, vaultIds ->
            val hidden = states[MediaState.ARCHIVED.name.lowercase()].orEmpty() +
                states[MediaState.RECYCLE_BIN.name.lowercase()].orEmpty() +
                vaultIds
            val ids = memberships[albumName.trim().lowercase()].orEmpty()
            media.filter { it.id in ids && it.id !in hidden }
        }
    }

    override suspend fun addMediaToAlbum(albumName: String, mediaId: Long) {
        val states = mediaStateRepository?.observeStates()?.first().orEmpty()
        val blocked = states[MediaState.ARCHIVED.name.lowercase()].orEmpty() +
            states[MediaState.RECYCLE_BIN.name.lowercase()].orEmpty()
        if (mediaId in blocked) return
        membershipDataSource.addMedia(albumName, mediaId)
    }
}
