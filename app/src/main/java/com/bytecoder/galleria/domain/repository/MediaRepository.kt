package com.bytecoder.galleria.domain.repository

import com.bytecoder.galleria.domain.model.MediaItem
import android.net.Uri
import kotlinx.coroutines.flow.Flow

interface MediaRepository {
    fun observeRecentMedia(): Flow<List<MediaItem>>
    fun observeMediaInCollection(collectionName: String): Flow<List<MediaItem>>
    fun observeMediaInFolder(folderPath: String): Flow<List<MediaItem>>
    fun observeDownloads(): Flow<List<MediaItem>> = observeMediaInCollection("Downloads")
    fun searchMedia(query: String): Flow<List<MediaItem>>
    suspend fun deleteMedia(uri: Uri): Boolean
}
