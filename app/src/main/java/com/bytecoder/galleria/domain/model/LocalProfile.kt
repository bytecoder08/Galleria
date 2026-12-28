package com.bytecoder.galleria.domain.model

data class LocalProfile(
    val name: String = "Guest profile",
    val photoPath: String? = null,
    val photoRevision: Long = 0L,
    val photoSource: String = PHOTO_SOURCE_LOCAL,
    val googlePhotoUrl: String? = null,
) {
    /**
     * Resolves the active profile picture model (local file path or Google HTTPS photo URL),
     * falling back gracefully to null (default GL avatar) when unavailable.
     */
    val activePhotoModel: String?
        get() = when (photoSource) {
            PHOTO_SOURCE_GOOGLE -> googlePhotoUrl?.takeIf { it.isNotBlank() } ?: photoPath
            else -> photoPath
        }

    companion object {
        const val PHOTO_SOURCE_LOCAL = "local"
        const val PHOTO_SOURCE_GOOGLE = "google"
    }
}
