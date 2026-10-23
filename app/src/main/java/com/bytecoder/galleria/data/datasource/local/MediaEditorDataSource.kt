package com.bytecoder.galleria.data.datasource.local

import android.content.ContentResolver
import android.content.ContentValues
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

/** Exports edited media as a new item; the original device file is never overwritten. */
class MediaEditorDataSource(private val contentResolver: ContentResolver) {
    suspend fun exportImageWithAdjustments(uri: Uri, brightness: Float, contrast: Float): Uri? = withContext(Dispatchers.IO) {
        runCatching {
            val source = contentResolver.openInputStream(uri)?.use(BitmapFactory::decodeStream) ?: return@runCatching null
            val bitmap = source.copy(Bitmap.Config.ARGB_8888, true)
            source.recycle()
            val brightnessOffset = ((brightness - 0.5f) * 2f * 255f).roundToInt()
            val contrastFactor = 0.5f + contrast
            for (y in 0 until bitmap.height) {
                for (x in 0 until bitmap.width) {
                    val pixel = bitmap.getPixel(x, y)
                    val red = adjust(pixel shr 16 and 0xff, brightnessOffset, contrastFactor)
                    val green = adjust(pixel shr 8 and 0xff, brightnessOffset, contrastFactor)
                    val blue = adjust(pixel and 0xff, brightnessOffset, contrastFactor)
                    bitmap.setPixel(x, y, (pixel and -0x1000000) or (red shl 16) or (green shl 8) or blue)
                }
            }
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, "Galleria_edit_${System.currentTimeMillis()}.jpg")
                put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Galleria")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val collection = MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
            val outputUri = contentResolver.insert(collection, values) ?: return@runCatching null
            val written = contentResolver.openOutputStream(outputUri, "w")?.use { output -> bitmap.compress(Bitmap.CompressFormat.JPEG, 92, output) } == true
            bitmap.recycle()
            if (!written) {
                contentResolver.delete(outputUri, null, null)
                return@runCatching null
            }
            contentResolver.update(outputUri, ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) }, null, null)
            outputUri
        }.getOrNull()
    }

    private fun adjust(value: Int, brightnessOffset: Int, contrastFactor: Float): Int =
        (((value - 128) * contrastFactor) + 128 + brightnessOffset).roundToInt().coerceIn(0, 255)
}
