package com.bytecoder.galleria.domain.usecase

import com.bytecoder.galleria.domain.repository.VaultRepository

class RemoveMediaFromVaultUseCase(private val repository: VaultRepository) {
    suspend operator fun invoke(mediaId: Long) = repository.removeMedia(mediaId)
}
