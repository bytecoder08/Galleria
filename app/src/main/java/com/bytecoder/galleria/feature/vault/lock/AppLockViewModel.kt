package com.bytecoder.galleria.feature.vault.lock

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.bytecoder.galleria.domain.repository.AppLockRepository
import com.bytecoder.galleria.domain.repository.VaultRepository

class AppLockViewModel(
    private val appLockRepository: AppLockRepository,
    private val vaultRepository: VaultRepository,
) : ViewModel() {
    fun hasPin(): Boolean = appLockRepository.hasPin()
    fun savePin(pin: String) {
        appLockRepository.setPin(pin)
        appLockRepository.setAuthModeEnabled("In-App PIN", true)
        appLockRepository.resetFailedAttempts()
    }
    fun isValid(pin: String): Boolean {
        val valid = appLockRepository.verifyPin(pin)
        if (valid) {
            appLockRepository.resetFailedAttempts()
        }
        return valid
    }

    fun hasSecurityQuestion(): Boolean = appLockRepository.hasSecurityQuestion()
    fun getSecurityQuestion(): String? = appLockRepository.getSecurityQuestion()
    fun setSecurityQuestion(question: String, answer: String) {
        appLockRepository.setSecurityQuestion(question, answer)
    }
    fun verifySecurityAnswer(answer: String): Boolean {
        val valid = appLockRepository.verifySecurityAnswer(answer)
        if (valid) {
            appLockRepository.resetFailedAttempts()
        }
        return valid
    }

    fun isAuthModeEnabled(mode: String): Boolean = appLockRepository.isAuthModeEnabled(mode)
    fun setAuthModeEnabled(mode: String, enabled: Boolean) = appLockRepository.setAuthModeEnabled(mode, enabled)
    fun hasPrimaryAuthMode(): Boolean = appLockRepository.hasPrimaryAuthMode()
    fun applyAuthConfiguration(
        deviceEnabled: Boolean,
        customEnabled: Boolean,
        biometricEnabled: Boolean,
    ): Result<Unit> = appLockRepository.applyAuthConfiguration(deviceEnabled, customEnabled, biometricEnabled)

    fun recordFailedAttempt(): Int = appLockRepository.recordFailedAttempt()
    fun resetFailedAttempts() = appLockRepository.resetFailedAttempts()
    fun getFailedAttempts(): Int = appLockRepository.getFailedAttempts()
    fun getCooldownUntil(): Long = appLockRepository.getCooldownUntil()
    fun setCooldownUntil(timestampMs: Long) = appLockRepository.setCooldownUntil(timestampMs)

    fun wipeVault() {
        appLockRepository.wipe()
        vaultRepository.wipe()
    }
}

class AppLockViewModelFactory(
    private val appLockRepository: AppLockRepository,
    private val vaultRepository: VaultRepository,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T = AppLockViewModel(appLockRepository, vaultRepository) as T
}
