package com.bytecoder.galleria.data.datasource.local

import android.content.SharedPreferences

class SearchHistoryPreferencesDataSource(private val preferences: SharedPreferences) {
    fun read(): List<String> = preferences.getStringSet(KEY_HISTORY, emptySet()).orEmpty()
        .toList()
        .sortedByDescending { preferences.getLong("$KEY_TIMESTAMP:$it", 0L) }

    fun add(query: String) {
        val normalized = query.trim()
        if (normalized.isBlank()) return
        val updated = read().toMutableList().apply {
            removeAll { it.equals(normalized, ignoreCase = true) }
            add(0, normalized)
        }.take(MAX_ITEMS)
        val editor = preferences.edit().putStringSet(KEY_HISTORY, updated.toSet())
        updated.forEachIndexed { index, value -> editor.putLong("$KEY_TIMESTAMP:$value", updated.size - index.toLong()) }
        editor.apply()
    }

    fun remove(query: String) {
        val updated = read().filterNot { it.equals(query, ignoreCase = true) }
        preferences.edit().putStringSet(KEY_HISTORY, updated.toSet()).apply()
    }

    fun clear() {
        preferences.edit().remove(KEY_HISTORY).apply()
    }

    private companion object {
        const val KEY_HISTORY = "recent_searches"
        const val KEY_TIMESTAMP = "recent_search_timestamp"
        const val MAX_ITEMS = 8
    }
}
