package com.bytecoder.galleria.data.datasource.local

import android.content.SharedPreferences
import androidx.core.content.edit
import com.bytecoder.galleria.domain.model.BackupPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class BackupPreferencesDataSource(private val preferences: SharedPreferences) {
    private val _preferences = MutableStateFlow(read())
    val preferencesFlow: StateFlow<BackupPreferences> = _preferences.asStateFlow()

    fun current(): BackupPreferences = _preferences.value

    fun update(transform: (BackupPreferences) -> BackupPreferences) {
        val next = transform(_preferences.value)
        preferences.edit {
            putBoolean(KEY_ENABLED, next.enabled)
            putBoolean(KEY_AUTO_BACKUP, next.autoBackup)
            putBoolean(KEY_BACKUP_PHOTOS, next.backupPhotos)
            putBoolean(KEY_BACKUP_VIDEOS, next.backupVideos)
            putBoolean(KEY_INCLUDE_NEW_ALBUMS, next.includeNewAlbums)
            putBoolean(KEY_WIFI_ONLY, next.wifiOnly)
            putBoolean(KEY_ALLOW_MOBILE_DATA, next.allowMobileData)
            putBoolean(KEY_CHARGING_ONLY, next.chargingOnly)
            putBoolean(KEY_ONBOARDING_SEEN, next.onboardingSeen)
        }
        _preferences.value = next
    }

    private fun read() = BackupPreferences(
        enabled = preferences.getBoolean(KEY_ENABLED, false),
        autoBackup = preferences.getBoolean(KEY_AUTO_BACKUP, false),
        backupPhotos = preferences.getBoolean(KEY_BACKUP_PHOTOS, true),
        backupVideos = preferences.getBoolean(KEY_BACKUP_VIDEOS, true),
        includeNewAlbums = preferences.getBoolean(KEY_INCLUDE_NEW_ALBUMS, true),
        wifiOnly = preferences.getBoolean(KEY_WIFI_ONLY, true),
        allowMobileData = preferences.getBoolean(KEY_ALLOW_MOBILE_DATA, false),
        chargingOnly = preferences.getBoolean(KEY_CHARGING_ONLY, false),
        onboardingSeen = preferences.getBoolean(KEY_ONBOARDING_SEEN, false),
    )

    private companion object {
        const val KEY_ENABLED = "backup_enabled"
        const val KEY_AUTO_BACKUP = "auto_backup"
        const val KEY_BACKUP_PHOTOS = "backup_photos"
        const val KEY_BACKUP_VIDEOS = "backup_videos"
        const val KEY_INCLUDE_NEW_ALBUMS = "include_new_albums"
        const val KEY_WIFI_ONLY = "wifi_only"
        const val KEY_ALLOW_MOBILE_DATA = "allow_mobile_data"
        const val KEY_CHARGING_ONLY = "charging_only"
        const val KEY_ONBOARDING_SEEN = "onboarding_seen"
    }
}
