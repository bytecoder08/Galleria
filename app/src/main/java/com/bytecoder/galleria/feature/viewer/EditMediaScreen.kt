package com.bytecoder.galleria.feature.viewer

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.RotateLeft
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.filled.Flip
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.bytecoder.galleria.core.di.AppContainer

@Composable
fun EditMediaScreen(appContainer: AppContainer, mediaId: Long, onBack: () -> Unit) {
    val viewModel: EditMediaViewModel = viewModel(
        key = "edit-$mediaId",
        factory = EditMediaViewModelFactory(mediaId, appContainer.getMediaItemUseCase, appContainer.exportEditedImageUseCase),
    )
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val isVideo = state.item?.mimeType?.startsWith("video/") == true

    val previewColorFilter = remember(state.brightness, state.contrast) {
        val brightnessOffset = (state.brightness - 0.5f) * 2f * 255f
        val contrastFactor = 0.5f + state.contrast
        val translate = (-128f * contrastFactor) + 128f + brightnessOffset
        ColorFilter.colorMatrix(
            ColorMatrix(
                floatArrayOf(
                    contrastFactor, 0f, 0f, 0f, translate,
                    0f, contrastFactor, 0f, 0f, translate,
                    0f, 0f, contrastFactor, 0f, translate,
                    0f, 0f, 0f, 1f, 0f,
                ),
            ),
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(top = 4.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (isVideo) {
            Text(
                text = "Video editing isn't supported yet. Open this video with another app to edit it.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 12.dp),
            )
            Button(onClick = onBack, modifier = Modifier.fillMaxWidth()) {
                Text("Close")
            }
            return@Column
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 180.dp, max = 320.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            state.item?.let { item ->
                AsyncImage(
                    model = item.uri,
                    contentDescription = item.displayName,
                    contentScale = ContentScale.Fit,
                    colorFilter = previewColorFilter,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 180.dp, max = 300.dp)
                        .graphicsLayer {
                            rotationZ = state.rotationDegrees.toFloat()
                            scaleX = if (state.flipHorizontal) -1f else 1f
                        },
                )
            } ?: Text(if (state.isLoading) "Loading photo…" else "Photo unavailable")
            if (state.saved) {
                Text(
                    "Edited copy saved to Pictures/Galleria",
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
            state.errorMessage?.let {
                Text(
                    it,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = { viewModel.onEvent(EditMediaEvent.RotateLeft) }) {
                Icon(Icons.AutoMirrored.Filled.RotateLeft, contentDescription = "Rotate left 90°")
            }
            IconButton(onClick = { viewModel.onEvent(EditMediaEvent.RotateRight) }) {
                Icon(Icons.AutoMirrored.Filled.RotateRight, contentDescription = "Rotate right 90°")
            }
            IconButton(onClick = { viewModel.onEvent(EditMediaEvent.ToggleFlipHorizontal) }) {
                Icon(Icons.Default.Flip, contentDescription = "Flip horizontal")
            }
            TextButton(onClick = { viewModel.onEvent(EditMediaEvent.Reset) }) {
                Text("Reset")
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Brightness", style = MaterialTheme.typography.labelMedium)
            Slider(value = state.brightness, onValueChange = { viewModel.onEvent(EditMediaEvent.BrightnessChanged(it)) })

            Text("Contrast", style = MaterialTheme.typography.labelMedium)
            Slider(value = state.contrast, onValueChange = { viewModel.onEvent(EditMediaEvent.ContrastChanged(it)) })
        }

        Button(
            onClick = { viewModel.onEvent(EditMediaEvent.Save) },
            enabled = state.item != null && !state.isSaving,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(if (state.isSaving) "Saving…" else "Save edited copy")
        }
    }
}
