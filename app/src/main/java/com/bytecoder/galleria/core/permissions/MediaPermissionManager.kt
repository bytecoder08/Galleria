package com.bytecoder.galleria.core.permissions

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.MediaStore
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.net.toUri

object MediaPermissionManager {
    fun hasMediaAccess(context: Context): Boolean =
        hasFullPhotosAccess(context) || hasFullVideosAccess(context) || hasSelectedMediaAccess(context)

    fun hasFullPhotosAccess(context: Context): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            hasPermission(context, Manifest.permission.READ_MEDIA_IMAGES)
        } else {
            hasPermission(context, Manifest.permission.READ_EXTERNAL_STORAGE)
        }

    fun hasFullVideosAccess(context: Context): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            hasPermission(context, Manifest.permission.READ_MEDIA_VIDEO)
        } else {
            hasPermission(context, Manifest.permission.READ_EXTERNAL_STORAGE)
        }

    fun hasSelectedMediaAccess(context: Context): Boolean =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE &&
            hasPermission(context, Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED)

    fun hasFullMediaAccess(context: Context): Boolean =
        hasFullPhotosAccess(context) && hasFullVideosAccess(context)

    fun hasMediaLocationAccess(context: Context): Boolean =
        hasPermission(context, Manifest.permission.ACCESS_MEDIA_LOCATION)

    fun supportsManageMedia(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    fun canManageMedia(context: Context): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaStore.canManageMedia(context)
        } else {
            false
        }

    fun shouldSuggestManageMedia(context: Context): Boolean =
        supportsManageMedia() && !canManageMedia(context)

    fun manageMediaStatusLabel(context: Context): String = when {
        !supportsManageMedia() -> "Not supported"
        canManageMedia(context) -> "Allowed"
        else -> "Not allowed"
    }

    fun openManageMediaSettings(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return false
        val packageIntent = Intent(
            Settings.ACTION_REQUEST_MANAGE_MEDIA,
            "package:${context.packageName}".toUri(),
        )
        return runCatching {
            context.startActivity(packageIntent)
            true
        }.getOrElse {
            runCatching {
                context.startActivity(Intent(Settings.ACTION_REQUEST_MANAGE_MEDIA))
                true
            }.getOrDefault(false)
        }
    }

    fun hasNotificationAccess(context: Context): Boolean {
        val systemEnabled = NotificationManagerCompat.from(context).areNotificationsEnabled()
        if (!systemEnabled) return false
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            hasPermission(context, Manifest.permission.POST_NOTIFICATIONS)
        } else {
            true
        }
    }

    fun mediaAccessStatusLabel(context: Context): String = when {
        hasFullPhotosAccess(context) && hasFullVideosAccess(context) -> "Allowed"
        hasSelectedMediaAccess(context) -> "Selected media only"
        hasFullPhotosAccess(context) -> "Photos only"
        hasFullVideosAccess(context) -> "Videos only"
        else -> "Denied"
    }

    fun requiredPermissions(): Array<String> = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        arrayOf(
            Manifest.permission.READ_MEDIA_IMAGES,
            Manifest.permission.READ_MEDIA_VIDEO,
            Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED,
            Manifest.permission.ACCESS_MEDIA_LOCATION,
        )
    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        arrayOf(
            Manifest.permission.READ_MEDIA_IMAGES,
            Manifest.permission.READ_MEDIA_VIDEO,
            Manifest.permission.ACCESS_MEDIA_LOCATION,
        )
    } else {
        arrayOf(
            Manifest.permission.READ_EXTERNAL_STORAGE,
            Manifest.permission.ACCESS_MEDIA_LOCATION,
        )
    }

    fun hasAnyMediaAccess(context: Context): Boolean = hasMediaAccess(context)

    private fun hasPermission(context: Context, permission: String): Boolean =
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
}
