package com.bytecoder.galleria.feature.viewer.video

import androidx.compose.runtime.Composable
import com.bytecoder.galleria.core.di.AppContainer
import com.bytecoder.galleria.feature.viewer.ViewerRoute

/** Video viewer entry point. Playback remains in the shared viewer implementation. */
@Composable
fun VideoViewerScreen(
    appContainer: AppContainer,
    mediaId: Long,
    onBack: () -> Unit,
    onDetails: () -> Unit,
    onShare: () -> Unit,
    onEdit: () -> Unit,
    onWallpaper: () -> Unit,
    onAddToAlbum: () -> Unit,
) = ViewerRoute(appContainer, mediaId, onBack, onDetails, onShare, onEdit, onWallpaper, onAddToAlbum)
