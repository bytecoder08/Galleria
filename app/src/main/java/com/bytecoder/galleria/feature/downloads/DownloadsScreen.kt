package com.bytecoder.galleria.feature.downloads

import androidx.compose.runtime.Composable
import com.bytecoder.galleria.core.di.AppContainer
import com.bytecoder.galleria.feature.devicecollection.component.DeviceCollectionScreen
import com.bytecoder.galleria.domain.model.MediaItem

@Composable
fun DownloadsScreen(appContainer: AppContainer, onBack: () -> Unit, onOpenViewer: (MediaItem) -> Unit = {}) =
    DeviceCollectionScreen(appContainer, "Downloads", onBack, onOpenViewer)
