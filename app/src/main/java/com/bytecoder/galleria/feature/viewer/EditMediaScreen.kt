package com.bytecoder.galleria.feature.viewer

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.bytecoder.galleria.core.di.AppContainer
import com.bytecoder.galleria.core.ui.components.AppTopBar

@Composable
fun EditMediaScreen(appContainer: AppContainer, mediaId: Long, onBack: () -> Unit) {
    val viewModel: EditMediaViewModel = viewModel(
        key = "edit-$mediaId",
        factory = EditMediaViewModelFactory(mediaId, appContainer.getMediaItemUseCase, appContainer.exportEditedImageUseCase),
    )
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        AppTopBar(
            title = "Edit photo",
            onBack = onBack,
            actions = { TextButton(onClick = { viewModel.onEvent(EditMediaEvent.Reset) }) { Text("Reset") } },
        )
        Column(Modifier.fillMaxWidth().weight(1f).padding(horizontal = 20.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally) {
            state.item?.let { item ->
                AsyncImage(model = item.uri, contentDescription = item.displayName, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize())
            } ?: Text(if (state.isLoading) "Loading photo…" else "Photo unavailable")
            if (state.saved) Text("Edited copy saved to Galleria", color = androidx.compose.material3.MaterialTheme.colorScheme.primary)
            state.errorMessage?.let { Text(it, color = androidx.compose.material3.MaterialTheme.colorScheme.error) }
        }
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
            Text("Brightness")
            Slider(value = state.brightness, onValueChange = { viewModel.onEvent(EditMediaEvent.BrightnessChanged(it)) })
            Text("Contrast")
            Slider(value = state.contrast, onValueChange = { viewModel.onEvent(EditMediaEvent.ContrastChanged(it)) })
            Button(onClick = { viewModel.onEvent(EditMediaEvent.Save) }, enabled = state.item != null && !state.isSaving) {
                Text(if (state.isSaving) "Saving…" else "Save edited copy")
            }
        }
    }
}
