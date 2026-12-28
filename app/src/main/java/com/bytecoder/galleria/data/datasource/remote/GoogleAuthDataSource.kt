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

private data class GoogleUserInfo(
    val email: String = "",
    val name: String = "",
    val photoUrl: String? = null,
)

/**
 * Handles Google Drive OAuth 2.0 authorization via Google Play services AuthorizationClient.
 * Requests only the narrow drive.file scope plus userinfo email/profile.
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
            .setRequestedScopes(
                listOf(
                    Scope(DRIVE_FILE_SCOPE),
                    Scope(EMAIL_SCOPE),
                    Scope(PROFILE_SCOPE),
                ),
            )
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
                            val cached = readAccount()
                            _account.value = cached.copy(isConnected = true, needsReauth = false)
                            continuation.resume(AuthResult.Authorized(cached.email))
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
        val info = fetchUserInfo(token)
        val email = info?.email.orEmpty().ifBlank { credentialStore.getString(KEY_EMAIL).orEmpty() }
        val name = info?.name.orEmpty().ifBlank { credentialStore.getString(KEY_NAME).orEmpty() }
        val photoUrl = info?.photoUrl?.takeIf { it.startsWith("https://") }
            ?: credentialStore.getString(KEY_PHOTO_URL)
        if (email.isNotBlank()) credentialStore.putString(KEY_EMAIL, email)
        if (name.isNotBlank()) credentialStore.putString(KEY_NAME, name)
        if (!photoUrl.isNullOrBlank()) credentialStore.putString(KEY_PHOTO_URL, photoUrl)
        _account.value = BackupAccount(
            email = email,
            displayName = name,
            photoUrl = photoUrl,
            isConnected = true,
            needsReauth = false,
        )
        AuthResult.Authorized(email)
    }

    suspend fun getValidAccessToken(): String? = withContext(Dispatchers.IO) {
        if (!_account.value.isConnected) return@withContext null

        val cached = credentialStore.getString(KEY_TOKEN)
        val cachedExpiry = credentialStore.getString(KEY_TOKEN_EXPIRY)?.toLongOrNull() ?: 0L
        if (!cached.isNullOrBlank() && System.currentTimeMillis() < cachedExpiry - TOKEN_EXPIRY_BUFFER_MS) {
            return@withContext cached
        }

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
        if (!current.isConnected) return
        if (current.email.isNotBlank() && !current.photoUrl.isNullOrBlank()) return
        val token = getValidAccessToken() ?: return
        val info = fetchUserInfo(token) ?: return
        val email = info.email.ifBlank { current.email }
        val name = info.name.ifBlank { current.displayName }
        val photoUrl = info.photoUrl?.takeIf { it.startsWith("https://") } ?: current.photoUrl
        if (email.isNotBlank()) credentialStore.putString(KEY_EMAIL, email)
        if (name.isNotBlank()) credentialStore.putString(KEY_NAME, name)
        if (!photoUrl.isNullOrBlank()) credentialStore.putString(KEY_PHOTO_URL, photoUrl)
        _account.value = _account.value.copy(
            email = email,
            displayName = name,
            photoUrl = photoUrl,
        )
    }

    fun markNeedsReauth() {
        credentialStore.remove(KEY_TOKEN)
        credentialStore.remove(KEY_TOKEN_EXPIRY)
        _account.value = _account.value.copy(needsReauth = true)
    }

    fun disconnect() {
        credentialStore.clear()
        _account.value = BackupAccount()
    }

    private fun saveToken(token: String) {
        credentialStore.putString(KEY_TOKEN, token)
        val expiry = System.currentTimeMillis() + 50L * 60L * 1000L
        credentialStore.putString(KEY_TOKEN_EXPIRY, expiry.toString())
        credentialStore.putString(KEY_CONNECTED, "true")
    }

    private fun fetchUserInfo(accessToken: String): GoogleUserInfo? = runCatching {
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
                val json = JSONObject(body)
                GoogleUserInfo(
                    email = json.optString("email"),
                    name = json.optString("name"),
                    photoUrl = json.optString("picture").takeIf { it.isNotBlank() },
                )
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
        val name = credentialStore.getString(KEY_NAME).orEmpty()
        val photoUrl = credentialStore.getString(KEY_PHOTO_URL)?.takeIf { it.startsWith("https://") }
        val hasToken = !credentialStore.getString(KEY_TOKEN).isNullOrBlank()
        return BackupAccount(
            email = email,
            displayName = name,
            photoUrl = photoUrl,
            isConnected = connected,
            needsReauth = connected && !hasToken,
        )
    }

    companion object {
        const val DRIVE_FILE_SCOPE = "https://www.googleapis.com/auth/drive.file"
        private const val EMAIL_SCOPE = "https://www.googleapis.com/auth/userinfo.email"
        private const val PROFILE_SCOPE = "https://www.googleapis.com/auth/userinfo.profile"
        private const val KEY_EMAIL = "google_account_email"
        private const val KEY_NAME = "google_account_name"
        private const val KEY_PHOTO_URL = "google_account_photo_url"
        private const val KEY_TOKEN = "google_access_token"
        private const val KEY_TOKEN_EXPIRY = "google_access_token_expiry"
        private const val KEY_CONNECTED = "google_connected"
        private const val TOKEN_EXPIRY_BUFFER_MS = 60_000L
    }
}
