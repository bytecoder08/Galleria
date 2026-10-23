package com.bytecoder.galleria.feature.recent

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.saveable.rememberSaveable
import com.bytecoder.galleria.feature.recent.component.RecentMediaGrid
import com.bytecoder.galleria.feature.recent.component.RecentViewControls
import com.bytecoder.galleria.feature.recent.component.MediaTypeSwitcher
import com.bytecoder.galleria.feature.recent.component.SelectionMediaTypeSwitcher
import com.bytecoder.galleria.core.ui.components.AppEmptyState
import com.bytecoder.galleria.core.ui.components.AppGalleryTopBar
import com.bytecoder.galleria.core.ui.components.AppLoadingState
import com.bytecoder.galleria.core.ui.components.AppErrorState
import com.bytecoder.galleria.core.ui.components.AppSelectionToolbar
import com.bytecoder.galleria.core.ui.components.AppSelectionActionBar
import com.bytecoder.galleria.core.ui.components.AppModalBottomSheet
import com.bytecoder.galleria.core.ui.components.SortOptionsSheetContent
import com.bytecoder.galleria.domain.model.MediaItem
import com.bytecoder.galleria.core.di.AppContainer
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import kotlin.math.abs
import com.bytecoder.galleria.domain.model.LocalProfile
import com.bytecoder.galleria.domain.model.MediaState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import android.content.Intent
import kotlinx.coroutines.launch

@androidx.compose.material3.ExperimentalMaterial3Api
@Composable
fun RecentRoute(
    appContainer: AppContainer,
    profile: LocalProfile,
    onOpenSearch: () -> Unit,
    onOpenViewer: (MediaItem) -> Unit,
    onMediaLongPressed: (MediaItem) -> Unit,
    onAddSelectedToAlbum: (Set<Long>) -> Unit,
    onSelectionModeChanged: (Boolean) -> Unit,
    onProfileItemSelected: (String) -> Unit,
    onRequestPermission: () -> Unit,
) {
    val viewModel: RecentViewModel = viewModel(
        factory = RecentViewModelFactory(appContainer.getRecentMediaUseCase, appContainer.listDisplayPreferencesRepository),
    )
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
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
    var selectedIds by rememberSaveable { mutableStateOf<Set<Long>>(emptySet()) }
    var selectionMoreExpanded by rememberSaveable { mutableStateOf(false) }
    var selectionToolbarMoreExpanded by rememberSaveable { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    LaunchedEffect(sortOrder) { onEvent(RecentEvent.SortChanged(sortOrder)) }
    val visibleMedia = uiState.media.filter { item ->
        when (mediaFilter) {
            "All" -> true
            "Videos" -> item.mimeType?.startsWith("video/") == true
            "GIFs" -> item.mimeType.equals("image/gif", ignoreCase = true)
            else -> item.mimeType?.startsWith("image/") == true
        }
    }
    val selectionMode = selectedIds.isNotEmpty()
    LaunchedEffect(selectionMode) { onSelectionModeChanged(selectionMode) }
    val selectedMedia = uiState.media.filter { it.id in selectedIds }
    fun toggleSelection(item: MediaItem) {
        selectedIds = if (item.id in selectedIds) selectedIds - item.id else selectedIds + item.id
    }
    fun applyState(state: MediaState) {
        scope.launch { selectedIds.forEach { appContainer.setMediaStateUseCase(it, state, true) } }
    }
    Column(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.weight(1f)) {
        if (selectionMode) {
            AppSelectionToolbar(
                selectedCount = selectedIds.size,
                moreExpanded = selectionToolbarMoreExpanded,
                onMoreExpandedChange = { selectionToolbarMoreExpanded = it },
                onCancel = { selectedIds = emptySet() },
                onSelectAll = { selectedIds = visibleMedia.map { it.id }.toSet() },
                onClearSelection = { selectedIds = emptySet() },
            )
        } else {
            AppGalleryTopBar(title = "Galleria", onSearch = onOpenSearch, onProfileItemSelected = onProfileItemSelected, profile = profile)
        }
        if (selectionMode) {
            SelectionMediaTypeSwitcher(selected = mediaFilter, onSelected = { mediaFilter = it })
        } else {
            MediaTypeSwitcher(selected = mediaFilter, onSelected = { mediaFilter = it })
        }
        if (!selectionMode) {
            RecentViewControls(columns = gridColumns, onToggleGrid = {
                gridColumns = when (gridColumns) { 3 -> 4; 4 -> 5; else -> 3 }
                onSaveColumns(gridColumns)
            }, onSort = { showSortSheet = true })
        }
        Box(
            Modifier.weight(1f).pointerInput(mediaFilter) {
                var dragDistance = 0f
                detectHorizontalDragGestures(
                    onHorizontalDrag = { _, amount -> dragDistance += amount },
                    onDragEnd = {
                        if (abs(dragDistance) >= 72f) {
                            mediaFilter = if (dragDistance < 0f) "Videos" else "Photos"
                        }
                        dragDistance = 0f
                    },
                    onDragCancel = { dragDistance = 0f },
                )
            },
        ) {
            when {
                uiState.isLoading -> AppLoadingState(message = "Loading your memories…")
                uiState.errorMessage != null -> AppErrorState("Gallery unavailable", uiState.errorMessage, onRetry = onRequestPermission)
                visibleMedia.isEmpty() -> AppEmptyState("Your gallery is ready", "No ${mediaFilter.lowercase()} found", action = {
                    androidx.compose.material3.Button(onClick = onRequestPermission, modifier = Modifier.padding(top = 12.dp)) { Text("Allow access") }
                })
                else -> AnimatedContent(
                    targetState = mediaFilter,
                    transitionSpec = {
                        (fadeIn(tween(220)) + slideInHorizontally(tween(220)) { it / 5 }) togetherWith
                            (fadeOut(tween(160)) + slideOutHorizontally(tween(160)) { -it / 5 })
                    },
                    label = "mediaTypeSwitch",
                ) {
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
                    )
                }
            }
        }
    }
    if (selectionMode) {
        AppSelectionActionBar(
            moreExpanded = selectionMoreExpanded,
            onMoreExpandedChange = { selectionMoreExpanded = it },
            onShare = {
                val intent = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                    type = "*/*"
                    putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(selectedMedia.map { it.uri }))
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(intent, "Share selected media"))
            },
            onArchive = { applyState(MediaState.ARCHIVED) },
            onDelete = { applyState(MediaState.RECYCLE_BIN); selectedIds = emptySet() },
            onFavorite = { applyState(MediaState.FAVORITE) },
            onCopy = { appContainer.mediaClipboard.copy(selectedMedia.map { it.uri }) },
            onMove = { appContainer.mediaClipboard.cut(selectedMedia.map { it.uri }); selectedIds = emptySet() },
            onAddToAlbum = { onAddSelectedToAlbum(selectedIds) },
        )
    }
    if (showSortSheet) {
        AppModalBottomSheet(
            title = "Sort recent media",
            onDismissRequest = { showSortSheet = false },
        ) {
            SortOptionsSheetContent(onSelected = { selected ->
                sortOrder = selected
                onSaveSort(selected)
            }, initialSort = sortOrder)
            androidx.compose.material3.TextButton(onClick = { showSortSheet = false }) { Text("Done") }
        }
    }
}
}
