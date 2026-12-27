package com.bytecoder.galleria.domain.repository

import android.content.IntentSender
import com.bytecoder.galleria.domain.model.BackupAccount
import kotlinx.coroutines.flow.StateFlow

sealed interface AuthResult {
    data class Authorized(val email: String) : AuthResult
    data class ResolutionRequired(val intentSender: IntentSender) : AuthResult
    data class Failed(val message: String) : AuthResult
}

interface CloudAuthRepository {
    val account: StateFlow<BackupAccount>
    suspend fun requestAuthorization(): AuthResult
    suspend fun onAuthorizationResult(data: android.content.Intent?): AuthResult
    suspend fun getValidAccessToken(): String?
    suspend fun markNeedsReauth()
    suspend fun disconnect()
}
