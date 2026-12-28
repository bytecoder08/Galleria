package com.bytecoder.galleria.data.repository

import com.bytecoder.galleria.data.datasource.local.ProfilePreferencesDataSource
import com.bytecoder.galleria.domain.model.LocalProfile
import android.net.Uri
import android.graphics.Bitmap
import com.bytecoder.galleria.domain.repository.ProfileRepository
import kotlinx.coroutines.flow.Flow

class ProfileRepositoryImpl(private val dataSource: ProfilePreferencesDataSource) : ProfileRepository {
    override fun observeProfile(): Flow<LocalProfile> = dataSource.profile
    override fun updateName(name: String) = dataSource.updateName(name)
    override fun updatePhoto(path: String) = dataSource.updatePhoto(path)
    override fun setPhotoSource(source: String) = dataSource.setPhotoSource(source)
    override fun updateGooglePhotoUrl(url: String?) = dataSource.updateGooglePhotoUrl(url)
    override fun removePhoto() = dataSource.removePhoto()
    override suspend fun loadPreview(sourceUri: Uri): Bitmap? = dataSource.loadPreview(sourceUri)
    override suspend fun cropAndSavePhoto(
        sourceUri: Uri,
        rotationDegrees: Int,
        cropCenterX: Float,
        cropCenterY: Float,
        cropSize: Float,
    ): String? = dataSource.cropAndSavePhoto(sourceUri, rotationDegrees, cropCenterX, cropCenterY, cropSize)
}
