package com.bytecoder.galleria.data.datasource.local

import android.content.ContentResolver
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.util.Log
import android.util.Size
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.label.ImageLabeling
import com.google.mlkit.vision.label.defaults.ImageLabelerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume

data class SmartAlbumAnalyzeResult(
    val labels: List<Pair<String, Float>> = emptyList(),
    val succeeded: Boolean = false,
)

/**
 * Performs 100% on-device image and video-frame labeling using Google ML Kit.
 * Ensures bitmaps are software ARGB_8888 (ML Kit rejects HARDWARE bitmaps),
 * provides downsampled BitmapFactory / MediaMetadataRetriever fallbacks,
 * never loads full-resolution bitmaps into memory, and never uploads media.
 */
class SmartAlbumAnalyzer(
    private val context: Context,
    private val contentResolver: ContentResolver,
) {
    private val labeler by lazy {
        ImageLabeling.getClient(
            ImageLabelerOptions.Builder()
                .setConfidenceThreshold(0.45f)
                .build(),
        )
    }

    suspend fun analyze(uri: Uri, isVideo: Boolean): SmartAlbumAnalyzeResult = withContext(Dispatchers.IO) {
        val rawBitmap = loadScaledBitmap(uri, isVideo) ?: return@withContext SmartAlbumAnalyzeResult(succeeded = false)
        val softwareBitmap = ensureSoftwareArgb8888(rawBitmap)
        if (softwareBitmap !== rawBitmap && !rawBitmap.isRecycled) {
            rawBitmap.recycle()
        }
        if (softwareBitmap == null) {
            return@withContext SmartAlbumAnalyzeResult(succeeded = false)
        }
        try {
            val image = InputImage.fromBitmap(softwareBitmap, 0)
            suspendCancellableCoroutine { continuation ->
                labeler.process(image)
                    .addOnSuccessListener { labels ->
                        if (continuation.isActive) {
                            continuation.resume(
                                SmartAlbumAnalyzeResult(
                                    labels = labels.map { it.text to it.confidence },
                                    succeeded = true,
                                ),
                            )
                        }
                    }
                    .addOnFailureListener { error ->
                        Log.w(TAG, "ML Kit labeling failed for $uri: ${error.localizedMessage}")
                        if (continuation.isActive) {
                            continuation.resume(SmartAlbumAnalyzeResult(succeeded = false))
                        }
                    }
            }
        } catch (e: Exception) {
            Log.w(TAG, "SmartAlbumAnalyzer error for $uri: ${e.localizedMessage}")
            SmartAlbumAnalyzeResult(succeeded = false)
        } finally {
            if (!softwareBitmap.isRecycled) softwareBitmap.recycle()
        }
    }

    private fun ensureSoftwareArgb8888(bitmap: Bitmap): Bitmap? {
        if (bitmap.config != Bitmap.Config.HARDWARE && bitmap.config == Bitmap.Config.ARGB_8888) {
            return bitmap
        }
        return runCatching {
            bitmap.copy(Bitmap.Config.ARGB_8888, false)
        }.onFailure { error ->
            Log.w(TAG, "Failed to copy bitmap to ARGB_8888: ${error.localizedMessage}")
        }.getOrNull()
    }

    private fun loadScaledBitmap(uri: Uri, isVideo: Boolean): Bitmap? {
        runCatching {
            return contentResolver.loadThumbnail(uri, Size(TARGET_SIZE_PX, TARGET_SIZE_PX), null)
        }.onFailure { error ->
            Log.d(TAG, "loadThumbnail failed for $uri: ${error.localizedMessage}")
        }

        if (isVideo) {
            return runCatching {
                val retriever = MediaMetadataRetriever()
                try {
                    retriever.setDataSource(context, uri)
                    retriever.getScaledFrameAtTime(
                        0L,
                        MediaMetadataRetriever.OPTION_CLOSEST_SYNC,
                        TARGET_SIZE_PX,
                        TARGET_SIZE_PX,
                    )
                } finally {
                    retriever.release()
                }
            }.onFailure { error ->
                Log.d(TAG, "MediaMetadataRetriever failed for $uri: ${error.localizedMessage}")
            }.getOrNull()
        }

        return decodeDownsampledImage(uri)
    }

    private fun decodeDownsampledImage(uri: Uri): Bitmap? = runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
        }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null

        var sampleSize = 1
        val maxDim = maxOf(bounds.outWidth, bounds.outHeight)
        while (maxDim / sampleSize > TARGET_SIZE_PX * 2) {
            sampleSize *= 2
        }

        val decodeOptions = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOptions)
        }
    }.onFailure { error ->
        Log.d(TAG, "decodeDownsampledImage failed for $uri: ${error.localizedMessage}")
    }.getOrNull()

    private companion object {
        const val TAG = "SmartAlbumAnalyzer"
        const val TARGET_SIZE_PX = 320
    }
}
