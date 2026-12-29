package com.bytecoder.galleria.feature.cloudbackup

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PauseCircle
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bytecoder.galleria.core.di.AppContainer
import com.bytecoder.galleria.core.ui.components.AppConfirmationDialog
import com.bytecoder.galleria.core.ui.components.AppEmptyState
import com.bytecoder.galleria.core.ui.components.AppFilterChip
import com.bytecoder.galleria.core.ui.components.AppTopBar
import com.bytecoder.galleria.domain.model.BackupRecord
import com.bytecoder.galleria.domain.model.BackupStatus

private enum class BatchConfirmAction {
    CLEAR_PENDING,
    REMOVE_FROM_LIST,
    TRASH_FROM_CLOUD,
    RECYCLE_LOCAL,
}

@Composable
fun BackupHistoryScreen(
    appContainer: AppContainer,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val viewModel: CloudBackupViewModel = viewModel(
        factory = CloudBackupViewModelFactory(appContainer),
    )
    val history by viewModel.history.collectAsStateWithLifecycle()
    val summary by viewModel.summary.collectAsStateWithLifecycle()
    val restoreState by viewModel.restoreState.collectAsStateWithLifecycle()

    var selectedFilter by remember { mutableStateOf("All") }
    var selectedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var overflowExpanded by remember { mutableStateOf(false) }

    var pendingCloudTrash by remember { mutableStateOf<BackupRecord?>(null) }
    var pendingLocalRecycle by remember { mutableStateOf<BackupRecord?>(null) }
    var pendingRemoveSingle by remember { mutableStateOf<BackupRecord?>(null) }
    var pendingAlbumTrash by remember { mutableStateOf<String?>(null) }
    var pendingBatchAction by remember { mutableStateOf<BatchConfirmAction?>(null) }

    val selectionMode = selectedIds.isNotEmpty()
    BackHandler(enabled = selectionMode) { selectedIds = emptySet() }

    LaunchedEffect(viewModel) {
        viewModel.messages.collect { message ->
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        }
    }

    LaunchedEffect(selectedFilter) {
        selectedIds = emptySet()
    }

    val completedAlbums = remember(history) {
        history
            .filter { it.status == BackupStatus.COMPLETED && !it.driveFileId.isNullOrBlank() }
            .groupBy { it.albumName.ifBlank { "Other Albums" } }
            .entries
            .sortedBy { it.key.lowercase() }
    }

    val filtered = remember(history, selectedFilter) {
        when (selectedFilter) {
            "Completed" -> history.filter { it.status == BackupStatus.COMPLETED }
            "Pending" -> history.filter {
                it.status == BackupStatus.PENDING ||
                    it.status == BackupStatus.QUEUED ||
                    it.status == BackupStatus.UPLOADING ||
                    it.status == BackupStatus.PAUSED
            }
            "Failed" -> history.filter { it.status == BackupStatus.FAILED }
            else -> history
        }
    }

    val selectedRecords = remember(filtered, selectedIds) {
        filtered.filter { it.localMediaId in selectedIds }
    }

    Column(Modifier.fillMaxSize()) {
        if (selectionMode) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surfaceContainer,
                tonalElevation = 2.dp,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = { selectedIds = emptySet() }) {
                        Icon(Icons.Default.Close, contentDescription = "Cancel selection")
                    }
                    Text(
                        text = "${selectedIds.size} selected",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f).padding(start = 4.dp),
                    )
                    IconButton(
                        onClick = {
                            selectedIds = if (selectedIds.size == filtered.size) {
                                emptySet()
                            } else {
                                filtered.map { it.localMediaId }.toSet()
                            }
                        },
                    ) {
                        Icon(Icons.Default.SelectAll, contentDescription = "Select all")
                    }
                    Box {
                        IconButton(onClick = { overflowExpanded = true }) {
                            Icon(Icons.Default.MoreVert, contentDescription = "Selection actions")
                        }
                        DropdownMenu(expanded = overflowExpanded, onDismissRequest = { overflowExpanded = false }) {
                            DropdownMenuItem(
                                text = { Text("Select all") },
                                onClick = {
                                    overflowExpanded = false
                                    selectedIds = filtered.map { it.localMediaId }.toSet()
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Clear selection") },
                                onClick = { overflowExpanded = false; selectedIds = emptySet() },
                            )
                            HorizontalDivider()
                            DropdownMenuItem(
                                text = { Text("Restore selected") },
                                leadingIcon = { Icon(Icons.Default.Restore, null) },
                                onClick = {
                                    overflowExpanded = false
                                    val targets = selectedRecords
                                    selectedIds = emptySet()
                                    viewModel.restoreSelected(targets)
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Retry selected") },
                                leadingIcon = { Icon(Icons.Default.Refresh, null) },
                                onClick = {
                                    overflowExpanded = false
                                    val targets = selectedRecords
                                    selectedIds = emptySet()
                                    viewModel.retrySelected(targets)
                                },
                            )
                            HorizontalDivider()
                            DropdownMenuItem(
                                text = { Text("Remove from list") },
                                leadingIcon = { Icon(Icons.Default.DeleteSweep, null) },
                                onClick = {
                                    overflowExpanded = false
                                    pendingBatchAction = BatchConfirmAction.REMOVE_FROM_LIST
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Move to Drive Trash") },
                                leadingIcon = { Icon(Icons.Default.CloudOff, null) },
                                onClick = {
                                    overflowExpanded = false
                                    pendingBatchAction = BatchConfirmAction.TRASH_FROM_CLOUD
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Move to Recycle Bin (local)", color = MaterialTheme.colorScheme.error) },
                                leadingIcon = { Icon(Icons.Default.Delete, null, tint = MaterialTheme.colorScheme.error) },
                                onClick = {
                                    overflowExpanded = false
                                    pendingBatchAction = BatchConfirmAction.RECYCLE_LOCAL
                                },
                            )
                        }
                    }
                }
            }
        } else {
            AppTopBar(
                title = "Backup history",
                onBack = onBack,
                actions = {
                    if (selectedFilter != "Albums" && filtered.isNotEmpty()) {
                        IconButton(onClick = { selectedIds = filtered.map { it.localMediaId }.toSet() }) {
                            Icon(Icons.Default.SelectAll, contentDescription = "Select all")
                        }
                    }
                    if (summary.pendingCount > 0) {
                        TextButton(onClick = { pendingBatchAction = BatchConfirmAction.CLEAR_PENDING }) {
                            Text("Clear pending")
                        }
                    }
                },
            )
        }

        if (restoreState.isRestoring) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = if (restoreState.total > 0) {
                            "Restoring ${restoreState.label} (${restoreState.completed}/${restoreState.total})"
                        } else {
                            "Restoring ${restoreState.label}"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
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
                    androidx.compose.material3.LinearProgressIndicator(
                        progress = { restoreFraction },
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else {
                    androidx.compose.material3.LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
            }
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(listOf("All", "Albums", "Completed", "Pending", "Failed")) { filter ->
                AppFilterChip(
                    label = filter,
                    selected = selectedFilter == filter,
                    onClick = { selectedFilter = filter },
                )
            }
        }

        if (selectedFilter == "Albums") {
            if (completedAlbums.isEmpty()) {
                AppEmptyState(
                    title = "No backed-up albums",
                    message = "Completed album backups will appear here for restore or moving to Drive Trash.",
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .navigationBarsPadding(),
                    contentPadding = PaddingValues(bottom = 24.dp),
                ) {
                    items(completedAlbums, key = { it.key }) { (albumName, records) ->
                        BackupAlbumRow(
                            albumName = albumName,
                            fileCount = records.size,
                            totalBytes = records.sumOf { it.sizeBytes },
                            onRestoreAlbum = { viewModel.restoreCloudAlbum(albumName) },
                            onTrashCloudAlbum = { pendingAlbumTrash = albumName },
                        )
                    }
                }
            }
        } else if (filtered.isEmpty()) {
            AppEmptyState(
                title = "No backup records",
                message = "Items you back up to Google Drive will appear here.",
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .then(if (selectionMode) Modifier else Modifier.navigationBarsPadding()),
                contentPadding = PaddingValues(bottom = 24.dp),
            ) {
                items(filtered, key = { it.localMediaId }) { record ->
                    val isSelected = record.localMediaId in selectedIds
                    BackupHistoryRow(
                        record = record,
                        selectionMode = selectionMode,
                        selected = isSelected,
                        onToggleSelect = {
                            selectedIds = if (isSelected) {
                                selectedIds - record.localMediaId
                            } else {
                                selectedIds + record.localMediaId
                            }
                        },
                        onRestore = { viewModel.restoreSingle(record) },
                        onRetry = { viewModel.retrySelected(listOf(record)) },
                        onRemoveFromList = { pendingRemoveSingle = record },
                        onTrashCloud = { pendingCloudTrash = record },
                        onRecycleLocal = { pendingLocalRecycle = record },
                    )
                }
            }
        }

        if (selectionMode) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding(),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                tonalElevation = 4.dp,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BatchActionButton(Icons.Default.DeleteSweep, "Remove") {
                        pendingBatchAction = BatchConfirmAction.REMOVE_FROM_LIST
                    }
                    BatchActionButton(Icons.Default.CloudOff, "Drive Trash") {
                        pendingBatchAction = BatchConfirmAction.TRASH_FROM_CLOUD
                    }
                    BatchActionButton(
                        icon = Icons.Default.Delete,
                        label = "Recycle Bin",
                        tint = MaterialTheme.colorScheme.error,
                    ) {
                        pendingBatchAction = BatchConfirmAction.RECYCLE_LOCAL
                    }
                    BatchActionButton(Icons.Default.Restore, "Restore") {
                        val targets = selectedRecords
                        selectedIds = emptySet()
                        viewModel.restoreSelected(targets)
                    }
                }
            }
        }
    }

    pendingRemoveSingle?.let { record ->
        AppConfirmationDialog(
            title = "Remove from list?",
            message = "Remove ${record.fileName} from backup history? Your local file and any Google Drive backup will NOT be deleted.",
            confirmLabel = "Remove",
            onConfirm = {
                pendingRemoveSingle = null
                viewModel.removeSelectedFromList(listOf(record))
            },
            onDismiss = { pendingRemoveSingle = null },
        )
    }

    pendingCloudTrash?.let { record ->
        AppConfirmationDialog(
            title = "Move to Google Drive Trash?",
            message = "Move ${record.fileName} from Galleria Backup/ to Google Drive's Trash bin? You can restore it from Drive Trash. Your local original will NOT be affected.",
            confirmLabel = "Move to Trash",
            onConfirm = {
                pendingCloudTrash = null
                viewModel.deleteCloudFile(record)
            },
            onDismiss = { pendingCloudTrash = null },
        )
    }

    pendingLocalRecycle?.let { record ->
        AppConfirmationDialog(
            title = "Move to local Recycle Bin?",
            message = "Move ${record.fileName} to Galleria's Recycle Bin instead of deleting permanently? Your Google Drive backup will NOT be affected.",
            confirmLabel = "Move to Bin",
            onConfirm = {
                pendingLocalRecycle = null
                viewModel.moveSelectedToLocalRecycleBin(listOf(record))
            },
            onDismiss = { pendingLocalRecycle = null },
        )
    }

    pendingAlbumTrash?.let { albumName ->
        AppConfirmationDialog(
            title = "Move cloud album to Trash?",
            message = "Move all backed-up files for $albumName to Google Drive's Trash bin? Your local originals will NOT be affected.",
            confirmLabel = "Move to Trash",
            onConfirm = {
                pendingAlbumTrash = null
                viewModel.deleteAlbumFromCloud(albumName)
            },
            onDismiss = { pendingAlbumTrash = null },
        )
    }

    pendingBatchAction?.let { action ->
        when (action) {
            BatchConfirmAction.CLEAR_PENDING -> AppConfirmationDialog(
                title = "Clear pending queue?",
                message = "Remove all ${summary.pendingCount} pending/queued item(s) from the backup queue? Completed backups and local files will NOT be deleted.",
                confirmLabel = "Clear",
                onConfirm = {
                    pendingBatchAction = null
                    viewModel.clearPendingQueue()
                },
                onDismiss = { pendingBatchAction = null },
            )
            BatchConfirmAction.REMOVE_FROM_LIST -> AppConfirmationDialog(
                title = "Remove ${selectedRecords.size} item(s) from list?",
                message = "This only removes the selected records from backup history. Local files and Google Drive backups will NOT be deleted.",
                confirmLabel = "Remove",
                onConfirm = {
                    val targets = selectedRecords
                    pendingBatchAction = null
                    selectedIds = emptySet()
                    viewModel.removeSelectedFromList(targets)
                },
                onDismiss = { pendingBatchAction = null },
            )
            BatchConfirmAction.TRASH_FROM_CLOUD -> AppConfirmationDialog(
                title = "Move ${selectedRecords.size} item(s) to Drive Trash?",
                message = "Uploaded copies will be moved to Google Drive's Trash bin (not permanently deleted). Local files will NOT be affected.",
                confirmLabel = "Move to Trash",
                onConfirm = {
                    val targets = selectedRecords
                    pendingBatchAction = null
                    selectedIds = emptySet()
                    viewModel.moveSelectedToCloudTrash(targets)
                },
                onDismiss = { pendingBatchAction = null },
            )
            BatchConfirmAction.RECYCLE_LOCAL -> AppConfirmationDialog(
                title = "Move ${selectedRecords.size} item(s) to Recycle Bin?",
                message = "Selected local items will be moved to Galleria's Recycle Bin (not permanently deleted). Google Drive backups will NOT be affected.",
                confirmLabel = "Move to Bin",
                onConfirm = {
                    val targets = selectedRecords
                    pendingBatchAction = null
                    selectedIds = emptySet()
                    viewModel.moveSelectedToLocalRecycleBin(targets)
                },
                onDismiss = { pendingBatchAction = null },
            )
        }
    }
}

