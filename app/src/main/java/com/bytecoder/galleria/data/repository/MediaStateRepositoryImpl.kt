package com.bytecoder.galleria.data.repository

import com.bytecoder.galleria.data.datasource.local.MediaStatePreferencesDataSource
import com.bytecoder.galleria.domain.model.MediaItem
import com.bytecoder.galleria.domain.model.MediaState
import com.bytecoder.galleria.domain.repository.MediaRepository
import com.bytecoder.galleria.domain.repository.MediaStateRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged

class MediaStateRepositoryImpl(
    private val mediaRepository: MediaRepository,
    private val stateDataSource: MediaStatePreferencesDataSource,
) : MediaStateRepository {
    override fun observeCollection(state: MediaState): Flow<List<MediaItem>> = combine(
        mediaRepository.observeRecentMedia(),
        stateDataSource.states,
    ) { media, states ->
        val archivedIds = states[MediaState.ARCHIVED.name.lowercase()].orEmpty()
        val recycledIds = states[MediaState.RECYCLE_BIN.name.lowercase()].orEmpty()
        val ids = states[state.name.lowercase()].orEmpty()
        when (state) {
            MediaState.FAVORITE -> media.filter { it.id in ids && it.id !in archivedIds && it.id !in recycledIds }
            MediaState.ARCHIVED -> media.filter { it.id in ids && it.id !in recycledIds }
            MediaState.RECYCLE_BIN -> media.filter { it.id in ids }
        }
    }.distinctUntilChanged()

    override fun observeStates(): Flow<Map<String, Set<Long>>> = stateDataSource.states

    override suspend fun setState(mediaId: Long, state: MediaState, enabled: Boolean) {
        stateDataSource.setState(mediaId, state.name.lowercase(), enabled)
    }

    override suspend fun purgeExpiredRecycleBinItems() {
        stateDataSource.purgeExpiredRecycleBinItems()
    }
}
