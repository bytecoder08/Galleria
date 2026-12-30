package com.bytecoder.galleria.domain.usecase

import com.bytecoder.galleria.domain.model.MediaItem
import com.bytecoder.galleria.domain.model.MediaState
import com.bytecoder.galleria.domain.repository.MediaRepository
import com.bytecoder.galleria.domain.repository.MediaStateRepository
import com.bytecoder.galleria.domain.repository.VaultRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf

class GetCollectionMediaUseCase(
    private val repository: MediaRepository,
    private val vaultRepository: VaultRepository? = null,
    private val mediaStateRepository: MediaStateRepository? = null,
) {
    operator fun invoke(collectionName: String): Flow<List<MediaItem>> {
        val vaultFlow = vaultRepository?.observeMediaIds() ?: flowOf(emptySet())
        val statesFlow = mediaStateRepository?.observeStates() ?: flowOf(emptyMap())
        val source = if (collectionName.equals("Downloads", ignoreCase = true) ||
            collectionName.equals("Download", ignoreCase = true)
        ) {
            repository.observeDownloads()
        } else {
            repository.observeMediaInCollection(collectionName)
        }
        return combine(source, statesFlow, vaultFlow) { media, states, vaultIds ->
            val hidden = states[MediaState.ARCHIVED.name.lowercase()].orEmpty() +
                states[MediaState.RECYCLE_BIN.name.lowercase()].orEmpty() +
                vaultIds
            media.filterNot { it.id in hidden }
        }
    }

    fun inFolder(folderPath: String): Flow<List<MediaItem>> {
        val vaultFlow = vaultRepository?.observeMediaIds() ?: flowOf(emptySet())
        val statesFlow = mediaStateRepository?.observeStates() ?: flowOf(emptyMap())
        return combine(repository.observeMediaInFolder(folderPath), statesFlow, vaultFlow) { media, states, vaultIds ->
            val hidden = states[MediaState.ARCHIVED.name.lowercase()].orEmpty() +
                states[MediaState.RECYCLE_BIN.name.lowercase()].orEmpty() +
                vaultIds
            media.filterNot { it.id in hidden }
        }
    }
}
