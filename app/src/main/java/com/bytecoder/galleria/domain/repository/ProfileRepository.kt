package com.bytecoder.galleria.domain.repository

import android.net.Uri
import com.bytecoder.galleria.domain.model.LocalProfile
import kotlinx.coroutines.flow.Flow

interface ProfileRepository {
    fun observeProfile(): Flow<LocalProfile>
    fun updateName(name: String)
    fun updatePhoto(path: String)
    fun setPhotoSource(source: String)
    fun updateGooglePhotoUrl(url: String?)
    fun removePhoto()
    suspend fun loadPreview(sourceUri: Uri): Any?
    suspend fun cropAndSavePhoto(
        sourceUri: Uri,
        rotationDegrees: Int,
        cropCenterX: Float,
        cropCenterY: Float,
        cropSize: Float,
    ): String?
}
