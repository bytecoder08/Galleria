package com.bytecoder.galleria.data.datasource.local

import android.content.ContentResolver
import android.content.ContentValues
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Exports edited media as a new item; the original device file is never overwritten. */
class MediaEditorDataSource(private val contentResolver: ContentResolver) {
    suspend fun exportImageWithAdjustments(
        uri: Uri,
        brightness: Float,
        contrast: Float,
        rotationDegrees: Int = 0,
        flipHorizontal: Boolean = false,
    ): Uri? = withContext(Dispatchers.IO) {
        runCatching {
            val source = contentResolver.openInputStream(uri)?.use(BitmapFactory::decodeStream) ?: return@runCatching null
            val rotated = if (rotationDegrees != 0 || flipHorizontal) {
                val matrix = Matrix().apply {
                    if (rotationDegrees != 0) postRotate(rotationDegrees.toFloat())
                    if (flipHorizontal) postScale(-1f, 1f)
                }
                Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true).also {
                    if (it !== source) source.recycle()
                }
            } else {
                source
            }

            val outputBitmap = Bitmap.createBitmap(rotated.width, rotated.height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(outputBitmap)
            val brightnessOffset = (brightness - 0.5f) * 2f * 255f
            val contrastFactor = 0.5f + contrast
            val translate = (-128f * contrastFactor) + 128f + brightnessOffset
            val colorMatrix = ColorMatrix(
                floatArrayOf(
                    contrastFactor, 0f, 0f, 0f, translate,
                    0f, contrastFactor, 0f, 0f, translate,
                    0f, 0f, contrastFactor, 0f, translate,
                    0f, 0f, 0f, 1f, 0f,
                ),
            )
            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                colorFilter = ColorMatrixColorFilter(colorMatrix)
            }
            canvas.drawBitmap(rotated, 0f, 0f, paint)
            rotated.recycle()

            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, "Galleria_edit_${System.currentTimeMillis()}.jpg")
                put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Galleria")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val collection = MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
            val outputUri = contentResolver.insert(collection, values) ?: run {
                outputBitmap.recycle()
                return@runCatching null
            }
            val written = contentResolver.openOutputStream(outputUri, "w")?.use { output ->
                outputBitmap.compress(Bitmap.CompressFormat.JPEG, 92, output)
            } == true
            outputBitmap.recycle()
            if (!written) {
                contentResolver.delete(outputUri, null, null)
                return@runCatching null
            }
            contentResolver.update(outputUri, ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) }, null, null)
            outputUri
        }.getOrNull()
    }
}
