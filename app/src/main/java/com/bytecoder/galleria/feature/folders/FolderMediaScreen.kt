@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.bytecoder.galleria.feature.folders

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import android.content.Intent
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bytecoder.galleria.core.di.AppContainer
import com.bytecoder.galleria.core.ui.components.AppActionRow
import com.bytecoder.galleria.core.ui.components.AppEmptyState
import com.bytecoder.galleria.core.ui.components.AppErrorState
import com.bytecoder.galleria.core.ui.components.AppLoadingState
import com.bytecoder.galleria.core.ui.components.AppMediaListItem
import com.bytecoder.galleria.core.ui.components.AppModalBottomSheet
import com.bytecoder.galleria.core.ui.components.AppTopBar
import com.bytecoder.galleria.core.ui.components.AppSelectionToolbar
import com.bytecoder.galleria.core.ui.components.AppSelectionActionBar
import com.bytecoder.galleria.domain.model.MediaCollection
import com.bytecoder.galleria.domain.model.MediaItem
import com.bytecoder.galleria.domain.model.MediaState
import com.bytecoder.galleria.feature.folders.component.FolderRow
import com.bytecoder.galleria.feature.library.CollectionViewModel
import com.bytecoder.galleria.feature.library.CollectionViewModelFactory
import kotlinx.coroutines.launch

