package com.bytecoder.galleria.feature.settings.detail

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bytecoder.galleria.core.di.AppContainer
import com.bytecoder.galleria.core.permissions.MediaPermissionManager
import com.bytecoder.galleria.core.ui.components.AppActionRow

@Composable
fun SettingsDetailScreen(appContainer: AppContainer, title: String, onBack: () -> Unit = {}) {
    val viewModel: SettingsDetailViewModel = viewModel(factory = SettingsDetailViewModelFactory(appContainer.getSettingsUseCase, appContainer.updateSettingsUseCase))
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val hasMediaAccess = MediaPermissionManager.hasMediaAccess(context)
    val rows = when (title) {
        "Permissions" -> listOf("Photos and videos" to if (hasMediaAccess) "Allowed" else "Required", "Notifications" to "Allowed")
        "Notifications" -> listOf("New memories" to if (settings.newMemoriesNotifications) "On" else "Off")
        "Help and support" -> listOf("Help center" to "Galleria help", "Contact support" to "Email support")
        "What's new" -> listOf("Latest release" to "v1.0.0")
        else -> listOf("Theme" to settings.theme, "Grid density" to settings.gridDensity)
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
                            imageVector = when (title) {
                                "Permissions" -> Icons.Default.Security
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
