package com.bytecoder.galleria.feature.onboarding

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.bytecoder.galleria.core.ui.components.AppLogo

/**
 * One-time optional Google Drive Cloud Backup introduction shown only after
 * the initial Splash screen when not yet dismissed. The duplicate welcome
 * screen was removed so users never see two identical Galleria welcome pages.
 */
@Composable
fun OnboardingScreen(
    onExploreCloudBackup: () -> Unit,
    onSkipCloudBackup: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        AppLogo(modifier = Modifier.size(88.dp))
        Spacer(Modifier.height(16.dp))
        Text(
            text = "Your memories, safely backed up.",
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = "Galleria supports optional Google Drive backups for your photos and videos.\n\n" +
                "Choose individual photos, multiple files, or entire albums. Your backups use secure connections and your Google Drive's storage protection.\n\n" +
                "You can enable or configure this feature whenever you want.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(28.dp))
        Button(
            onClick = onExploreCloudBackup,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("Explore Cloud Backup")
        }
        Spacer(Modifier.height(8.dp))
        TextButton(onClick = onSkipCloudBackup) {
            Text("Skip for now")
        }
    }
}
