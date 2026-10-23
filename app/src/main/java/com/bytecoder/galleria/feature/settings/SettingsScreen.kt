package com.bytecoder.galleria.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Icon
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.bytecoder.galleria.core.ui.components.AppActionRow
import com.bytecoder.galleria.core.ui.components.AppTopBar

@Composable
fun SettingsScreen(onBack: () -> Unit, onOpenDetail: (String) -> Unit) {
    val settings = listOf(
        "Experience" to listOf("Appearance" to "Theme, grid and navigation", "Notifications" to "Memories and gallery updates"),
        "Privacy & access" to listOf("Permissions" to "Manage media access", "App lock" to "Protect your private gallery"),
        "Storage" to listOf("Storage" to "Manage local storage"),
        "Widgets" to listOf("Image widget" to "Create and manage home-screen image widgets"),
        "Support" to listOf(
            "Help and support" to "Get help with Galleria",
            "What's new" to "Latest improvements and updates",
            "About Galleria" to "Version and app information",
        ),
    )
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        AppTopBar(title = "Settings", onBack = onBack)
        Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 4.dp)) {
            Text("Personalize your gallery", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            settings.forEach { (section, rows) ->
                Text(section, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 8.dp))
                rows.forEach { (title, subtitle) ->
                    AppActionRow(title = title, subtitle = subtitle, leadingContent = {
                        Icon(
                            imageVector = when (title) {
                                "Appearance" -> Icons.Default.Palette
                                "Permissions" -> Icons.Default.Security
                                "App lock" -> Icons.Default.Lock
                                "Notifications" -> Icons.Default.Notifications
                                "Storage" -> Icons.Default.Storage
                                "Help and support" -> Icons.AutoMirrored.Filled.HelpOutline
                                "What's new" -> Icons.Default.AutoAwesome
                                "Image widget" -> Icons.Default.Widgets
                                else -> Icons.Default.Info
                            },
                            contentDescription = null,
                            tint = if (title == "App lock") MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                        )
                    }, onClick = {
                        onOpenDetail(if (title == "About Galleria") "About" else if (title == "Image widget") "Widgets" else title)
                    })
                }
            }
        }
    }
}
