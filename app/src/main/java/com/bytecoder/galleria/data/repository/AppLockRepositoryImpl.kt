package com.bytecoder.galleria.data.repository

import com.bytecoder.galleria.data.datasource.local.AppLockPreferencesDataSource
import com.bytecoder.galleria.domain.repository.AppLockRepository

class AppLockRepositoryImpl(private val dataSource: AppLockPreferencesDataSource) : AppLockRepository {
    override fun hasPin(): Boolean = dataSource.hasPin()
    override fun setPin(pin: String) = dataSource.setPin(pin)
    override fun verifyPin(pin: String): Boolean = dataSource.verifyPin(pin)
}
