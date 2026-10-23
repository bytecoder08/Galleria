package com.bytecoder.galleria.domain.repository

interface AppLockRepository {
    fun hasPin(): Boolean
    fun setPin(pin: String)
    fun verifyPin(pin: String): Boolean
}
