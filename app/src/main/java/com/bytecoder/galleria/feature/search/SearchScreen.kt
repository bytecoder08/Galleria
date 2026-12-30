package com.bytecoder.galleria.feature.search


import com.bytecoder.galleria.core.ui.util.AppToast
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PhotoAlbum
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bytecoder.galleria.core.di.AppContainer
import com.bytecoder.galleria.core.ui.components.AppEmptyState
import com.bytecoder.galleria.core.ui.components.AppErrorState
import com.bytecoder.galleria.core.ui.components.AppLoadingState
import com.bytecoder.galleria.core.ui.components.AppMediaTile
import com.bytecoder.galleria.core.ui.components.AppSelectionActionBar
import com.bytecoder.galleria.core.ui.components.AppSelectionToolbar
import com.bytecoder.galleria.core.ui.components.AppTopBar
import com.bytecoder.galleria.core.ui.components.SelectionContext
import com.bytecoder.galleria.core.ui.components.formatFavoriteToastMessage
import com.bytecoder.galleria.domain.model.MediaCollection
import com.bytecoder.galleria.domain.model.MediaItem
import com.bytecoder.galleria.domain.model.MediaState
import com.bytecoder.galleria.feature.search.component.SearchBar
import com.bytecoder.galleria.feature.viewer.shareMultipleMediaWithSystemSheet
import kotlinx.coroutines.launch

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
    val viewModel: SearchViewModel = viewModel(
        factory = SearchViewModelFactory(
            appContainer.searchMediaUseCase,
            appContainer.getRecentSearchesUseCase,
            appContainer.saveRecentSearchUseCase,
            appContainer.removeRecentSearchUseCase,
            appContainer.clearRecentSearchesUseCase,
            appContainer.getAlbumsUseCase,
            appContainer.setMediaStateUseCase,
        ),
    )
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(filterType, dateRange) { viewModel.onEvent(SearchEvent.FiltersChanged(filterType, dateRange)) }
    SearchScreen(uiState, viewModel, onBack, onFilters, onOpenViewer, appContainer, onAddSelectedToAlbum)
}

