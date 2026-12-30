package com.bytecoder.galleria.data.mapper

import com.bytecoder.galleria.data.datasource.local.SettingsRecord
import com.bytecoder.galleria.domain.model.AppSettings
import com.bytecoder.galleria.domain.model.StoragePermissionMode

class SettingsMapper {
    fun toDomain(record: SettingsRecord) = AppSettings(
        theme = record.theme,
        gridDensity = record.gridDensity,
        newMemoriesNotifications = record.newMemoriesNotifications,
        storagePermissionMode = StoragePermissionMode.fromStorageKey(record.storagePermissionMode),
    )

    fun toRecord(settings: AppSettings) = SettingsRecord(
        theme = settings.theme,
        gridDensity = settings.gridDensity,
        newMemoriesNotifications = settings.newMemoriesNotifications,
        storagePermissionMode = settings.storagePermissionMode?.storageKey,
    )
}
