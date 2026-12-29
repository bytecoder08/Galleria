package com.bytecoder.galleria.domain.repository

interface AppLockRepository {
    fun hasPin(): Boolean
    fun setPin(pin: String)
    fun verifyPin(pin: String): Boolean

    fun hasSecurityQuestion(): Boolean
    fun getSecurityQuestion(): String?
    fun setSecurityQuestion(question: String, answer: String)
    fun verifySecurityAnswer(answer: String): Boolean

    fun isAuthModeEnabled(mode: String): Boolean
    fun setAuthModeEnabled(mode: String, enabled: Boolean)
    fun hasPrimaryAuthMode(): Boolean
    fun applyAuthConfiguration(
        deviceEnabled: Boolean,
        customEnabled: Boolean,
        biometricEnabled: Boolean,
    ): Result<Unit>

    fun getFailedAttempts(): Int
    fun recordFailedAttempt(): Int
    fun resetFailedAttempts()
    fun getCooldownUntil(): Long
    fun setCooldownUntil(timestampMs: Long)

    fun wipe()
}
