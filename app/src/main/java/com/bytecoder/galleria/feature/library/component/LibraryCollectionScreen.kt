package com.bytecoder.galleria.feature.library.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import android.content.Intent
import kotlinx.coroutines.launch
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bytecoder.galleria.core.di.AppContainer
import com.bytecoder.galleria.domain.model.MediaState
import com.bytecoder.galleria.domain.model.MediaItem
import com.bytecoder.galleria.core.ui.components.AppEmptyState
import com.bytecoder.galleria.core.ui.components.AppMediaTile
import com.bytecoder.galleria.core.ui.components.AppTopBar
import com.bytecoder.galleria.core.ui.components.AppFilterChip
import com.bytecoder.galleria.feature.library.component.AppSectionHeader
import com.bytecoder.galleria.core.ui.components.AppModalBottomSheet
import com.bytecoder.galleria.core.ui.components.AppActionRow
import com.bytecoder.galleria.core.ui.components.AppSelectionToolbar
import com.bytecoder.galleria.core.ui.components.AppSelectionActionBar
import com.bytecoder.galleria.feature.library.CollectionViewModel
import com.bytecoder.galleria.feature.library.CollectionViewModelFactory
import com.bytecoder.galleria.feature.library.LibraryViewModel
import com.bytecoder.galleria.feature.library.LibraryViewModelFactory

@androidx.compose.material3.ExperimentalMaterial3Api
@Composable
fun LibraryCollectionScreen(appContainer: AppContainer, title: String, onBack: () -> Unit, onOpenViewer: (MediaItem) -> Unit = {}, onAddSelectedToAlbum: (Set<Long>) -> Unit = {}) {
    val stateType = when (title) {
        "Favorites" -> MediaState.FAVORITE
        "Archived" -> MediaState.ARCHIVED
        "Recycle Bin" -> MediaState.RECYCLE_BIN
        else -> null
    }
    val isDeviceCollection = title == "Downloads"
    val collectionViewModel: CollectionViewModel? = if (isDeviceCollection) {
        viewModel<CollectionViewModel>(key = "library-collection-$title", factory = CollectionViewModelFactory(title, appContainer.getCollectionMediaUseCase))
    } else null
    val collectionState = collectionViewModel?.uiState?.collectAsStateWithLifecycle()?.value
    val viewModel: LibraryViewModel? = stateType?.let {
        viewModel<LibraryViewModel>(key = "library-${it.name}", factory = LibraryViewModelFactory(it, appContainer.getMediaStateCollectionUseCase, appContainer.setMediaStateUseCase, appContainer.permanentlyDeleteMediaUseCase))
    }
    val backendState = viewModel?.uiState?.collectAsStateWithLifecycle()?.value
    var selectedFilter by remember { mutableStateOf("All") }
    var selectedRecycleItem by remember { mutableStateOf<MediaItem?>(null) }
    var confirmPermanentDelete by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var moreExpanded by remember { mutableStateOf(false) }
    var toolbarMoreExpanded by remember { mutableStateOf(false) }
    val selectionMode = selectedIds.isNotEmpty()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val mediaItems: List<MediaItem> = when (title) {
        "Favorites", "Archived", "Recycle Bin" -> backendState?.media.orEmpty()
        "Downloads" -> collectionState?.media.orEmpty()
        "Memories", "People", "Places" -> emptyList()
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
    androidx.compose.foundation.layout.Column(Modifier.fillMaxSize()) {
        if (selectionMode) {
            AppSelectionToolbar(
                selectedCount = selectedIds.size,
                onCancel = { selectedIds = emptySet() },
                moreExpanded = toolbarMoreExpanded,
                onMoreExpandedChange = { toolbarMoreExpanded = it },
                onSelectAll = { selectedIds = mediaItems.map { it.id }.toSet() },
                onClearSelection = { selectedIds = emptySet() },
            )
        } else AppTopBar(title = title, onBack = onBack)
        Text(
            text = when (title) {
                "People" -> "Faces and groups from your memories"
                "Places" -> "Memories by location"
                "Memories" -> "Moments worth revisiting"
                else -> "Your $title collection"
            },
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(horizontal = 20.dp),
        )
        if (title in listOf("Favorites", "Archived", "Recycle Bin", "Memories")) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp),
            ) {
                Text(
                    text = when (title) {
                        "Favorites" -> "Your favorite memories\nPhotos and videos you mark as favorite will appear here."
                        "Archived" -> "Items are archived\nThey won't appear in your main gallery, but remain on your device."
                        "Recycle Bin" -> "Items are deleted for 30 days\nAfter 30 days, they will be permanently removed."
                        else -> "Moments worth revisiting\nA calmer way to return to meaningful memories."
                    },
                    modifier = Modifier.padding(16.dp),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            filters.forEach { filter ->
                AppFilterChip(label = filter, selected = selectedFilter == filter, onClick = { selectedFilter = filter })
            }
        }
        AppSectionHeader("Today", modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp))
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
                        onClick = { if (selectionMode) selectedIds = selectedIds.toggle(item.id) else { appContainer.viewerSession.open(items); onOpenViewer(item) } },
                        onLongClick = { selectedIds = if (item.id in selectedIds) selectedIds - item.id else selectedIds + item.id },
                        modifier = Modifier.padding(1.dp).aspectRatio(if (title == "People" || title == "Places") 1f else 0.78f),
                    )
                }
            }
        }
        if (selectionMode) AppSelectionActionBar(
            moreExpanded = moreExpanded,
            onMoreExpandedChange = { moreExpanded = it },
            onShare = {
                val intent = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                    type = "*/*"
                    putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(selectedMedia.map { it.uri }))
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(intent, "Share selected media"))
            },
            onArchive = { scope.launch { selectedIds.forEach { appContainer.setMediaStateUseCase(it, MediaState.ARCHIVED, true) }; selectedIds = emptySet() } },
            onDelete = { scope.launch { selectedIds.forEach { appContainer.setMediaStateUseCase(it, MediaState.RECYCLE_BIN, true) }; selectedIds = emptySet() } },
            onFavorite = { scope.launch { selectedIds.forEach { appContainer.setMediaStateUseCase(it, MediaState.FAVORITE, true) } } },
            onCopy = { appContainer.mediaClipboard.copy(selectedMedia.map { it.uri }) },
            onMove = { appContainer.mediaClipboard.cut(selectedMedia.map { it.uri }); selectedIds = emptySet() },
            onAddToAlbum = { onAddSelectedToAlbum(selectedIds) },
        )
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
    if (confirmPermanentDelete) {
        AlertDialog(
            onDismissRequest = { confirmPermanentDelete = false },
            title = { Text("Delete permanently?") },
            text = { Text("This file will be removed from your device and cannot be restored.") },
            confirmButton = {
                TextButton(onClick = {
                    val item = selectedRecycleItem
                    if (item != null) {
                        viewModel?.permanentlyDelete(item.uri)
                    }
                    confirmPermanentDelete = false
                    selectedRecycleItem = null
                }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { confirmPermanentDelete = false }) { Text("Cancel") } },
        )
    }
}

private fun Set<Long>.toggle(id: Long): Set<Long> = if (id in this) this - id else this + id
