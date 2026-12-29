package com.bytecoder.galleria.feature.recent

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
            appContainer.mediaClipboard,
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
    var selectedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var selectionToolbarMoreExpanded by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val hasMediaAccess = remember(context) { MediaPermissionManager.hasMediaAccess(context) }
    LaunchedEffect(sortOrder) { onEvent(RecentEvent.SortChanged(sortOrder)) }
    val visibleMedia = remember(uiState.media, mediaFilter) {
        uiState.media.filter { item ->
            when (mediaFilter) {
                "All" -> true
                "Videos" -> item.mimeType?.startsWith("video/") == true
                "GIFs" -> item.mimeType.equals("image/gif", ignoreCase = true)
                else -> item.mimeType?.startsWith("image/") == true
            }
        }
    }
    val selectionMode = selectedIds.isNotEmpty()
    LaunchedEffect(selectionMode) {
        onSelectionModeChanged(selectionMode)
        if (!selectionMode) {
            selectionToolbarMoreExpanded = false
        }
    }
    BackHandler(enabled = selectionMode) { selectedIds = emptySet() }
    val selectedMedia = remember(uiState.media, selectedIds) {
        uiState.media.filter { it.id in selectedIds }
    }
    fun toggleSelection(item: MediaItem) {
        selectedIds = if (item.id in selectedIds) selectedIds - item.id else selectedIds + item.id
    }
    fun applyState(state: MediaState) {
        onEvent(RecentEvent.ApplyMediaState(selectedIds, state))
    }

    Column(modifier = Modifier.fillMaxSize()) {
        if (selectionMode) {
            AppSelectionToolbar(
                selectedCount = selectedIds.size,
                moreExpanded = selectionToolbarMoreExpanded,
                onMoreExpandedChange = { selectionToolbarMoreExpanded = it },
                onCancel = { selectedIds = emptySet() },
                onSelectAll = { selectedIds = visibleMedia.map { it.id }.toSet() },
                onClearSelection = { selectedIds = emptySet() },
                onCopy = {
                    val uris = selectedMedia.map { it.uri }
                    onEvent(RecentEvent.CopyToClipboard(uris))
                    Toast.makeText(context, "Copied ${uris.size} item(s)", Toast.LENGTH_SHORT).show()
                    selectedIds = emptySet()
                },
                onMove = {
                    val uris = selectedMedia.map { it.uri }
                    onEvent(RecentEvent.CutToClipboard(uris))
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
                            onMediaLongPressed = { item -> if (selectionMode) toggleSelection(item) else selectedIds = setOf(item.id) },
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
                onShare = {
                    shareMultipleMediaWithSystemSheet(context, selectedMedia)
                },
                onArchive = {
                    val count = selectedIds.size
                    applyState(MediaState.ARCHIVED)
                    Toast.makeText(context, "Archived $count item(s)", Toast.LENGTH_SHORT).show()
                    selectedIds = emptySet()
                },
                onDelete = {
                    val count = selectedIds.size
                    applyState(MediaState.RECYCLE_BIN)
                    Toast.makeText(context, "Moved $count item(s) to Recycle Bin", Toast.LENGTH_SHORT).show()
                    selectedIds = emptySet()
                },
                onFavorite = {
                    val count = selectedIds.size
                    applyState(MediaState.FAVORITE)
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
                    onSaveSort(selected)
                    showSortSheet = false
                },
            )
        }
    }
}
