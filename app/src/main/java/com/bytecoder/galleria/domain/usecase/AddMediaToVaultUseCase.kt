package com.bytecoder.galleria.domain.usecase

import com.bytecoder.galleria.domain.repository.VaultRepository

class AddMediaToVaultUseCase(private val repository: VaultRepository) {
    suspend operator fun invoke(mediaId: Long) = repository.addMedia(mediaId)
}
