package com.bytecoder.galleria.feature.smartalbums


import com.bytecoder.galleria.core.ui.util.AppToast
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.RemoveCircleOutline
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bytecoder.galleria.core.di.AppContainer
import com.bytecoder.galleria.core.ui.components.AppEmptyState
import com.bytecoder.galleria.core.ui.components.AppMediaTile
import com.bytecoder.galleria.core.ui.components.AppSelectionActionBar
import com.bytecoder.galleria.core.ui.components.AppSelectionToolbar
import com.bytecoder.galleria.core.ui.components.AppTopBar
import com.bytecoder.galleria.core.ui.components.SelectionActionItem
import com.bytecoder.galleria.core.ui.components.SelectionContext
import com.bytecoder.galleria.core.ui.components.formatFavoriteToastMessage
import com.bytecoder.galleria.domain.model.MediaItem
import com.bytecoder.galleria.domain.model.MediaState
import com.bytecoder.galleria.domain.model.SmartAlbumCategory
import com.bytecoder.galleria.feature.viewer.shareMultipleMediaWithSystemSheet
import kotlinx.coroutines.launch

@Composable
fun SmartAlbumDetailScreen(
    appContainer: AppContainer,
    categoryName: String,
    onBack: () -> Unit,
    onOpenViewer: (MediaItem) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val category = SmartAlbumCategory.fromDisplayName(categoryName) ?: SmartAlbumCategory.OTHER
    val items by appContainer.smartAlbumRepository.observeMediaInCategory(category)
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val favoriteIds by appContainer.favoriteMediaIds.collectAsStateWithLifecycle(initialValue = emptySet())
    val isScanning by appContainer.smartAlbumRepository.isScanning.collectAsStateWithLifecycle()

    val selectionContext = SelectionContext.SMART_ALBUM
    val selectionState = appContainer.selectionState
    val selectedIds = selectionState.idsFor(selectionContext)
    val toolbarMoreExpanded = selectionState.isMoreExpanded(selectionContext)
    val selectionMode = selectionState.isSelectionMode(selectionContext)
    LaunchedEffect(items) {
        selectionState.pruneTo(selectionContext, items.map { it.id }.toSet())
    }
    val selectedMedia = remember(items, selectedIds) { items.filter { it.id in selectedIds } }

    BackHandler(enabled = selectionMode) { selectionState.clear(selectionContext) }

    val permanentDeleteController = com.bytecoder.galleria.core.ui.components.rememberPermanentDeleteController(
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
                onSelectAll = { selectionState.selectAll(selectionContext, items.map { it.id }.toSet()) },
                onClearSelection = { selectionState.clear(selectionContext) },
                selectAllEnabled = items.isNotEmpty(),
                onDeleteFromDevice = { permanentDeleteController.requestDelete(selectedMedia) },
                onBackUp = {
                    val toBackup = selectedMedia
                    selectionState.clear(selectionContext)
                    com.bytecoder.galleria.feature.cloudbackup.queueMediaBackupWithFeedback(
                        context = context,
                        scope = scope,
                        appContainer = appContainer,
                        items = toBackup,
                        fallbackAlbumName = category.displayName,
                    )
                },
                extraActions = listOf(
                    SelectionActionItem(
                        label = "Remove from ${category.displayName} (${selectedIds.size})",
                        icon = Icons.Default.RemoveCircleOutline,
                        onClick = {
                            val ids = selectedIds
                            selectionState.clear(selectionContext)
                            scope.launch {
                                ids.forEach { id ->
                                    appContainer.smartAlbumRepository.removeFromCategory(id, category)
                                }
                                AppToast.show(
                                    context,
                                    "Removed ${ids.size} item(s) from ${category.displayName} (originals kept)",
                                    Toast.LENGTH_SHORT,
                                )
                            }
                        },
                    ),
                ),
            )
        } else {
            AppTopBar(
                title = category.displayName,
                onBack = onBack,
            )
        }

        if (isScanning) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }

        if (items.isEmpty()) {
            AppEmptyState(
                title = "No ${category.displayName.lowercase()} yet",
                message = "Use the Scan button in the Smart Albums tab to categorize your photos and videos.",
            )
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .then(if (selectionMode) Modifier else Modifier.navigationBarsPadding()),
                contentPadding = PaddingValues(12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(items, key = { it.id }) { item ->
                    val isSelected = item.id in selectedIds
                    AppMediaTile(
                        model = item.uri,
                        isVideo = item.mimeType?.startsWith("video/") == true,
                        contentDescription = item.displayName,
                        selected = isSelected,
                        modifier = Modifier.fillMaxWidth().aspectRatio(1f),
                        onClick = {
                            if (selectionMode) {
                                selectionState.toggle(selectionContext, item.id)
                            } else {
                                appContainer.viewerSession.open(items, sourceSmartAlbum = category)
                                onOpenViewer(item)
                            }
                        },
                        onLongClick = {
                            selectionState.toggle(selectionContext, item.id)
                        },
                    )
                }
            }
        }

        if (selectionMode) {
            val allSelectedFavorite = selectedIds.isNotEmpty() && selectedIds.all { it in favoriteIds }
            AppSelectionActionBar(
                isFavorite = allSelectedFavorite,
                onShare = { shareMultipleMediaWithSystemSheet(context, selectedMedia) },
                onArchive = {
                    val ids = selectedIds
                    selectionState.clear(selectionContext)
                    scope.launch {
                        ids.forEach { id -> appContainer.setMediaStateUseCase(id, MediaState.ARCHIVED, true) }
                        AppToast.show(context, "Archived ${ids.size} item(s)", Toast.LENGTH_SHORT)
                    }
                },
                onDelete = {
                    val ids = selectedIds
                    selectionState.clear(selectionContext)
                    scope.launch {
                        ids.forEach { id -> appContainer.setMediaStateUseCase(id, MediaState.RECYCLE_BIN, true) }
                        AppToast.show(context, "Moved ${ids.size} item(s) to Recycle Bin", Toast.LENGTH_SHORT)
                    }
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
                        AppToast.show(context, message, Toast.LENGTH_SHORT)
                    }
                },
            )
        }
    }
}
