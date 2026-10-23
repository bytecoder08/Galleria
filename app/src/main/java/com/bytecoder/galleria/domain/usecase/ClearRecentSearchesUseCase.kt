package com.bytecoder.galleria.domain.usecase

import com.bytecoder.galleria.domain.repository.SearchHistoryRepository

class ClearRecentSearchesUseCase(private val repository: SearchHistoryRepository) {
    operator fun invoke() = repository.clearSearches()
}
