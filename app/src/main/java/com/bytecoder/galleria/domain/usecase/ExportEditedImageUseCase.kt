package com.bytecoder.galleria.domain.usecase

import android.net.Uri
import com.bytecoder.galleria.domain.repository.MediaEditorRepository

class ExportEditedImageUseCase(private val repository: MediaEditorRepository) {
    suspend operator fun invoke(
        uri: Uri,
        brightness: Float,
        contrast: Float,
        rotationDegrees: Int = 0,
        flipHorizontal: Boolean = false,
    ): Uri? = repository.exportImageWithAdjustments(uri, brightness, contrast, rotationDegrees, flipHorizontal)
}
