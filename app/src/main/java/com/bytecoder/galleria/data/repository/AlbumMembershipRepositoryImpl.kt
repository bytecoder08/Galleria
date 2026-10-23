package com.bytecoder.galleria.data.repository

import com.bytecoder.galleria.data.datasource.local.AlbumMembershipPreferencesDataSource
import com.bytecoder.galleria.domain.model.MediaItem
import com.bytecoder.galleria.domain.repository.AlbumMembershipRepository
import com.bytecoder.galleria.domain.repository.MediaRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

class AlbumMembershipRepositoryImpl(
    private val mediaRepository: MediaRepository,
    private val membershipDataSource: AlbumMembershipPreferencesDataSource,
) : AlbumMembershipRepository {
    override fun observeAlbumMedia(albumName: String): Flow<List<MediaItem>> = combine(
        mediaRepository.observeRecentMedia(),
        membershipDataSource.memberships,
    ) { media, memberships ->
        val ids = memberships[albumName.trim().lowercase()].orEmpty()
        media.filter { it.id in ids }
    }

    override suspend fun addMediaToAlbum(albumName: String, mediaId: Long) {
        membershipDataSource.addMedia(albumName, mediaId)
    }
}
