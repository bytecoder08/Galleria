package com.bytecoder.galleria.domain.repository

import com.bytecoder.galleria.domain.model.MediaCollection
import com.bytecoder.galleria.domain.model.MediaItem
import com.bytecoder.galleria.domain.model.SmartAlbumCategory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

data class SmartAlbumScanResult(
    val analyzed: Int = 0,
    val categorized: Int = 0,
    val failed: Int = 0,
)

interface SmartAlbumRepository {
    val isScanning: StateFlow<Boolean>
    fun observeSmartAlbums(): Flow<List<MediaCollection>>
    fun observeMediaInCategory(category: SmartAlbumCategory): Flow<List<MediaItem>>
    fun observeCategoriesForMedia(localMediaId: Long): Flow<List<SmartAlbumCategory>>
    suspend fun scanNewAndChangedMedia(
        maxItemsPerRun: Int = 200,
        retryUnrecognized: Boolean = false,
    ): SmartAlbumScanResult
    suspend fun removeFromCategory(localMediaId: Long, category: SmartAlbumCategory)
    suspend fun assignToCategory(localMediaId: Long, category: SmartAlbumCategory, lastModifiedSeconds: Long)
}
