package com.bytecoder.galleria.feature.permissions

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

@Composable
fun PermissionScreen(
    hasAccess: Boolean,
    isPartialAccess: Boolean = false,
    permissionDenied: Boolean,
    onContinue: () -> Unit,
    onOpenSettings: () -> Unit,
    onBack: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text("Bring your memories together", style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
        Text(
            text = when {
                permissionDenied && !hasAccess ->
                    "Media permission is not granted. Open Android Settings to allow photo and video access so Galleria can display your gallery."
                hasAccess && isPartialAccess ->
                    "Galleria currently has access to selected media only. Continue now, or open Settings to grant full photo and video access."
                hasAccess ->
                    "Photo and video access is enabled. You're ready to explore Galleria."
                else ->
                    "Galleria needs photo and video access to build your calm, organized gallery."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 12.dp, bottom = 28.dp),
        )

        when {
            // After denial, remove the broken second Allow button and direct straight to Settings.
            permissionDenied && !hasAccess -> {
                Button(onClick = onOpenSettings) {
                    Text("Open Settings")
                }
            }
            hasAccess -> {
                Button(onClick = onContinue) {
                    Text(if (isPartialAccess) "Continue with selected media" else "Continue")
                }
                if (isPartialAccess) {
                    OutlinedButton(onClick = onOpenSettings, modifier = Modifier.padding(top = 10.dp)) {
                        Text("Open Settings")
                    }
                }
            }
            // Initial first Allow button remains intact and triggers the OS permission dialog.
            else -> {
                Button(onClick = onContinue) {
                    Text("Allow access")
                }
            }
        }

        androidx.compose.material3.TextButton(
            onClick = onBack,
            modifier = Modifier.padding(top = 12.dp),
        ) {
            Text("Back")
        }
    }
}
