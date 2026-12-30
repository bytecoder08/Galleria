package com.bytecoder.galleria.data.repository

import com.bytecoder.galleria.data.datasource.local.SmartAlbumAnalyzer
import com.bytecoder.galleria.data.datasource.local.SmartAlbumDao
import com.bytecoder.galleria.data.datasource.local.SmartAlbumTagEntity
import com.bytecoder.galleria.domain.model.MediaCollection
import com.bytecoder.galleria.domain.model.MediaItem
import com.bytecoder.galleria.domain.model.MediaState
import com.bytecoder.galleria.domain.model.SmartAlbumCategory
import com.bytecoder.galleria.domain.model.SmartAlbumLabelMapper
import com.bytecoder.galleria.domain.repository.MediaRepository
import com.bytecoder.galleria.domain.repository.MediaStateRepository
import com.bytecoder.galleria.domain.repository.SmartAlbumRepository
import com.bytecoder.galleria.domain.repository.SmartAlbumScanResult
import com.bytecoder.galleria.domain.repository.VaultRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

class SmartAlbumRepositoryImpl(
    private val smartAlbumDao: SmartAlbumDao,
    private val analyzer: SmartAlbumAnalyzer,
    private val mediaRepository: MediaRepository,
    private val vaultRepository: VaultRepository,
    private val mediaStateRepository: MediaStateRepository? = null,
) : SmartAlbumRepository {
    private fun hiddenIdsFlow(): Flow<Set<Long>> {
        val statesFlow = mediaStateRepository?.observeStates() ?: flowOf(emptyMap())
        return combine(vaultRepository.observeMediaIds(), statesFlow) { vaultIds, states ->
            vaultIds +
                states[MediaState.ARCHIVED.name.lowercase()].orEmpty() +
                states[MediaState.RECYCLE_BIN.name.lowercase()].orEmpty()
        }
    }

    private val scanMutex = Mutex()
    private val _isScanning = MutableStateFlow(false)
    override val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    override fun observeSmartAlbums(): Flow<List<MediaCollection>> = combine(
        smartAlbumDao.observeActiveTags(),
        mediaRepository.observeRecentMedia(),
        hiddenIdsFlow(),
    ) { tags, allMedia, hiddenIds ->
        val visibleById = allMedia
            .filter { it.id !in hiddenIds }
            .associateBy { it.id }

        val grouped = linkedMapOf<SmartAlbumCategory, MutableList<MediaItem>>()
        for (tag in tags) {
            val item = visibleById[tag.localMediaId] ?: continue
            val category = runCatching { SmartAlbumCategory.valueOf(tag.category) }.getOrNull() ?: continue
            grouped.getOrPut(category) { mutableListOf() }.add(item)
        }

        grouped.entries
            .sortedBy { it.key.ordinal }
            .map { (category, items) ->
                val newest = items.maxByOrNull { it.dateAddedSeconds }
                MediaCollection(
                    id = "ai:${category.name.lowercase()}",
                    title = category.displayName,
                    subtitle = "${items.size} items · Smart Album",
                    itemCount = items.size,
                    thumbnailUri = newest?.uri,
                    thumbnailIsVideo = newest?.mimeType?.startsWith("video/") == true,
                )
            }
    }

    override fun observeMediaInCategory(category: SmartAlbumCategory): Flow<List<MediaItem>> = combine(
        smartAlbumDao.observeMediaIdsForCategory(category.name),
        mediaRepository.observeRecentMedia(),
        hiddenIdsFlow(),
    ) { tags, allMedia, hiddenIds ->
        val allowedIds = tags.map { it.localMediaId }.toSet()
        allMedia
            .filter { it.id in allowedIds && it.id !in hiddenIds }
            .sortedByDescending { it.dateAddedSeconds }
    }

    override fun observeCategoriesForMedia(localMediaId: Long): Flow<List<SmartAlbumCategory>> =
        smartAlbumDao.observeActiveTagsForMedia(localMediaId).combine(hiddenIdsFlow()) { tags, hiddenIds ->
            if (localMediaId in hiddenIds) {
                emptyList()
            } else {
                tags.mapNotNull { tag ->
                    runCatching { SmartAlbumCategory.valueOf(tag.category) }.getOrNull()
                }.sortedBy { it.ordinal }
            }
        }

    override suspend fun scanNewAndChangedMedia(
        maxItemsPerRun: Int,
        retryUnrecognized: Boolean,
    ): SmartAlbumScanResult = withContext(Dispatchers.IO) {
        scanMutex.withLock {
            _isScanning.value = true
            try {
                if (retryUnrecognized) {
                    // Clears only empty error/unrecognized sentinels; preserves all user-removed real tags.
                    smartAlbumDao.clearEmptySentinels()
                }
                val hiddenIds = hiddenIdsFlow().first()
                val media = mediaRepository.observeRecentMedia().first()
                    .filter { it.id !in hiddenIds }

                var analyzed = 0
                var categorized = 0
                var failed = 0

                for (item in media) {
                    if (analyzed + failed >= maxItemsPerRun) break
                    val lastScanned = smartAlbumDao.getLastScannedModified(item.id)
                    if (lastScanned != null && lastScanned == item.dateModifiedSeconds) continue

                    val isVideo = item.mimeType?.startsWith("video/") == true
                    val analysis = analyzer.analyze(item.uri, isVideo)
                    val mapped = SmartAlbumLabelMapper.map(
                        labels = analysis.labels,
                        displayName = item.displayName,
                        collectionName = item.collectionName,
                    )

                    if (mapped.isNotEmpty()) {
                        smartAlbumDao.clearAutoTagsForMedia(item.id)
                        smartAlbumDao.insertAllIgnore(
                            mapped.map { (cat, conf) ->
                                SmartAlbumTagEntity(
                                    localMediaId = item.id,
                                    category = cat.name,
                                    confidence = conf,
                                    lastModifiedSeconds = item.dateModifiedSeconds,
                                    removedByUser = false,
                                )
                            },
                        )
                        analyzed++
                        categorized++
                    } else if (analysis.succeeded) {
                        // Only mark as scanned when ML Kit actually succeeded with zero matches.
                        smartAlbumDao.insertAllIgnore(
                            listOf(
                                SmartAlbumTagEntity(
                                    localMediaId = item.id,
                                    category = SmartAlbumCategory.OTHER.name,
                                    confidence = 0f,
                                    lastModifiedSeconds = item.dateModifiedSeconds,
                                    removedByUser = true,
                                ),
                            ),
                        )
                        analyzed++
                    } else {
                        // Do NOT write a sentinel on decode/ML Kit failures so future scans retry cleanly.
                        failed++
                    }
                }
                SmartAlbumScanResult(
                    analyzed = analyzed,
                    categorized = categorized,
                    failed = failed,
                )
            } finally {
                _isScanning.value = false
            }
        }
    }

    override suspend fun removeFromCategory(localMediaId: Long, category: SmartAlbumCategory) =
        withContext(Dispatchers.IO) {
            smartAlbumDao.markRemovedByUser(localMediaId, category.name)
        }

    override suspend fun assignToCategory(
        localMediaId: Long,
        category: SmartAlbumCategory,
        lastModifiedSeconds: Long,
    ) = withContext(Dispatchers.IO) {
        val existing = smartAlbumDao.getTagsForMedia(localMediaId)
            .firstOrNull { it.category == category.name }
        if (existing != null) {
            smartAlbumDao.restoreTag(localMediaId, category.name)
        } else {
            smartAlbumDao.insertAllIgnore(
                listOf(
                    SmartAlbumTagEntity(
                        localMediaId = localMediaId,
                        category = category.name,
                        confidence = 1.0f,
                        lastModifiedSeconds = lastModifiedSeconds,
                        removedByUser = false,
                    ),
                ),
            )
        }
    }
}
