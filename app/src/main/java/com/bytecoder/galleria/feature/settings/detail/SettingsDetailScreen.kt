package com.bytecoder.galleria.feature.settings.detail

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bytecoder.galleria.core.di.AppContainer
import com.bytecoder.galleria.core.permissions.MediaPermissionManager
import com.bytecoder.galleria.core.ui.components.AppActionRow
import com.bytecoder.galleria.core.ui.util.AppToast
import com.bytecoder.galleria.domain.model.StoragePermissionMode

@Composable
fun SettingsDetailScreen(appContainer: AppContainer, title: String, onBack: () -> Unit = {}) {
    val viewModel: SettingsDetailViewModel = viewModel(
        factory = SettingsDetailViewModelFactory(appContainer.getSettingsUseCase, appContainer.updateSettingsUseCase),
    )
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var resumeTick by remember { mutableIntStateOf(0) }
    var showApprovalModeDialog by remember { mutableStateOf(false) }

    // Refresh real Android permission statuses every time the user returns from Settings.
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                resumeTick++
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val rows = remember(title, settings, resumeTick, context) {
        when (title) {
            "Permissions" -> {
                val photosStatus = when {
                    MediaPermissionManager.hasFullPhotosAccess(context) -> "Allowed"
                    MediaPermissionManager.hasSelectedMediaAccess(context) -> "Selected only"
                    else -> "Denied"
                }
                val videosStatus = when {
                    MediaPermissionManager.hasFullVideosAccess(context) -> "Allowed"
                    MediaPermissionManager.hasSelectedMediaAccess(context) -> "Selected only"
                    else -> "Denied"
                }
                val notificationsStatus = if (MediaPermissionManager.hasNotificationAccess(context)) "Allowed" else "Denied"
                val canManageMedia = MediaPermissionManager.canManageMedia(context)
                val approvalModeLabel = when (settings.storagePermissionMode) {
                    StoragePermissionMode.APPROVE_INDIVIDUALLY ->
                        if (canManageMedia) "Approve individually (OS access on)" else "Approve individually"
                    StoragePermissionMode.ALLOW_MEDIA_MANAGEMENT ->
                        if (canManageMedia) "Allow media management" else "Allow media management (not granted)"
                    null ->
                        if (canManageMedia) "Allow media management" else "Ask on first use"
                }
                buildList {
                    add("Photos and videos" to MediaPermissionManager.mediaAccessStatusLabel(context))
                    add("Photos" to photosStatus)
                    add("Videos" to videosStatus)
                    if (MediaPermissionManager.supportsManageMedia()) {
                        add("Move & delete approval" to approvalModeLabel)
                        add("Media management" to MediaPermissionManager.manageMediaStatusLabel(context))
                    }
                    add("Notifications" to notificationsStatus)
                }
            }
            "Notifications" -> listOf("New memories" to if (settings.newMemoriesNotifications) "On" else "Off")
            "Help and support" -> listOf("Help center" to "Galleria help", "Contact support" to "Email support")
            "What's new" -> listOf("Latest release" to "Current build")
            else -> listOf("Theme" to settings.theme, "Grid density" to settings.gridDensity)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(top = 6.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        rows.forEach { (rowTitle, value) ->
            AppActionRow(
                rowTitle,
                leadingContent = {
                    Icon(
                        imageVector = when {
                            title == "Permissions" && rowTitle == "Notifications" -> Icons.Default.Notifications
                            title == "Permissions" -> Icons.Default.Security
                            title == "Notifications" -> Icons.Default.Notifications
                            title == "Help and support" -> Icons.AutoMirrored.Filled.HelpOutline
                            title == "What's new" -> Icons.Default.AutoAwesome
                            else -> if (rowTitle == "Grid density") Icons.Default.GridView else Icons.Default.Palette
                        },
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                },
                trailingText = value,
                onClick = {
                    when {
                        title == "Permissions" && rowTitle == "Move & delete approval" -> {
                            showApprovalModeDialog = true
                        }
                        title == "Permissions" && rowTitle == "Media management" -> {
                            MediaPermissionManager.openManageMediaSettings(context)
                        }
                        title == "Permissions" && rowTitle == "Notifications" -> {
                            val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                    putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                }
                            } else {
                                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}"))
                            }
                            runCatching { context.startActivity(intent) }
                        }
                        title == "Permissions" -> {
                            runCatching {
                                context.startActivity(
                                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}")),
                                )
                            }
                        }
                        title == "Notifications" -> viewModel.update(settings.copy(newMemoriesNotifications = !settings.newMemoriesNotifications))
                        title == "Appearance" && rowTitle == "Theme" -> {
                            val next = when (settings.theme) {
                                "System default" -> "Light"
                                "Light" -> "Dark"
                                else -> "System default"
                            }
                            viewModel.update(settings.copy(theme = next))
                        }
                        title == "Appearance" && rowTitle == "Grid density" -> {
                            viewModel.update(settings.copy(gridDensity = if (settings.gridDensity == "Comfortable") "Compact" else "Comfortable"))
                        }
                    }
                },
            )
        }
    }

    if (showApprovalModeDialog) {
        val currentMode = settings.storagePermissionMode
        val canManageMedia = MediaPermissionManager.canManageMedia(context)
        AlertDialog(
            onDismissRequest = { showApprovalModeDialog = false },
            title = { Text("Move & delete approval") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    StoragePermissionModeOption(
                        title = "Approve individually",
                        subtitle = "Use Android's confirmation dialog each time for protected files.",
                        selected = currentMode == StoragePermissionMode.APPROVE_INDIVIDUALLY,
                        onClick = {
                            viewModel.update(settings.copy(storagePermissionMode = StoragePermissionMode.APPROVE_INDIVIDUALLY))
                            showApprovalModeDialog = false
                            if (canManageMedia) {
                                AppToast.show(
                                    context,
                                    "Turn off Media management in Android Settings to require per-action approval",
                                    Toast.LENGTH_LONG,
                                )
                            }
                        },
                    )
                    StoragePermissionModeOption(
                        title = "Allow media management",
                        subtitle = "Grant ongoing access in Android Settings to avoid repeated confirmations.",
                        selected = currentMode == StoragePermissionMode.ALLOW_MEDIA_MANAGEMENT ||
                            (currentMode == null && canManageMedia),
                        onClick = {
                            viewModel.update(settings.copy(storagePermissionMode = StoragePermissionMode.ALLOW_MEDIA_MANAGEMENT))
                            showApprovalModeDialog = false
                            if (!canManageMedia) {
                                MediaPermissionManager.openManageMediaSettings(context)
                            }
                        },
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showApprovalModeDialog = false }) {
                    Text("Close")
                }
            },
        )
    }
}

@Composable
private fun StoragePermissionModeOption(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = onClick)
        Column(modifier = Modifier.padding(start = 4.dp)) {
            Text(text = title, style = MaterialTheme.typography.bodyMedium)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
