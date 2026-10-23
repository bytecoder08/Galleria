package com.bytecoder.galleria.feature.search

import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.background
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PhotoAlbum
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.bytecoder.galleria.core.ui.components.AppEmptyState
import com.bytecoder.galleria.core.ui.components.AppErrorState
import com.bytecoder.galleria.core.ui.components.AppLoadingState
import com.bytecoder.galleria.core.ui.components.AppMediaTile
import com.bytecoder.galleria.core.ui.components.AppSelectionToolbar
import com.bytecoder.galleria.core.ui.components.AppSelectionActionBar
import com.bytecoder.galleria.feature.search.component.AppSearchBar
import com.bytecoder.galleria.domain.model.MediaCollection
import com.bytecoder.galleria.domain.model.MediaItem

@Composable
fun SearchRoute(
    appContainer: AppContainer,
    onBack: () -> Unit,
    onFilters: () -> Unit,
    onOpenViewer: (MediaItem) -> Unit,
    filterType: String = "All",
    dateRange: String = "Any time",
    onAddSelectedToAlbum: (Set<Long>) -> Unit = {},
) {
    val viewModel: SearchViewModel = viewModel(factory = SearchViewModelFactory(appContainer.searchMediaUseCase, appContainer.getRecentSearchesUseCase, appContainer.saveRecentSearchUseCase, appContainer.removeRecentSearchUseCase, appContainer.clearRecentSearchesUseCase, appContainer.getAlbumsUseCase, appContainer.getFoldersUseCase))
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(filterType, dateRange) { viewModel.onEvent(SearchEvent.FiltersChanged(filterType, dateRange)) }
    SearchScreen(uiState, viewModel::onEvent, onBack, onFilters, onOpenViewer, appContainer, onAddSelectedToAlbum)
}

@Composable
fun SearchScreen(
    uiState: SearchUiState,
    onEvent: (SearchEvent) -> Unit,
    onBack: () -> Unit,
    onFilters: () -> Unit,
    onOpenViewer: (MediaItem) -> Unit,
    appContainer: AppContainer,
    onAddSelectedToAlbum: (Set<Long>) -> Unit,
) {
    val query = uiState.query.trim()
    val matchingAlbums = uiState.albums.filter { query.isNotBlank() && it.title.contains(query, ignoreCase = true) }
    val matchingFolders = uiState.folders.filter { query.isNotBlank() && it.title.contains(query, ignoreCase = true) }
    Column(Modifier.fillMaxSize()) {
        SearchTopBar(value = uiState.query, onValueChange = { onEvent(SearchEvent.QueryChanged(it)) }, onBack = onBack, onFilters = onFilters)
        when {
            uiState.isLoading -> AppLoadingState(message = "Searching your gallery…")
            uiState.errorMessage != null -> AppErrorState("Search unavailable", uiState.errorMessage, onRetry = { onEvent(SearchEvent.QueryChanged(uiState.query)) })
            query.isBlank() -> SearchLanding(uiState.recentSearches, onEvent)
            uiState.results.isEmpty() && matchingAlbums.isEmpty() && matchingFolders.isEmpty() -> AppEmptyState("No matches", "Try a different search or adjust your filters")
            else -> SearchResults(uiState.results, matchingAlbums, matchingFolders, query, onOpenViewer, appContainer, onAddSelectedToAlbum)
        }
    }
}

@Composable
private fun SearchLanding(recentSearches: List<String>, onEvent: (SearchEvent) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp)) {
        if (recentSearches.isNotEmpty()) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Recent searches", style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
                Text("Clear all", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, modifier = Modifier.clickable { onEvent(SearchEvent.RecentSearchesCleared) })
            }
            LazyColumn(verticalArrangement = Arrangement.spacedBy(2.dp), contentPadding = PaddingValues(top = 8.dp)) {
                items(recentSearches) { search ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.History, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(end = 12.dp))
                        Text(search, modifier = Modifier.weight(1f).clickable { onEvent(SearchEvent.RecentSearchSelected(search)) })
                        IconButton(onClick = { onEvent(SearchEvent.RecentSearchRemoved(search)) }) { Icon(Icons.Default.Clear, contentDescription = "Remove $search") }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                }
            }
        }
    }
}

