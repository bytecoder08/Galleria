package com.bytecoder.galleria.feature.recent


import com.bytecoder.galleria.core.ui.util.AppToast
import android.annotation.SuppressLint
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bytecoder.galleria.core.di.AppContainer
import com.bytecoder.galleria.core.permissions.MediaPermissionManager
import com.bytecoder.galleria.core.ui.components.AppEmptyState
import com.bytecoder.galleria.core.ui.components.AppErrorState
import com.bytecoder.galleria.core.ui.components.AppGalleryTopBar
import com.bytecoder.galleria.core.ui.components.AppLoadingState
import com.bytecoder.galleria.core.ui.components.AppModalBottomSheet
import com.bytecoder.galleria.core.ui.components.AppSelectionActionBar
import com.bytecoder.galleria.core.ui.components.AppSelectionToolbar
import com.bytecoder.galleria.core.ui.components.AppSortOptionsSheet
import com.bytecoder.galleria.core.ui.components.SelectionContext
import com.bytecoder.galleria.core.ui.components.formatFavoriteToastMessage
import com.bytecoder.galleria.domain.model.LocalProfile
import com.bytecoder.galleria.domain.model.MediaItem
import com.bytecoder.galleria.domain.model.MediaState
import com.bytecoder.galleria.feature.recent.component.MediaTypeSwitcher
import com.bytecoder.galleria.feature.recent.component.RecentMediaGrid
import com.bytecoder.galleria.feature.recent.component.RecentViewControls
import com.bytecoder.galleria.feature.viewer.shareMultipleMediaWithSystemSheet
import kotlinx.coroutines.launch

@androidx.compose.material3.ExperimentalMaterial3Api
@Composable
fun RecentRoute(
    appContainer: AppContainer,
    profile: LocalProfile,
    onOpenSearch: () -> Unit,
    onOpenViewer: (MediaItem) -> Unit,
    onMediaLongPressed: (MediaItem) -> Unit = {},
    onAddSelectedToAlbum: (Set<Long>) -> Unit = {},
    onSelectionModeChanged: (Boolean) -> Unit = {},
    onProfileItemSelected: (String) -> Unit = {},
    onRequestPermission: () -> Unit = {},
) {
    val viewModel: RecentViewModel = viewModel(
        factory = RecentViewModelFactory(
            appContainer.getRecentMediaUseCase,
            appContainer.listDisplayPreferencesRepository,
            appContainer.setMediaStateUseCase,
        ),
    )
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    androidx.compose.runtime.DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME &&
                com.bytecoder.galleria.core.permissions.MediaPermissionManager.hasMediaAccess(context) &&
                uiState.media.isEmpty()
            ) {
                viewModel.onEvent(RecentEvent.Refresh)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(Unit) {
        if (com.bytecoder.galleria.core.permissions.MediaPermissionManager.hasMediaAccess(context) &&
            uiState.media.isEmpty()
        ) {
            viewModel.onEvent(RecentEvent.Refresh)
        }
    }
    RecentScreen(
        uiState = uiState,
        onEvent = viewModel::onEvent,
        onOpenSearch = onOpenSearch,
        onOpenViewer = onOpenViewer,
        onMediaLongPressed = onMediaLongPressed,
        onAddSelectedToAlbum = onAddSelectedToAlbum,
        onSelectionModeChanged = onSelectionModeChanged,
        onProfileItemSelected = onProfileItemSelected,
        onRequestPermission = onRequestPermission,
        profile = profile,
        initialColumns = viewModel.initialColumns(),
        initialSort = viewModel.initialSort(),
        onSaveColumns = viewModel::saveColumns,
        onSaveSort = viewModel::saveSort,
        appContainer = appContainer,
    )
}

