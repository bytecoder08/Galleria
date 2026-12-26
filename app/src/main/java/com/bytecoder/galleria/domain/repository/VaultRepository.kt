package com.bytecoder.galleria.domain.repository

import kotlinx.coroutines.flow.Flow

interface VaultRepository {
    fun observeMediaIds(): Flow<Set<Long>>
    suspend fun addMedia(mediaId: Long)
    suspend fun removeMedia(mediaId: Long)
    fun wipe()
}
