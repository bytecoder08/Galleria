package com.bytecoder.galleria.feature.albums

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bytecoder.galleria.core.di.AppContainer
import com.bytecoder.galleria.core.ui.components.AppEmptyState
import com.bytecoder.galleria.core.ui.components.AppLoadingState
import com.bytecoder.galleria.core.ui.components.AppModalBottomSheet
import com.bytecoder.galleria.core.ui.components.AppSelectionActionBar
import com.bytecoder.galleria.core.ui.components.AppSelectionToolbar
import com.bytecoder.galleria.core.ui.components.AppSortOptionsSheet
import com.bytecoder.galleria.core.ui.components.AppTopBar
import com.bytecoder.galleria.domain.model.MediaItem
import com.bytecoder.galleria.domain.model.MediaState
import com.bytecoder.galleria.feature.recent.component.RecentMediaGrid
import com.bytecoder.galleria.feature.viewer.shareMultipleMediaWithSystemSheet
import kotlinx.coroutines.launch

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun AlbumDetailScreen(
    appContainer: AppContainer,
    albumName: String,
    onBack: () -> Unit,
    onOpenViewer: (MediaItem) -> Unit = {},
    onAddSelectedToAlbum: (Set<Long>) -> Unit = {},
) {
    val viewModel: AlbumDetailViewModel = viewModel(
        factory = AlbumDetailViewModelFactory(
            albumName = albumName,
            getCollectionMedia = appContainer.getCollectionMediaUseCase,
            getAlbumMedia = appContainer.getAlbumMediaUseCase,
            setMediaStateUseCase = appContainer.setMediaStateUseCase,
            mediaClipboard = appContainer.mediaClipboard,
        ),
    )
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var selectedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var toolbarMoreExpanded by remember { mutableStateOf(false) }
    var detailColumns by remember { mutableIntStateOf(3) }
    var sortOrder by remember { mutableStateOf("Newest first") }
    var showSortSheet by remember { mutableStateOf(false) }

    val selectionMode = selectedIds.isNotEmpty()
    val selectedMedia = remember(state.media, selectedIds) { state.media.filter { it.id in selectedIds } }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    BackHandler(enabled = selectionMode) { selectedIds = emptySet() }
    LaunchedEffect(selectionMode) { if (!selectionMode) { toolbarMoreExpanded = false } }

    val visibleMedia = remember(state.media, sortOrder) {
        when (sortOrder) {
            "Oldest first" -> state.media.sortedBy { it.dateAddedSeconds }
            "Largest size" -> state.media.sortedByDescending { it.sizeBytes }
            "Smallest size" -> state.media.sortedBy { it.sizeBytes }
            "Name (A → Z)" -> state.media.sortedBy { it.displayName.lowercase() }
            "Name (Z → A)" -> state.media.sortedByDescending { it.displayName.lowercase() }
            else -> state.media.sortedByDescending { it.dateAddedSeconds }
        }
    }

    Column(Modifier.fillMaxSize()) {
        if (selectionMode) {
            AppSelectionToolbar(
                selectedCount = selectedIds.size,
                moreExpanded = toolbarMoreExpanded,
                onMoreExpandedChange = { toolbarMoreExpanded = it },
                onCancel = { selectedIds = emptySet() },
                onSelectAll = { selectedIds = state.media.map { it.id }.toSet() },
                onClearSelection = { selectedIds = emptySet() },
                onCopy = {
                    val uris = selectedMedia.map { it.uri }
                    viewModel.copyToClipboard(uris)
                    Toast.makeText(context, "Copied ${uris.size} item(s)", Toast.LENGTH_SHORT).show()
                    selectedIds = emptySet()
                },
                onMove = {
                    val uris = selectedMedia.map { it.uri }
                    viewModel.cutToClipboard(uris)
                    Toast.makeText(context, "Cut ${uris.size} item(s)", Toast.LENGTH_SHORT).show()
                    selectedIds = emptySet()
                },
                onAddToAlbum = {
                    val ids = selectedIds
                    selectedIds = emptySet()
                    onAddSelectedToAlbum(ids)
                },
                onMoveToVault = {
                    val ids = selectedIds
                    selectedIds = emptySet()
                    scope.launch {
                        ids.forEach { id -> appContainer.addMediaToVaultUseCase(id) }
                        Toast.makeText(context, "Moved ${ids.size} item(s) to Vault", Toast.LENGTH_SHORT).show()
                    }
                },
                onBackUp = {
                    val itemsToBackUp = selectedMedia
                    selectedIds = emptySet()
                    com.bytecoder.galleria.feature.cloudbackup.queueMediaBackupWithFeedback(
                        context = context,
                        scope = scope,
                        appContainer = appContainer,
                        items = itemsToBackUp,
                        fallbackAlbumName = albumName,
                    )
                },
            )
        } else {
            AppTopBar(
                title = albumName,
                onBack = onBack,
                actions = {
                    IconButton(onClick = {
                        detailColumns = when (detailColumns) { 3 -> 4; 4 -> 5; else -> 3 }
                    }) {
                        Icon(Icons.Default.GridView, contentDescription = "Change grid view ($detailColumns columns)")
                    }
                    IconButton(onClick = { showSortSheet = true }) {
                        Icon(Icons.Default.Tune, contentDescription = "Sort album media")
                    }
                },
            )
        }

        Column(Modifier.weight(1f)) {
            when {
                state.isLoading -> AppLoadingState()
                state.errorMessage != null -> AppEmptyState("Unable to load album", state.errorMessage ?: "Media access is unavailable")
                visibleMedia.isEmpty() -> AppEmptyState("No media found", "This album does not contain accessible media")
                else -> {
                    Text("${visibleMedia.size} items", modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp))
                    RecentMediaGrid(
                        media = visibleMedia,
                        selectedIds = selectedIds,
                        columns = detailColumns,
                        onColumnsChanged = { detailColumns = it },
                        onMediaClicked = { item ->
                            if (selectionMode) {
                                selectedIds = selectedIds.toggle(item.id)
                            } else {
                                appContainer.viewerSession.open(visibleMedia)
                                onOpenViewer(item)
                            }
                        },
                        onMediaLongPressed = { item ->
                            selectedIds = if (item.id in selectedIds) selectedIds - item.id else selectedIds + item.id
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        if (selectionMode) {
            AppSelectionActionBar(
                onShare = { shareMultipleMediaWithSystemSheet(context, selectedMedia) },
                onArchive = {
                    val count = selectedIds.size
                    viewModel.applyMediaState(selectedIds, MediaState.ARCHIVED)
                    Toast.makeText(context, "Archived $count item(s)", Toast.LENGTH_SHORT).show()
                    selectedIds = emptySet()
                },
                onDelete = {
                    val count = selectedIds.size
                    viewModel.applyMediaState(selectedIds, MediaState.RECYCLE_BIN)
                    Toast.makeText(context, "Moved $count item(s) to Recycle Bin", Toast.LENGTH_SHORT).show()
                    selectedIds = emptySet()
                },
                onFavorite = {
                    val count = selectedIds.size
                    viewModel.applyMediaState(selectedIds, MediaState.FAVORITE)
                    Toast.makeText(context, "Added $count item(s) to Favorites", Toast.LENGTH_SHORT).show()
                    selectedIds = emptySet()
                },
            )
        }
    }

    if (showSortSheet) {
        AppModalBottomSheet(
            title = "Sort",
            onDismissRequest = { showSortSheet = false },
        ) {
            AppSortOptionsSheet(
                initialSort = sortOrder,
                onSelected = { selected ->
                    sortOrder = selected
                    showSortSheet = false
                },
            )
        }
    }
}

private fun Set<Long>.toggle(id: Long): Set<Long> = if (id in this) this - id else this + id
