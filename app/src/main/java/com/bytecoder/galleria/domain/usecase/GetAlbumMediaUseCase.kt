package com.bytecoder.galleria.domain.usecase

import com.bytecoder.galleria.domain.model.MediaItem
import com.bytecoder.galleria.domain.repository.AlbumMembershipRepository
import kotlinx.coroutines.flow.Flow

class GetAlbumMediaUseCase(private val repository: AlbumMembershipRepository) {
    operator fun invoke(albumName: String): Flow<List<MediaItem>> = repository.observeAlbumMedia(albumName)
}