@Composable
fun FolderMediaScreen(
    appContainer: AppContainer,
    folderPath: String,
    onBack: () -> Unit,
    onOpenFolder: (String) -> Unit,
    onOpenInformation: (String) -> Unit,
    onMediaLongPressed: (MediaItem) -> Unit,
    onAddSelectedToAlbum: (Set<Long>) -> Unit,
    onSelectionModeChanged: (Boolean) -> Unit,
    onOpenViewer: (MediaItem) -> Unit,
) {
    val folderViewModel: FoldersViewModel = viewModel(
        key = "folders-in-$folderPath",
        factory = FoldersViewModelFactory(
            appContainer.getFoldersUseCase,
            appContainer.listDisplayPreferencesRepository,
            folderPath,
        ),
    )
    val mediaViewModel: CollectionViewModel = viewModel(
        key = "media-in-$folderPath",
        factory = CollectionViewModelFactory(
            title = folderPath,
            getCollectionMedia = appContainer.getCollectionMediaUseCase,
            folderPath = folderPath,
        ),
    )
    val foldersState by folderViewModel.uiState.collectAsStateWithLifecycle()
    val mediaState by mediaViewModel.uiState.collectAsStateWithLifecycle()
    var selectedFolder by remember { mutableStateOf<MediaCollection?>(null) }
    val pendingClipboard by appContainer.mediaClipboard.pending.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var isPasting by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var selectionMoreExpanded by remember { mutableStateOf(false) }
    var selectionToolbarMoreExpanded by remember { mutableStateOf(false) }
    val title = folderPath.substringAfterLast('/').ifBlank { "Folders" }
    val selectionMode = selectedIds.isNotEmpty()
    LaunchedEffect(selectionMode) { onSelectionModeChanged(selectionMode) }
    val selectedMedia = mediaState.media.filter { it.id in selectedIds }

    Column(Modifier.fillMaxSize()) {
        Column(Modifier.weight(1f)) {
        if (selectionMode) {
            AppSelectionToolbar(
                selectedCount = selectedIds.size,
                moreExpanded = selectionToolbarMoreExpanded,
                onMoreExpandedChange = { selectionToolbarMoreExpanded = it },
                onCancel = { selectedIds = emptySet() },
                onSelectAll = { selectedIds = mediaState.media.map { it.id }.toSet() },
                onClearSelection = { selectedIds = emptySet() },
            )
        } else {
            AppTopBar(title = title, onBack = onBack)
        }
        pendingClipboard?.let { pending ->
            AppActionRow(
                title = if (pending.cut) "Move file here" else "Paste file here",
                subtitle = if (isPasting) "Working…" else "Place the copied media in this folder",
                leadingContent = { Icon(Icons.Default.Folder, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                onClick = if (isPasting) ({}) else ({
                    isPasting = true
                    scope.launch {
                        val results = pending.sources.map { source ->
                            if (pending.cut) {
                                appContainer.moveMediaToFolderUseCase(source, folderPath)
                            } else {
                                appContainer.copyMediaToFolderUseCase(source, folderPath)
                            }
                        }
                        if (results.all { it != null }) appContainer.mediaClipboard.clear()
                        isPasting = false
                    }
                }),
            )
        }
        when {
            foldersState.isLoading || mediaState.isLoading -> AppLoadingState(message = "Opening folder…")
            foldersState.errorMessage != null -> AppErrorState(
                title = "Folders unavailable",
                message = foldersState.errorMessage ?: "Unable to read this folder",
                onRetry = folderViewModel::reload,
            )
            mediaState.errorMessage != null -> AppErrorState(
                title = "Files unavailable",
                message = mediaState.errorMessage ?: "Unable to read files in this folder",
                onRetry = folderViewModel::reload,
            )
            foldersState.folders.isEmpty() && mediaState.media.isEmpty() -> AppEmptyState(
                title = "Folder is empty",
                message = "No photo or video files were found here",
            )
            else -> LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (foldersState.folders.isNotEmpty()) {
                    item {
                        Text("Folders", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(vertical = 4.dp))
                    }
                    items(foldersState.folders, key = { it.id }) { folder ->
                        FolderRow(
                            folder = folder,
                            onClick = { onOpenFolder(folder.path) },
                            onMoreClick = { selectedFolder = folder },
                        )
                    }
                }
                if (mediaState.media.isNotEmpty()) {
                    item {
                        Text("Files", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 12.dp, bottom = 4.dp))
                    }
                    items(mediaState.media, key = { it.id }) { item ->
                        AppMediaListItem(
                            item = item,
                            selected = item.id in selectedIds,
                            onClick = { if (selectionMode) selectedIds = selectedIds.toggle(item.id) else { appContainer.viewerSession.open(mediaState.media); onOpenViewer(item) } },
                            onLongClick = { if (selectionMode) selectedIds = selectedIds.toggle(item.id) else selectedIds = setOf(item.id) },
                        )
                    }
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
            onArchive = { selectedIds.forEach { id -> scope.launch { appContainer.setMediaStateUseCase(id, MediaState.ARCHIVED, true) } } },
            onDelete = { selectedIds.forEach { id -> scope.launch { appContainer.setMediaStateUseCase(id, MediaState.RECYCLE_BIN, true) } }; selectedIds = emptySet() },
            onFavorite = { selectedIds.forEach { id -> scope.launch { appContainer.setMediaStateUseCase(id, MediaState.FAVORITE, true) } } },
            onCopy = { appContainer.mediaClipboard.copy(selectedMedia.map { it.uri }) },
            onMove = { appContainer.mediaClipboard.cut(selectedMedia.map { it.uri }); selectedIds = emptySet() },
            onAddToAlbum = { onAddSelectedToAlbum(selectedIds) },
        )
    }

    selectedFolder?.let { folder ->
        AppModalBottomSheet(title = folder.title, onDismissRequest = { selectedFolder = null }) {
            AppActionRow(
                title = "Open folder",
                subtitle = "View its folders and files",
                leadingContent = { Icon(Icons.Default.Folder, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                onClick = {
                    selectedFolder = null
                    onOpenFolder(folder.path)
                },
            )
            AppActionRow(
                title = "Folder information",
                subtitle = "Location, size and last updated",
                leadingContent = { Icon(Icons.Default.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                onClick = {
                    selectedFolder = null
                    onOpenInformation(folder.path)
                },
            )
        }
    }
}
}

private fun Set<Long>.toggle(id: Long): Set<Long> = if (id in this) this - id else this + id
