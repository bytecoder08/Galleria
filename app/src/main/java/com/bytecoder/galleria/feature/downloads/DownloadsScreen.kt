package com.bytecoder.galleria.feature.downloads

import androidx.compose.runtime.Composable
import com.bytecoder.galleria.core.di.AppContainer
import com.bytecoder.galleria.domain.model.MediaItem
import com.bytecoder.galleria.feature.devicecollection.DeviceCollectionScreen

@Composable
fun DownloadsScreen(appContainer: AppContainer, onBack: () -> Unit, onOpenViewer: (MediaItem) -> Unit = {}) =
    DeviceCollectionScreen(appContainer, "Downloads", onBack, onOpenViewer)
