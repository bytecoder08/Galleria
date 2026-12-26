package com.bytecoder.galleria.feature.viewer

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.bytecoder.galleria.core.di.AppContainer

@Composable
fun WallpaperScreen(appContainer: AppContainer, mediaId: Long, onBack: () -> Unit) {
    val viewModel: MediaMetadataViewModel = viewModel(
        key = "wallpaper-$mediaId",
        factory = MediaMetadataViewModelFactory(
            mediaId = mediaId,
            getMediaItem = appContainer.getMediaItemUseCase,
            getMediaMetadata = appContainer.getMediaMetadataUseCase,
            setWallpaperUseCase = appContainer.setWallpaperUseCase,
        ),
    )
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val item = state.item
    val isVideo = item?.mimeType?.startsWith("video/") == true
    val uri = item?.uri
    var result by remember { mutableStateOf<String?>(null) }
    var isApplying by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(top = 6.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (isVideo) {
            Text(
                text = "Wallpapers can only be set from photos.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 12.dp),
            )
            Button(onClick = onBack, modifier = Modifier.fillMaxWidth()) {
                Text("Close")
            }
            return@Column
        }

        if (uri != null) {
            AsyncImage(
                model = uri,
                contentDescription = "Wallpaper preview",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 180.dp, max = 360.dp),
            )
        } else {
            Text(if (state.isLoading) "Loading preview…" else "Media unavailable")
        }

        result?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.bodySmall,
                color = if (it == "Wallpaper updated") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
            )
        }

        Button(
            onClick = {
                val mediaUri = uri ?: return@Button
                isApplying = true
                result = null
                viewModel.setWallpaper(mediaUri.toString()) { success ->
                    isApplying = false
                    result = if (success) "Wallpaper updated" else "Unable to set wallpaper"
                }
            },
            enabled = uri != null && !isApplying,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(if (isApplying) "Applying…" else "Set wallpaper")
        }
    }
}
