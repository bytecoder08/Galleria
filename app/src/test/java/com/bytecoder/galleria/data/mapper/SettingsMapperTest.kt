package com.bytecoder.galleria.data.mapper

import com.bytecoder.galleria.data.datasource.local.SettingsRecord
import com.bytecoder.galleria.domain.model.AppSettings
import com.bytecoder.galleria.domain.model.StoragePermissionMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SettingsMapperTest {
    @Test
    fun mapsSettingsBothDirectionsWithoutDroppingPreferences() {
        val record = SettingsRecord(
            theme = "OLED dark",
            gridDensity = "Compact",
            newMemoriesNotifications = false,
            storagePermissionMode = StoragePermissionMode.APPROVE_INDIVIDUALLY.storageKey,
        )
        val mapper = SettingsMapper()

        val domain = mapper.toDomain(record)
        val roundTrip = mapper.toRecord(domain)

        assertEquals(
            AppSettings("OLED dark", "Compact", false, StoragePermissionMode.APPROVE_INDIVIDUALLY),
            domain,
        )
        assertEquals(record, roundTrip)
    }

    @Test
    fun unknownOrMissingStoragePermissionModeMapsToNull() {
        val mapper = SettingsMapper()
        val domain = mapper.toDomain(SettingsRecord("Light", "Comfortable", true, "legacy_unknown"))
        assertNull(domain.storagePermissionMode)
    }
}
