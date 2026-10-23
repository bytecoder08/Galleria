package com.bytecoder.galleria.feature.folders

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bytecoder.galleria.core.di.AppContainer
import com.bytecoder.galleria.core.ui.components.AppEmptyState
import com.bytecoder.galleria.core.ui.components.AppErrorState
import com.bytecoder.galleria.core.ui.components.AppGalleryTopBar
import com.bytecoder.galleria.core.ui.components.AppLoadingState
import com.bytecoder.galleria.core.ui.components.AppModalBottomSheet
import com.bytecoder.galleria.domain.model.MediaCollection
import com.bytecoder.galleria.domain.model.LocalProfile
import com.bytecoder.galleria.core.ui.components.SortOptionsSheetContent
import com.bytecoder.galleria.feature.folders.component.FolderRow
import androidx.compose.material3.TextButton
import com.bytecoder.galleria.core.ui.components.AppActionRow

@Composable
@androidx.compose.material3.ExperimentalMaterial3Api
fun FoldersScreen(
    appContainer: AppContainer,
    profile: LocalProfile,
    onOpenInformation: (String) -> Unit,
    onOpenFolder: (String) -> Unit,
    onProfileItemSelected: (String) -> Unit,
    onSearch: () -> Unit = {},
) {
    val viewModel: FoldersViewModel = viewModel(factory = FoldersViewModelFactory(appContainer.getFoldersUseCase, appContainer.listDisplayPreferencesRepository))
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var selectedFolder by remember { mutableStateOf<MediaCollection?>(null) }
    var folderSort by remember { mutableStateOf(viewModel.initialSort()) }
    var showSortSheet by remember { mutableStateOf(false) }
    val visibleFolders = when (folderSort) {
        "Largest size" -> state.folders.sortedByDescending { it.itemCount }
        "Smallest size" -> state.folders.sortedBy { it.itemCount }
        "Name (Z → A)" -> state.folders.sortedByDescending { it.title.lowercase() }
        else -> state.folders.sortedBy { it.title.lowercase() }
    }

    Column(Modifier.fillMaxSize()) {
        AppGalleryTopBar(
            title = "Folders",
            onSearch = onSearch,
            onProfileItemSelected = onProfileItemSelected,
            profile = profile,
        )
        Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
            Text(
                text = "Folders",
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.padding(top = 14.dp, bottom = 4.dp),
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                IconButton(onClick = { showSortSheet = true }) { Icon(Icons.Default.Tune, contentDescription = "Sort folders") }
            }
            when {
                state.isLoading -> AppLoadingState(message = "Finding device folders…")
                state.errorMessage != null -> AppErrorState(
                    title = "Folders unavailable",
                    message = state.errorMessage ?: "Try again later",
                    onRetry = viewModel::reload,
                )
                state.folders.isEmpty() -> AppEmptyState("No folders found", "Folders containing photos or videos will appear here")
                else -> LazyColumn(
                    contentPadding = PaddingValues(top = 12.dp, bottom = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(visibleFolders, key = { it.id }) { folder ->
                        FolderRow(
                            folder = folder,
                            onClick = { onOpenFolder(folder.path) },
                            onMoreClick = { selectedFolder = folder },
                        )
                    }
                }
            }
        }
    }

    selectedFolder?.let { folder ->
        AppModalBottomSheet(
            title = folder.title,
            onDismissRequest = { selectedFolder = null },
        ) {
            AppActionRow(
                title = "Open folder",
                subtitle = "View photos and videos",
                leadingContent = { Icon(Icons.Default.Folder, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                onClick = {
                    selectedFolder = null
                    onOpenFolder(folder.title)
                },
            )
            AppActionRow(
                title = "Folder information",
                subtitle = "Location, size and last updated",
                leadingContent = { Icon(Icons.Default.Tune, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                onClick = {
                    selectedFolder = null
                    onOpenInformation(folder.path)
                },
            )
        }
    }
    if (showSortSheet) {
        AppModalBottomSheet(title = "Sort folders", onDismissRequest = { showSortSheet = false }) {
            SortOptionsSheetContent(
                initialSort = folderSort,
                options = listOf("Largest size", "Smallest size", "Name (A → Z)", "Name (Z → A)"),
                onSelected = {
                folderSort = it
                viewModel.saveSort(it)
                },
            )
            TextButton(onClick = { showSortSheet = false }, modifier = Modifier.fillMaxWidth()) { Text("Done") }
        }
    }
}
