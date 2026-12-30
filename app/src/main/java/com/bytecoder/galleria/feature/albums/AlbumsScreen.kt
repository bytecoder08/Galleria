package com.bytecoder.galleria.feature.albums


import com.bytecoder.galleria.core.ui.util.AppToast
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
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch

@Composable
@androidx.compose.material3.ExperimentalMaterial3Api
fun AlbumsScreen(
    appContainer: AppContainer,
    profile: LocalProfile,
    onCreateAlbum: () -> Unit,
    onOpenAlbum: (String) -> Unit,
    onOpenSmartAlbum: (String) -> Unit = onOpenAlbum,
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
    var deleteConfirmAlbum by remember { mutableStateOf<MediaCollection?>(null) }
    var renameText by remember { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf("Device Albums") }
    var albumSort by rememberSaveable { mutableStateOf(viewModel.initialSort()) }
    var showSortSheet by rememberSaveable { mutableStateOf(false) }

    val gridState = rememberLazyGridState()
    LaunchedEffect(albumSort, category) {
        gridState.scrollToItem(0)
    }

    val categories = remember { listOf("My Albums", "Device Albums", "Smart Albums") }
    val smartAlbums by appContainer.smartAlbumRepository.observeSmartAlbums()
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val isSmartScanning by appContainer.smartAlbumRepository.isScanning.collectAsStateWithLifecycle()
    var autoSmartScanAttempted by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(category, smartAlbums.size) {
        if (category == "Smart Albums" && smartAlbums.isEmpty() && !autoSmartScanAttempted && !isSmartScanning) {
            autoSmartScanAttempted = true
            appContainer.smartAlbumRepository.scanNewAndChangedMedia(
                maxItemsPerRun = 200,
                retryUnrecognized = true,
            )
        }
    }
    val smartPlaceholderAlbums = remember {
        listOf(
            MediaCollection("ai:people", "People", "Tap to scan with AI", 0, null),
            MediaCollection("ai:pets", "Pets", "Tap to scan with AI", 0, null),
            MediaCollection("ai:nature", "Nature", "Tap to scan with AI", 0, null),
            MediaCollection("ai:food", "Food", "Tap to scan with AI", 0, null),
            MediaCollection("ai:documents", "Documents", "Tap to scan with AI", 0, null),
            MediaCollection("ai:screenshots", "Screenshots", "Tap to scan with AI", 0, null),
        )
    }
    val visibleAlbums = remember(state.albums, smartAlbums, category, albumSort, smartPlaceholderAlbums) {
        when (category) {
            "My Albums" -> state.albums.filter { it.id.startsWith("custom:") }
            "Smart Albums" -> if (smartAlbums.isNotEmpty()) smartAlbums else smartPlaceholderAlbums
            else -> state.albums.filter { !it.id.startsWith("custom:") && !it.id.startsWith("ai:") && it.itemCount > 0 }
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
                showCreate = category == "My Albums",
                showScan = category == "Smart Albums",
                isScanning = isSmartScanning,
                onScan = {
                    scope.launch {
                        val res = appContainer.smartAlbumRepository.scanNewAndChangedMedia(
                            maxItemsPerRun = 200,
                            retryUnrecognized = true,
                        )
                        val msg = buildString {
                            append("Categorized ${res.categorized} of ${res.analyzed} analyzed")
                            if (res.failed > 0) append(" (${res.failed} unreadable)")
                        }
                        AppToast.show(context, msg, android.widget.Toast.LENGTH_SHORT)
                    }
                },
            )
            if (category == "Smart Albums" && isSmartScanning) {
                androidx.compose.material3.LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
                )
            }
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
                                        subtitle = if (album.id.startsWith("ai:") && album.itemCount == 0) "Scan with AI" else "${album.itemCount} files",
                                        model = album.thumbnailUri,
                                        isVideo = album.thumbnailIsVideo,
                                        modifier = Modifier.fillMaxWidth(),
                                        onClick = {
                                            if (album.id.startsWith("ai:")) {
                                                onOpenSmartAlbum(album.title)
                                            } else {
                                                onOpenAlbum(album.title)
                                            }
                                        },
                                    )
                                    if (!album.id.startsWith("ai:")) {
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
                        deleteConfirmAlbum = album
                        selectedAlbum = null
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Delete album", color = MaterialTheme.colorScheme.error) }
            }
        }
    }

    deleteConfirmAlbum?.let { album ->
        AlertDialog(
            onDismissRequest = { deleteConfirmAlbum = null },
            title = { Text("Delete \"${album.title}\"?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        "Choose whether to remove only the album or also move its exclusive media files to Galleria's Recycle Bin. Files shared with other albums are kept.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                viewModel.delete(album.title)
                                deleteConfirmAlbum = null
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text("Delete album only") }
                        androidx.compose.material3.OutlinedButton(
                            onClick = {
                                val title = album.title
                                deleteConfirmAlbum = null
                                scope.launch {
                                    val targetItems = appContainer.getAlbumMediaUseCase(title).firstOrNull().orEmpty()
                                    val otherCustomAlbums = state.albums
                                        .filter { it.id.startsWith("custom:") && !it.title.equals(title, ignoreCase = true) }
                                    val sharedIds = mutableSetOf<Long>()
                                    for (other in otherCustomAlbums) {
                                        appContainer.getAlbumMediaUseCase(other.title).firstOrNull().orEmpty()
                                            .forEach { sharedIds.add(it.id) }
                                    }
                                    val exclusive = targetItems.filter { it.id !in sharedIds }
                                    exclusive.forEach { item ->
                                        appContainer.setMediaStateUseCase(
                                            item.id,
                                            com.bytecoder.galleria.domain.model.MediaState.RECYCLE_BIN,
                                            true,
                                        )
                                    }
                                    viewModel.delete(title)
                                    AppToast.show(
                                        context,
                                        "Deleted album. Moved ${exclusive.size} file(s) to Recycle Bin.",
                                        android.widget.Toast.LENGTH_SHORT,
                                    )
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                "Delete album & move files to Bin",
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { deleteConfirmAlbum = null }) { Text("Cancel") }
            },
        )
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