@SuppressLint("UnusedContentLambdaTargetStateParameter")
@androidx.compose.material3.ExperimentalMaterial3Api
@Composable
fun RecentScreen(
    uiState: RecentUiState,
    onEvent: (RecentEvent) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenViewer: (MediaItem) -> Unit,
    onMediaLongPressed: (MediaItem) -> Unit,
    onAddSelectedToAlbum: (Set<Long>) -> Unit,
    onSelectionModeChanged: (Boolean) -> Unit,
    onProfileItemSelected: (String) -> Unit,
    onRequestPermission: () -> Unit,
    profile: LocalProfile,
    initialColumns: Int,
    initialSort: String,
    onSaveColumns: (Int) -> Unit,
    onSaveSort: (String) -> Unit,
    appContainer: AppContainer,
) {
    var gridColumns by rememberSaveable { mutableStateOf(initialColumns) }
    var mediaFilter by rememberSaveable { mutableStateOf("Photos") }
    var sortOrder by rememberSaveable { mutableStateOf(initialSort) }
    var showSortSheet by rememberSaveable { mutableStateOf(false) }
    val selectionContext = SelectionContext.RECENT
    val selectionState = appContainer.selectionState
    val selectedIds = selectionState.idsFor(selectionContext)
    val selectionToolbarMoreExpanded = selectionState.isMoreExpanded(selectionContext)
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val hasMediaAccess = remember(context) { MediaPermissionManager.hasMediaAccess(context) }
    LaunchedEffect(sortOrder) { onEvent(RecentEvent.SortChanged(sortOrder)) }
    val visibleMedia = remember(uiState.media, mediaFilter) {
        uiState.media.filter { item ->
            if (mediaFilter == "Videos") {
                item.mimeType?.startsWith("video/") == true
            } else {
                item.mimeType?.startsWith("image/") == true
            }
        }
    }
    LaunchedEffect(visibleMedia) {
        selectionState.pruneTo(selectionContext, visibleMedia.map { it.id }.toSet())
    }
    val selectionMode = selectionState.isSelectionMode(selectionContext)
    LaunchedEffect(selectionMode) {
        onSelectionModeChanged(selectionMode)
    }
    BackHandler(enabled = selectionMode) { selectionState.clear(selectionContext) }
    val selectedMedia = remember(visibleMedia, selectedIds) {
        visibleMedia.filter { it.id in selectedIds }
    }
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
    fun toggleSelection(item: MediaItem) {
        selectionState.toggle(selectionContext, item.id)
    }
    fun applyState(state: MediaState) {
        onEvent(RecentEvent.ApplyMediaState(selectedIds, state))
    }

    Column(modifier = Modifier.fillMaxSize()) {
        if (selectionMode) {
            AppSelectionToolbar(
                selectedCount = selectedIds.size,
                moreExpanded = selectionToolbarMoreExpanded,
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
                    )
                },
            )
        } else {
            AppGalleryTopBar(title = "Galleria", onSearch = onOpenSearch, onProfileItemSelected = onProfileItemSelected, profile = profile)
            RecentViewControls(columns = gridColumns, onToggleGrid = {
                gridColumns = when (gridColumns) { 3 -> 4; 4 -> 5; else -> 3 }
                onSaveColumns(gridColumns)
            }, onSort = { showSortSheet = true })
        }
        Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                when {
                    uiState.isLoading -> AppLoadingState(message = "Loading your memories…")
                    uiState.errorMessage != null -> AppErrorState("Gallery unavailable", uiState.errorMessage, onRetry = onRequestPermission)
                    visibleMedia.isEmpty() -> AppEmptyState(
                        title = if (!hasMediaAccess) "Media permission required" else "No ${mediaFilter.lowercase()} found",
                        message = if (!hasMediaAccess) "Allow access to show photos and videos stored on your device" else "Photos and videos on your device will appear here",
                        action = if (!hasMediaAccess) {
                            {
                                Button(onClick = onRequestPermission, modifier = Modifier.padding(top = 12.dp)) {
                                    Text("Allow access")
                                }
                            }
                        } else null,
                    )
                    else -> AnimatedContent(
                        targetState = mediaFilter,
                        transitionSpec = {
                            val isMovingToPhotos = targetState == "Photos"
                            if (isMovingToPhotos) {
                                (slideInHorizontally(tween(220)) { -it / 3 } + fadeIn(tween(220))) togetherWith
                                    (slideOutHorizontally(tween(180)) { it / 3 } + fadeOut(tween(180)))
                            } else {
                                (slideInHorizontally(tween(220)) { it / 3 } + fadeIn(tween(220))) togetherWith
                                    (slideOutHorizontally(tween(180)) { -it / 3 } + fadeOut(tween(180)))
                            }
                        },
                        label = "recentSwipeAnimation",
                    ) { currentFilter ->
                        RecentMediaGrid(
                            media = visibleMedia,
                            onMediaClicked = {
                                if (selectionMode) toggleSelection(it) else {
                                    onEvent(RecentEvent.MediaClicked(it))
                                    appContainer.viewerSession.open(visibleMedia)
                                    onOpenViewer(it)
                                }
                            },
                            onMediaLongPressed = { item -> if (selectionMode) toggleSelection(item) else selectionState.selectSingle(selectionContext, item.id) },
                            selectedIds = selectedIds,
                            columns = gridColumns,
                            onColumnsChanged = { newCols ->
                                gridColumns = newCols
                                onSaveColumns(newCols)
                            },
                        )
                    }
                }

            if (!selectionMode) {
                // Google Photos Floating Pill Switcher at Bottom
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 12.dp),
                ) {
                    MediaTypeSwitcher(selected = mediaFilter, onSelected = { mediaFilter = it })
                }
            }
        }
        if (selectionMode) {
            AppSelectionActionBar(
                isFavorite = allSelectedFavorite,
                onShare = {
                    shareMultipleMediaWithSystemSheet(context, selectedMedia)
                },
                onArchive = {
                    val count = selectedIds.size
                    applyState(MediaState.ARCHIVED)
                    AppToast.show(context, "Archived $count item(s)", Toast.LENGTH_SHORT)
                    selectionState.clear(selectionContext)
                },
                onDelete = {
                    val count = selectedIds.size
                    applyState(MediaState.RECYCLE_BIN)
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
                    onSaveSort(selected)
                    showSortSheet = false
                },
            )
        }
    }
}
