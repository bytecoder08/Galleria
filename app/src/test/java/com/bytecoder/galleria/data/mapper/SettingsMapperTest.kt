package com.bytecoder.galleria.data.mapper

import com.bytecoder.galleria.data.datasource.local.SettingsRecord
import com.bytecoder.galleria.domain.model.AppSettings
import org.junit.Assert.assertEquals
import org.junit.Test

class SettingsMapperTest {
    @Test
    fun mapsSettingsBothDirectionsWithoutDroppingPreferences() {
        val record = SettingsRecord(
            theme = "OLED dark",
            gridDensity = "Compact",
            newMemoriesNotifications = false,
        )
        val mapper = SettingsMapper()

        val domain = mapper.toDomain(record)
        val roundTrip = mapper.toRecord(domain)

        assertEquals(AppSettings("OLED dark", "Compact", false), domain)
        assertEquals(record, roundTrip)
    }
}
