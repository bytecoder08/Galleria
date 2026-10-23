package com.bytecoder.galleria.data.datasource.local

import android.content.SharedPreferences
import android.content.ContentResolver
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import com.bytecoder.galleria.domain.model.LocalProfile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.roundToInt

class ProfilePreferencesDataSource(
    private val preferences: SharedPreferences,
    private val contentResolver: ContentResolver,
    private val filesDir: File,
) {
    private val _profile = MutableStateFlow(read())
    val profile: StateFlow<LocalProfile> = _profile.asStateFlow()

    fun updateName(name: String) {
        val normalized = name.trim().ifBlank { "Guest profile" }
        preferences.edit().putString(KEY_NAME, normalized).apply()
        _profile.value = _profile.value.copy(name = normalized)
    }

    fun updatePhoto(path: String) {
        val revision = System.currentTimeMillis()
        preferences.edit().putString(KEY_PHOTO, path).putLong(KEY_PHOTO_REVISION, revision).apply()
        _profile.value = _profile.value.copy(photoPath = path, photoRevision = revision)
    }

    fun removePhoto() {
        preferences.getString(KEY_PHOTO, null)?.let { path ->
            runCatching { File(path).delete() }
        }
        val revision = System.currentTimeMillis()
        preferences.edit().remove(KEY_PHOTO).putLong(KEY_PHOTO_REVISION, revision).apply()
        _profile.value = _profile.value.copy(photoPath = null, photoRevision = revision)
    }

    suspend fun loadPreview(sourceUri: Uri): Bitmap? = withContext(Dispatchers.IO) {
        contentResolver.openInputStream(sourceUri)?.use(BitmapFactory::decodeStream)
    }

    suspend fun cropAndSavePhoto(
        sourceUri: Uri,
        rotationDegrees: Int,
        cropCenterX: Float,
        cropCenterY: Float,
        cropSize: Float,
    ): String? = withContext(Dispatchers.IO) {
        val source = contentResolver.openInputStream(sourceUri)?.use(BitmapFactory::decodeStream) ?: return@withContext null
        if (source.width <= 0 || source.height <= 0) {
            source.recycle()
            return@withContext null
        }
        val rotated = if (rotationDegrees % 360 == 0) {
            source
        } else {
            Bitmap.createBitmap(
                source,
                0,
                0,
                source.width,
                source.height,
                Matrix().apply { postRotate(rotationDegrees.toFloat()) },
                true,
            ).also { source.recycle() }
        }
        val safeSize = cropSize.roundToInt().coerceIn(1, minOf(rotated.width, rotated.height))
        val left = (cropCenterX - safeSize / 2f).roundToInt().coerceIn(0, rotated.width - safeSize)
        val top = (cropCenterY - safeSize / 2f).roundToInt().coerceIn(0, rotated.height - safeSize)
        val cropped = Bitmap.createBitmap(rotated, left, top, safeSize, safeSize)
        val file = File(filesDir, "profile_photo.jpg")
        FileOutputStream(file).use { cropped.compress(Bitmap.CompressFormat.JPEG, 92, it) }
        if (!cropped.isRecycled) cropped.recycle()
        if (!rotated.isRecycled) rotated.recycle()
        file.absolutePath
    }

    private fun read() = LocalProfile(
        name = preferences.getString(KEY_NAME, "Guest profile") ?: "Guest profile",
        photoPath = preferences.getString(KEY_PHOTO, null),
        photoRevision = preferences.getLong(KEY_PHOTO_REVISION, 0L),
    )

    private companion object {
        const val KEY_NAME = "name"
        const val KEY_PHOTO = "photo_path"
        const val KEY_PHOTO_REVISION = "photo_revision"
    }
}
