package com.bytecoder.galleria.domain.repository

import com.bytecoder.galleria.domain.model.MediaItem
import kotlinx.coroutines.flow.Flow

interface AlbumMembershipRepository {
    fun observeAlbumMedia(albumName: String): Flow<List<MediaItem>>
    suspend fun addMediaToAlbum(albumName: String, mediaId: Long)
}
