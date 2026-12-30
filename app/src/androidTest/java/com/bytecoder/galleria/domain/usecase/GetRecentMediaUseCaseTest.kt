package com.bytecoder.galleria.domain.usecase

import android.net.Uri
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.bytecoder.galleria.domain.model.MediaItem
import com.bytecoder.galleria.domain.model.MediaState
import com.bytecoder.galleria.domain.repository.MediaRepository
import com.bytecoder.galleria.domain.repository.MediaStateRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class GetRecentMediaUseCaseTest {
    private val visible = media(1L, "visible.jpg")
    private val archived = media(2L, "archived.jpg")
    private val recycled = media(3L, "recycled.jpg")

    @Test
    fun recentMediaExcludesArchivedAndRecycledItems() = runBlocking {
        val result = GetRecentMediaUseCase(
            FakeMediaRepository(listOf(visible, archived, recycled)),
            FakeMediaStateRepository(
                mapOf(
                    "archived" to setOf(archived.id),
                    "recycle_bin" to setOf(recycled.id),
                ),
            ),
        ).invoke().first()

        assertEquals(listOf(visible), result)
    }

    @Test
    fun searchMediaUsesTheSameVisibilityBoundary() = runBlocking {
        val result = SearchMediaUseCase(
            FakeMediaRepository(listOf(visible, archived, recycled)),
            FakeMediaStateRepository(
                mapOf(
                    "archived" to setOf(archived.id),
                    "recycle_bin" to setOf(recycled.id),
                ),
            ),
        ).invoke(".jpg").first()

        assertEquals(listOf(visible), result)
    }

    @Test
    fun collectionMediaAndFolderExcludeArchivedAndRecycledItems() = runBlocking {
        val useCase = GetCollectionMediaUseCase(
            repository = FakeMediaRepository(listOf(visible, archived, recycled)),
            mediaStateRepository = FakeMediaStateRepository(
                mapOf(
                    "archived" to setOf(archived.id),
                    "recycle_bin" to setOf(recycled.id),
                ),
            ),
        )

        assertEquals(listOf(visible), useCase("Camera").first())
        assertEquals(listOf(visible), useCase("Downloads").first())
        assertEquals(listOf(visible), useCase.inFolder("DCIM/Camera").first())
    }

    private fun media(id: Long, name: String) = MediaItem(
        id = id,
        uri = Uri.parse("content://media/$id"),
        displayName = name,
        mimeType = "image/jpeg",
        dateAddedSeconds = id,
        width = 100,
        height = 100,
    )

    private class FakeMediaRepository(private val values: List<MediaItem>) : MediaRepository {
        override fun observeRecentMedia(): Flow<List<MediaItem>> = flowOf(values)
        override fun observeMediaInCollection(collectionName: String): Flow<List<MediaItem>> = flowOf(values)
        override fun observeMediaInFolder(folderPath: String): Flow<List<MediaItem>> = flowOf(values)
        override fun searchMedia(query: String): Flow<List<MediaItem>> = flowOf(values.filter { it.displayName.contains(query.removePrefix(".")) })
        override suspend fun deleteMedia(uri: Uri): Boolean = true
    }

    private class FakeMediaStateRepository(initial: Map<String, Set<Long>>) : MediaStateRepository {
        private val values = MutableStateFlow(initial)
        override fun observeCollection(state: MediaState): Flow<List<MediaItem>> = flowOf(emptyList())
        override fun observeStates(): Flow<Map<String, Set<Long>>> = values
        override suspend fun setState(mediaId: Long, state: MediaState, enabled: Boolean) = Unit
        override suspend fun purgeExpiredRecycleBinItems() = Unit
    }
}
