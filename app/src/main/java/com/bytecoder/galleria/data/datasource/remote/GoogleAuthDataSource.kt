package com.bytecoder.galleria.data.datasource.remote

import android.content.Context
import android.content.Intent
import com.bytecoder.galleria.data.datasource.local.SecureCredentialStore
import com.bytecoder.galleria.domain.model.BackupAccount
import com.bytecoder.galleria.domain.repository.AuthResult
import com.google.android.gms.auth.api.identity.AuthorizationClient
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.URL
import javax.net.ssl.HttpsURLConnection
import kotlin.coroutines.resume

/**
 * Handles Google Drive OAuth 2.0 authorization via Google Play services AuthorizationClient.
 * Requests only the narrow drive.file scope so users retain full visibility and control.
 * Never logs access tokens.
 */
class GoogleAuthDataSource(
    private val context: Context,
    private val credentialStore: SecureCredentialStore,
) {
    private val authorizationClient: AuthorizationClient
        get() = Identity.getAuthorizationClient(context)

    private val _account = MutableStateFlow(readAccount())
    val account: StateFlow<BackupAccount> = _account.asStateFlow()

    private fun buildRequest(): AuthorizationRequest =
        AuthorizationRequest.builder()
            .setRequestedScopes(listOf(Scope(DRIVE_FILE_SCOPE), Scope(EMAIL_SCOPE)))
            .build()

    suspend fun requestAuthorization(): AuthResult = withContext(Dispatchers.IO) {
        suspendCancellableCoroutine { continuation ->
            authorizationClient.authorize(buildRequest())
                .addOnSuccessListener { result ->
                    if (result.hasResolution()) {
                        val pendingIntent = result.pendingIntent
                        if (pendingIntent != null) {
                            continuation.resume(AuthResult.ResolutionRequired(pendingIntent.intentSender))
                        } else {
                            continuation.resume(AuthResult.Failed("Google authorization requires user action, but no prompt was provided."))
                        }
                    } else {
                        val token = result.accessToken
                        if (token.isNullOrBlank()) {
                            continuation.resume(AuthResult.Failed("Google did not return an access token."))
                        } else {
                            saveToken(token)
                            val cachedEmail = credentialStore.getString(KEY_EMAIL).orEmpty()
                            _account.value = BackupAccount(
                                email = cachedEmail,
                                isConnected = true,
                                needsReauth = false,
                            )
                            continuation.resume(AuthResult.Authorized(cachedEmail))
                        }
                    }
                }
                .addOnFailureListener { e ->
                    continuation.resume(AuthResult.Failed(e.localizedMessage ?: "Google authorization failed."))
                }
        }
    }

    suspend fun onAuthorizationResult(data: Intent?): AuthResult = withContext(Dispatchers.IO) {
        if (data == null) {
            return@withContext AuthResult.Failed("Authorization was cancelled.")
        }
        val result = runCatching {
            authorizationClient.getAuthorizationResultFromIntent(data)
        }.getOrElse { e ->
            return@withContext AuthResult.Failed(e.localizedMessage ?: "Failed to read authorization result.")
        }
        val token = result.accessToken
        if (token.isNullOrBlank()) {
            return@withContext AuthResult.Failed("No Drive access token was granted.")
        }
        saveToken(token)
        val email = fetchAccountEmail(token).orEmpty().ifBlank {
            credentialStore.getString(KEY_EMAIL).orEmpty()
        }
        if (email.isNotBlank()) {
            credentialStore.putString(KEY_EMAIL, email)
        }
        _account.value = BackupAccount(
            email = email,
            isConnected = true,
            needsReauth = false,
        )
        AuthResult.Authorized(email)
    }

    /**
     * Fetches a fresh access token silently when connected, falling back to the cached
     * encrypted token if still within its validity window.
     */
    suspend fun getValidAccessToken(): String? = withContext(Dispatchers.IO) {
        if (!_account.value.isConnected) return@withContext null

        val cached = credentialStore.getString(KEY_TOKEN)
        val cachedExpiry = credentialStore.getString(KEY_TOKEN_EXPIRY)?.toLongOrNull() ?: 0L
        if (!cached.isNullOrBlank() && System.currentTimeMillis() < cachedExpiry - TOKEN_EXPIRY_BUFFER_MS) {
            return@withContext cached
        }

        // Try silent refresh via AuthorizationClient
        val silentResult = requestAuthorization()
        when (silentResult) {
            is AuthResult.Authorized -> credentialStore.getString(KEY_TOKEN)
            is AuthResult.ResolutionRequired -> {
                markNeedsReauth()
                null
            }
            is AuthResult.Failed -> null
        }
    }

    suspend fun resolveEmailIfMissing() {
        val current = _account.value
        if (!current.isConnected || current.email.isNotBlank()) return
        val token = getValidAccessToken() ?: return
        val email = fetchAccountEmail(token) ?: return
        if (email.isNotBlank()) {
            credentialStore.putString(KEY_EMAIL, email)
            _account.value = _account.value.copy(email = email)
        }
    }

    fun markNeedsReauth() {
        credentialStore.remove(KEY_TOKEN)
        credentialStore.remove(KEY_TOKEN_EXPIRY)
        _account.value = _account.value.copy(needsReauth = true)
    }

    fun disconnect() {
        credentialStore.clear()
        _account.value = BackupAccount(email = "", isConnected = false, needsReauth = false)
    }

    private fun saveToken(token: String) {
        credentialStore.putString(KEY_TOKEN, token)
        // Standard Google OAuth access tokens expire after ~3600 seconds.
        val expiry = System.currentTimeMillis() + 50L * 60L * 1000L
        credentialStore.putString(KEY_TOKEN_EXPIRY, expiry.toString())
        credentialStore.putString(KEY_CONNECTED, "true")
    }

    private fun fetchAccountEmail(accessToken: String): String? = runCatching {
        val url = URL("https://www.googleapis.com/oauth2/v3/userinfo")
        val conn = (url.openConnection() as HttpsURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 15_000
            readTimeout = 15_000
            setRequestProperty("Authorization", "Bearer $accessToken")
        }
        try {
            if (conn.responseCode in 200..299) {
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                JSONObject(body).optString("email").takeIf { it.isNotBlank() }
            } else {
                null
            }
        } finally {
            conn.disconnect()
        }
    }.getOrNull()

    private fun readAccount(): BackupAccount {
        val connected = credentialStore.getString(KEY_CONNECTED) == "true"
        val email = credentialStore.getString(KEY_EMAIL).orEmpty()
        val hasToken = !credentialStore.getString(KEY_TOKEN).isNullOrBlank()
        return BackupAccount(
            email = email,
            isConnected = connected,
            needsReauth = connected && !hasToken,
        )
    }

    companion object {
        const val DRIVE_FILE_SCOPE = "https://www.googleapis.com/auth/drive.file"
        private const val EMAIL_SCOPE = "https://www.googleapis.com/auth/userinfo.email"
        private const val KEY_EMAIL = "google_account_email"
        private const val KEY_TOKEN = "google_access_token"
        private const val KEY_TOKEN_EXPIRY = "google_access_token_expiry"
        private const val KEY_CONNECTED = "google_connected"
        private const val TOKEN_EXPIRY_BUFFER_MS = 60_000L
    }
}
