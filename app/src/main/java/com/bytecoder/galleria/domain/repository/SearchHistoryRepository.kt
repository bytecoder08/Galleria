package com.bytecoder.galleria.domain.repository

interface SearchHistoryRepository {
    fun recentSearches(): List<String>
    fun saveSearch(query: String)
    fun removeSearch(query: String) {}
    fun clearSearches() {}
}