@Composable
private fun BatchActionButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .combinedClickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
    ) {
        Icon(icon, contentDescription = label, tint = tint)
        Text(label, style = MaterialTheme.typography.labelSmall, color = tint)
    }
}

@Composable
private fun BackupAlbumRow(
    albumName: String,
    fileCount: Int,
    totalBytes: Long,
    onRestoreAlbum: () -> Unit,
    onTrashCloudAlbum: () -> Unit,
) {
    var menuExpanded by remember { mutableStateOf(false) }
    ListItem(
        headlineContent = { Text(albumName, maxLines = 1) },
        supportingContent = { Text("$fileCount backed-up file(s) • ${formatBytes(totalBytes)}") },
        leadingContent = {
            Icon(Icons.Default.Folder, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        },
        trailingContent = {
            Box {
                IconButton(onClick = { menuExpanded = true }) {
                    Icon(Icons.Default.MoreVert, contentDescription = "Cloud album actions")
                }
                DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                    DropdownMenuItem(
                        text = { Text("Restore album") },
                        leadingIcon = { Icon(Icons.Default.Restore, null) },
                        onClick = { menuExpanded = false; onRestoreAlbum() },
                    )
                    DropdownMenuItem(
                        text = { Text("Move to Drive Trash", color = MaterialTheme.colorScheme.error) },
                        leadingIcon = { Icon(Icons.Default.CloudOff, null, tint = MaterialTheme.colorScheme.error) },
                        onClick = { menuExpanded = false; onTrashCloudAlbum() },
                    )
                }
            }
        },
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun BackupHistoryRow(
    record: BackupRecord,
    selectionMode: Boolean,
    selected: Boolean,
    onToggleSelect: () -> Unit,
    onRestore: () -> Unit,
    onRetry: () -> Unit,
    onRemoveFromList: () -> Unit,
    onTrashCloud: () -> Unit,
    onRecycleLocal: () -> Unit,
) {
    var menuExpanded by remember { mutableStateOf(false) }

    ListItem(
        modifier = Modifier.combinedClickable(
            onClick = {
                if (selectionMode) onToggleSelect() else menuExpanded = true
            },
            onLongClick = onToggleSelect,
        ),
        colors = ListItemDefaults.colors(
            containerColor = if (selected) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
            } else {
                MaterialTheme.colorScheme.surface
            },
        ),
        headlineContent = { Text(record.fileName, maxLines = 1) },
        supportingContent = {
            Column {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = when (record.status) {
                            BackupStatus.COMPLETED -> Icons.Default.CheckCircle
                            BackupStatus.FAILED -> Icons.Default.Error
                            BackupStatus.PAUSED -> Icons.Default.PauseCircle
                            else -> Icons.Default.CloudQueue
                        },
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = when (record.status) {
                            BackupStatus.COMPLETED -> MaterialTheme.colorScheme.primary
                            BackupStatus.FAILED -> MaterialTheme.colorScheme.error
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                    Text("${record.albumName} • ${formatBytes(record.sizeBytes)} • ${record.status.name}")
                }
                record.errorMessage?.takeIf { it.isNotBlank() }?.let { err ->
                    Text(err, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        leadingContent = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (selectionMode) {
                    Checkbox(
                        checked = selected,
                        onCheckedChange = { onToggleSelect() },
                        modifier = Modifier.padding(end = 4.dp),
                    )
                }
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                    contentAlignment = Alignment.Center,
                ) {
                    com.bytecoder.galleria.core.ui.components.AppMediaThumbnail(
                        model = record.localUri.toUri(),
                        isVideo = record.isVideo,
                        contentDescription = record.fileName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    if (record.isVideo) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(2.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color.Black.copy(alpha = 0.6f))
                                .padding(1.dp),
                        ) {
                            Icon(
                                Icons.Default.PlayArrow,
                                contentDescription = "Video",
                                tint = Color.White,
                                modifier = Modifier.size(12.dp),
                            )
                        }
                    }
                }
            }
        },
        trailingContent = {
            if (!selectionMode) {
                Box {
                    IconButton(onClick = { menuExpanded = true }) {
                        Icon(Icons.Default.MoreVert, contentDescription = "Backup actions")
                    }
                    DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                        if (record.status == BackupStatus.COMPLETED && !record.driveFileId.isNullOrBlank()) {
                            DropdownMenuItem(
                                text = { Text("Restore") },
                                leadingIcon = { Icon(Icons.Default.Restore, null) },
                                onClick = { menuExpanded = false; onRestore() },
                            )
                            DropdownMenuItem(
                                text = { Text("Move to Drive Trash") },
                                leadingIcon = { Icon(Icons.Default.CloudOff, null) },
                                onClick = { menuExpanded = false; onTrashCloud() },
                            )
                        }
                        if (record.status == BackupStatus.FAILED || record.status == BackupStatus.PAUSED || record.status == BackupStatus.CANCELLED) {
                            DropdownMenuItem(
                                text = { Text("Retry") },
                                leadingIcon = { Icon(Icons.Default.Refresh, null) },
                                onClick = { menuExpanded = false; onRetry() },
                            )
                        }
                        HorizontalDivider()
                        DropdownMenuItem(
                            text = { Text("Remove from list") },
                            leadingIcon = { Icon(Icons.Default.DeleteSweep, null) },
                            onClick = { menuExpanded = false; onRemoveFromList() },
                        )
                        DropdownMenuItem(
                            text = { Text("Move to Recycle Bin (local)", color = MaterialTheme.colorScheme.error) },
                            leadingIcon = { Icon(Icons.Default.Delete, null, tint = MaterialTheme.colorScheme.error) },
                            onClick = { menuExpanded = false; onRecycleLocal() },
                        )
                    }
                }
            }
        },
    )
}
