package com.bytecoder.galleria.domain.usecase

import com.bytecoder.galleria.domain.repository.SearchHistoryRepository
import org.junit.Assert.assertEquals
import org.junit.Test

class SearchHistoryUseCaseTest {
    @Test
    fun saveAndReadRecentSearchesUseRepositoryBoundary() {
        val repository = FakeSearchHistoryRepository()
        val save = SaveRecentSearchUseCase(repository)
        val get = GetRecentSearchesUseCase(repository)

        save("mountains")

        assertEquals(listOf("mountains"), get())
    }

    private class FakeSearchHistoryRepository : SearchHistoryRepository {
        private val values = mutableListOf<String>()
        override fun recentSearches(): List<String> = values.toList()
        override fun saveSearch(query: String) { values += query }
    }
}
