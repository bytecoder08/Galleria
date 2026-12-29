package com.bytecoder.galleria.data.datasource.local

import android.content.SharedPreferences
import com.bytecoder.galleria.data.datasource.local.AppLockPreferencesDataSource.Companion.MODE_BIOMETRIC
import com.bytecoder.galleria.data.datasource.local.AppLockPreferencesDataSource.Companion.MODE_DEVICE_SECURITY
import com.bytecoder.galleria.data.datasource.local.AppLockPreferencesDataSource.Companion.MODE_IN_APP_PIN
import com.bytecoder.galleria.data.datasource.local.AppLockPreferencesDataSource.Companion.MSG_PRIMARY_AUTH_REQUIRED
import com.bytecoder.galleria.data.datasource.local.AppLockPreferencesDataSource.Companion.isValidAuthCombination
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppLockPreferencesDataSourceTest {

    @Test
    fun authCombinationTruthTableMatchesSpec() {
        assertTrue(isValidAuthCombination(deviceEnabled = true, customEnabled = false, biometricEnabled = false))
        assertTrue(isValidAuthCombination(deviceEnabled = true, customEnabled = false, biometricEnabled = true))
        assertTrue(isValidAuthCombination(deviceEnabled = false, customEnabled = true, biometricEnabled = false))
        assertTrue(isValidAuthCombination(deviceEnabled = false, customEnabled = true, biometricEnabled = true))
        assertTrue(isValidAuthCombination(deviceEnabled = true, customEnabled = true, biometricEnabled = false))
        assertTrue(isValidAuthCombination(deviceEnabled = true, customEnabled = true, biometricEnabled = true))
        assertFalse(isValidAuthCombination(deviceEnabled = false, customEnabled = false, biometricEnabled = true))
        assertFalse(isValidAuthCombination(deviceEnabled = false, customEnabled = false, biometricEnabled = false))
    }

    @Test
    fun disablingCustomPinWhileDeviceEnabledClearsPinAndRecoveryAndKeepsBiometric() {
        val prefs = InMemorySharedPreferences()
        val ds = AppLockPreferencesDataSource(prefs)

        ds.setPin("1234")
        ds.setSecurityQuestion("First pet?", "Rex")
        ds.setAuthModeEnabled(MODE_IN_APP_PIN, true)
        ds.setAuthModeEnabled(MODE_DEVICE_SECURITY, true)
        ds.setAuthModeEnabled(MODE_BIOMETRIC, true)
        ds.recordFailedAttempt()
        ds.setCooldownUntil(99999L)

        val result = ds.applyAuthConfiguration(
            deviceEnabled = true,
            customEnabled = false,
            biometricEnabled = true,
        )

        assertTrue(result.isSuccess)
        assertTrue(ds.isAuthModeEnabled(MODE_DEVICE_SECURITY))
        assertFalse(ds.isAuthModeEnabled(MODE_IN_APP_PIN))
        assertTrue(ds.isAuthModeEnabled(MODE_BIOMETRIC))
        assertTrue(ds.hasPrimaryAuthMode())

        assertFalse(ds.hasPin())
        assertFalse(ds.verifyPin("1234"))
        assertFalse(ds.hasSecurityQuestion())
        assertNull(ds.getSecurityQuestion())
        assertFalse(ds.verifySecurityAnswer("Rex"))
        assertEquals(0, ds.getFailedAttempts())
        assertEquals(0L, ds.getCooldownUntil())
    }

    @Test
    fun disablingCustomPinWithoutDevicePinIsBlockedEvenWhenBiometricEnabled() {
        val prefs = InMemorySharedPreferences()
        val ds = AppLockPreferencesDataSource(prefs)

        ds.setPin("4321")
        ds.setSecurityQuestion("Birth city?", "Pune")
        ds.setAuthModeEnabled(MODE_IN_APP_PIN, true)
        ds.setAuthModeEnabled(MODE_BIOMETRIC, true)

        val result = ds.applyAuthConfiguration(
            deviceEnabled = false,
            customEnabled = false,
            biometricEnabled = true,
        )

        assertTrue(result.isFailure)
        assertEquals(MSG_PRIMARY_AUTH_REQUIRED, result.exceptionOrNull()?.message)

        // Previous valid configuration and recovery data stay intact.
        assertTrue(ds.isAuthModeEnabled(MODE_IN_APP_PIN))
        assertTrue(ds.isAuthModeEnabled(MODE_BIOMETRIC))
        assertTrue(ds.hasPin())
        assertTrue(ds.verifyPin("4321"))
        assertTrue(ds.hasSecurityQuestion())
        assertTrue(ds.verifySecurityAnswer("Pune"))
    }

    @Test
    fun disablingDevicePinWithoutCustomPinIsBlockedEvenWhenBiometricEnabled() {
        val prefs = InMemorySharedPreferences()
        val ds = AppLockPreferencesDataSource(prefs)

        ds.setAuthModeEnabled(MODE_DEVICE_SECURITY, true)
        ds.setAuthModeEnabled(MODE_IN_APP_PIN, false)
        ds.setAuthModeEnabled(MODE_BIOMETRIC, true)

        ds.setAuthModeEnabled(MODE_DEVICE_SECURITY, false)
        assertTrue(ds.isAuthModeEnabled(MODE_DEVICE_SECURITY))
        assertTrue(ds.hasPrimaryAuthMode())

        val result = ds.applyAuthConfiguration(
            deviceEnabled = false,
            customEnabled = false,
            biometricEnabled = true,
        )
        assertTrue(result.isFailure)
        assertTrue(ds.isAuthModeEnabled(MODE_DEVICE_SECURITY))
        assertTrue(ds.isAuthModeEnabled(MODE_BIOMETRIC))
    }

    @Test
    fun setAuthModeEnabledCannotEnableBiometricOnlyOrDisableLastPrimary() {
        val prefs = InMemorySharedPreferences()
        val ds = AppLockPreferencesDataSource(prefs)

        // Fresh state with no primary lock: enabling Biometric alone is rejected.
        ds.setAuthModeEnabled(MODE_BIOMETRIC, true)
        assertFalse(ds.isAuthModeEnabled(MODE_BIOMETRIC))
        assertFalse(ds.hasPrimaryAuthMode())

        // With Custom PIN only + Biometric: disabling Custom PIN is rejected.
        ds.setPin("2580")
        ds.setAuthModeEnabled(MODE_IN_APP_PIN, true)
        ds.setAuthModeEnabled(MODE_BIOMETRIC, true)
        assertTrue(ds.isAuthModeEnabled(MODE_BIOMETRIC))
        ds.setAuthModeEnabled(MODE_IN_APP_PIN, false)
        assertTrue(ds.isAuthModeEnabled(MODE_IN_APP_PIN))
    }

    @Test
    fun togglingBiometricWhileCustomPinRemainsEnabledPreservesRecovery() {
        val prefs = InMemorySharedPreferences()
        val ds = AppLockPreferencesDataSource(prefs)

        ds.setPin("9876")
        ds.setSecurityQuestion("Favorite teacher?", "Sharma")
        ds.setAuthModeEnabled(MODE_IN_APP_PIN, true)

        val enableBio = ds.applyAuthConfiguration(deviceEnabled = false, customEnabled = true, biometricEnabled = true)
        assertTrue(enableBio.isSuccess)
        assertTrue(ds.verifyPin("9876"))
        assertTrue(ds.verifySecurityAnswer("Sharma"))

        val disableBio = ds.applyAuthConfiguration(deviceEnabled = false, customEnabled = true, biometricEnabled = false)
        assertTrue(disableBio.isSuccess)
        assertFalse(ds.isAuthModeEnabled(MODE_BIOMETRIC))
        assertTrue(ds.verifyPin("9876"))
        assertTrue(ds.verifySecurityAnswer("Sharma"))
    }

    @Test
    fun legacyPinWithoutAuthFlagsRemainsValidAndPrimary() {
        val prefs = InMemorySharedPreferences()
        val ds = AppLockPreferencesDataSource(prefs)
        ds.setPin("1122")

        assertTrue(ds.isAuthModeEnabled(MODE_IN_APP_PIN))
        assertFalse(ds.isAuthModeEnabled(MODE_DEVICE_SECURITY))
        assertFalse(ds.isAuthModeEnabled(MODE_BIOMETRIC))
        assertTrue(ds.hasPrimaryAuthMode())
    }

    @Test
    fun legacyBiometricOnlyStateIsNotTreatedAsPrimaryWithoutDeletingData() {
        val prefs = InMemorySharedPreferences()
        prefs.edit()
            .putBoolean("auth_device_enabled", false)
            .putBoolean("auth_pin_enabled", false)
            .putBoolean("auth_biometric_enabled", true)
            .apply()
        val ds = AppLockPreferencesDataSource(prefs)
        // Store a PIN hash directly without flipping auth_pin_enabled to simulate corrupted legacy state.
        ds.setPin("5566")
        ds.setSecurityQuestion("City?", "Delhi")

        assertFalse(ds.hasPrimaryAuthMode())
        assertTrue(ds.isAuthModeEnabled(MODE_BIOMETRIC))
        assertTrue(ds.hasPin())
        assertTrue(ds.hasSecurityQuestion())
    }

    private class InMemorySharedPreferences : SharedPreferences {
        private val data = mutableMapOf<String, Any?>()

        override fun getAll(): MutableMap<String, *> = data.toMutableMap()
        override fun getString(key: String?, defValue: String?): String? = data[key] as? String ?: defValue
        @Suppress("UNCHECKED_CAST")
        override fun getStringSet(key: String?, defValues: MutableSet<String>?): MutableSet<String>? =
            (data[key] as? Set<String>)?.toMutableSet() ?: defValues
        override fun getInt(key: String?, defValue: Int): Int = data[key] as? Int ?: defValue
        override fun getLong(key: String?, defValue: Long): Long = data[key] as? Long ?: defValue
        override fun getFloat(key: String?, defValue: Float): Float = data[key] as? Float ?: defValue
        override fun getBoolean(key: String?, defValue: Boolean): Boolean = data[key] as? Boolean ?: defValue
        override fun contains(key: String?): Boolean = data.containsKey(key)
        override fun edit(): SharedPreferences.Editor = EditorImpl()
        override fun registerOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) = Unit
        override fun unregisterOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) = Unit

        private inner class EditorImpl : SharedPreferences.Editor {
            private val pending = mutableMapOf<String, Any?>()
            private val removals = mutableSetOf<String>()
            private var clearAll = false

            override fun putString(key: String?, value: String?) = apply { if (key != null) pending[key] = value }
            override fun putStringSet(key: String?, values: MutableSet<String>?) = apply {
                if (key != null) pending[key] = values?.toSet()
            }
            override fun putInt(key: String?, value: Int) = apply { if (key != null) pending[key] = value }
            override fun putLong(key: String?, value: Long) = apply { if (key != null) pending[key] = value }
            override fun putFloat(key: String?, value: Float) = apply { if (key != null) pending[key] = value }
            override fun putBoolean(key: String?, value: Boolean) = apply { if (key != null) pending[key] = value }
            override fun remove(key: String?) = apply { if (key != null) removals += key }
            override fun clear() = apply { clearAll = true }

            override fun commit(): Boolean {
                apply()
                return true
            }

            override fun apply() {
                if (clearAll) {
                    data.clear()
                    clearAll = false
                }
                removals.forEach { data.remove(it) }
                pending.forEach { (k, v) -> data[k] = v }
                removals.clear()
                pending.clear()
            }
        }
    }
}
