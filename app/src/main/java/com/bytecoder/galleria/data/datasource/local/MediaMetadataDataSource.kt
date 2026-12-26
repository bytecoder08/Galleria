package com.bytecoder.galleria.data.datasource.local

import android.content.ContentResolver
import android.media.ExifInterface
import android.net.Uri
import com.bytecoder.galleria.domain.model.MediaMetadata
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

class MediaMetadataDataSource(private val contentResolver: ContentResolver) {
    suspend fun read(uri: Uri): MediaMetadata = withContext(Dispatchers.IO) {
        runCatching {
            contentResolver.openFileDescriptor(uri, "r")?.use { descriptor ->
                val exif = ExifInterface(descriptor.fileDescriptor)
                val coordinates = FloatArray(2)
                val location = if (exif.getLatLong(coordinates)) {
                    "%.5f, %.5f".format(Locale.getDefault(), coordinates[0], coordinates[1])
                } else {
                    null
                }
                val iso = exif.getAttribute(ExifInterface.TAG_ISO_SPEED_RATINGS)
                val aperture = exif.getAttribute(ExifInterface.TAG_F_NUMBER)?.let { "f/$it" }
                val shutterSpeed = exif.getAttribute(ExifInterface.TAG_EXPOSURE_TIME)?.let { "${it}s" }
                val focalLength = exif.getAttribute(ExifInterface.TAG_FOCAL_LENGTH)?.let { "${it}mm" }
                MediaMetadata(
                    location = location,
                    cameraMake = exif.getAttribute(ExifInterface.TAG_MAKE)?.trim()?.takeIf(String::isNotEmpty),
                    cameraModel = exif.getAttribute(ExifInterface.TAG_MODEL)?.trim()?.takeIf(String::isNotEmpty),
                    orientation = exif.getAttribute(ExifInterface.TAG_ORIENTATION)?.trim()?.takeIf(String::isNotEmpty),
                    iso = iso?.trim()?.takeIf(String::isNotEmpty),
                    aperture = aperture?.trim()?.takeIf(String::isNotEmpty),
                    shutterSpeed = shutterSpeed?.trim()?.takeIf(String::isNotEmpty),
                    focalLength = focalLength?.trim()?.takeIf(String::isNotEmpty),
                )
            } ?: MediaMetadata()
        }.getOrDefault(MediaMetadata())
    }
}
