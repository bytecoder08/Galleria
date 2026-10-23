package com.bytecoder.galleria.domain.usecase

import com.bytecoder.galleria.domain.repository.AlbumMembershipRepository

class AddMediaToAlbumUseCase(private val repository: AlbumMembershipRepository) {
    suspend operator fun invoke(albumName: String, mediaId: Long) = repository.addMediaToAlbum(albumName, mediaId)
}
