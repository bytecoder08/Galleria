package com.bytecoder.galleria.feature.albums

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.bytecoder.galleria.core.ui.components.AppActionRow
import com.bytecoder.galleria.core.ui.components.AppTopBar
import com.bytecoder.galleria.core.di.AppContainer

@Composable
fun AddToAlbumScreen(appContainer: AppContainer, mediaIds: Set<Long>, onBack: () -> Unit) {
    val viewModel: AddToAlbumViewModel = viewModel(factory = AddToAlbumViewModelFactory(appContainer.getAlbumsUseCase, appContainer.addMediaToAlbumUseCase))
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        AppTopBar(title = "Add to album", onBack = onBack)
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
            Text("Choose an album for this memory", modifier = Modifier.padding(vertical = 12.dp))
            state.albums.forEach { album ->
                AppActionRow(album.title, subtitle = album.subtitle, onClick = { viewModel.add(mediaIds, album.title) })
            }
            state.addedAlbum?.let { Text("Added to $it", color = androidx.compose.material3.MaterialTheme.colorScheme.primary) }
            state.errorMessage?.let { Text(it, color = androidx.compose.material3.MaterialTheme.colorScheme.error) }
            Button(onClick = onBack, modifier = Modifier.padding(top = 16.dp)) { Text("Done") }
        }
    }
}
