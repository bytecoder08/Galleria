package com.bytecoder.galleria.feature.vault

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Photo
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import android.content.Intent
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bytecoder.galleria.core.di.AppContainer
import com.bytecoder.galleria.core.ui.components.AppActionRow
import com.bytecoder.galleria.core.ui.components.AppMediaTile
import com.bytecoder.galleria.core.ui.components.AppModalBottomSheet
import com.bytecoder.galleria.core.ui.components.AppTopBar
import com.bytecoder.galleria.core.ui.components.AppSelectionToolbar
import com.bytecoder.galleria.core.ui.components.AppSelectionActionBar
import com.bytecoder.galleria.domain.model.MediaState
import com.bytecoder.galleria.domain.model.MediaItem

@androidx.compose.material3.ExperimentalMaterial3Api
@Composable
fun VaultScreen(appContainer: AppContainer, onBack: () -> Unit, onSetPin: () -> Unit, onOpenViewer: (MediaItem) -> Unit, onAddSelectedToAlbum: (Set<Long>) -> Unit = {}) {
    val viewModel: VaultViewModel = viewModel(factory = VaultViewModelFactory(appContainer.observeVaultMediaUseCase, appContainer.getRecentMediaUseCase, appContainer.addMediaToVaultUseCase, appContainer.removeMediaFromVaultUseCase))
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var mediaFilter by remember { mutableStateOf("Photos") }
    var showAdd by remember { mutableStateOf(false) }
    var selectedItem by remember { mutableStateOf<MediaItem?>(null) }
    var selectedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var moreExpanded by remember { mutableStateOf(false) }
    var toolbarMoreExpanded by remember { mutableStateOf(false) }
    val selectionMode = selectedIds.isNotEmpty()
    val selectedMedia = state.media.filter { it.id in selectedIds }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var newestFirst by remember { mutableStateOf(true) }
    val visibleMedia = state.media
        .filter { (mediaFilter == "Photos" && it.mimeType?.startsWith("image/") == true) || (mediaFilter == "Videos" && it.mimeType?.startsWith("video/") == true) }
        .let { if (newestFirst) it.sortedByDescending(MediaItem::dateAddedSeconds) else it.sortedBy(MediaItem::dateAddedSeconds) }
    Column(Modifier.fillMaxSize()) {
        if (selectionMode) AppSelectionToolbar(selectedIds.size, { selectedIds = emptySet() }, toolbarMoreExpanded, { toolbarMoreExpanded = it }, { selectedIds = state.media.map { it.id }.toSet() }, { selectedIds = emptySet() })
        else AppTopBar(title = "Vault", onBack = onBack, modifier = Modifier.padding(horizontal = 0.dp), actions = {
            IconButton(onClick = onSetPin) { Icon(Icons.Default.Lock, contentDescription = "Change vault PIN") }
            IconButton(onClick = { showAdd = true }) { Icon(Icons.Default.Add, contentDescription = "Add to vault") }
        })
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Your private media", style = MaterialTheme.typography.titleMedium)
                Text("${state.media.size} protected items", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.Default.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        }
        VaultMediaSwitcher(mediaFilter) { mediaFilter = it }
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("${visibleMedia.size} ${mediaFilter.lowercase()}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                if (newestFirst) "Date added ↓" else "Date added ↑",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = 8.dp).clickable { newestFirst = !newestFirst },
            )
        }
        if (visibleMedia.isEmpty()) {
            Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                Icon(Icons.Default.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(12.dp))
                Text("Your vault is empty", style = MaterialTheme.typography.titleMedium)
                Text("Add photos or videos to keep them private", color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
                Button(onClick = { showAdd = true }, modifier = Modifier.padding(top = 16.dp)) { Text("Add media") }
            }
        } else {
            LazyVerticalGrid(columns = GridCells.Fixed(4), contentPadding = PaddingValues(12.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(visibleMedia, key = { it.id }) { item ->
                    AppMediaTile(item.uri, item.displayName, selected = item.id in selectedIds, isVideo = item.mimeType?.startsWith("video/") == true, onClick = { if (selectionMode) selectedIds = selectedIds.toggle(item.id) else { appContainer.viewerSession.open(visibleMedia); onOpenViewer(item) } }, onLongClick = { selectedIds = if (item.id in selectedIds) selectedIds - item.id else selectedIds + item.id }, modifier = Modifier.aspectRatio(1f))
                }
            }
        }
        Surface(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceContainer) {
            Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.padding(end = 8.dp), tint = MaterialTheme.colorScheme.primary)
                Text("Your files are encrypted and kept private", style = MaterialTheme.typography.labelSmall)
            }
        }
        if (selectionMode) AppSelectionActionBar(
            moreExpanded = moreExpanded,
            onMoreExpandedChange = { moreExpanded = it },
            onShare = { val intent = Intent(Intent.ACTION_SEND_MULTIPLE).apply { type = "*/*"; putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(selectedMedia.map { it.uri })); addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION) }; context.startActivity(Intent.createChooser(intent, "Share selected media")) },
            onArchive = { scope.launch { selectedIds.forEach { appContainer.setMediaStateUseCase(it, MediaState.ARCHIVED, true) }; selectedIds = emptySet() } },
            onDelete = { scope.launch { selectedIds.forEach { appContainer.setMediaStateUseCase(it, MediaState.RECYCLE_BIN, true) }; selectedIds = emptySet() } },
            onFavorite = { scope.launch { selectedIds.forEach { appContainer.setMediaStateUseCase(it, MediaState.FAVORITE, true) } } },
            onCopy = { appContainer.mediaClipboard.copy(selectedMedia.map { it.uri }) },
            onMove = { appContainer.mediaClipboard.cut(selectedMedia.map { it.uri }); selectedIds = emptySet() },
            onAddToAlbum = { onAddSelectedToAlbum(selectedIds) },
        )
    }
    if (showAdd) {
        AppModalBottomSheet(title = "Add to vault", onDismissRequest = { showAdd = false }) {
            val candidates = state.mediaIds
            Text("Choose media from your gallery", color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(bottom = 8.dp))
            // The recent stream is intentionally used as the picker source; protected IDs are excluded.
            state.allMedia.filter { it.id !in candidates }.take(30).forEach { item ->
                AppActionRow(item.displayName, if (item.mimeType?.startsWith("video/") == true) "Video" else "Photo", onClick = {
                    viewModel.addMedia(item.id)
                    showAdd = false
                })
            }
        }
    }
    selectedItem?.let { item ->
        AppModalBottomSheet(title = item.displayName, onDismissRequest = { selectedItem = null }) {
            AppActionRow("Open media", "View this protected item", onClick = { selectedItem = null; onOpenViewer(item) })
            AppActionRow("Remove from vault", "Return it to your gallery", onClick = {
                viewModel.removeMedia(item.id)
                selectedItem = null
            })
        }
    }
}

private fun Set<Long>.toggle(id: Long): Set<Long> = if (id in this) this - id else this + id

@Composable
private fun VaultMediaSwitcher(selected: String, onSelected: (String) -> Unit) {
    Surface(Modifier.fillMaxWidth().padding(horizontal = 12.dp), shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surfaceContainer) {
        Row(Modifier.padding(3.dp)) {
            listOf("Photos" to Icons.Default.Photo, "Videos" to Icons.Default.Videocam).forEach { (label, icon) ->
                val active = label == selected
                Row(
                    Modifier.weight(1f)
                        .padding(1.dp)
                        .background(if (active) MaterialTheme.colorScheme.primaryContainer else androidx.compose.ui.graphics.Color.Transparent, RoundedCornerShape(15.dp))
                        .clickable { onSelected(label) }
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(icon, contentDescription = label, tint = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 4.dp))
                    Text(label, color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}
