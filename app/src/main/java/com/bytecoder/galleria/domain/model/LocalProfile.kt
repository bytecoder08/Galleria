package com.bytecoder.galleria.domain.model

data class LocalProfile(
    val name: String = "Guest profile",
    val photoPath: String? = null,
    val photoRevision: Long = 0L,
)
