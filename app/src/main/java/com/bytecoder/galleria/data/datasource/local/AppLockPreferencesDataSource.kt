package com.bytecoder.galleria.data.datasource.local

import android.content.SharedPreferences
import java.security.MessageDigest

class AppLockPreferencesDataSource(private val preferences: SharedPreferences) {
    fun hasPin(): Boolean = preferences.contains(KEY_PIN_HASH)

    fun setPin(pin: String) {
        preferences.edit().putString(KEY_PIN_HASH, hash(pin)).apply()
    }

    fun verifyPin(pin: String): Boolean = preferences.getString(KEY_PIN_HASH, null) == hash(pin)

    private fun hash(value: String): String = MessageDigest.getInstance("SHA-256")
        .digest(value.toByteArray())
        .joinToString("") { byte -> "%02x".format(byte) }

    private companion object { const val KEY_PIN_HASH = "pin_hash" }
}
