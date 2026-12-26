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
        val editor = preferences.edit()
        if (enabled) {
            ids += mediaId
            if (mediaState == "recycle_bin") {
                editor.putLong("recycle_bin_time_$mediaId", System.currentTimeMillis())
            }
        } else {
            ids -= mediaId
            if (mediaState == "recycle_bin") {
                editor.remove("recycle_bin_time_$mediaId")
            }
        }
        updated[mediaState] = ids
        editor.putStringSet(key(mediaState), ids.map(Long::toString).toSet()).apply()
        state.value = updated
    }

    fun purgeExpiredRecycleBinItems(maxAgeMs: Long = 30L * 24L * 60L * 60L * 1000L) {
        val updated = state.value.toMutableMap()
        val binIds = updated["recycle_bin"].orEmpty().toMutableSet()
        val now = System.currentTimeMillis()
        val expired = binIds.filter { id ->
            val timestamp = preferences.getLong("recycle_bin_time_$id", now)
            now - timestamp >= maxAgeMs
        }
        if (expired.isNotEmpty()) {
            val editor = preferences.edit()
            expired.forEach { id ->
                binIds -= id
                editor.remove("recycle_bin_time_$id")
            }
            updated["recycle_bin"] = binIds
            editor.putStringSet(key("recycle_bin"), binIds.map(Long::toString).toSet()).apply()
            state.value = updated
        }
    }

    private fun readAll(): Map<String, Set<Long>> = STATE_KEYS.associateWith { mediaState ->
        preferences.getStringSet(key(mediaState), emptySet()).orEmpty().mapNotNull { it.toLongOrNull() }.toSet()
    }

    private fun key(state: String) = "media_state_$state"

    private companion object { val STATE_KEYS = listOf("favorite", "archived", "recycle_bin") }
}
