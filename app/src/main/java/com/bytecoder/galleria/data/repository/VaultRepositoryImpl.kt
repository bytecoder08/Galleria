package com.bytecoder.galleria.data.repository

import com.bytecoder.galleria.data.datasource.local.EncryptedVaultDataSource
import com.bytecoder.galleria.domain.repository.VaultRepository
import kotlinx.coroutines.flow.Flow

class VaultRepositoryImpl(private val dataSource: EncryptedVaultDataSource) : VaultRepository {
    override fun observeMediaIds(): Flow<Set<Long>> = dataSource.mediaIds
    override suspend fun addMedia(mediaId: Long) = dataSource.add(mediaId)
    override suspend fun removeMedia(mediaId: Long) = dataSource.remove(mediaId)
    override fun wipe() = dataSource.wipe()
}
