package com.bytecoder.galleria.domain.model

data class MediaMetadata(
    val location: String? = null,
    val cameraMake: String? = null,
    val cameraModel: String? = null,
    val orientation: String? = null,
    val iso: String? = null,
    val aperture: String? = null,
    val shutterSpeed: String? = null,
    val focalLength: String? = null,
)
