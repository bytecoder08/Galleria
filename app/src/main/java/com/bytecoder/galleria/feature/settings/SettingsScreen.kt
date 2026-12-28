package com.bytecoder.galleria.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.bytecoder.galleria.core.ui.components.AppActionRow
import com.bytecoder.galleria.core.ui.components.AppTopBar

@Composable
fun SettingsScreen(onBack: () -> Unit, onOpenDetail: (String) -> Unit) {
    val settings = listOf(
        "Experience" to listOf("Appearance", "Notifications"),
        "Backup" to listOf("Cloud Backup"),
        "Privacy & security" to listOf("Permissions", "Security", "Privacy Policy"),
        "Widgets" to listOf("Image widget"),
        "Support & legal" to listOf(
            "Support",
            "Terms of Service",
            "What's new",
            "About Galleria",
        ),
    )
    Column(Modifier.fillMaxSize()) {
        AppTopBar(title = "Settings", onBack = onBack)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            settings.forEach { (section, rows) ->
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = section,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                    rows.forEach { title ->
                        AppActionRow(
                            title = title,
                            leadingContent = {
                                Icon(
                                    imageVector = when (title) {
                                        "Appearance" -> Icons.Default.Palette
                                        "Cloud Backup" -> Icons.Default.Cloud
                                        "Permissions" -> Icons.Default.Security
                                        "Security" -> Icons.Default.Lock
                                        "Privacy Policy" -> Icons.Default.PrivacyTip
                                        "Notifications" -> Icons.Default.Notifications
                                        "Support" -> Icons.AutoMirrored.Filled.HelpOutline
                                        "Terms of Service" -> Icons.Default.Description
                                        "What's new" -> Icons.Default.AutoAwesome
                                        "Image widget" -> Icons.Default.Widgets
                                        else -> Icons.Default.Info
                                    },
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            },
                            onClick = {
                                onOpenDetail(
                                    when (title) {
                                        "About Galleria" -> "About"
                                        "Image widget" -> "Widgets"
                                        else -> title
                                    },
                                )
                            },
                        )
                    }
                }
            }
        }
    }
}
