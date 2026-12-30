package com.bytecoder.galleria.feature.devicecollection


import com.bytecoder.galleria.core.ui.util.AppToast
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items as lazyItems
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bytecoder.galleria.core.di.AppContainer
import com.bytecoder.galleria.core.ui.components.AppEmptyState
import com.bytecoder.galleria.core.ui.components.AppLoadingState
import com.bytecoder.galleria.core.ui.components.AppMediaListItem
import com.bytecoder.galleria.core.ui.components.AppMediaTile
import com.bytecoder.galleria.core.ui.components.AppSelectionActionBar
import com.bytecoder.galleria.core.ui.components.AppSelectionToolbar
import com.bytecoder.galleria.core.ui.components.AppTopBar
import com.bytecoder.galleria.core.ui.components.SelectionContext
import com.bytecoder.galleria.core.ui.components.formatFavoriteToastMessage
import com.bytecoder.galleria.domain.model.MediaItem
import com.bytecoder.galleria.domain.model.MediaState
import com.bytecoder.galleria.feature.library.CollectionViewModel
import com.bytecoder.galleria.feature.library.CollectionViewModelFactory
import com.bytecoder.galleria.feature.viewer.shareMultipleMediaWithSystemSheet
import kotlinx.coroutines.launch

@Composable
fun DeviceCollectionScreen(
    appContainer: AppContainer,
    title: String,
    onBack: () -> Unit,
    onOpenViewer: (MediaItem) -> Unit = {},
    listLayout: Boolean = false,
    onAddSelectedToAlbum: ((Set<Long>) -> Unit)? = null,
) {
    val viewModel: CollectionViewModel = viewModel(
        key = "collection-$title",
        factory = CollectionViewModelFactory(
            title = title,
            getCollectionMedia = appContainer.getCollectionMediaUseCase,
            setMediaStateUseCase = appContainer.setMediaStateUseCase,
        ),
    )
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val selectionContext = SelectionContext.DEVICE_COLLECTION
    val selectionState = appContainer.selectionState
    val selectedIds = selectionState.idsFor(selectionContext)
    val toolbarMoreExpanded = selectionState.isMoreExpanded(selectionContext)
    val selectionMode = selectionState.isSelectionMode(selectionContext)
    LaunchedEffect(state.media) {
        selectionState.pruneTo(selectionContext, state.media.map { it.id }.toSet())
    }
    BackHandler(enabled = selectionMode) { selectionState.clear(selectionContext) }
    val selectedMedia = remember(state.media, selectedIds) { state.media.filter { it.id in selectedIds } }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val favoriteIds by appContainer.favoriteMediaIds.collectAsStateWithLifecycle(initialValue = emptySet())
    val allSelectedFavorite = selectedIds.isNotEmpty() && selectedIds.all { it in favoriteIds }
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
                onSelectAll = { selectionState.selectAll(selectionContext, state.media.map { it.id }.toSet()) },
                onClearSelection = { selectionState.clear(selectionContext) },
                selectAllEnabled = state.media.isNotEmpty(),
                onAddToAlbum = onAddSelectedToAlbum?.let { callback ->
                    {
                        val ids = selectedIds
                        selectionState.clear(selectionContext)
                        callback(ids)
                    }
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
                        fallbackAlbumName = title,
                    )
                },
            )
        } else {
            AppTopBar(
                title = title,
                onBack = onBack,
                actions = {
                    if (state.media.isNotEmpty()) {
                        androidx.compose.material3.TextButton(
                            onClick = {
                                com.bytecoder.galleria.feature.cloudbackup.queueFolderBackupWithFeedback(
                                    context = context,
                                    scope = scope,
                                    appContainer = appContainer,
                                    folderPath = title,
                                )
                            },
                        ) {
                            androidx.compose.material3.Text("Back up folder")
                        }
                    }
                },
            )
        }

        when {
            state.isLoading -> AppLoadingState()
            state.errorMessage != null -> AppEmptyState("Unable to load collection", state.errorMessage ?: "Media access is unavailable")
            state.media.isEmpty() -> AppEmptyState("No media found", "This collection does not contain accessible media")
            else -> if (listLayout) {
                androidx.compose.foundation.lazy.LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    lazyItems(state.media, key = { it.id }) { item ->
                        AppMediaListItem(
                            item = item,
                            selected = item.id in selectedIds,
                            onClick = {
                                if (selectionMode) {
                                    selectionState.toggle(selectionContext, item.id)
                                } else {
                                    appContainer.viewerSession.open(state.media)
                                    onOpenViewer(item)
                                }
                            },
                            onLongClick = {
                                selectionState.toggle(selectionContext, item.id)
                            },
                        )
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(state.media, key = { it.id }) { item ->
                        AppMediaTile(
                            model = item.uri,
                            contentDescription = item.displayName,
                            label = item.displayName,
                            selected = item.id in selectedIds,
                            isVideo = item.mimeType?.startsWith("video/") == true,
                            onClick = {
                                if (selectionMode) {
                                    selectionState.toggle(selectionContext, item.id)
                                } else {
                                    appContainer.viewerSession.open(state.media)
                                    onOpenViewer(item)
                                }
                            },
                            onLongClick = {
                                selectionState.toggle(selectionContext, item.id)
                            },
                            modifier = Modifier.aspectRatio(0.78f),
                        )
                    }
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
}
