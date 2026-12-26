package com.bytecoder.galleria.domain.repository

import android.net.Uri

interface MediaEditorRepository {
    suspend fun exportImageWithAdjustments(
        uri: Uri,
        brightness: Float,
        contrast: Float,
        rotationDegrees: Int = 0,
        flipHorizontal: Boolean = false,
    ): Uri?
}
