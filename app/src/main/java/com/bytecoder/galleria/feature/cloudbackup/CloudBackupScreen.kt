package com.bytecoder.galleria.feature.cloudbackup


import com.bytecoder.galleria.core.ui.util.AppToast
import android.app.Activity
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bytecoder.galleria.core.di.AppContainer
import com.bytecoder.galleria.core.ui.components.AppActionRow
import com.bytecoder.galleria.core.ui.components.AppConfirmationDialog
import com.bytecoder.galleria.core.ui.components.AppTopBar
import java.text.DateFormat
import java.util.Date
import java.util.Locale

@Composable
fun CloudBackupScreen(
    appContainer: AppContainer,
    onBack: () -> Unit,
    onOpenHistory: () -> Unit,
) {
    val context = LocalContext.current
    val viewModel: CloudBackupViewModel = viewModel(
        factory = CloudBackupViewModelFactory(appContainer),
    )
    val account by viewModel.account.collectAsStateWithLifecycle()
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val summary by viewModel.summary.collectAsStateWithLifecycle()
    val progress by viewModel.progress.collectAsStateWithLifecycle()
    val restoreState by viewModel.restoreState.collectAsStateWithLifecycle()

    var showDisconnectConfirm by remember { mutableStateOf(false) }
    var showRestoreAllConfirm by remember { mutableStateOf(false) }
    var showClearQueueConfirm by remember { mutableStateOf(false) }
    var showAutoBackupConfigDialog by remember { mutableStateOf(false) }
    val allAlbums by appContainer.getAlbumsUseCase().collectAsStateWithLifecycle(initialValue = emptyList())

    val authLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            viewModel.onAuthorizationResult(result.data)
        } else {
            AppToast.show(context, "Google Drive connection cancelled", Toast.LENGTH_SHORT)
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.authResolution.collect { intentSender ->
            authLauncher.launch(IntentSenderRequest.Builder(intentSender).build())
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.messages.collect { message ->
            AppToast.show(context, message, Toast.LENGTH_SHORT)
        }
    }

    Column(Modifier.fillMaxSize()) {
        AppTopBar(title = "Cloud Backup", onBack = onBack)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // 1. Google Drive Account
            SectionHeader("Google Drive account")
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Icon(
                            imageVector = when {
                                account.isConnected && !account.needsReauth -> Icons.Default.CloudDone
                                account.isConnected -> Icons.Default.CloudOff
                                else -> Icons.Default.Cloud
                            },
                            contentDescription = null,
                            tint = if (account.isConnected && !account.needsReauth) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = when {
                                    account.isConnected && account.email.isNotBlank() -> account.email
                                    account.isConnected -> "Google Drive connected"
                                    else -> "Not connected"
                                },
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(
                                text = when {
                                    account.isConnected && account.needsReauth -> "Reauthorization required"
                                    account.isConnected -> "Backing up to Galleria Backup/ in your Google Drive"
                                    else -> "Connect your Google account to enable optional cloud backups"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (account.needsReauth) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (!account.isConnected || account.needsReauth) {
                            Button(onClick = viewModel::connectGoogleDrive) {
                                Text(if (account.needsReauth) "Reauthorize" else "Connect Google Drive")
                            }
                        }
                        if (account.isConnected) {
                            OutlinedButton(onClick = { showDisconnectConfirm = true }) {
                                Text("Disconnect")
                            }
                        }
                    }
                }
            }

            // 2. Backup Status
            SectionHeader("Backup status")
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        StatusMetric("Photos", summary.photoCount.toString())
                        StatusMetric("Videos", summary.videoCount.toString())
                        StatusMetric("Pending", summary.pendingCount.toString())
                        StatusMetric("Failed", summary.failedCount.toString())
                    }
                    Text(
                        text = "Backed up size: ${formatBytes(summary.totalBackedUpBytes)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = if (summary.lastBackupTimestampMillis > 0L) {
                            "Last backup: ${DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(summary.lastBackupTimestampMillis))}"
                        } else {
                            "No backups completed yet"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (progress.isRunning || progress.currentFileName != null) {
                        Spacer(Modifier.height(4.dp))
                        val percent = progress.currentPercent
                        Text(
                            text = if (progress.isRunning) {
                                "Uploading ${progress.currentFileName ?: "..."} ($percent%)"
                            } else {
                                "Paused"
                            },
                            style = MaterialTheme.typography.labelLarge,
                        )
                        val uploadFraction = (percent / 100f).coerceIn(0f, 1f)
                        LinearProgressIndicator(
                            progress = { uploadFraction },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Text(
                            text = "${formatBytes(progress.currentUploadedBytes)} / ${formatBytes(progress.currentTotalBytes)} • ${progress.completedCount}/${progress.totalCount} done",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (restoreState.isRestoring) {
                        Spacer(Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "Restoring ${restoreState.label} (${restoreState.completed}/${restoreState.total})",
                                style = MaterialTheme.typography.labelLarge,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(onClick = viewModel::cancelActiveRestore) {
                                Text("Cancel")
                            }
                        }
                        if (restoreState.total > 0) {
                            // Capture finite value outside the semantics/draw lambda so resetting
                            // RestoreStatusState to total = 0 cannot evaluate 0f / 0f (NaN).
                            val restoreFraction = restoreState.progressFraction
                            LinearProgressIndicator(
                                progress = { restoreFraction },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        } else {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        }
                    }
                }
            }

            // 3. Backup Controls
            SectionHeader("Backup controls")
            ToggleRow(
                title = "Enable Cloud Backup",
                subtitle = "Master switch for all manual and automatic uploads",
                checked = prefs.enabled,
                onCheckedChange = { enabled -> viewModel.updatePreferences { it.copy(enabled = enabled) } },
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = viewModel::backUpNow,
                    enabled = prefs.enabled && account.isConnected && !progress.isRunning,
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Back up now")
                }
                if (progress.isRunning) {
                    OutlinedButton(onClick = viewModel::pause) {
                        Icon(Icons.Default.Pause, contentDescription = null)
                        Text("Pause", modifier = Modifier.padding(start = 4.dp))
                    }
                } else if (progress.isPaused) {
                    OutlinedButton(onClick = viewModel::resume) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null)
                        Text("Resume", modifier = Modifier.padding(start = 4.dp))
                    }
                }
            }
            if (summary.failedCount > 0) {
                TextButton(onClick = viewModel::retryAllFailed) {
                    Icon(Icons.Default.Refresh, contentDescription = null)
                    Text("Retry ${summary.failedCount} failed upload(s)", modifier = Modifier.padding(start = 6.dp))
                }
            }
            if (summary.pendingCount > 0) {
                TextButton(onClick = { showClearQueueConfirm = true }) {
                    Text("Clear ${summary.pendingCount} pending item(s) from queue")
                }
            }

            // 4. Automatic Backup
            SectionHeader("Automatic backup")
            ToggleRow(
                title = "Automatic backup",
                subtitle = if (!prefs.autoBackup) {
                    "Periodically upload new matching media in the background"
                } else {
                    val scopeLabel = if (prefs.autoBackupScope == com.bytecoder.galleria.domain.model.BackupPreferences.SCOPE_ALL_MEDIA) {
                        "All media"
                    } else {
                        "${prefs.selectedAlbums.size} selected album(s)"
                    }
                    "On · $scopeLabel"
                },
                checked = prefs.autoBackup,
                enabled = prefs.enabled,
                onCheckedChange = { auto ->
                    if (auto && !prefs.autoBackupConfigured) {
                        showAutoBackupConfigDialog = true
                    } else {
                        viewModel.updatePreferences { it.copy(autoBackup = auto) }
                    }
                },
            )
            if (prefs.enabled) {
                TextButton(onClick = { showAutoBackupConfigDialog = true }) {
                    Text("Configure automatic backup selection")
                }
            }

            // 5. Photo and Video Preferences
            SectionHeader("Photo and video preferences")
            ToggleRow(
                title = "Back up photos",
                subtitle = "Include JPEG, PNG, HEIC, and other images",
                checked = prefs.backupPhotos,
                enabled = prefs.enabled,
                onCheckedChange = { v -> viewModel.updatePreferences { it.copy(backupPhotos = v) } },
            )
            ToggleRow(
                title = "Back up videos",
                subtitle = "Use resumable chunked uploads for large videos",
                checked = prefs.backupVideos,
                enabled = prefs.enabled,
                onCheckedChange = { v -> viewModel.updatePreferences { it.copy(backupVideos = v) } },
            )
            ToggleRow(
                title = "Back up screenshots",
                subtitle = "Include screenshot images in backups",
                checked = prefs.backupScreenshots,
                enabled = prefs.enabled,
                onCheckedChange = { v -> viewModel.updatePreferences { it.copy(backupScreenshots = v) } },
            )
            ToggleRow(
                title = "Include new albums automatically",
                subtitle = "Automatically queue media from newly created albums",
                checked = prefs.includeNewAlbums,
                enabled = prefs.enabled,
                onCheckedChange = { v -> viewModel.updatePreferences { it.copy(includeNewAlbums = v) } },
            )

            // 6. Network Preferences
            SectionHeader("Network preferences")
            ToggleRow(
                title = "Wi-Fi only",
                subtitle = "Avoid using metered connections for uploads",
                checked = prefs.wifiOnly,
                enabled = prefs.enabled,
                onCheckedChange = { v -> viewModel.updatePreferences { it.copy(wifiOnly = v) } },
            )
            ToggleRow(
                title = "Allow mobile data",
                subtitle = "Permit uploads over cellular data when Wi-Fi is unavailable",
                checked = prefs.allowMobileData,
                enabled = prefs.enabled,
                onCheckedChange = { v -> viewModel.updatePreferences { it.copy(allowMobileData = v) } },
            )
            ToggleRow(
                title = "Back up while charging",
                subtitle = "Wait until the device is plugged in before background backup",
                checked = prefs.chargingOnly,
                enabled = prefs.enabled,
                onCheckedChange = { v -> viewModel.updatePreferences { it.copy(chargingOnly = v) } },
            )

            // 7, 8, 9. History, Restore & Management
            SectionHeader("History, restore & management")
            AppActionRow(
                title = "Backup history & cloud files",
                subtitle = "View individual statuses, retry failed items, restore or delete cloud copies",
                leadingContent = { Icon(Icons.Default.History, null, tint = MaterialTheme.colorScheme.primary) },
                onClick = onOpenHistory,
            )
            AppActionRow(
                title = "Restore all backups",
                subtitle = "Download backed-up photos and videos to their original folders",
                leadingContent = { Icon(Icons.Default.Restore, null, tint = MaterialTheme.colorScheme.primary) },
                onClick = {
                    if (!account.isConnected) {
                        AppToast.show(context, "Connect Google Drive first", Toast.LENGTH_SHORT)
                    } else if (summary.photoCount + summary.videoCount == 0) {
                        AppToast.show(context, "No completed backups found yet", Toast.LENGTH_SHORT)
                    } else {
                        showRestoreAllConfirm = true
                    }
                },
            )

            // 10. Privacy and Permissions
            SectionHeader("Privacy and permissions")
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(Icons.Default.Security, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(
                        text = "Galleria uses HTTPS/TLS with standard Android certificate validation and Google Drive API v3 with the narrow drive.file scope. Files are stored as normal, readable media inside Galleria Backup/ using Google-managed encryption at rest. Backups are never made public.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }

    if (showDisconnectConfirm) {
        AppConfirmationDialog(
            title = "Disconnect Google Drive?",
            message = "Future backups will stop. Your existing backed-up photos and videos in Google Drive will NOT be deleted.",
            confirmLabel = "Disconnect",
            onConfirm = {
                showDisconnectConfirm = false
                viewModel.disconnectGoogleDrive()
            },
            onDismiss = { showDisconnectConfirm = false },
        )
    }

    if (showRestoreAllConfirm) {
        AppConfirmationDialog(
            title = "Restore all backups?",
            message = "This will download ${summary.photoCount + summary.videoCount} backed-up file(s) from Google Drive back to their original folders (older backups without folder metadata fall back to Pictures/Galleria Restored/ or Movies/Galleria Restored/). Existing files are NOT overwritten, and albums/thumbnails will refresh automatically after completion.",
            confirmLabel = "Confirm Restore",
            onConfirm = {
                showRestoreAllConfirm = false
                viewModel.restoreAllCloudBackups()
            },
            onDismiss = { showRestoreAllConfirm = false },
        )
    }

    if (showClearQueueConfirm) {
        AppConfirmationDialog(
            title = "Clear pending queue?",
            message = "Remove all ${summary.pendingCount} pending item(s) from the backup queue? Completed backups and local files will NOT be deleted.",
            confirmLabel = "Clear",
            onConfirm = {
                showClearQueueConfirm = false
                viewModel.clearPendingQueue()
            },
            onDismiss = { showClearQueueConfirm = false },
        )
    }

    if (showAutoBackupConfigDialog) {
        var draftScope by remember(prefs.autoBackupScope) { mutableStateOf(prefs.autoBackupScope) }
        var draftAlbums by remember(prefs.selectedAlbums) { mutableStateOf(prefs.selectedAlbums) }
        var draftPhotos by remember(prefs.backupPhotos) { mutableStateOf(prefs.backupPhotos) }
        var draftVideos by remember(prefs.backupVideos) { mutableStateOf(prefs.backupVideos) }
        var draftScreenshots by remember(prefs.backupScreenshots) { mutableStateOf(prefs.backupScreenshots) }
        val albumTitles = remember(allAlbums) {
            allAlbums.filter { !it.id.startsWith("ai:") }.map { it.title }.distinct().sorted()
        }

        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showAutoBackupConfigDialog = false },
            title = { Text("Configure Automatic Backup") },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text("Backup scope", style = MaterialTheme.typography.labelLarge)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        androidx.compose.material3.RadioButton(
                            selected = draftScope == com.bytecoder.galleria.domain.model.BackupPreferences.SCOPE_ALL_MEDIA,
                            onClick = { draftScope = com.bytecoder.galleria.domain.model.BackupPreferences.SCOPE_ALL_MEDIA },
                        )
                        Text("All media")
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        androidx.compose.material3.RadioButton(
                            selected = draftScope == com.bytecoder.galleria.domain.model.BackupPreferences.SCOPE_SELECTED_ALBUMS,
                            onClick = { draftScope = com.bytecoder.galleria.domain.model.BackupPreferences.SCOPE_SELECTED_ALBUMS },
                        )
                        Text("Selected albums only")
                    }
                    if (draftScope == com.bytecoder.galleria.domain.model.BackupPreferences.SCOPE_SELECTED_ALBUMS) {
                        albumTitles.forEach { albumTitle ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                androidx.compose.material3.Checkbox(
                                    checked = albumTitle in draftAlbums,
                                    onCheckedChange = { checked ->
                                        draftAlbums = if (checked) draftAlbums + albumTitle else draftAlbums - albumTitle
                                    },
                                )
                                Text(albumTitle)
                            }
                        }
                    }
                    Text("Media types", style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        androidx.compose.material3.Checkbox(checked = draftPhotos, onCheckedChange = { draftPhotos = it })
                        Text("Photos")
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        androidx.compose.material3.Checkbox(checked = draftVideos, onCheckedChange = { draftVideos = it })
                        Text("Videos")
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        androidx.compose.material3.Checkbox(checked = draftScreenshots, onCheckedChange = { draftScreenshots = it })
                        Text("Screenshots")
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.updatePreferences {
                            it.copy(
                                autoBackup = true,
                                autoBackupConfigured = true,
                                autoBackupScope = draftScope,
                                selectedAlbums = draftAlbums,
                                backupPhotos = draftPhotos,
                                backupVideos = draftVideos,
                                backupScreenshots = draftScreenshots,
                            )
                        }
                        showAutoBackupConfigDialog = false
                    },
                ) { Text("Save & Enable") }
            },
            dismissButton = {
                TextButton(onClick = { showAutoBackupConfigDialog = false }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(horizontal = 4.dp),
    )
}

@Composable
private fun StatusMetric(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleLarge)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange, enabled = enabled)
    }
}

internal fun formatBytes(bytes: Long): String {
    if (bytes <= 0L) return "0 B"
    val units = arrayOf("B", "KB", "MB", "GB", "TB")
    var value = bytes.toDouble()
    var unitIndex = 0
    while (value >= 1024.0 && unitIndex < units.lastIndex) {
        value /= 1024.0
        unitIndex++
    }
    return if (unitIndex == 0) "$bytes B" else String.format(Locale.US, "%.1f %s", value, units[unitIndex])
}
