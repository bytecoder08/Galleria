package com.bytecoder.galleria.feature.search

sealed interface SearchEvent {
    data class QueryChanged(val value: String) : SearchEvent
    data class RecentSearchSelected(val value: String) : SearchEvent
    data class FiltersChanged(
        val type: String,
        val dateRange: String,
        val location: String = "Any location",
        val person: String = "Any person",
        val tag: String = "Any tag",
    ) : SearchEvent
    data class RecentSearchRemoved(val value: String) : SearchEvent
    data object RecentSearchesCleared : SearchEvent
}