@Composable
fun SearchScreen(
    uiState: SearchUiState,
    viewModel: SearchViewModel,
    onBack: () -> Unit,
    onFilters: () -> Unit,
    onOpenViewer: (MediaItem) -> Unit,
    appContainer: AppContainer,
    onAddSelectedToAlbum: (Set<Long>) -> Unit,
) {
    val query = uiState.query.trim()
    val matchingAlbums = uiState.albums.filter { query.isNotBlank() && it.title.contains(query, ignoreCase = true) }
    Column(Modifier.fillMaxSize()) {
        SearchTopBar(value = uiState.query, onValueChange = { viewModel.onEvent(SearchEvent.QueryChanged(it)) }, onBack = onBack, onFilters = onFilters)
        when {
            uiState.isLoading -> AppLoadingState(message = "Searching your gallery…")
            uiState.errorMessage != null -> AppErrorState("Search unavailable", uiState.errorMessage, onRetry = { viewModel.onEvent(SearchEvent.QueryChanged(uiState.query)) })
            query.isBlank() -> SearchLanding(uiState.recentSearches, viewModel::onEvent)
            uiState.results.isEmpty() && matchingAlbums.isEmpty() -> AppEmptyState("No matches", "Try a different search or adjust your filters")
            else -> SearchResults(uiState.results, matchingAlbums, query, onOpenViewer, appContainer, onAddSelectedToAlbum, viewModel)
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
    AppTopBar(
        onBack = onBack,
        titleContent = {
            SearchBar(value = value, onValueChange = onValueChange, placeholder = "Find your memories…")
        },
        actions = {
            IconButton(onClick = onFilters) { Icon(Icons.Default.Tune, contentDescription = "Search filters") }
        },
    )
}

@Composable
private fun SearchResults(
    results: List<MediaItem>,
    albums: List<MediaCollection>,
    query: String,
    onOpenViewer: (MediaItem) -> Unit,
    appContainer: AppContainer,
    onAddSelectedToAlbum: (Set<Long>) -> Unit,
    viewModel: SearchViewModel,
) {
    val photos = results.filter { it.mimeType?.startsWith("image/") == true }
    val videos = results.filter { it.mimeType?.startsWith("video/") == true }
    var newestFirst by remember { mutableStateOf(true) }
    var expandedSection by remember { mutableStateOf<String?>(null) }
    val selectionContext = SelectionContext.SEARCH
    val selectionState = appContainer.selectionState
    val selectedIds = selectionState.idsFor(selectionContext)
    val toolbarMoreExpanded = selectionState.isMoreExpanded(selectionContext)
    val selectionMode = selectionState.isSelectionMode(selectionContext)
    LaunchedEffect(results) {
        selectionState.pruneTo(selectionContext, results.map { it.id }.toSet())
    }
    BackHandler(enabled = selectionMode) { selectionState.clear(selectionContext) }
    val selectedMedia = remember(results, selectedIds) { results.filter { it.id in selectedIds } }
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
                onSelectAll = { selectionState.selectAll(selectionContext, results.map { it.id }.toSet()) },
                onClearSelection = { selectionState.clear(selectionContext) },
                selectAllEnabled = results.isNotEmpty(),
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
        }
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            item { Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) { Text("${results.size + albums.size} results for \"$query\"", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f)); Text(if (newestFirst) "Sort ↑" else "Sort ↓", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium, modifier = Modifier.clickable { newestFirst = !newestFirst }) } }
            if (photos.isNotEmpty()) item { SearchMediaSection("Photos (${photos.size})", photos, newestFirst, expandedSection == "photos", { expandedSection = if (expandedSection == "photos") null else "photos" }, { item -> appContainer.viewerSession.open(results); onOpenViewer(item) }, selectionMode, selectedIds, { id -> selectionState.toggle(selectionContext, id) }) }
            if (videos.isNotEmpty()) item { SearchMediaSection("Videos (${videos.size})", videos, newestFirst, expandedSection == "videos", { expandedSection = if (expandedSection == "videos") null else "videos" }, { item -> appContainer.viewerSession.open(results); onOpenViewer(item) }, selectionMode, selectedIds, { id -> selectionState.toggle(selectionContext, id) }) }
            if (albums.isNotEmpty()) item { SearchCollectionSection("Albums (${albums.size})", albums, Icons.Default.PhotoAlbum, expandedSection == "albums", { expandedSection = if (expandedSection == "albums") null else "albums" }) }
        }
        if (selectionMode) AppSelectionActionBar(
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

@Composable
private fun SearchMediaSection(title: String, media: List<MediaItem>, newestFirst: Boolean, expanded: Boolean, onSeeAll: () -> Unit, onOpenViewer: (MediaItem) -> Unit, selectionMode: Boolean, selectedIds: Set<Long>, onToggleSelection: (Long) -> Unit) {
    val ordered = remember(media, newestFirst) {
        if (newestFirst) media.sortedByDescending { it.dateAddedSeconds } else media.sortedBy { it.dateAddedSeconds }
    }
    Column {
        SectionHeader(title, expanded, onSeeAll)
        if (expanded) ordered.forEach { item -> Row(Modifier.fillMaxWidth().combinedClickable(onClick = { if (selectionMode) onToggleSelection(item.id) else onOpenViewer(item) }, onLongClick = { onToggleSelection(item.id) }).padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) { AppMediaTile(item.uri, item.displayName, selected = item.id in selectedIds, isVideo = item.mimeType?.startsWith("video/") == true, modifier = Modifier.size(64.dp)); Text(item.displayName, maxLines = 1, modifier = Modifier.padding(start = 12.dp)) } }
        else LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) { items(ordered.take(12), key = { it.id }, contentType = { "media" }) { item -> AppMediaTile(item.uri, item.displayName, selected = item.id in selectedIds, isVideo = item.mimeType?.startsWith("video/") == true, onClick = { if (selectionMode) onToggleSelection(item.id) else onOpenViewer(item) }, onLongClick = { onToggleSelection(item.id) }, modifier = Modifier.size(96.dp)) } }
    }
}

@Composable
private fun SearchCollectionSection(title: String, collections: List<MediaCollection>, icon: androidx.compose.ui.graphics.vector.ImageVector, expanded: Boolean, onSeeAll: () -> Unit) {
    Column {
        SectionHeader(title, expanded, onSeeAll)
        if (expanded) collections.forEach { collection -> CollectionResultCard(collection, icon, Modifier.fillMaxWidth()) }
        else LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) { items(collections, key = { it.id }, contentType = { "collection" }) { collection -> CollectionResultCard(collection, icon, Modifier.size(width = 150.dp, height = 84.dp)) } }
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
