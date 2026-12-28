package com.bytecoder.galleria.domain.usecase

import com.bytecoder.galleria.domain.model.MediaItem
import com.bytecoder.galleria.domain.repository.MediaRepository
import com.bytecoder.galleria.domain.repository.VaultRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf

class GetCollectionMediaUseCase(
    private val repository: MediaRepository,
    private val vaultRepository: VaultRepository? = null,
) {
    operator fun invoke(collectionName: String): Flow<List<MediaItem>> {
        val vaultFlow = vaultRepository?.observeMediaIds() ?: flowOf(emptySet())
        val source = if (collectionName.equals("Downloads", ignoreCase = true) ||
            collectionName.equals("Download", ignoreCase = true)
        ) {
            repository.observeDownloads()
        } else {
            repository.observeMediaInCollection(collectionName)
        }
        return combine(source, vaultFlow) { media, vaultIds ->
            media.filterNot { it.id in vaultIds }
        }
    }

    fun inFolder(folderPath: String): Flow<List<MediaItem>> {
        val vaultFlow = vaultRepository?.observeMediaIds() ?: flowOf(emptySet())
        return combine(repository.observeMediaInFolder(folderPath), vaultFlow) { media, vaultIds ->
            media.filterNot { it.id in vaultIds }
        }
    }
}
