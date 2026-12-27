package com.bytecoder.galleria.feature.devicecollection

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
import com.bytecoder.galleria.core.ui.components.AppMediaListItem
import com.bytecoder.galleria.core.ui.components.AppMediaTile
import com.bytecoder.galleria.core.ui.components.AppSelectionActionBar
import com.bytecoder.galleria.core.ui.components.AppSelectionToolbar
import com.bytecoder.galleria.core.ui.components.AppTopBar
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
            mediaClipboard = appContainer.mediaClipboard,
        ),
    )
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var selectedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var toolbarMoreExpanded by remember { mutableStateOf(false) }
    val selectionMode = selectedIds.isNotEmpty()
    LaunchedEffect(selectionMode) { if (!selectionMode) { toolbarMoreExpanded = false } }
    BackHandler(enabled = selectionMode) { selectedIds = emptySet() }
    val selectedMedia = remember(state.media, selectedIds) { state.media.filter { it.id in selectedIds } }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    Column(Modifier.fillMaxSize()) {
        if (selectionMode) {
            AppSelectionToolbar(
                selectedCount = selectedIds.size,
                onCancel = { selectedIds = emptySet() },
                moreExpanded = toolbarMoreExpanded,
                onMoreExpandedChange = { toolbarMoreExpanded = it },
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
                onAddToAlbum = onAddSelectedToAlbum?.let { callback ->
                    {
                        val ids = selectedIds
                        selectedIds = emptySet()
                        callback(ids)
                    }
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
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    lazyItems(state.media, key = { it.id }) { item ->
                        AppMediaListItem(
                            item = item,
                            selected = item.id in selectedIds,
                            onClick = {
                                if (selectionMode) {
                                    selectedIds = selectedIds.toggle(item.id)
                                } else {
                                    appContainer.viewerSession.open(state.media)
                                    onOpenViewer(item)
                                }
                            },
                            onLongClick = {
                                selectedIds = if (item.id in selectedIds) selectedIds - item.id else selectedIds + item.id
                            },
                        )
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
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
                                    selectedIds = selectedIds.toggle(item.id)
                                } else {
                                    appContainer.viewerSession.open(state.media)
                                    onOpenViewer(item)
                                }
                            },
                            onLongClick = {
                                selectedIds = if (item.id in selectedIds) selectedIds - item.id else selectedIds + item.id
                            },
                            modifier = Modifier.aspectRatio(0.78f),
                        )
                    }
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
}

private fun Set<Long>.toggle(id: Long): Set<Long> = if (id in this) this - id else this + id
