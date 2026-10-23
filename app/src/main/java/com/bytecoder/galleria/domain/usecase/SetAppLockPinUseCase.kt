package com.bytecoder.galleria.domain.usecase

import com.bytecoder.galleria.domain.repository.AppLockRepository

class SetAppLockPinUseCase(private val repository: AppLockRepository) {
    operator fun invoke(pin: String) = repository.setPin(pin)
}
