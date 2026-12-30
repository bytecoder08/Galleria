package com.bytecoder.galleria.feature.albums

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.PhotoAlbum
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bytecoder.galleria.core.di.AppContainer
import com.bytecoder.galleria.core.ui.components.rememberMediaFolderMover
import com.bytecoder.galleria.core.ui.util.AppToast
import com.bytecoder.galleria.domain.model.MediaCollection
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch

@Composable
fun AddToAlbumScreen(appContainer: AppContainer, mediaIds: Set<Long>, onBack: () -> Unit) {
    val viewModel: AddToAlbumViewModel = viewModel(
        factory = AddToAlbumViewModelFactory(
            appContainer.getAlbumsUseCase,
            appContainer.addMediaToAlbumUseCase,
        ),
    )
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val customAlbums = remember(state.albums) {
        state.albums
            .filter { it.id.startsWith("custom:") }
            .distinctBy { it.title.trim().lowercase() }
    }
    val deviceAlbums = remember(state.albums) {
        state.albums
            .filter { !it.id.startsWith("custom:") && !it.id.startsWith("ai:") && it.path.isNotBlank() }
            .distinctBy { it.path.trim('/').lowercase() }
    }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showCreateField by remember { mutableStateOf(false) }
    var newAlbumName by remember { mutableStateOf("") }
    var isCreating by remember { mutableStateOf(false) }
    var isMoving by remember { mutableStateOf(false) }
    var moveStatusMessage by remember { mutableStateOf<String?>(null) }
    var moveErrorMessage by remember { mutableStateOf<String?>(null) }

    val mediaFolderMover = rememberMediaFolderMover(
        appContainer = appContainer,
        onStatusChanged = { moving, status, error ->
            isMoving = moving
            moveStatusMessage = status
            moveErrorMessage = error
        },
    )

    fun requestDeviceAlbumMove(destination: MediaCollection) {
        if (isMoving || mediaIds.isEmpty()) return
        moveStatusMessage = null
        moveErrorMessage = null
        scope.launch {
            val resolvedItems = mediaIds.mapNotNull { id ->
                appContainer.getMediaItemUseCase(id).firstOrNull()
            }
            if (resolvedItems.isEmpty()) {
                moveErrorMessage = "Selected media could not be resolved"
                AppToast.show(context, "Selected media could not be resolved", Toast.LENGTH_SHORT)
                return@launch
            }
            mediaFolderMover.moveToDestination(resolvedItems, destination)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(top = 6.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Section 1: My Albums (virtual collections — keeps original file location)
        Text(
            text = "My Albums",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(
            text = "Virtual collections — keeps original files in place",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        if (customAlbums.isEmpty() && !showCreateField) {
            Text(
                text = "No custom albums yet. Create one below to organize this item.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 4.dp),
            )
        } else {
            customAlbums.chunked(2).forEach { rowAlbums ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    rowAlbums.forEach { album ->
                        AlbumSheetTile(
                            title = album.title,
                            subtitle = null,
                            icon = Icons.Default.PhotoAlbum,
                            iconTint = MaterialTheme.colorScheme.primary,
                            onClick = {
                                if (!isMoving) {
                                    moveStatusMessage = null
                                    moveErrorMessage = null
                                    viewModel.add(mediaIds, album.title)
                                }
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    if (rowAlbums.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        if (showCreateField) {
            OutlinedTextField(
                value = newAlbumName,
                onValueChange = { newAlbumName = it },
                label = { Text("New album name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Button(
                enabled = newAlbumName.isNotBlank() && !isCreating && !isMoving,
                onClick = {
                    val trimmed = newAlbumName.trim()
                    isCreating = true
                    scope.launch {
                        appContainer.createAlbumUseCase(trimmed)
                        viewModel.add(mediaIds, trimmed)
                        newAlbumName = ""
                        showCreateField = false
                        isCreating = false
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(if (isCreating) "Creating…" else "Create & add")
            }
        } else {
            OutlinedButton(
                onClick = { showCreateField = true },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("+ Create new album")
            }
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

        // Section 2: Device Albums (physical folders — moves actual files)
        Text(
            text = "Device Albums",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(
            text = "Physical folders — moves files to the selected folder",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        if (state.isLoading) {
            Text(
                text = "Loading device albums…",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 4.dp),
            )
        } else if (state.errorMessage != null && deviceAlbums.isEmpty()) {
            Text(
                text = "Unable to load device folders: ${state.errorMessage}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(vertical = 4.dp),
            )
        } else if (deviceAlbums.isEmpty()) {
            Text(
                text = "No device folders available.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 4.dp),
            )
        } else {
            deviceAlbums.chunked(2).forEach { rowAlbums ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    rowAlbums.forEach { album ->
                        AlbumSheetTile(
                            title = album.title,
                            subtitle = compactFolderPath(album.path),
                            icon = Icons.Default.Folder,
                            iconTint = MaterialTheme.colorScheme.secondary,
                            onClick = { requestDeviceAlbumMove(album) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    if (rowAlbums.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        state.addedAlbum?.let { Text("Added to $it", color = MaterialTheme.colorScheme.primary) }
        moveStatusMessage?.let { Text(it, color = MaterialTheme.colorScheme.primary) }
        state.errorMessage?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        moveErrorMessage?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        if (isMoving) {
            Text(
                text = "Moving media…",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Button(onClick = onBack, modifier = Modifier.fillMaxWidth().padding(top = 2.dp)) { Text("Done") }
    }
}

@Composable
private fun AlbumSheetTile(
    title: String,
    subtitle: String?,
    icon: ImageVector,
    iconTint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(20.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

private fun compactFolderPath(path: String): String {
    val parts = path.replace('\\', '/').trim('/').split('/').filter { it.isNotBlank() }
    return when {
        parts.size <= 2 -> parts.joinToString("/")
        else -> "${parts.first()}/../${parts.last()}"
    }
}
