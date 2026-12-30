package com.bytecoder.galleria.feature.library


import com.bytecoder.galleria.core.ui.util.AppToast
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.HeartBroken
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material3.AlertDialog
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
import com.bytecoder.galleria.core.ui.components.SelectionActionItem
import com.bytecoder.galleria.core.ui.components.SelectionContext
import com.bytecoder.galleria.core.ui.components.formatFavoriteToastMessage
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
    val selectionContext = when (title) {
        "Favorites", "Favourites" -> SelectionContext.FAVORITES
        "Archived" -> SelectionContext.ARCHIVED
        "Recycle Bin" -> SelectionContext.RECYCLE_BIN
        else -> SelectionContext.LIBRARY_COLLECTION
    }
    val selectionState = appContainer.selectionState
    val selectedIds = selectionState.idsFor(selectionContext)
    val toolbarMoreExpanded = selectionState.isMoreExpanded(selectionContext)
    val selectionMode = selectionState.isSelectionMode(selectionContext)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    BackHandler(enabled = selectionMode) { selectionState.clear(selectionContext) }
    val mediaItems: List<MediaItem> = when (title) {
        "Favorites", "Archived", "Recycle Bin" -> backendState?.media.orEmpty()
        "Downloads", "Memories", "People", "Places" -> collectionState?.media.orEmpty()
        else -> emptyList()
    }
    val items = remember(mediaItems, selectedFilter) {
        mediaItems.filter { item ->
            when (selectedFilter) {
                "Photos", "Images" -> item.mimeType?.startsWith("image/") == true
                "Videos" -> item.mimeType?.startsWith("video/") == true
                "Other" -> item.mimeType?.startsWith("image/") != true && item.mimeType?.startsWith("video/") != true
                else -> true
            }
        }
    }
    LaunchedEffect(items) {
        selectionState.pruneTo(selectionContext, items.map { it.id }.toSet())
    }
    val selectedMedia = remember(items, selectedIds) { items.filter { it.id in selectedIds } }
    val favoriteIds by appContainer.favoriteMediaIds.collectAsStateWithLifecycle(initialValue = emptySet())
    val allSelectedFavorite = selectedIds.isNotEmpty() && selectedIds.all { it in favoriteIds }
    val filters = when (title) {
        "Downloads" -> listOf("All", "Images", "Videos", "Other")
        else -> listOf("All", "Photos", "Videos")
    }
    val isRecycleBin = title == "Recycle Bin"
    val isArchived = title == "Archived"
    val extraActions = when {
        isRecycleBin -> listOf(
            SelectionActionItem(
                label = "Restore (${selectedIds.size})",
                icon = Icons.Default.Restore,
                onClick = {
                    val ids = selectedIds
                    selectionState.clear(selectionContext)
                    ids.forEach { id -> viewModel?.restore(id) }
                    AppToast.show(context, "Restored ${ids.size} item(s)", Toast.LENGTH_SHORT)
                },
            ),
            SelectionActionItem(
                label = "Delete permanently (${selectedIds.size})",
                icon = Icons.Default.DeleteForever,
                isDestructive = true,
                onClick = { confirmPermanentDeleteSelected = true },
            ),
        )
        else -> emptyList()
    }

    val permanentDeleteController = com.bytecoder.galleria.core.ui.components.rememberPermanentDeleteController(
        appContainer = appContainer,
        onCompleted = { selectionState.clear(selectionContext) },
    )
    val moveToFolderController = com.bytecoder.galleria.core.ui.components.rememberMoveToFolderController(
        appContainer = appContainer,
        onCompleted = { selectionState.clear(selectionContext) },
    )
    Column(Modifier.fillMaxSize()) {
        if (selectionMode) {
            AppSelectionToolbar(
                selectedCount = selectedIds.size,
                onCancel = { selectionState.clear(selectionContext) },
                moreExpanded = toolbarMoreExpanded,
                onMoreExpandedChange = { selectionState.setMoreExpanded(selectionContext, it) },
                onSelectAll = { selectionState.selectAll(selectionContext, items.map { it.id }.toSet()) },
                onClearSelection = { selectionState.clear(selectionContext) },
                selectAllEnabled = items.isNotEmpty(),
                onAddToAlbum = if (isRecycleBin || isArchived) null else {
                    {
                        val ids = selectedIds
                        selectionState.clear(selectionContext)
                        onAddSelectedToAlbum(ids)
                    }
                },
                onMoveToFolder = if (isRecycleBin || isArchived) null else {
                    { moveToFolderController.requestMove(selectedMedia) }
                },
                onDeleteFromDevice = if (isRecycleBin) null else {
                    { permanentDeleteController.requestDelete(selectedMedia) }
                },
                onMoveToVault = if (isRecycleBin) null else {
                    {
                        val ids = selectedIds
                        selectionState.clear(selectionContext)
                        scope.launch {
                            ids.forEach { id -> appContainer.addMediaToVaultUseCase(id) }
                            AppToast.show(context, "Moved ${ids.size} item(s) to Vault", Toast.LENGTH_SHORT)
                        }
                    }
                },
                onBackUp = if (isRecycleBin) null else {
                    {
                        val itemsToBackUp = selectedMedia
                        selectionState.clear(selectionContext)
                        com.bytecoder.galleria.feature.cloudbackup.queueMediaBackupWithFeedback(
                            context = context,
                            scope = scope,
                            appContainer = appContainer,
                            items = itemsToBackUp,
                        )
                    }
                },
                extraActions = extraActions,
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
                                selectionState.toggle(selectionContext, item.id)
                            } else if (title == "Recycle Bin") {
                                selectedRecycleItem = item
                            } else {
                                appContainer.viewerSession.open(items)
                                onOpenViewer(item)
                            }
                        },
                        onLongClick = {
                            selectionState.toggle(selectionContext, item.id)
                        },
                        modifier = Modifier.padding(1.dp).aspectRatio(if (title == "People" || title == "Places") 1f else 0.78f),
                    )
                }
            }
        }
        if (selectionMode) {
            AppSelectionActionBar(
                shareEnabled = !isRecycleBin,
                archiveEnabled = !isRecycleBin,
                deleteEnabled = !isRecycleBin,
                favoriteEnabled = !isRecycleBin && !isArchived,
                isFavorite = allSelectedFavorite,
                isArchived = isArchived,
                onShare = { shareMultipleMediaWithSystemSheet(context, selectedMedia) },
                onArchive = {
                    val ids = selectedIds
                    selectionState.clear(selectionContext)
                    if (isArchived) {
                        scope.launch {
                            ids.forEach { id -> appContainer.setMediaStateUseCase(id, MediaState.ARCHIVED, false) }
                        }
                        AppToast.show(context, "Unarchived ${ids.size} item(s)", Toast.LENGTH_SHORT)
                    } else {
                        if (collectionViewModel != null) {
                            collectionViewModel.applyMediaState(ids, MediaState.ARCHIVED)
                        } else {
                            scope.launch {
                                ids.forEach { id -> appContainer.setMediaStateUseCase(id, MediaState.ARCHIVED, true) }
                            }
                        }
                        AppToast.show(context, "Archived ${ids.size} item(s)", Toast.LENGTH_SHORT)
                    }
                },
                onDelete = {
                    val ids = selectedIds
                    selectionState.clear(selectionContext)
                    if (collectionViewModel != null) {
                        collectionViewModel.applyMediaState(ids, MediaState.RECYCLE_BIN)
                    } else {
                        scope.launch {
                            ids.forEach { id -> appContainer.setMediaStateUseCase(id, MediaState.RECYCLE_BIN, true) }
                        }
                    }
                    AppToast.show(context, "Moved ${ids.size} item(s) to Recycle Bin", Toast.LENGTH_SHORT)
                },
                onFavorite = {
                    val ids = selectedIds
                    val favoriteSnapshot = favoriteIds
                    val targetFavorite = !allSelectedFavorite
                    val idsToUpdate = if (targetFavorite) ids.filter { it !in favoriteSnapshot } else ids.filter { it in favoriteSnapshot }
                    val message = formatFavoriteToastMessage(ids, favoriteSnapshot, targetFavorite)
                    selectionState.clear(selectionContext)
                    scope.launch {
                        idsToUpdate.forEach { id -> appContainer.setMediaStateUseCase(id, MediaState.FAVORITE, targetFavorite) }
                    }
                    AppToast.show(context, message, Toast.LENGTH_SHORT)
                },
            )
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
        // Galleria's own confirmation dialog has already been shown and confirmed.
        permanentDeleteController.requestDelete(toDelete, skipConfirmDialog = true)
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
                    selectionState.clear(selectionContext)
                }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { confirmPermanentDeleteSelected = false }) { Text("Cancel") } },
        )
    }
}
