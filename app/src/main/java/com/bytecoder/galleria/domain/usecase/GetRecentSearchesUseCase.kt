package com.bytecoder.galleria.domain.usecase

import com.bytecoder.galleria.domain.repository.SearchHistoryRepository

class GetRecentSearchesUseCase(private val repository: SearchHistoryRepository) {
    operator fun invoke(): List<String> = repository.recentSearches()
}
