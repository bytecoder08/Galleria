package com.bytecoder.galleria.feature.vault.lock

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.bytecoder.galleria.domain.usecase.SetAppLockPinUseCase
import com.bytecoder.galleria.domain.usecase.VerifyAppLockPinUseCase

class AppLockViewModel(private val setPin: SetAppLockPinUseCase, private val verifyPin: VerifyAppLockPinUseCase) : ViewModel() {
    fun savePin(pin: String) = setPin(pin)
    fun isValid(pin: String) = verifyPin(pin)
}

class AppLockViewModelFactory(private val setPin: SetAppLockPinUseCase, private val verifyPin: VerifyAppLockPinUseCase) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T = AppLockViewModel(setPin, verifyPin) as T
}
