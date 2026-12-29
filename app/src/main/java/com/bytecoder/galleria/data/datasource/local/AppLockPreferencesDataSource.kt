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
            MODE_IN_APP_PIN -> preferences.getBoolean(KEY_AUTH_PIN, true)
            MODE_DEVICE_SECURITY -> preferences.getBoolean(KEY_AUTH_DEVICE, false)
            MODE_BIOMETRIC -> preferences.getBoolean(KEY_AUTH_BIOMETRIC, false)
            else -> false
        }
    }.getOrDefault(mode == MODE_IN_APP_PIN)

    /**
     * Returns true when at least one mandatory primary lock (Device Security or configured In-App PIN)
     * is currently enabled. Biometric is optional and never satisfies this requirement on its own.
     */
    fun hasPrimaryAuthMode(): Boolean {
        val deviceEnabled = isAuthModeEnabled(MODE_DEVICE_SECURITY)
        val customEnabled = isAuthModeEnabled(MODE_IN_APP_PIN) && hasPin()
        return deviceEnabled || customEnabled
    }

    fun setAuthModeEnabled(mode: String, enabled: Boolean) {
        runCatching {
            val key = when (mode) {
                MODE_IN_APP_PIN -> KEY_AUTH_PIN
                MODE_DEVICE_SECURITY -> KEY_AUTH_DEVICE
                MODE_BIOMETRIC -> KEY_AUTH_BIOMETRIC
                else -> return
            }
            if (!enabled) {
                when (mode) {
                    MODE_IN_APP_PIN -> {
                        if (!isAuthModeEnabled(MODE_DEVICE_SECURITY)) {
                            // Never allow disabling Custom PIN unless Device PIN is active.
                            return
                        }
                    }
                    MODE_DEVICE_SECURITY -> {
                        if (!(isAuthModeEnabled(MODE_IN_APP_PIN) && hasPin())) {
                            // Never allow disabling Device PIN unless a Custom PIN is active.
                            return
                        }
                    }
                    MODE_BIOMETRIC -> {
                        // Biometric is optional and can always be disabled.
                    }
                }
            } else if (mode == MODE_BIOMETRIC && !hasPrimaryAuthMode()) {
                // Never allow enabling a biometric-only configuration.
                return
            }
            preferences.edit().putBoolean(key, enabled).apply()
        }
    }

    /**
     * Atomically validates and persists the full Vault authentication configuration.
     * Enforces that at least one primary method (Device PIN or configured Custom PIN)
     * remains enabled; Biometric is optional and cannot be the sole method.
     *
     * When Custom PIN is intentionally disabled while Device PIN remains enabled,
     * its saved PIN hash and recovery question/answer are removed in the same edit,
     * leaving Vault media, encryption keys, Device PIN, and Biometric untouched.
     */
    fun applyAuthConfiguration(
        deviceEnabled: Boolean,
        customEnabled: Boolean,
        biometricEnabled: Boolean,
    ): Result<Unit> {
        if (!isValidAuthCombination(deviceEnabled, customEnabled, biometricEnabled)) {
            return Result.failure(IllegalArgumentException(MSG_PRIMARY_AUTH_REQUIRED))
        }
        if (customEnabled && !hasPin()) {
            return Result.failure(
                IllegalStateException("Set up a Custom PIN before enabling it as an authentication method."),
            )
        }
        return runCatching {
            val editor = preferences.edit()
                .putBoolean(KEY_AUTH_DEVICE, deviceEnabled)
                .putBoolean(KEY_AUTH_PIN, customEnabled)
                .putBoolean(KEY_AUTH_BIOMETRIC, biometricEnabled)

            if (!customEnabled && deviceEnabled) {
                editor
                    .remove(KEY_PIN_HASH)
                    .remove(KEY_SEC_QUESTION)
                    .remove(KEY_SEC_ANSWER_HASH)
                    .putInt(KEY_FAILED_ATTEMPTS, 0)
                    .remove(KEY_COOLDOWN_UNTIL)
            }

            editor.apply()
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

    companion object {
        const val MODE_IN_APP_PIN = "In-App PIN"
        const val MODE_DEVICE_SECURITY = "Device Security"
        const val MODE_BIOMETRIC = "Biometric"

        const val MSG_PRIMARY_AUTH_REQUIRED =
            "At least one primary authentication method must remain enabled. Enable Device PIN before disabling Custom PIN."
        const val MSG_ENABLE_CUSTOM_BEFORE_DISABLING_DEVICE =
            "At least one primary authentication method must remain enabled. Enable Custom PIN before disabling Device PIN."

        fun isValidAuthCombination(
            deviceEnabled: Boolean,
            customEnabled: Boolean,
            biometricEnabled: Boolean,
        ): Boolean = when {
            deviceEnabled || customEnabled -> true
            biometricEnabled -> false // Biometric cannot be the sole auth method.
            else -> false
        }

        private const val KEY_PIN_HASH = "pin_hash"
        private const val KEY_SEC_QUESTION = "security_question"
        private const val KEY_SEC_ANSWER_HASH = "security_answer_hash"
        private const val KEY_AUTH_PIN = "auth_pin_enabled"
        private const val KEY_AUTH_DEVICE = "auth_device_enabled"
        private const val KEY_AUTH_BIOMETRIC = "auth_biometric_enabled"
        private const val KEY_FAILED_ATTEMPTS = "failed_attempts"
        private const val KEY_COOLDOWN_UNTIL = "cooldown_until"
    }
}
