package com.bytecoder.galleria.feature.settings.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import com.bytecoder.galleria.domain.model.AppSettings
import com.bytecoder.galleria.core.ui.components.AppActionRow
import com.bytecoder.galleria.core.ui.components.AppTopBar
import com.bytecoder.galleria.core.di.AppContainer
import com.bytecoder.galleria.core.permissions.MediaPermissionManager
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme

@Composable
fun SettingsDetailScreen(appContainer: AppContainer, title: String, onBack: () -> Unit) {
    val viewModel: SettingsDetailViewModel = viewModel(factory = SettingsDetailViewModelFactory(appContainer.getSettingsUseCase, appContainer.updateSettingsUseCase, appContainer.getStorageSummaryUseCase))
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val hasMediaAccess = MediaPermissionManager.hasMediaAccess(context)
    val storage by viewModel.storage.collectAsStateWithLifecycle()
    fun formatBytes(bytes: Long): String = if (bytes < 1024L * 1024L) "${bytes / 1024L} KB" else "%.1f MB".format(bytes / (1024.0 * 1024.0))
    val rows = when (title) {
        "Permissions" -> listOf("Photos and videos" to if (hasMediaAccess) "Allowed" else "Required", "Notifications" to "Allowed")
        "Storage" -> listOf("Used storage" to formatBytes(storage.photoBytes + storage.videoBytes + storage.documentBytes + storage.otherBytes), "Free space" to "Available")
        "Notifications" -> listOf("New memories" to if (settings.newMemoriesNotifications) "On" else "Off")
        "Help and support" -> listOf("Help center" to "Find answers and guidance", "Contact support" to "Get in touch with the Galleria team")
        "What's new" -> listOf("Latest release" to "See recent improvements")
        else -> listOf("Theme" to settings.theme, "Grid density" to settings.gridDensity)
    }
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        AppTopBar(title = title, onBack = onBack)
        Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
            Text("Configure your $title preferences", modifier = Modifier.padding(vertical = 12.dp))
            rows.forEach { (rowTitle, value) ->
                AppActionRow(
                    rowTitle,
                    subtitle = when {
                        value == "Allowed" || value == "Required" -> "Access status"
                        value == "On" || value == "Off" -> "Current setting"
                        else -> null
                    },
                    leadingContent = {
                        Icon(
                            imageVector = when (title) {
                                "Permissions" -> Icons.Default.Security
                                "Storage" -> Icons.Default.Storage
                                "Notifications" -> Icons.Default.Notifications
                                "Help and support" -> Icons.AutoMirrored.Filled.HelpOutline
                                "What's new" -> Icons.Default.AutoAwesome
                                else -> if (rowTitle == "Grid density") Icons.Default.GridView else Icons.Default.Palette
                            },
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    },
                    trailingText = value,
                    onClick = {
                        when {
                            title == "Permissions" -> context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}")))
                            title == "Notifications" -> viewModel.update(settings.copy(newMemoriesNotifications = !settings.newMemoriesNotifications))
                            title == "Appearance" && rowTitle == "Theme" -> {
                                val next = when (settings.theme) { "System default" -> "Light"; "Light" -> "Dark"; else -> "System default" }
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
    }
}
