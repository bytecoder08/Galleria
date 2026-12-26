package com.bytecoder.galleria.domain.repository

import com.bytecoder.galleria.domain.model.MediaItem
import com.bytecoder.galleria.domain.model.MediaState
import kotlinx.coroutines.flow.Flow

interface MediaStateRepository {
    fun observeCollection(state: MediaState): Flow<List<MediaItem>>
    fun observeStates(): Flow<Map<String, Set<Long>>>
    suspend fun setState(mediaId: Long, state: MediaState, enabled: Boolean)
    suspend fun purgeExpiredRecycleBinItems()
}
