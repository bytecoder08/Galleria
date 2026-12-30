package com.bytecoder.galleria.data.datasource.local

data class SettingsRecord(
    val theme: String,
    val gridDensity: String,
    val newMemoriesNotifications: Boolean,
    val storagePermissionMode: String? = null,
)
