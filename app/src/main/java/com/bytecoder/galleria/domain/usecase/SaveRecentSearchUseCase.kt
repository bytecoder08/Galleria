package com.bytecoder.galleria.domain.usecase

import com.bytecoder.galleria.domain.repository.SearchHistoryRepository

class SaveRecentSearchUseCase(private val repository: SearchHistoryRepository) {
    operator fun invoke(query: String) = repository.saveSearch(query)
}
