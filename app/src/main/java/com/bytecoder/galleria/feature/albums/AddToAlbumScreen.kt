package com.bytecoder.galleria.feature.albums

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bytecoder.galleria.core.di.AppContainer
import com.bytecoder.galleria.core.ui.components.AppActionRow
import kotlinx.coroutines.launch

@Composable
fun AddToAlbumScreen(appContainer: AppContainer, mediaIds: Set<Long>, onBack: () -> Unit) {
    val viewModel: AddToAlbumViewModel = viewModel(factory = AddToAlbumViewModelFactory(appContainer.getAlbumsUseCase, appContainer.addMediaToAlbumUseCase))
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val customAlbums = remember(state.albums) { state.albums.filter { it.id.startsWith("custom:") } }
    val scope = rememberCoroutineScope()
    var showCreateField by remember { mutableStateOf(false) }
    var newAlbumName by remember { mutableStateOf("") }
    var isCreating by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(top = 6.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (customAlbums.isEmpty() && !showCreateField) {
            Text(
                text = "No custom albums yet. Create one below to organize this item.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 4.dp),
            )
        } else {
            customAlbums.forEach { album ->
                AppActionRow(album.title, subtitle = "${album.itemCount} items", onClick = { viewModel.add(mediaIds, album.title) })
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
                enabled = newAlbumName.isNotBlank() && !isCreating,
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

        state.addedAlbum?.let { Text("Added to $it", color = MaterialTheme.colorScheme.primary) }
        state.errorMessage?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        Button(onClick = onBack, modifier = Modifier.fillMaxWidth().padding(top = 2.dp)) { Text("Done") }
    }
}
