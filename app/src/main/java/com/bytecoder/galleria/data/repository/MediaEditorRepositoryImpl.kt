package com.bytecoder.galleria.data.repository

import android.net.Uri
import com.bytecoder.galleria.data.datasource.local.MediaEditorDataSource
import com.bytecoder.galleria.domain.repository.MediaEditorRepository

class MediaEditorRepositoryImpl(private val dataSource: MediaEditorDataSource) : MediaEditorRepository {
    override suspend fun exportImageWithAdjustments(
        uri: Uri,
        brightness: Float,
        contrast: Float,
        rotationDegrees: Int,
        flipHorizontal: Boolean,
    ): Uri? = dataSource.exportImageWithAdjustments(uri, brightness, contrast, rotationDegrees, flipHorizontal)
}
