package com.bytecoder.galleria.data.repository

import com.bytecoder.galleria.data.datasource.local.SearchHistoryPreferencesDataSource
import com.bytecoder.galleria.domain.repository.SearchHistoryRepository

class SearchHistoryRepositoryImpl(
    private val dataSource: SearchHistoryPreferencesDataSource,
) : SearchHistoryRepository {
    override fun recentSearches(): List<String> = dataSource.read()
    override fun saveSearch(query: String) = dataSource.add(query)
    override fun removeSearch(query: String) = dataSource.remove(query)
    override fun clearSearches() = dataSource.clear()
}
