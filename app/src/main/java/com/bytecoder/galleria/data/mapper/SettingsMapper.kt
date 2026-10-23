package com.bytecoder.galleria.data.mapper

import com.bytecoder.galleria.data.datasource.local.SettingsRecord
import com.bytecoder.galleria.domain.model.AppSettings

class SettingsMapper {
    fun toDomain(record: SettingsRecord) = AppSettings(
        theme = record.theme,
        gridDensity = record.gridDensity,
        newMemoriesNotifications = record.newMemoriesNotifications,
    )

    fun toRecord(settings: AppSettings) = SettingsRecord(
        theme = settings.theme,
        gridDensity = settings.gridDensity,
        newMemoriesNotifications = settings.newMemoriesNotifications,
    )
}
