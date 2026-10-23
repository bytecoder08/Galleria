package com.bytecoder.galleria.domain.usecase

import com.bytecoder.galleria.domain.repository.AppLockRepository

class VerifyAppLockPinUseCase(private val repository: AppLockRepository) {
    operator fun invoke(pin: String): Boolean = repository.verifyPin(pin)
}
