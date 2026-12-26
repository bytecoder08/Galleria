package com.bytecoder.galleria.feature.camera

import androidx.compose.runtime.Composable
import com.bytecoder.galleria.core.di.AppContainer
import com.bytecoder.galleria.domain.model.MediaItem
import com.bytecoder.galleria.feature.devicecollection.DeviceCollectionScreen

@Composable
fun CameraScreen(appContainer: AppContainer, onBack: () -> Unit, onOpenViewer: (MediaItem) -> Unit = {}) =
    DeviceCollectionScreen(appContainer, "Camera", onBack, onOpenViewer)
