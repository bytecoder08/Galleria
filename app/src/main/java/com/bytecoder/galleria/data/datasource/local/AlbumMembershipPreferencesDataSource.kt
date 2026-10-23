package com.bytecoder.galleria.data.datasource.local

import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class AlbumMembershipPreferencesDataSource(private val preferences: SharedPreferences) {
    private val _memberships = MutableStateFlow(readMemberships())
    val memberships: StateFlow<Map<String, Set<Long>>> = _memberships.asStateFlow()

    fun addMedia(albumName: String, mediaId: Long) {
        val key = albumName.trim().lowercase()
        val updated = _memberships.value.toMutableMap()
        val ids = updated.getOrPut(key) { emptySet() }.toMutableSet()
        ids += mediaId
        updated[key] = ids
        preferences.edit().putStringSet(keyFor(albumName), ids.map(Long::toString).toSet()).apply()
        _memberships.value = updated
    }

    fun renameAlbum(oldName: String, newName: String) {
        val oldKey = oldName.trim().lowercase()
        val newKey = newName.trim().lowercase()
        val ids = _memberships.value[oldKey] ?: return
        val updated = _memberships.value.toMutableMap().apply { remove(oldKey); put(newKey, ids) }
        preferences.edit().remove(keyFor(oldName)).putStringSet(keyFor(newName), ids.map(Long::toString).toSet()).apply()
        _memberships.value = updated
    }

    fun deleteAlbum(name: String) {
        val key = name.trim().lowercase()
        if (!_memberships.value.containsKey(key)) return
        val updated = _memberships.value.toMutableMap().apply { remove(key) }
        preferences.edit().remove(keyFor(name)).apply()
        _memberships.value = updated
    }

    private fun readMemberships(): Map<String, Set<Long>> = preferences.all.keys
        .filter { it.startsWith(PREFIX) }
        .associate { key ->
            key.removePrefix(PREFIX).lowercase() to preferences.getStringSet(key, emptySet()).orEmpty().mapNotNull { it.toLongOrNull() }.toSet()
        }

    private fun keyFor(albumName: String) = PREFIX + albumName.trim()

    private companion object { const val PREFIX = "album_" }
}
