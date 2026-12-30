package com.bytecoder.galleria.domain.model

enum class StoragePermissionMode(val storageKey: String, val label: String) {
    APPROVE_INDIVIDUALLY("approve_individually", "Approve individually"),
    ALLOW_MEDIA_MANAGEMENT("allow_media_management", "Allow media management"),
    ;

    companion object {
        fun fromStorageKey(key: String?): StoragePermissionMode? =
            entries.firstOrNull { it.storageKey == key }
    }
}

data class AppSettings(
    val theme: String = "System default",
    val gridDensity: String = "Comfortable",
    val newMemoriesNotifications: Boolean = true,
    val storagePermissionMode: StoragePermissionMode? = null,
)
