package com.bytecoder.galleria.feature.library

import android.app.Activity
import android.content.Intent
import android.os.Build
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import com.bytecoder.galleria.feature.viewer.shareMultipleMediaWithSystemSheet
import kotlinx.coroutines.launch
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import com.bytecoder.galleria.core.ui.components.AppEmptyState
import com.bytecoder.galleria.core.ui.components.AppFilterChip
import com.bytecoder.galleria.core.ui.components.AppMediaTile
import com.bytecoder.galleria.core.ui.components.AppModalBottomSheet
import com.bytecoder.galleria.core.ui.components.AppSelectionActionBar
import com.bytecoder.galleria.core.ui.components.AppSelectionToolbar
import com.bytecoder.galleria.core.ui.components.AppTopBar
import com.bytecoder.galleria.domain.model.MediaItem
import com.bytecoder.galleria.domain.model.MediaState
import com.bytecoder.galleria.feature.library.component.LibrarySectionHeader

@androidx.compose.material3.ExperimentalMaterial3Api
@Composable
fun LibraryCollectionScreen(
    appContainer: AppContainer,
    title: String,
    onBack: () -> Unit,
    onOpenViewer: (MediaItem) -> Unit = {},
    onAddSelectedToAlbum: (Set<Long>) -> Unit = {},
) {
    val stateType = when (title) {
        "Favorites" -> MediaState.FAVORITE
        "Archived" -> MediaState.ARCHIVED
        "Recycle Bin" -> MediaState.RECYCLE_BIN
        else -> null
    }
    val isCollection = title in setOf("Downloads", "Memories", "People", "Places")
    val collectionViewModel: CollectionViewModel? = if (isCollection) {
        viewModel<CollectionViewModel>(
            key = "library-collection-$title",
            factory = CollectionViewModelFactory(
                title = title,
                getCollectionMedia = appContainer.getCollectionMediaUseCase,
                setMediaStateUseCase = appContainer.setMediaStateUseCase,
                mediaClipboard = appContainer.mediaClipboard,
            ),
        )
    } else null
    val collectionState = collectionViewModel?.uiState?.collectAsStateWithLifecycle()?.value
    val viewModel: LibraryViewModel? = stateType?.let {
        viewModel<LibraryViewModel>(
            key = "library-${it.name}",
            factory = LibraryViewModelFactory(
                it,
                appContainer.getMediaStateCollectionUseCase,
                appContainer.setMediaStateUseCase,
                appContainer.permanentlyDeleteMediaUseCase,
            ),
        )
    }
    val backendState = viewModel?.uiState?.collectAsStateWithLifecycle()?.value
    var selectedFilter by remember { mutableStateOf("All") }
    var selectedRecycleItem by remember { mutableStateOf<MediaItem?>(null) }
    var confirmPermanentDelete by remember { mutableStateOf(false) }
    var confirmPermanentDeleteSelected by remember { mutableStateOf(false) }
    var confirmEmptyRecycleBin by remember { mutableStateOf(false) }
    var pendingDeleteIds by remember { mutableStateOf<List<Long>>(emptyList()) }
    val deleteRequestLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK && pendingDeleteIds.isNotEmpty()) {
            viewModel?.clearRecycleBinStates(pendingDeleteIds)
            pendingDeleteIds = emptyList()
        } else {
            pendingDeleteIds = emptyList()
        }
    }
    var selectedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var toolbarMoreExpanded by remember { mutableStateOf(false) }
    val selectionMode = selectedIds.isNotEmpty()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    LaunchedEffect(selectionMode) { if (!selectionMode) { toolbarMoreExpanded = false } }
    BackHandler(enabled = selectionMode) { selectedIds = emptySet() }
    val mediaItems: List<MediaItem> = when (title) {
        "Favorites", "Archived", "Recycle Bin" -> backendState?.media.orEmpty()
        "Downloads", "Memories", "People", "Places" -> collectionState?.media.orEmpty()
        else -> emptyList()
    }
    val selectedMedia = mediaItems.filter { it.id in selectedIds }
    val items = mediaItems.filter { item ->
        when (selectedFilter) {
            "Photos", "Images" -> item.mimeType?.startsWith("image/") == true
            "Videos" -> item.mimeType?.startsWith("video/") == true
            "Other" -> item.mimeType?.startsWith("image/") != true && item.mimeType?.startsWith("video/") != true
            else -> true
        }
    }
    val filters = when (title) {
        "Downloads" -> listOf("All", "Images", "Videos", "Other")
        else -> listOf("All", "Photos", "Videos")
    }

    Column(Modifier.fillMaxSize()) {
        if (selectionMode) {
            val isRecycleBin = title == "Recycle Bin"
            AppSelectionToolbar(
                selectedCount = selectedIds.size,
                onCancel = { selectedIds = emptySet() },
                moreExpanded = toolbarMoreExpanded,
                onMoreExpandedChange = { toolbarMoreExpanded = it },
                onSelectAll = { selectedIds = mediaItems.map { it.id }.toSet() },
                onClearSelection = { selectedIds = emptySet() },
                onCopy = if (isRecycleBin) null else {
                    {
                        val uris = selectedMedia.map { it.uri }
                        collectionViewModel?.copyToClipboard(uris)
                        Toast.makeText(context, "Copied ${uris.size} item(s)", Toast.LENGTH_SHORT).show()
                        selectedIds = emptySet()
                    }
                },
                onMove = if (isRecycleBin) null else {
                    {
                        val uris = selectedMedia.map { it.uri }
                        collectionViewModel?.cutToClipboard(uris)
                        Toast.makeText(context, "Cut ${uris.size} item(s)", Toast.LENGTH_SHORT).show()
                        selectedIds = emptySet()
                    }
                },
                onAddToAlbum = if (isRecycleBin) null else {
                    {
                        val ids = selectedIds
                        selectedIds = emptySet()
                        onAddSelectedToAlbum(ids)
                    }
                },
                onMoveToVault = if (isRecycleBin) null else {
                    {
                        val ids = selectedIds
                        selectedIds = emptySet()
                        scope.launch {
                            ids.forEach { id -> appContainer.addMediaToVaultUseCase(id) }
                            Toast.makeText(context, "Moved ${ids.size} item(s) to Vault", Toast.LENGTH_SHORT).show()
                        }
                    }
                },
                onBackUp = if (isRecycleBin) null else {
                    {
                        val itemsToBackUp = selectedMedia
                        selectedIds = emptySet()
                        com.bytecoder.galleria.feature.cloudbackup.queueMediaBackupWithFeedback(
                            context = context,
                            scope = scope,
                            appContainer = appContainer,
                            items = itemsToBackUp,
                        )
                    }
                },
            )
        } else {
            AppTopBar(
                title = title,
                onBack = onBack,
                actions = {
                    if (title == "Recycle Bin" && items.isNotEmpty()) {
                        TextButton(onClick = { confirmEmptyRecycleBin = true }) {
                            Text("Empty Bin", color = MaterialTheme.colorScheme.error)
                        }
                    }
                },
            )
        }
        if (title == "Recycle Bin") {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp),
            ) {
                Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    androidx.compose.material3.Icon(
                        androidx.compose.material.icons.Icons.Default.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(end = 8.dp),
                    )
                    Text(
                        "Items in Recycle Bin are permanently removed after 30 days.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else if (title == "Archived") {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp),
            ) {
                Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    androidx.compose.material3.Icon(
                        androidx.compose.material.icons.Icons.Default.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(end = 8.dp),
                    )
                    Text(
                        "Archived items remain on your device but are hidden from your main gallery.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            filters.forEach { filter ->
                AppFilterChip(label = filter, selected = selectedFilter == filter, onClick = { selectedFilter = filter })
            }
        }
        LibrarySectionHeader("Today", modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp))
        if (items.isEmpty()) {
            AppEmptyState(
                title = "Nothing here yet",
                message = if (title in setOf("People", "Places", "Memories")) {
                    "This collection needs additional analysis before it can show results"
                } else {
                    "Your $title collection will appear here"
                },
            )
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(if (title == "People" || title == "Places") 2 else 3),
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(items, key = { it.id }) { item ->
                    AppMediaTile(
                        model = item.uri,
                        contentDescription = item.displayName,
                        label = item.displayName,
                        isVideo = item.mimeType?.startsWith("video/") == true,
                        selected = item.id in selectedIds,
                        onClick = {
                            if (selectionMode) {
                                selectedIds = selectedIds.toggle(item.id)
                            } else if (title == "Recycle Bin") {
                                selectedRecycleItem = item
                            } else {
                                appContainer.viewerSession.open(items)
                                onOpenViewer(item)
                            }
                        },
                        onLongClick = {
                            selectedIds = if (item.id in selectedIds) selectedIds - item.id else selectedIds + item.id
                        },
                        modifier = Modifier.padding(1.dp).aspectRatio(if (title == "People" || title == "Places") 1f else 0.78f),
                    )
                }
            }
        }
        if (selectionMode) {
            if (title == "Recycle Bin") {
                Surface(
                    modifier = Modifier.fillMaxWidth().navigationBarsPadding(),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    tonalElevation = 4.dp,
                ) {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Button(
                            onClick = {
                                selectedIds.forEach { id -> viewModel?.restore(id) }
                                selectedIds = emptySet()
                            },
                            modifier = Modifier.weight(1f).padding(end = 8.dp),
                        ) {
                            Text("Restore (${selectedIds.size})")
                        }
                        Button(
                            onClick = {
                                confirmPermanentDeleteSelected = true
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                            modifier = Modifier.weight(1f).padding(start = 8.dp),
                        ) {
                            Text("Delete permanently")
                        }
                    }
                }
            } else if (title == "Favorites" || title == "Favourites") {
                Surface(
                    modifier = Modifier.fillMaxWidth().navigationBarsPadding(),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    tonalElevation = 4.dp,
                ) {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Button(
                            onClick = {
                                val ids = selectedIds
                                selectedIds = emptySet()
                                scope.launch {
                                    ids.forEach { id -> appContainer.setMediaStateUseCase(id, MediaState.FAVORITE, false) }
                                    Toast.makeText(context, "Removed ${ids.size} item(s) from Favorites", Toast.LENGTH_SHORT).show()
                                }
                            },
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("Remove from Favorites (${selectedIds.size})")
                        }
                        TextButton(onClick = { shareMultipleMediaWithSystemSheet(context, selectedMedia) }) {
                            Text("Share")
                        }
                    }
                }
            } else if (title == "Archived") {
                Surface(
                    modifier = Modifier.fillMaxWidth().navigationBarsPadding(),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    tonalElevation = 4.dp,
                ) {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Button(
                            onClick = {
                                val ids = selectedIds
                                selectedIds = emptySet()
                                scope.launch {
                                    ids.forEach { id -> appContainer.setMediaStateUseCase(id, MediaState.ARCHIVED, false) }
                                    Toast.makeText(context, "Unarchived ${ids.size} item(s)", Toast.LENGTH_SHORT).show()
                                }
                            },
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("Unarchive (${selectedIds.size})")
                        }
                        TextButton(onClick = { shareMultipleMediaWithSystemSheet(context, selectedMedia) }) {
                            Text("Share")
                        }
                    }
                }
            } else {
                AppSelectionActionBar(
                    onShare = { shareMultipleMediaWithSystemSheet(context, selectedMedia) },
                    onArchive = {
                        val count = selectedIds.size
                        collectionViewModel?.applyMediaState(selectedIds, MediaState.ARCHIVED)
                        Toast.makeText(context, "Archived $count item(s)", Toast.LENGTH_SHORT).show()
                        selectedIds = emptySet()
                    },
                    onDelete = {
                        val count = selectedIds.size
                        collectionViewModel?.applyMediaState(selectedIds, MediaState.RECYCLE_BIN)
                        Toast.makeText(context, "Moved $count item(s) to Recycle Bin", Toast.LENGTH_SHORT).show()
                        selectedIds = emptySet()
                    },
                    onFavorite = {
                        val count = selectedIds.size
                        collectionViewModel?.applyMediaState(selectedIds, MediaState.FAVORITE)
                        Toast.makeText(context, "Added $count item(s) to Favorites", Toast.LENGTH_SHORT).show()
                        selectedIds = emptySet()
                    },
                )
            }
        }
    }
    selectedRecycleItem?.let { item ->
        AppModalBottomSheet(title = item.displayName, onDismissRequest = { selectedRecycleItem = null }) {
            AppActionRow("Open media", "View this item", onClick = { selectedRecycleItem = null; onOpenViewer(item) })
            AppActionRow("Restore", "Return it to your gallery", onClick = {
                viewModel?.restore(item.id)
                selectedRecycleItem = null
            })
            AppActionRow("Delete permanently", "Remove this file from the device", onClick = { confirmPermanentDelete = true })
        }
    }
    fun launchPermanentDelete(toDelete: List<MediaItem>) {
        if (toDelete.isEmpty()) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            pendingDeleteIds = toDelete.map { it.id }
            runCatching {
                val pendingIntent = MediaStore.createDeleteRequest(
                    context.contentResolver,
                    toDelete.map { it.uri },
                )
                deleteRequestLauncher.launch(IntentSenderRequest.Builder(pendingIntent.intentSender).build())
            }.onFailure {
                pendingDeleteIds = emptyList()
                Toast.makeText(context, "Unable to open delete confirmation", Toast.LENGTH_SHORT).show()
            }
        } else {
            toDelete.forEach { item -> viewModel?.permanentlyDelete(item.id, item.uri) }
        }
    }

    if (confirmPermanentDelete) {
        AlertDialog(
            onDismissRequest = { confirmPermanentDelete = false },
            title = { Text("Delete permanently?") },
            text = { Text("This file will be removed from your device and cannot be restored.") },
            confirmButton = {
                TextButton(onClick = {
                    val item = selectedRecycleItem
                    if (item != null) {
                        launchPermanentDelete(listOf(item))
                    }
                    confirmPermanentDelete = false
                    selectedRecycleItem = null
                }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { confirmPermanentDelete = false }) { Text("Cancel") } },
        )
    }
    if (confirmEmptyRecycleBin) {
        AlertDialog(
            onDismissRequest = { confirmEmptyRecycleBin = false },
            title = { Text("Empty Recycle Bin?") },
            text = { Text("Permanently delete all ${items.size} items? This action cannot be undone.") },
            confirmButton = {
                TextButton(onClick = {
                    launchPermanentDelete(items)
                    confirmEmptyRecycleBin = false
                }) { Text("Empty Bin", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { confirmEmptyRecycleBin = false }) { Text("Cancel") } },
        )
    }
    if (confirmPermanentDeleteSelected) {
        AlertDialog(
            onDismissRequest = { confirmPermanentDeleteSelected = false },
            title = { Text("Delete selected permanently?") },
            text = { Text("Permanently delete ${selectedMedia.size} items from your device?") },
            confirmButton = {
                TextButton(onClick = {
                    launchPermanentDelete(selectedMedia)
                    confirmPermanentDeleteSelected = false
                    selectedIds = emptySet()
                }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { confirmPermanentDeleteSelected = false }) { Text("Cancel") } },
        )
    }
}

private fun Set<Long>.toggle(id: Long): Set<Long> = if (id in this) this - id else this + id
