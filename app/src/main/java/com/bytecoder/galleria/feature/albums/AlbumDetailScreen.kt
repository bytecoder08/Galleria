package com.bytecoder.galleria.feature.albums


import com.bytecoder.galleria.core.ui.util.AppToast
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
import com.bytecoder.galleria.core.ui.components.SelectionContext
import com.bytecoder.galleria.core.ui.components.formatFavoriteToastMessage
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
        ),
    )
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val selectionContext = SelectionContext.ALBUM_DETAIL
    val selectionState = appContainer.selectionState
    val selectedIds = selectionState.idsFor(selectionContext)
    val toolbarMoreExpanded = selectionState.isMoreExpanded(selectionContext)
    var detailColumns by remember { mutableIntStateOf(3) }
    var sortOrder by remember { mutableStateOf("Newest first") }
    var showSortSheet by remember { mutableStateOf(false) }

    val selectionMode = selectionState.isSelectionMode(selectionContext)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val favoriteIds by appContainer.favoriteMediaIds.collectAsStateWithLifecycle(initialValue = emptySet())
    val allSelectedFavorite = selectedIds.isNotEmpty() && selectedIds.all { it in favoriteIds }
    BackHandler(enabled = selectionMode) { selectionState.clear(selectionContext) }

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
    LaunchedEffect(visibleMedia) {
        selectionState.pruneTo(selectionContext, visibleMedia.map { it.id }.toSet())
    }
    val selectedMedia = remember(visibleMedia, selectedIds) { visibleMedia.filter { it.id in selectedIds } }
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
                moreExpanded = toolbarMoreExpanded,
                onMoreExpandedChange = { selectionState.setMoreExpanded(selectionContext, it) },
                onCancel = { selectionState.clear(selectionContext) },
                onSelectAll = { selectionState.selectAll(selectionContext, visibleMedia.map { it.id }.toSet()) },
                onClearSelection = { selectionState.clear(selectionContext) },
                selectAllEnabled = visibleMedia.isNotEmpty(),
                onAddToAlbum = {
                    val ids = selectedIds
                    selectionState.clear(selectionContext)
                    onAddSelectedToAlbum(ids)
                },
                onMoveToFolder = { moveToFolderController.requestMove(selectedMedia) },
                onDeleteFromDevice = { permanentDeleteController.requestDelete(selectedMedia) },
                onMoveToVault = {
                    val ids = selectedIds
                    selectionState.clear(selectionContext)
                    scope.launch {
                        ids.forEach { id -> appContainer.addMediaToVaultUseCase(id) }
                        AppToast.show(context, "Moved ${ids.size} item(s) to Vault", Toast.LENGTH_SHORT)
                    }
                },
                onBackUp = {
                    val itemsToBackUp = selectedMedia
                    selectionState.clear(selectionContext)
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
                                selectionState.toggle(selectionContext, item.id)
                            } else {
                                appContainer.viewerSession.open(visibleMedia)
                                onOpenViewer(item)
                            }
                        },
                        onMediaLongPressed = { item ->
                            selectionState.toggle(selectionContext, item.id)
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        if (selectionMode) {
            AppSelectionActionBar(
                isFavorite = allSelectedFavorite,
                onShare = { shareMultipleMediaWithSystemSheet(context, selectedMedia) },
                onArchive = {
                    val count = selectedIds.size
                    viewModel.applyMediaState(selectedIds, MediaState.ARCHIVED)
                    AppToast.show(context, "Archived $count item(s)", Toast.LENGTH_SHORT)
                    selectionState.clear(selectionContext)
                },
                onDelete = {
                    val count = selectedIds.size
                    viewModel.applyMediaState(selectedIds, MediaState.RECYCLE_BIN)
                    AppToast.show(context, "Moved $count item(s) to Recycle Bin", Toast.LENGTH_SHORT)
                    selectionState.clear(selectionContext)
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
