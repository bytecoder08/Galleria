package com.bytecoder.galleria.feature.albums

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import android.content.Intent
import kotlinx.coroutines.launch
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.bytecoder.galleria.core.ui.components.AppMediaTile
import com.bytecoder.galleria.core.ui.components.AppTopBar
import com.bytecoder.galleria.core.di.AppContainer
import com.bytecoder.galleria.core.ui.components.AppEmptyState
import com.bytecoder.galleria.core.ui.components.AppLoadingState
import com.bytecoder.galleria.core.ui.components.AppSelectionToolbar
import com.bytecoder.galleria.core.ui.components.AppSelectionActionBar
import com.bytecoder.galleria.domain.model.MediaState
import com.bytecoder.galleria.domain.model.MediaItem

@Composable
fun AlbumDetailScreen(appContainer: AppContainer, albumName: String, onBack: () -> Unit, onOpenViewer: (MediaItem) -> Unit = {}, onAddSelectedToAlbum: (Set<Long>) -> Unit = {}) {
    val viewModel: AlbumDetailViewModel = viewModel(
        factory = AlbumDetailViewModelFactory(albumName, appContainer.getCollectionMediaUseCase, appContainer.getAlbumMediaUseCase),
    )
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var selectedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var moreExpanded by remember { mutableStateOf(false) }
    var toolbarMoreExpanded by remember { mutableStateOf(false) }
    val selectionMode = selectedIds.isNotEmpty()
    val selectedMedia = state.media.filter { it.id in selectedIds }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    LaunchedEffect(selectionMode) { if (!selectionMode) { moreExpanded = false; toolbarMoreExpanded = false } }
    Column(Modifier.fillMaxSize()) {
        if (selectionMode) {
            AppSelectionToolbar(
                selectedCount = selectedIds.size,
                moreExpanded = toolbarMoreExpanded,
                onMoreExpandedChange = { toolbarMoreExpanded = it },
                onCancel = { selectedIds = emptySet() },
                onSelectAll = { selectedIds = state.media.map { it.id }.toSet() },
                onClearSelection = { selectedIds = emptySet() },
            )
        } else AppTopBar(title = albumName, onBack = onBack)
        Column(Modifier.weight(1f)) {
        when {
            state.isLoading -> AppLoadingState()
            state.errorMessage != null -> AppEmptyState("Unable to load album", state.errorMessage ?: "Media access is unavailable")
            state.media.isEmpty() -> AppEmptyState("No media found", "This album does not contain accessible media")
            else -> {
                Text("${state.media.size} items", modifier = Modifier.padding(horizontal = 20.dp))
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    contentPadding = PaddingValues(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(state.media, key = { it.id }) { item ->
                        AppMediaTile(item.uri, item.displayName, label = item.displayName, selected = item.id in selectedIds, isVideo = item.mimeType?.startsWith("video/") == true, onClick = { if (selectionMode) selectedIds = selectedIds.toggle(item.id) else { appContainer.viewerSession.open(state.media); onOpenViewer(item) } }, onLongClick = { selectedIds = if (item.id in selectedIds) selectedIds - item.id else selectedIds + item.id }, modifier = Modifier.aspectRatio(0.78f))
                    }
                }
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
}

private fun Set<Long>.toggle(id: Long): Set<Long> = if (id in this) this - id else this + id
