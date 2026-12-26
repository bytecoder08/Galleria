package com.bytecoder.galleria.feature.about

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.StarOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.size
import com.bytecoder.galleria.core.ui.components.AppActionRow
import com.bytecoder.galleria.core.ui.components.AppLogo
import com.bytecoder.galleria.core.ui.components.AppTopBar

@Composable
fun AboutScreen(onBack: () -> Unit, onAction: (String) -> Unit = {}) {
    val rows = listOf(
        "Website" to "https://galleria.app",
        "Support" to "help@galleria.app",
        "Rate Us" to "On Google Play",
        "Share App" to "Tell your friends",
        "What’s new" to "Latest improvements",
        "Licenses" to "Open source licenses",
        "Privacy Policy" to "How your data is handled",
        "Terms of Service" to "Terms for using Galleria",
    )
    Column(Modifier.fillMaxSize()) {
        AppTopBar(title = "About", onBack = onBack)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
        Column(Modifier.fillMaxWidth().padding(vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            AppLogo(Modifier.size(88.dp))
            Text("Galleria", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(top = 10.dp))
            Text("Version 1.0.0 (100)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("A modern gallery for your memories.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
        }
        rows.forEach { (title, subtitle) ->
            val icon = when (title) {
                "Website" -> Icons.Default.Language
                "Support" -> Icons.Default.ChatBubbleOutline
                "Rate Us" -> Icons.Default.StarOutline
                "Share App" -> Icons.Default.Share
                "Licenses" -> Icons.Default.Code
                "Privacy Policy" -> Icons.Default.PrivacyTip
                else -> Icons.Default.Description
            }
            AppActionRow(
                title,
                subtitle = subtitle,
                leadingContent = { Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                trailingContent = { Icon(Icons.Default.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant) },
                onClick = { onAction(title) },
            )
        }
        }
    }
}
