package com.bytecoder.galleria.domain.repository

import com.bytecoder.galleria.domain.model.LocalProfile
import android.net.Uri
import android.graphics.Bitmap
import kotlinx.coroutines.flow.Flow

interface ProfileRepository {
    fun observeProfile(): Flow<LocalProfile>
    fun updateName(name: String)
    fun updatePhoto(path: String)
    fun removePhoto()
    suspend fun loadPreview(sourceUri: Uri): Bitmap?
    suspend fun cropAndSavePhoto(
        sourceUri: Uri,
        rotationDegrees: Int,
        cropCenterX: Float,
        cropCenterY: Float,
        cropSize: Float,
    ): String?
}
