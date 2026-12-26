package com.bytecoder.galleria.data.datasource.local

import android.content.SharedPreferences
import java.security.MessageDigest

class AppLockPreferencesDataSource(private val preferences: SharedPreferences) {
    fun hasPin(): Boolean = runCatching { !preferences.getString(KEY_PIN_HASH, "").isNullOrBlank() }.getOrDefault(false)

    fun setPin(pin: String) {
        runCatching {
            if (pin.isBlank()) {
                preferences.edit().remove(KEY_PIN_HASH).apply()
            } else {
                preferences.edit().putString(KEY_PIN_HASH, hash(pin)).apply()
            }
        }
    }

    fun verifyPin(pin: String): Boolean = runCatching { preferences.getString(KEY_PIN_HASH, null) == hash(pin) }.getOrDefault(false)

    // Security Question & Encrypted Answer Hash
    fun hasSecurityQuestion(): Boolean = runCatching { !preferences.getString(KEY_SEC_QUESTION, "").isNullOrBlank() }.getOrDefault(false)
    fun getSecurityQuestion(): String? = runCatching { preferences.getString(KEY_SEC_QUESTION, null) }.getOrNull()

    fun setSecurityQuestion(question: String, answer: String) {
        runCatching {
            if (question.isBlank() || answer.isBlank()) {
                preferences.edit().remove(KEY_SEC_QUESTION).remove(KEY_SEC_ANSWER_HASH).apply()
            } else {
                preferences.edit()
                    .putString(KEY_SEC_QUESTION, question.trim())
                    .putString(KEY_SEC_ANSWER_HASH, hash(answer.trim().lowercase()))
                    .apply()
            }
        }
    }

    fun verifySecurityAnswer(answer: String): Boolean {
        return runCatching {
            val storedHash = preferences.getString(KEY_SEC_ANSWER_HASH, null) ?: return false
            storedHash == hash(answer.trim().lowercase())
        }.getOrDefault(false)
    }

    // Multi-Auth Mode Toggles
    fun isAuthModeEnabled(mode: String): Boolean = runCatching {
        when (mode) {
            "In-App PIN" -> preferences.getBoolean(KEY_AUTH_PIN, true)
            "Device Security" -> preferences.getBoolean(KEY_AUTH_DEVICE, false)
            "Biometric" -> preferences.getBoolean(KEY_AUTH_BIOMETRIC, false)
            else -> false
        }
    }.getOrDefault(mode == "In-App PIN")

    fun setAuthModeEnabled(mode: String, enabled: Boolean) {
        runCatching {
            val key = when (mode) {
                "In-App PIN" -> KEY_AUTH_PIN
                "Device Security" -> KEY_AUTH_DEVICE
                "Biometric" -> KEY_AUTH_BIOMETRIC
                else -> return
            }
            preferences.edit().putBoolean(key, enabled).apply()
        }
    }

    // Failed Attempts & Cooldown
    fun getFailedAttempts(): Int = runCatching { preferences.getInt(KEY_FAILED_ATTEMPTS, 0) }.getOrDefault(0)
    fun recordFailedAttempt(): Int {
        val attempts = getFailedAttempts() + 1
        runCatching { preferences.edit().putInt(KEY_FAILED_ATTEMPTS, attempts).apply() }
        return attempts
    }
    fun resetFailedAttempts() {
        runCatching { preferences.edit().putInt(KEY_FAILED_ATTEMPTS, 0).remove(KEY_COOLDOWN_UNTIL).apply() }
    }

    fun getCooldownUntil(): Long = runCatching { preferences.getLong(KEY_COOLDOWN_UNTIL, 0L) }.getOrDefault(0L)
    fun setCooldownUntil(timestampMs: Long) {
        runCatching { preferences.edit().putLong(KEY_COOLDOWN_UNTIL, timestampMs).apply() }
    }

    // Wipe Lock Data
    fun wipe() {
        runCatching { preferences.edit().clear().apply() }
    }

    private fun hash(value: String): String = runCatching {
        MessageDigest.getInstance("SHA-256")
            .digest(value.toByteArray())
            .joinToString("") { byte -> "%02x".format(byte) }
    }.getOrDefault(value)

    private companion object {
        const val KEY_PIN_HASH = "pin_hash"
        const val KEY_SEC_QUESTION = "security_question"
        const val KEY_SEC_ANSWER_HASH = "security_answer_hash"
        const val KEY_AUTH_PIN = "auth_pin_enabled"
        const val KEY_AUTH_DEVICE = "auth_device_enabled"
        const val KEY_AUTH_BIOMETRIC = "auth_biometric_enabled"
        const val KEY_FAILED_ATTEMPTS = "failed_attempts"
        const val KEY_COOLDOWN_UNTIL = "cooldown_until"
    }
}
