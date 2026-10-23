package com.bytecoder.galleria.feature.albums

import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Tune
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bytecoder.galleria.core.di.AppContainer
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import kotlin.math.abs
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.ui.unit.dp
import com.bytecoder.galleria.feature.albums.component.AppAlbumCard
import com.bytecoder.galleria.feature.albums.component.AlbumFolderControls
import com.bytecoder.galleria.feature.albums.component.AlbumCategorySwitcher
import com.bytecoder.galleria.core.ui.components.AppGalleryTopBar
import com.bytecoder.galleria.core.ui.components.AppEmptyState
import com.bytecoder.galleria.core.ui.components.AppLoadingState
import com.bytecoder.galleria.core.ui.components.AppModalBottomSheet
import com.bytecoder.galleria.domain.model.MediaCollection
import com.bytecoder.galleria.domain.model.LocalProfile
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TextButton
import com.bytecoder.galleria.core.ui.components.SortOptionsSheetContent

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlbumsScreen(appContainer: AppContainer, profile: LocalProfile, onOpenAlbum: (String) -> Unit, onCreateAlbum: () -> Unit, onProfileItemSelected: (String) -> Unit, onSearch: () -> Unit = {}) {
    val viewModel: AlbumsViewModel = viewModel(factory = AlbumsViewModelFactory(appContainer.getAlbumsUseCase, appContainer.deleteAlbumUseCase, appContainer.renameAlbumUseCase, appContainer.listDisplayPreferencesRepository))
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var selectedAlbum by remember { mutableStateOf<MediaCollection?>(null) }
    var renameAlbum by remember { mutableStateOf<MediaCollection?>(null) }
    var renameText by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Device Albums") }
    var albumColumns by rememberSaveable { mutableStateOf(viewModel.initialColumns()) }
    var albumSort by rememberSaveable { mutableStateOf(viewModel.initialSort()) }
    var showSortSheet by rememberSaveable { mutableStateOf(false) }
    val visibleAlbums = state.albums.filter { album ->
        when (category) {
            "My Albums" -> album.id.startsWith("custom:")
            "Smart Albums" -> album.id.startsWith("ai:")
            else -> !album.id.startsWith("custom:") && !album.id.startsWith("ai:")
        }
    }.let { albums ->
        when (albumSort) {
            "Oldest first" -> albums.sortedBy { it.title.lowercase() }
            "Largest size" -> albums.sortedByDescending { it.itemCount }
            "Smallest size" -> albums.sortedBy { it.itemCount }
            "Name (Z → A)" -> albums.sortedByDescending { it.title.lowercase() }
            else -> albums.sortedBy { it.title.lowercase() }
        }
    }
    Column(Modifier.fillMaxSize()) {
        AppGalleryTopBar(
            title = "Albums",
            onSearch = onSearch,
            onProfileItemSelected = onProfileItemSelected,
            profile = profile,
        )
        Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
            Row(Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Text("Albums", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
                Button(onClick = onCreateAlbum, modifier = Modifier.heightIn(min = 36.dp)) { Text("+ Create") }
            }
            AlbumCategorySwitcher(selected = category, onSelected = { category = it })
            AlbumFolderControls(
                columns = albumColumns,
                onView = {
                    albumColumns = when (albumColumns) { 3 -> 4; 4 -> 5; else -> 3 }
                    viewModel.saveColumns(albumColumns)
                },
                onSort = { showSortSheet = true },
            )
            Box(
                Modifier.fillMaxSize().pointerInput(category) {
                    var dragDistance = 0f
                    detectHorizontalDragGestures(
                        onHorizontalDrag = { _, amount -> dragDistance += amount },
                        onDragEnd = {
                            if (abs(dragDistance) >= 72f) {
                                val categories = listOf("My Albums", "Device Albums", "Smart Albums")
                                val index = categories.indexOf(category)
                                category = categories[(index + if (dragDistance < 0f) 1 else -1).coerceIn(0, categories.lastIndex)]
                            }
                            dragDistance = 0f
                        },
                        onDragCancel = { dragDistance = 0f },
                    )
                },
            ) {
            when {
                state.isLoading -> AppLoadingState(message = "Loading your albums…")
                state.errorMessage != null -> AppEmptyState("Albums unavailable", state.errorMessage ?: "Try again later")
                visibleAlbums.isEmpty() -> AppEmptyState(
                    title = when (category) {
                        "Smart Albums" -> "No smart albums yet"
                        "Device Albums" -> "No device albums yet"
                        else -> "No albums yet"
                    },
                    message = when (category) {
                        "Smart Albums" -> "Automatically organized collections will appear here when available"
                        "Device Albums" -> "Albums from your device will appear here when available"
                        else -> "Create an album to keep your favorite memories together"
                    },
                    action = if (category == "My Albums") {
                        {
                            androidx.compose.material3.Button(onClick = onCreateAlbum, modifier = Modifier.padding(top = 16.dp)) {
                                Text("Create album")
                            }
                        }
                    } else null,
                )
                else -> AnimatedContent(
                    targetState = category,
                    transitionSpec = {
                        (fadeIn(tween(220)) + slideInHorizontally(tween(220)) { it / 5 }) togetherWith
                            (fadeOut(tween(160)) + slideOutHorizontally(tween(160)) { -it / 5 })
                    },
                    label = "albumCategorySwitch",
                ) {
                    LazyVerticalGrid(
                columns = GridCells.Fixed(albumColumns),
                contentPadding = PaddingValues(top = 20.dp, bottom = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(visibleAlbums, key = { it.id }) { album ->
                    Box(Modifier.fillMaxWidth()) {
                        AppAlbumCard(
                            title = album.title,
                            subtitle = "${album.itemCount} files",
                            model = album.thumbnailUri,
                            modifier = Modifier.fillMaxWidth(),
                            onClick = { onOpenAlbum(album.title) },
                        )
                        if (album.id.startsWith("custom:")) {
                            IconButton(onClick = { selectedAlbum = album }) {
                                Icon(Icons.Default.MoreVert, contentDescription = "Manage ${album.title}")
                            }
                        }
                    }
                    }
                    }
                }
            }
            }
        }
    }

    selectedAlbum?.let { album ->
        AppModalBottomSheet(title = album.title, onDismissRequest = { selectedAlbum = null }) {
            TextButton(
                onClick = {
                    renameText = album.title
                    renameAlbum = album
                    selectedAlbum = null
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Rename album") }
            TextButton(
                onClick = {
                    viewModel.delete(album.title)
                    selectedAlbum = null
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Delete album", color = MaterialTheme.colorScheme.error) }
        }
    }

    renameAlbum?.let { album ->
        AlertDialog(
            onDismissRequest = { renameAlbum = null },
            title = { Text("Rename album") },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    singleLine = true,
                    label = { Text("Album name") },
                )
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.rename(album.title, renameText)
                    renameAlbum = null
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { renameAlbum = null }) { Text("Cancel") } },
        )
    }
    if (showSortSheet) {
        AppModalBottomSheet(title = "Sort albums", onDismissRequest = { showSortSheet = false }) {
            SortOptionsSheetContent(initialSort = albumSort, onSelected = {
                albumSort = it
                viewModel.saveSort(it)
            })
            TextButton(onClick = { showSortSheet = false }, modifier = Modifier.fillMaxWidth()) { Text("Done") }
        }
    }
}
