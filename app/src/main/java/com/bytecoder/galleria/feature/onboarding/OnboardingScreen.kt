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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.bytecoder.galleria.core.ui.components.AppLogo

@Composable
fun OnboardingScreen(
    showCloudBackupIntro: Boolean = false,
    onContinue: () -> Unit,
    onExploreCloudBackup: () -> Unit = onContinue,
    onSkipCloudBackup: () -> Unit = onContinue,
) {
    var step by remember { mutableStateOf(0) }

    Column(
        modifier = Modifier.fillMaxSize().padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        AppLogo(modifier = Modifier.size(96.dp))
        Spacer(Modifier.height(12.dp))
        if (step == 0 || !showCloudBackupIntro) {
            Text("Galleria", style = MaterialTheme.typography.displaySmall)
            Text(
                text = "Memories unlocked",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 12.dp, bottom = 28.dp),
            )
            Button(onClick = {
                if (showCloudBackupIntro) step = 1 else onContinue()
            }) {
                Text("Get started")
            }
        } else {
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
}
