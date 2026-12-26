package com.bytecoder.galleria.domain.usecase

import com.bytecoder.galleria.domain.model.MediaItem
import com.bytecoder.galleria.domain.model.MediaState
import com.bytecoder.galleria.domain.repository.MediaRepository
import com.bytecoder.galleria.domain.repository.MediaStateRepository
import com.bytecoder.galleria.domain.repository.VaultRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf

class SearchMediaUseCase(
    private val repository: MediaRepository,
    private val mediaStateRepository: MediaStateRepository,
    private val vaultRepository: VaultRepository? = null,
) {
    operator fun invoke(query: String): Flow<List<MediaItem>> {
        val vaultFlow = vaultRepository?.observeMediaIds() ?: flowOf(emptySet())
        return combine(
            repository.searchMedia(query),
            mediaStateRepository.observeStates(),
            vaultFlow,
        ) { media, states, vaultIds ->
            val hidden = states[MediaState.ARCHIVED.name.lowercase()].orEmpty() +
                states[MediaState.RECYCLE_BIN.name.lowercase()].orEmpty() +
                vaultIds
            media.filterNot { it.id in hidden }
        }
    }
}
