package com.bytecoder.galleria.domain.usecase

import com.bytecoder.galleria.domain.repository.SearchHistoryRepository

class RemoveRecentSearchUseCase(private val repository: SearchHistoryRepository) {
    operator fun invoke(query: String) = repository.removeSearch(query)
}