@Composable
private fun SearchTopBar(value: String, onValueChange: (String) -> Unit, onBack: () -> Unit, onFilters: () -> Unit) {
    val shape = RoundedCornerShape(26.dp)
    Surface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 5.dp),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        tonalElevation = 1.dp,
    ) {
        Row(Modifier.fillMaxWidth().height(58.dp).padding(horizontal = 4.dp, vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
            AppSearchBar(value = value, onValueChange = onValueChange, placeholder = "Find your memories…", modifier = Modifier.weight(1f))
            IconButton(onClick = onFilters) { Icon(Icons.Default.Tune, contentDescription = "Search filters") }
        }
    }
}

@Composable
private fun SearchResults(results: List<MediaItem>, albums: List<MediaCollection>, folders: List<MediaCollection>, query: String, onOpenViewer: (MediaItem) -> Unit, appContainer: AppContainer, onAddSelectedToAlbum: (Set<Long>) -> Unit) {
    val photos = results.filter { it.mimeType?.startsWith("image/") == true }
    val videos = results.filter { it.mimeType?.startsWith("video/") == true }
    var newestFirst by remember { mutableStateOf(true) }
    var expandedSection by remember { mutableStateOf<String?>(null) }
    var selectedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var moreExpanded by remember { mutableStateOf(false) }
    var toolbarMoreExpanded by remember { mutableStateOf(false) }
    val selectionMode = selectedIds.isNotEmpty()
    val selectedMedia = results.filter { it.id in selectedIds }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    Column(Modifier.fillMaxSize()) {
    if (selectionMode) AppSelectionToolbar(selectedIds.size, { selectedIds = emptySet() }, toolbarMoreExpanded, { toolbarMoreExpanded = it }, { selectedIds = results.map { it.id }.toSet() }, { selectedIds = emptySet() })
    LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item { Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) { Text("${results.size + albums.size + folders.size} results for \"$query\"", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f)); Text(if (newestFirst) "Sort ↑" else "Sort ↓", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium, modifier = Modifier.clickable { newestFirst = !newestFirst }) } }
        if (photos.isNotEmpty()) item { SearchMediaSection("Photos (${photos.size})", photos, newestFirst, expandedSection == "photos", { expandedSection = if (expandedSection == "photos") null else "photos" }, { item -> appContainer.viewerSession.open(results); onOpenViewer(item) }, selectionMode, selectedIds, { id -> selectedIds = selectedIds.toggle(id) }) }
        if (videos.isNotEmpty()) item { SearchMediaSection("Videos (${videos.size})", videos, newestFirst, expandedSection == "videos", { expandedSection = if (expandedSection == "videos") null else "videos" }, { item -> appContainer.viewerSession.open(results); onOpenViewer(item) }, selectionMode, selectedIds, { id -> selectedIds = selectedIds.toggle(id) }) }
        if (albums.isNotEmpty()) item { SearchCollectionSection("Albums (${albums.size})", albums, Icons.Default.PhotoAlbum, expandedSection == "albums", { expandedSection = if (expandedSection == "albums") null else "albums" }) }
        if (folders.isNotEmpty()) item { SearchCollectionSection("Folders (${folders.size})", folders, Icons.Default.Folder, expandedSection == "folders", { expandedSection = if (expandedSection == "folders") null else "folders" }) }
    }
    }
    if (selectionMode) AppSelectionActionBar(
        moreExpanded = moreExpanded,
        onMoreExpandedChange = { moreExpanded = it },
        onShare = { val intent = Intent(Intent.ACTION_SEND_MULTIPLE).apply { type = "*/*"; putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(selectedMedia.map { it.uri })); addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION) }; context.startActivity(Intent.createChooser(intent, "Share selected media")) },
        onArchive = { scope.launch { selectedIds.forEach { appContainer.setMediaStateUseCase(it, com.bytecoder.galleria.domain.model.MediaState.ARCHIVED, true) }; selectedIds = emptySet() } },
        onDelete = { scope.launch { selectedIds.forEach { appContainer.setMediaStateUseCase(it, com.bytecoder.galleria.domain.model.MediaState.RECYCLE_BIN, true) }; selectedIds = emptySet() } },
        onFavorite = { scope.launch { selectedIds.forEach { appContainer.setMediaStateUseCase(it, com.bytecoder.galleria.domain.model.MediaState.FAVORITE, true) } } },
        onCopy = { appContainer.mediaClipboard.copy(selectedMedia.map { it.uri }) },
        onMove = { appContainer.mediaClipboard.cut(selectedMedia.map { it.uri }); selectedIds = emptySet() },
        onAddToAlbum = { onAddSelectedToAlbum(selectedIds) },
    )
}

