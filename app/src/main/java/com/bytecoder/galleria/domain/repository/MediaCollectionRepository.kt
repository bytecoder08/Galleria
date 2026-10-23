package com.bytecoder.galleria.domain.repository

import com.bytecoder.galleria.domain.model.MediaCollection
import kotlinx.coroutines.flow.Flow

interface MediaCollectionRepository {
    fun observeAlbums(): Flow<List<MediaCollection>>
    fun observeFolders(parentPath: String? = null): Flow<List<MediaCollection>>
    suspend fun createAlbum(name: String)
    suspend fun renameAlbum(oldName: String, newName: String)
    suspend fun deleteAlbum(name: String)
}
