package com.bytecoder.galleria.feature.about

import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.StarOutline
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.bytecoder.galleria.core.ui.components.AppActionRow
import com.bytecoder.galleria.core.ui.components.AppLogo
import com.bytecoder.galleria.core.ui.components.AppTopBar

@Composable
fun AboutScreen(onBack: () -> Unit, onAction: (String) -> Unit = {}) {
    val context = LocalContext.current
    val versionInfo = remember(context) {
        runCatching {
            val pkg = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(
                    context.packageName,
                    PackageManager.PackageInfoFlags.of(0),
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(context.packageName, 0)
            }
            val code = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                pkg.longVersionCode
            } else {
                @Suppress("DEPRECATION")
                pkg.versionCode.toLong()
            }
            (pkg.versionName ?: "Unknown") to code
        }.getOrDefault("Unknown" to 0L)
    }

    val rows = listOf(
        "Privacy Policy" to "How your data is handled",
        "Terms of Service" to "Terms for using Galleria",
        "Support" to "Get help or contact us",
        "Website" to "https://galleria.app",
        "Rate Us" to "On Google Play",
        "Share App" to "Tell your friends",
        "What's new" to "Latest improvements",
        "Licenses" to "Open source libraries",
    )

    Column(Modifier.fillMaxSize()) {
        AppTopBar(title = "About Galleria", onBack = onBack)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(
                Modifier.fillMaxWidth().padding(vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                AppLogo(Modifier.size(88.dp))
                Text("Galleria", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(top = 10.dp))
                Text(
                    "Version ${versionInfo.first} (Build ${versionInfo.second})",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    "A fast, private Android gallery built for browsing, organizing, protecting, and optionally backing up your memories.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }

            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Key features", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "• Smooth photo and video browsing across albums and folders\n" +
                            "• On-device AI Smart Album sorting (ML Kit)\n" +
                            "• Private Vault with PIN/biometric lock & AES-256-GCM index encryption\n" +
                            "• Optional Google Drive Cloud Backup & Restore (HTTPS/TLS, drive.file)\n" +
                            "• Built-in photo editor, Recycle Bin, Archive, and Favorites\n" +
                            "• Instant search, duplicate finder, and home-screen image widget",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            rows.forEach { (title, subtitle) ->
                val icon = when (title) {
                    "Privacy Policy" -> Icons.Default.PrivacyTip
                    "Terms of Service" -> Icons.Default.Description
                    "Support" -> Icons.Default.ChatBubbleOutline
                    "Website" -> Icons.Default.Language
                    "Rate Us" -> Icons.Default.StarOutline
                    "Share App" -> Icons.Default.Share
                    "What's new" -> Icons.Default.AutoAwesome
                    "Licenses" -> Icons.Default.Code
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

            Text(
                text = "Developed by ByteCoder · © 2026 Galleria",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
            )
        }
    }
}
