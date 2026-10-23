package com.bytecoder.galleria.feature.viewer

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.bytecoder.galleria.core.ui.components.AppTopBar
import com.bytecoder.galleria.core.di.AppContainer
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import androidx.compose.ui.layout.ContentScale
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope

@Composable
fun WallpaperScreen(appContainer: AppContainer, mediaId: Long, onBack: () -> Unit) {
    val viewModel: MediaMetadataViewModel = viewModel(key = "wallpaper-$mediaId", factory = MediaMetadataViewModelFactory(mediaId, appContainer.getMediaItemUseCase, appContainer.getMediaMetadataUseCase))
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val uri = state.item?.uri
    val scope = rememberCoroutineScope()
    var result by remember { mutableStateOf<String?>(null) }
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        AppTopBar(title = "Set as wallpaper", onBack = onBack)
        Column(Modifier.fillMaxWidth().weight(1f).padding(horizontal = 20.dp), verticalArrangement = Arrangement.Center) {
            if (uri != null) AsyncImage(model = uri, contentDescription = "Wallpaper preview", contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize())
            else Text(if (state.isLoading) "Loading preview…" else "Media unavailable")
            result?.let { Text(it) }
        }
        Button(onClick = {
            val mediaUri = uri ?: return@Button
            scope.launch {
                result = if (appContainer.setWallpaperUseCase(mediaUri.toString())) "Wallpaper updated" else "Unable to set wallpaper"
            }
        }, enabled = uri != null, modifier = Modifier.padding(horizontal = 20.dp)) { Text("Set wallpaper") }
    }
}
