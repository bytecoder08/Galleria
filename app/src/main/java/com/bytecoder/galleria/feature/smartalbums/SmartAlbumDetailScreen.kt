package com.bytecoder.galleria.feature.smartalbums

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import com.bytecoder.galleria.core.di.AppContainer
import com.bytecoder.galleria.core.ui.components.AppEmptyState
import com.bytecoder.galleria.core.ui.components.AppMediaTile
import com.bytecoder.galleria.core.ui.components.AppSelectionToolbar
import com.bytecoder.galleria.core.ui.components.AppTopBar
import com.bytecoder.galleria.domain.model.MediaItem
import com.bytecoder.galleria.domain.model.SmartAlbumCategory
import com.bytecoder.galleria.feature.viewer.shareMultipleMediaWithSystemSheet
import kotlinx.coroutines.launch

@Composable
fun SmartAlbumDetailScreen(
    appContainer: AppContainer,
    categoryName: String,
    onBack: () -> Unit,
    onOpenViewer: (MediaItem) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val category = SmartAlbumCategory.fromDisplayName(categoryName) ?: SmartAlbumCategory.OTHER
    val items by appContainer.smartAlbumRepository.observeMediaInCategory(category)
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val isScanning by appContainer.smartAlbumRepository.isScanning.collectAsStateWithLifecycle()

    var selectedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var toolbarMoreExpanded by remember { mutableStateOf(false) }
    val selectionMode = selectedIds.isNotEmpty()
    val selectedMedia = remember(items, selectedIds) { items.filter { it.id in selectedIds } }

    BackHandler(enabled = selectionMode) { selectedIds = emptySet() }

    Column(Modifier.fillMaxSize()) {
        if (selectionMode) {
            AppSelectionToolbar(
                selectedCount = selectedIds.size,
                moreExpanded = toolbarMoreExpanded,
                onMoreExpandedChange = { toolbarMoreExpanded = it },
                onCancel = { selectedIds = emptySet() },
                onSelectAll = { selectedIds = items.map { it.id }.toSet() },
                onClearSelection = { selectedIds = emptySet() },
                onBackUp = {
                    val toBackup = selectedMedia
                    selectedIds = emptySet()
                    com.bytecoder.galleria.feature.cloudbackup.queueMediaBackupWithFeedback(
                        context = context,
                        scope = scope,
                        appContainer = appContainer,
                        items = toBackup,
                        fallbackAlbumName = category.displayName,
                    )
                },
            )
        } else {
            AppTopBar(
                title = category.displayName,
                onBack = onBack,
            )
        }

        if (isScanning) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }

        if (items.isEmpty()) {
            AppEmptyState(
                title = "No ${category.displayName.lowercase()} yet",
                message = "Use the Scan button in the Smart Albums tab to categorize your photos and videos.",
            )
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .then(if (selectionMode) Modifier else Modifier.navigationBarsPadding()),
                contentPadding = PaddingValues(12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(items, key = { it.id }) { item ->
                    val isSelected = item.id in selectedIds
                    AppMediaTile(
                        model = item.uri,
                        isVideo = item.mimeType?.startsWith("video/") == true,
                        contentDescription = item.displayName,
                        selected = isSelected,
                        modifier = Modifier.fillMaxWidth().aspectRatio(1f),
                        onClick = {
                            if (selectionMode) {
                                selectedIds = if (isSelected) selectedIds - item.id else selectedIds + item.id
                            } else {
                                appContainer.viewerSession.open(items)
                                onOpenViewer(item)
                            }
                        },
                        onLongClick = {
                            selectedIds = if (isSelected) selectedIds - item.id else selectedIds + item.id
                        },
                    )
                }
            }
        }

        if (selectionMode) {
            Surface(
                modifier = Modifier.fillMaxWidth().navigationBarsPadding(),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                tonalElevation = 4.dp,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Button(
                        onClick = {
                            val ids = selectedIds
                            selectedIds = emptySet()
                            scope.launch {
                                ids.forEach { id ->
                                    appContainer.smartAlbumRepository.removeFromCategory(id, category)
                                }
                                Toast.makeText(
                                    context,
                                    "Removed ${ids.size} item(s) from ${category.displayName} (originals kept)",
                                    Toast.LENGTH_SHORT,
                                ).show()
                            }
                        },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Remove from ${category.displayName} (${selectedIds.size})")
                    }
                    TextButton(onClick = { shareMultipleMediaWithSystemSheet(context, selectedMedia) }) {
                        Text("Share")
                    }
                }
            }
        }
    }
}
