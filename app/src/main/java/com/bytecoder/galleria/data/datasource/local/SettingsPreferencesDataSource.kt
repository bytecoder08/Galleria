package com.bytecoder.galleria.data.datasource.local

import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class SettingsPreferencesDataSource(private val preferences: SharedPreferences) {
    private val _settings = MutableStateFlow(read())
    val settings: StateFlow<SettingsRecord> = _settings.asStateFlow()

    fun update(settings: SettingsRecord) {
        preferences.edit()
            .putString(KEY_THEME, settings.theme)
            .putString(KEY_GRID, settings.gridDensity)
            .putBoolean(KEY_MEMORY_NOTIFICATIONS, settings.newMemoriesNotifications)
            .apply {
                if (settings.storagePermissionMode != null) {
                    putString(KEY_STORAGE_PERMISSION_MODE, settings.storagePermissionMode)
                } else {
                    remove(KEY_STORAGE_PERMISSION_MODE)
                }
            }
            .apply()
        _settings.value = settings
    }

    private fun read() = SettingsRecord(
        theme = preferences.getString(KEY_THEME, "System default") ?: "System default",
        gridDensity = preferences.getString(KEY_GRID, "Comfortable") ?: "Comfortable",
        newMemoriesNotifications = preferences.getBoolean(KEY_MEMORY_NOTIFICATIONS, true),
        storagePermissionMode = preferences.getString(KEY_STORAGE_PERMISSION_MODE, null),
    )

    private companion object {
        const val KEY_THEME = "theme"
        const val KEY_GRID = "grid_density"
        const val KEY_MEMORY_NOTIFICATIONS = "new_memories_notifications"
        const val KEY_STORAGE_PERMISSION_MODE = "storage_permission_mode"
    }
}