@Composable
private fun SearchMediaSection(title: String, media: List<MediaItem>, newestFirst: Boolean, expanded: Boolean, onSeeAll: () -> Unit, onOpenViewer: (MediaItem) -> Unit, selectionMode: Boolean, selectedIds: Set<Long>, onToggleSelection: (Long) -> Unit) {
    val ordered = if (newestFirst) media.sortedByDescending { it.dateAddedSeconds } else media.sortedBy { it.dateAddedSeconds }
    Column {
        SectionHeader(title, expanded, onSeeAll)
        if (expanded) ordered.forEach { item -> Row(Modifier.fillMaxWidth().combinedClickable(onClick = { if (selectionMode) onToggleSelection(item.id) else onOpenViewer(item) }, onLongClick = { onToggleSelection(item.id) }).padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) { AppMediaTile(item.uri, item.displayName, selected = item.id in selectedIds, isVideo = item.mimeType?.startsWith("video/") == true, modifier = Modifier.size(64.dp)); Text(item.displayName, maxLines = 1, modifier = Modifier.padding(start = 12.dp)) } }
        else LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) { items(ordered.take(12), key = { it.id }) { item -> AppMediaTile(item.uri, item.displayName, selected = item.id in selectedIds, isVideo = item.mimeType?.startsWith("video/") == true, onClick = { if (selectionMode) onToggleSelection(item.id) else onOpenViewer(item) }, onLongClick = { onToggleSelection(item.id) }, modifier = Modifier.size(96.dp)) } }
    }
}

private fun Set<Long>.toggle(id: Long): Set<Long> = if (id in this) this - id else this + id

@Composable
private fun SearchCollectionSection(title: String, collections: List<MediaCollection>, icon: androidx.compose.ui.graphics.vector.ImageVector, expanded: Boolean, onSeeAll: () -> Unit) {
    Column {
        SectionHeader(title, expanded, onSeeAll)
        if (expanded) collections.forEach { collection -> CollectionResultCard(collection, icon, Modifier.fillMaxWidth()) }
        else LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) { items(collections, key = { it.id }) { collection -> CollectionResultCard(collection, icon, Modifier.size(width = 150.dp, height = 84.dp)) } }
    }
}

@Composable
private fun CollectionResultCard(collection: MediaCollection, icon: androidx.compose.ui.graphics.vector.ImageVector, modifier: Modifier) {
    Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer), modifier = modifier.padding(vertical = 3.dp)) { Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) { Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(end = 10.dp)); Column { Text(collection.title, maxLines = 1); Text("${collection.itemCount} items", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant) } } }
}

@Composable
private fun SectionHeader(title: String, expanded: Boolean, onSeeAll: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) { Text(title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f)); Text(if (expanded) "Collapse" else "See all", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, modifier = Modifier.clickable(onClick = onSeeAll)) }
}
