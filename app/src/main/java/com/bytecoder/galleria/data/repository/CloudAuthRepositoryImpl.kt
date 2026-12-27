package com.bytecoder.galleria.data.repository

import android.content.Intent
import com.bytecoder.galleria.data.datasource.local.CloudFolderDao
import com.bytecoder.galleria.data.datasource.remote.GoogleAuthDataSource
import com.bytecoder.galleria.domain.model.BackupAccount
import com.bytecoder.galleria.domain.repository.AuthResult
import com.bytecoder.galleria.domain.repository.CloudAuthRepository
import kotlinx.coroutines.flow.StateFlow

class CloudAuthRepositoryImpl(
    private val authDataSource: GoogleAuthDataSource,
    private val cloudFolderDao: CloudFolderDao,
) : CloudAuthRepository {

    override val account: StateFlow<BackupAccount> = authDataSource.account

    override suspend fun requestAuthorization(): AuthResult {
        val result = authDataSource.requestAuthorization()
        if (result is AuthResult.Authorized && result.email.isBlank()) {
            authDataSource.resolveEmailIfMissing()
        }
        return result
    }

    override suspend fun onAuthorizationResult(data: Intent?): AuthResult =
        authDataSource.onAuthorizationResult(data)

    override suspend fun getValidAccessToken(): String? =
        authDataSource.getValidAccessToken()

    override suspend fun markNeedsReauth() {
        authDataSource.markNeedsReauth()
    }

    override suspend fun disconnect() {
        authDataSource.disconnect()
        // Clear cached Drive folder IDs so a future different account resolves its own folders.
        cloudFolderDao.clearAll()
    }
}
