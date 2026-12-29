package com.bytecoder.galleria.data.repository

import com.bytecoder.galleria.data.datasource.local.AppLockPreferencesDataSource
import com.bytecoder.galleria.domain.repository.AppLockRepository

class AppLockRepositoryImpl(private val dataSource: AppLockPreferencesDataSource) : AppLockRepository {
    override fun hasPin(): Boolean = dataSource.hasPin()
    override fun setPin(pin: String) = dataSource.setPin(pin)
    override fun verifyPin(pin: String): Boolean = dataSource.verifyPin(pin)

    override fun hasSecurityQuestion(): Boolean = dataSource.hasSecurityQuestion()
    override fun getSecurityQuestion(): String? = dataSource.getSecurityQuestion()
    override fun setSecurityQuestion(question: String, answer: String) = dataSource.setSecurityQuestion(question, answer)
    override fun verifySecurityAnswer(answer: String): Boolean = dataSource.verifySecurityAnswer(answer)

    override fun isAuthModeEnabled(mode: String): Boolean = dataSource.isAuthModeEnabled(mode)
    override fun setAuthModeEnabled(mode: String, enabled: Boolean) = dataSource.setAuthModeEnabled(mode, enabled)
    override fun hasPrimaryAuthMode(): Boolean = dataSource.hasPrimaryAuthMode()
    override fun applyAuthConfiguration(
        deviceEnabled: Boolean,
        customEnabled: Boolean,
        biometricEnabled: Boolean,
    ): Result<Unit> = dataSource.applyAuthConfiguration(deviceEnabled, customEnabled, biometricEnabled)

    override fun getFailedAttempts(): Int = dataSource.getFailedAttempts()
    override fun recordFailedAttempt(): Int = dataSource.recordFailedAttempt()
    override fun resetFailedAttempts() = dataSource.resetFailedAttempts()
    override fun getCooldownUntil(): Long = dataSource.getCooldownUntil()
    override fun setCooldownUntil(timestampMs: Long) = dataSource.setCooldownUntil(timestampMs)

    override fun wipe() = dataSource.wipe()
}
