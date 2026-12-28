package com.bytecoder.galleria.feature.settings.legal

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.bytecoder.galleria.core.ui.components.AppActionRow
import com.bytecoder.galleria.core.ui.components.AppTopBar

@Composable
fun PrivacyPolicyScreen(onBack: () -> Unit) {
    InfoDocumentScaffold(
        title = "Privacy Policy",
        intro = "Galleria is designed to keep your photos and videos under your control. This summary reflects how Galleria actually handles data on your device and with Google Drive.",
        sections = listOf(
            InfoSection(
                title = "Local Photos & Videos",
                body = "Galleria reads photos, videos, albums, and folder metadata directly from Android MediaStore so you can browse, search, organize, and edit your media. Original files stay on your device unless you explicitly share or back them up.",
                icon = Icons.Default.Policy,
            ),
            InfoSection(
                title = "On-Device AI Smart Albums",
                body = "Smart Album categorization runs on your device using Google ML Kit Image Labeling. Photos and video frames are analyzed locally to assign category tags such as People, Pets, Nature, Food, Documents, and Vehicles. No media is uploaded to a third-party AI server.",
                icon = Icons.Default.Policy,
            ),
            InfoSection(
                title = "Google Account & Drive Backup",
                body = "Google Drive backup is completely optional. When you connect your Google account, Galleria requests only the narrow drive.file scope plus your email and profile info (name and photo URL). Your backed-up photos and videos are stored as normal, readable files inside Galleria Backup/ in your own Google Drive — never made public and never stored in hidden appDataFolder.",
                icon = Icons.Default.Cloud,
            ),
            InfoSection(
                title = "Vault & Private Media",
                body = "Media added to the Vault is hidden from standard gallery views and gated behind your configured lock (biometric, device security, or Vault PIN). The list of Vault media IDs is stored encrypted using AES-256-GCM via Android Keystore. Individual media files themselves remain on device storage and are not separately re-encrypted into custom containers.",
                icon = Icons.Default.Lock,
            ),
            InfoSection(
                title = "Data Control, Deletion & Retention",
                body = "Signing out disconnects your Google session and stops future backups without deleting local media or existing Drive backups. Removing items from Backup History only removes the history entry. Deleting from cloud moves files to Google Drive's Trash bin, and deleting locally moves items to Galleria's Recycle Bin.",
                icon = Icons.Default.Policy,
            ),
        ),
        onBack = onBack,
    )
}

@Composable
fun SecurityScreen(onBack: () -> Unit) {
    InfoDocumentScaffold(
        title = "Security",
        intro = "Overview of the security mechanisms actually implemented in Galleria.",
        sections = listOf(
            InfoSection(
                title = "Google OAuth Authorization",
                body = "Galleria uses Google Play services AuthorizationClient with the narrow drive.file scope. Galleria never sees your Google password, never hardcodes tokens, and never includes access tokens in URLs or logs. Cached credentials are encrypted with an Android Keystore AES-256-GCM key.",
                icon = Icons.Default.Security,
            ),
            InfoSection(
                title = "Cloud Backup Transport Protection",
                body = "All communication with Google Drive API v3 uses HTTPS/TLS with Android's standard certificate validation. Cleartext HTTP traffic is disabled via network security configuration. Backed-up files are not encrypted client-side so they stay readable in Google Drive, protected in transit by TLS and at rest by Google's infrastructure.",
                icon = Icons.Default.Cloud,
            ),
            InfoSection(
                title = "Vault Protection & Index Encryption",
                body = "Vault access is protected by your configured lock method (Biometric, Device Security, or in-app PIN with recovery question). The index of Vault media IDs is encrypted with AES-256-GCM backed by Android Keystore. Note: Vault currently protects visibility and the index rather than re-encrypting original photo/video bytes on disk.",
                icon = Icons.Default.Lock,
            ),
            InfoSection(
                title = "Account Sign-Out & Safe Deletion",
                body = "Signing out clears cached Google credentials and cached Drive folder IDs immediately. Cloud deletion sends files to Google Drive Trash rather than permanently erasing them, and local deletion moves files to Recycle Bin.",
                icon = Icons.Default.Security,
            ),
        ),
        onBack = onBack,
    )
}

@Composable
fun TermsOfServiceScreen(onBack: () -> Unit) {
    InfoDocumentScaffold(
        title = "Terms of Service",
        intro = "By using Galleria, you agree to the following terms.",
        sections = listOf(
            InfoSection(
                title = "Use of the App",
                body = "Galleria is provided to help you browse, organize, edit, protect, and optionally back up your personal media library on Android.",
                icon = Icons.Default.Policy,
            ),
            InfoSection(
                title = "Your Content & Third-Party Storage",
                body = "You retain full ownership of all photos and videos on your device and in your Google Drive. Optional Google Drive backup is governed by your Google account quota and Google's Terms of Service.",
                icon = Icons.Default.Cloud,
            ),
            InfoSection(
                title = "Backup Responsibility",
                body = "Galleria provides manual and optional automatic backups with resumable upload support, but background execution depends on Android battery settings, network availability, and Drive storage capacity. Always verify critical backups.",
                icon = Icons.Default.Security,
            ),
            InfoSection(
                title = "Vault & PIN Recovery",
                body = "If you enable the Vault lock, safeguard your PIN and recovery security question. Galleria stores no cloud copy of your Vault PIN.",
                icon = Icons.Default.Lock,
            ),
        ),
        onBack = onBack,
    )
}

@Composable
fun SupportScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    Column(Modifier.fillMaxSize()) {
        AppTopBar(title = "Support", onBack = onBack)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "Need help with Galleria? Reach out or review common answers below.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            AppActionRow(
                title = "Email support",
                subtitle = "help@galleria.app",
                leadingContent = { Icon(Icons.Default.Email, null, tint = MaterialTheme.colorScheme.primary) },
                onClick = {
                    runCatching {
                        val intent = Intent(Intent.ACTION_SENDTO, "mailto:help@galleria.app".toUri()).apply {
                            putExtra(Intent.EXTRA_SUBJECT, "Galleria Android Support")
                        }
                        context.startActivity(intent)
                    }
                },
            )
            InfoCard(
                InfoSection(
                    title = "Google Drive not connecting?",
                    body = "Make sure your device has an active internet connection and that your Google account is authorized in Settings → Cloud Backup. Disconnecting does not delete existing Drive backups.",
                    icon = Icons.Default.Cloud,
                ),
            )
            InfoCard(
                InfoSection(
                    title = "Restored photos location",
                    body = "Files restored from Google Drive are saved cleanly under Pictures/Galleria Restored/ or Movies/Galleria Restored/ without overwriting your existing originals.",
                    icon = Icons.Default.Security,
                ),
            )
            InfoCard(
                InfoSection(
                    title = "Missing Vault items?",
                    body = "Vault items are intentionally hidden from Recent, Albums, and Search until unlocked from More → Vault.",
                    icon = Icons.Default.Lock,
                ),
            )
        }
    }
}

private data class InfoSection(
    val title: String,
    val body: String,
    val icon: ImageVector,
)

@Composable
private fun InfoDocumentScaffold(
    title: String,
    intro: String,
    sections: List<InfoSection>,
    onBack: () -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        AppTopBar(title = title, onBack = onBack)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = intro,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            sections.forEach { InfoCard(it) }
        }
    }
}

@Composable
private fun InfoCard(section: InfoSection) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(section.title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            Text(section.body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
