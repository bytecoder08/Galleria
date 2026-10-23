package com.bytecoder.galleria.domain.model

data class AppSettings(
    val theme: String = "System default",
    val gridDensity: String = "Comfortable",
    val newMemoriesNotifications: Boolean = true,
)
