package com.bytecoder.galleria.feature.albums

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.bytecoder.galleria.core.ui.components.AppEmptyState
import com.bytecoder.galleria.core.ui.components.AppGalleryTopBar
import com.bytecoder.galleria.core.ui.components.AppLoadingState
import com.bytecoder.galleria.core.ui.components.AppModalBottomSheet
import com.bytecoder.galleria.core.ui.components.AppSortOptionsSheet
import com.bytecoder.galleria.domain.model.LocalProfile
import com.bytecoder.galleria.domain.model.MediaCollection
import com.bytecoder.galleria.feature.albums.component.AlbumCategorySwitcher
import com.bytecoder.galleria.feature.albums.component.AlbumFolderControls
import com.bytecoder.galleria.feature.albums.component.AppAlbumCard

@Composable
@androidx.compose.material3.ExperimentalMaterial3Api
fun AlbumsScreen(
    appContainer: AppContainer,
    profile: LocalProfile,
    onCreateAlbum: () -> Unit,
    onOpenAlbum: (String) -> Unit,
    onProfileItemSelected: (String) -> Unit,
    onSearch: () -> Unit = {},
) {
    val viewModel: AlbumsViewModel = viewModel(
        factory = AlbumsViewModelFactory(
            appContainer.getAlbumsUseCase,
            appContainer.deleteAlbumUseCase,
            appContainer.renameAlbumUseCase,
            appContainer.listDisplayPreferencesRepository,
        ),
    )
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var selectedAlbum by remember { mutableStateOf<MediaCollection?>(null) }
    var renameAlbum by remember { mutableStateOf<MediaCollection?>(null) }
    var renameText by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Device Albums") }
    var albumSort by rememberSaveable { mutableStateOf(viewModel.initialSort()) }
    var showSortSheet by rememberSaveable { mutableStateOf(false) }

    val gridState = rememberLazyGridState()
    LaunchedEffect(albumSort, category) {
        gridState.scrollToItem(0)
    }

    val categories = remember { listOf("My Albums", "Device Albums", "Smart Albums") }
    val smartPlaceholderAlbums = remember {
        listOf(
            MediaCollection("ai:memories", "Memories", "Revisit special moments", 0, null),
            MediaCollection("ai:people", "People", "Browse memories by person", 0, null),
            MediaCollection("ai:places", "Places", "Browse memories by location", 0, null),
        )
    }
    val visibleAlbums = remember(state.albums, category, albumSort, smartPlaceholderAlbums) {
        when (category) {
            "My Albums" -> state.albums.filter { it.id.startsWith("custom:") }
            "Smart Albums" -> {
                val loadedSmart = state.albums.filter { it.id.startsWith("ai:") }
                if (loadedSmart.isNotEmpty()) loadedSmart else smartPlaceholderAlbums
            }
            else -> state.albums.filter { !it.id.startsWith("custom:") && !it.id.startsWith("ai:") }
        }.let { albums ->
            when (albumSort) {
                "Name (Z → A)" -> albums.sortedByDescending { it.title.lowercase() }
                "Largest size" -> albums.sortedByDescending { it.itemCount }
                "Smallest size" -> albums.sortedBy { it.itemCount }
                else -> albums.sortedBy { it.title.lowercase() }
            }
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
            AlbumFolderControls(
                onCreateAlbum = onCreateAlbum,
                onSort = { showSortSheet = true },
            )
            Box(Modifier.fillMaxSize()) {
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
                    )
                    else -> AnimatedContent(
                        targetState = category,
                        transitionSpec = {
                            val initialIndex = categories.indexOf(initialState)
                            val targetIndex = categories.indexOf(targetState)
                            val isMovingRightToLeft = targetIndex > initialIndex
                            val slideSpec = tween<androidx.compose.ui.unit.IntOffset>(300, easing = androidx.compose.animation.core.FastOutSlowInEasing)
                            val fadeSpec = tween<Float>(300, easing = androidx.compose.animation.core.FastOutSlowInEasing)
                            if (isMovingRightToLeft) {
                                (slideInHorizontally(slideSpec) { it / 4 } + fadeIn(fadeSpec)) togetherWith
                                    (slideOutHorizontally(slideSpec) { -it / 4 } + fadeOut(fadeSpec))
                            } else {
                                (slideInHorizontally(slideSpec) { -it / 4 } + fadeIn(fadeSpec)) togetherWith
                                    (slideOutHorizontally(slideSpec) { it / 4 } + fadeOut(fadeSpec))
                            }
                        },
                        label = "albumCategorySwipeAnimation",
                    ) { currentCategory ->
                        LazyVerticalGrid(
                            state = gridState,
                            columns = GridCells.Fixed(2),
                            contentPadding = PaddingValues(top = 12.dp, bottom = 72.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            items(visibleAlbums, key = { it.id }, contentType = { "album" }) { album ->
                                Box(Modifier.fillMaxWidth()) {
                                    AppAlbumCard(
                                        title = album.title,
                                        subtitle = "${album.itemCount} files",
                                        model = album.thumbnailUri,
                                        modifier = Modifier.fillMaxWidth(),
                                        onClick = { onOpenAlbum(album.title) },
                                    )
                                    IconButton(
                                        onClick = { selectedAlbum = album },
                                        modifier = Modifier.align(Alignment.TopEnd),
                                    ) {
                                        Icon(Icons.Default.MoreVert, contentDescription = "Manage ${album.title}")
                                    }
                                }
                            }
                        }
                    }
                }

                // Google Photos Floating Pill Switcher at Bottom
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 12.dp),
                ) {
                    AlbumCategorySwitcher(selected = category, onSelected = { category = it })
                }
            }
        }
    }

    selectedAlbum?.let { album ->
        AppModalBottomSheet(title = album.title, onDismissRequest = { selectedAlbum = null }) {
            TextButton(
                onClick = {
                    val albumName = album.title
                    selectedAlbum = null
                    com.bytecoder.galleria.feature.cloudbackup.queueAlbumBackupWithFeedback(
                        context = context,
                        scope = scope,
                        appContainer = appContainer,
                        albumName = albumName,
                    )
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Back up album") }
            if (album.id.startsWith("custom:")) {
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
        AppModalBottomSheet(
            title = "Sort",
            onDismissRequest = { showSortSheet = false },
        ) {
            AppSortOptionsSheet(
                initialSort = albumSort,
                options = listOf("Name (A → Z)", "Name (Z → A)", "Largest size", "Smallest size"),
                onSelected = { selected ->
                    albumSort = selected
                    viewModel.saveSort(selected)
                    showSortSheet = false
                },
            )
        }
    }
}
