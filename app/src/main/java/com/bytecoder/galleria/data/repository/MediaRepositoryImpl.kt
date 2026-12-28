package com.bytecoder.galleria.data.repository

import android.net.Uri
import com.bytecoder.galleria.data.datasource.local.MediaStoreDataSource
import com.bytecoder.galleria.data.mapper.MediaItemMapper
import com.bytecoder.galleria.domain.model.MediaItem
import com.bytecoder.galleria.domain.repository.MediaRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.shareIn
import java.util.Calendar

class MediaRepositoryImpl(
    private val mediaStoreDataSource: MediaStoreDataSource,
    private val mediaItemMapper: MediaItemMapper,
    scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
) : MediaRepository {
    private val sharedRecentMedia: Flow<List<MediaItem>> =
        mediaStoreDataSource.observeRecentMedia()
            .map { records -> records.map(mediaItemMapper::toDomain) }
            .distinctUntilChanged()
            .shareIn(
                scope = scope,
                started = SharingStarted.WhileSubscribed(stopTimeoutMillis = 5_000L),
                replay = 1,
            )

    override fun observeRecentMedia(): Flow<List<MediaItem>> = sharedRecentMedia

    override fun observeMediaInCollection(collectionName: String): Flow<List<MediaItem>> =
        when (collectionName) {
            "Memories" -> sharedRecentMedia.map { items ->
                val cal = Calendar.getInstance()
                val currentMonth = cal.get(Calendar.MONTH)
                val currentDay = cal.get(Calendar.DAY_OF_MONTH)
                val matched = items.filter { item ->
                    cal.timeInMillis = item.dateAddedSeconds * 1000L
                    cal.get(Calendar.MONTH) == currentMonth && cal.get(Calendar.DAY_OF_MONTH) == currentDay
                }
                if (matched.isNotEmpty()) matched else items.take(25)
            }
            "People" -> observeRecentMedia().map { items ->
                items.filter { it.height > 0 && it.height >= it.width }
            }
            "Places" -> observeRecentMedia().map { items ->
                items.filter { it.mimeType?.startsWith("image/") == true }
            }
            else -> mediaStoreDataSource.observeMediaInCollection(collectionName).map { records ->
                records.map(mediaItemMapper::toDomain)
            }
        }.distinctUntilChanged()

    override fun observeMediaInFolder(folderPath: String): Flow<List<MediaItem>> =
        mediaStoreDataSource.observeMediaInFolder(folderPath).map { records ->
            records.map(mediaItemMapper::toDomain)
        }.distinctUntilChanged()

    override fun observeDownloads(): Flow<List<MediaItem>> =
        mediaStoreDataSource.observeDownloads().map { records ->
            records.map(mediaItemMapper::toDomain).distinctBy { it.id }
        }.distinctUntilChanged()

    override fun searchMedia(query: String): Flow<List<MediaItem>> =
        mediaStoreDataSource.searchMedia(query).map { records ->
            records.map(mediaItemMapper::toDomain)
        }.distinctUntilChanged()

    override suspend fun deleteMedia(uri: Uri): Boolean = mediaStoreDataSource.deleteMedia(uri)
}
