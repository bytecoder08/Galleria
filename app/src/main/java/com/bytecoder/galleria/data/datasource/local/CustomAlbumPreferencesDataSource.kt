package com.bytecoder.galleria.data.datasource.local

import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class CustomAlbumPreferencesDataSource(private val preferences: SharedPreferences) {
    private val _albums = MutableStateFlow(readAlbums())
    val albums: StateFlow<List<String>> = _albums.asStateFlow()

    fun createAlbum(name: String) {
        val normalized = name.trim()
        if (normalized.isEmpty() || _albums.value.any { it.equals(normalized, ignoreCase = true) }) return
        val updated = (_albums.value + normalized).sortedBy(String::lowercase)
        preferences.edit().putStringSet(KEY, updated.toSet()).apply()
        _albums.value = updated
    }

    fun renameAlbum(oldName: String, newName: String) {
        val old = oldName.trim()
        val new = newName.trim()
        if (old.isEmpty() || new.isEmpty() || old.equals(new, ignoreCase = true) ||
            _albums.value.any { it.equals(new, ignoreCase = true) }) return
        val updated = _albums.value.filterNot { it.equals(old, ignoreCase = true) }
            .plus(new).sortedBy(String::lowercase)
        preferences.edit().putStringSet(KEY, updated.toSet()).apply()
        _albums.value = updated
    }

    fun deleteAlbum(name: String) {
        val updated = _albums.value.filterNot { it.equals(name.trim(), ignoreCase = true) }
        preferences.edit().putStringSet(KEY, updated.toSet()).apply()
        _albums.value = updated
    }

    private fun readAlbums(): List<String> = preferences.getStringSet(KEY, emptySet()).orEmpty().sortedBy(String::lowercase)

    private companion object { const val KEY = "custom_albums" }
}
