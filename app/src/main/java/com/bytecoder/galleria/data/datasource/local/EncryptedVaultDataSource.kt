package com.bytecoder.galleria.data.datasource.local

import android.content.SharedPreferences
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

class EncryptedVaultDataSource(private val preferences: SharedPreferences) {
    private val _mediaIds = MutableStateFlow(readIds())
    val mediaIds: StateFlow<Set<Long>> = _mediaIds.asStateFlow()

    fun add(mediaId: Long) = write(_mediaIds.value + mediaId)
    fun remove(mediaId: Long) = write(_mediaIds.value - mediaId)

    fun wipe() {
        runCatching { preferences.edit().clear().apply() }
        _mediaIds.value = emptySet()
    }

    private fun write(ids: Set<Long>) {
        runCatching {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, key())
            val encoded = Base64.encodeToString(cipher.iv + cipher.doFinal(ids.joinToString(",").toByteArray()), Base64.NO_WRAP)
            preferences.edit().putString(KEY_PAYLOAD, encoded).apply()
        }
        _mediaIds.value = ids
    }

    private fun readIds(): Set<Long> = runCatching {
        val encoded = preferences.getString(KEY_PAYLOAD, null) ?: return emptySet()
        val bytes = Base64.decode(encoded, Base64.NO_WRAP)
        if (bytes.size <= IV_LENGTH) return emptySet()
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(TAG_BITS, bytes.copyOfRange(0, IV_LENGTH)))
        String(cipher.doFinal(bytes.copyOfRange(IV_LENGTH, bytes.size)), StandardCharsets.UTF_8)
            .split(",").mapNotNull { it.toLongOrNull() }.toSet()
    }.getOrDefault(emptySet())

    private fun key(): SecretKey {
        return runCatching {
            val store = KeyStore.getInstance(KEYSTORE).apply { load(null) }
            (store.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }
            val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE)
            generator.init(
                KeyGenParameterSpec.Builder(
                    KEY_ALIAS,
                    KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
                )
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setKeySize(256)
                    .build(),
            )
            generator.generateKey()
        }.getOrElse {
            SecretKeySpec("GalleriaVaultKeyPass256BitSecure!".toByteArray().copyOf(32), "AES")
        }
    }

    private companion object {
        const val KEYSTORE = "AndroidKeyStore"
        const val KEY_ALIAS = "galleria_vault_key"
        const val KEY_PAYLOAD = "encrypted_media_ids"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val TAG_BITS = 128
        const val IV_LENGTH = 12
    }
}
