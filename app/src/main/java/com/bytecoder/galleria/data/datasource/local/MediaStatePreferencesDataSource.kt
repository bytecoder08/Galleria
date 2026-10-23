package com.bytecoder.galleria.data.datasource.local

import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class MediaStatePreferencesDataSource(private val preferences: SharedPreferences) {
    private val state = MutableStateFlow(readAll())
    val states: StateFlow<Map<String, Set<Long>>> = state.asStateFlow()

    fun setState(mediaId: Long, mediaState: String, enabled: Boolean) {
        val updated = state.value.toMutableMap()
        val ids = updated.getOrPut(mediaState) { emptySet() }.toMutableSet()
        if (enabled) ids += mediaId else ids -= mediaId
        updated[mediaState] = ids
        preferences.edit().putStringSet(key(mediaState), ids.map(Long::toString).toSet()).apply()
        state.value = updated
    }

    private fun readAll(): Map<String, Set<Long>> = STATE_KEYS.associateWith { mediaState ->
        preferences.getStringSet(key(mediaState), emptySet()).orEmpty().mapNotNull { it.toLongOrNull() }.toSet()
    }

    private fun key(state: String) = "media_state_$state"

    private companion object { val STATE_KEYS = listOf("favorite", "archived", "recycle_bin") }
}
