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
    onDetails: (Long) -> Unit,
    onEdit: (Long) -> Unit,
    onUseAs: (Long) -> Unit,
    onAddTo: (Long) -> Unit,
) = ViewerRoute(appContainer, mediaId, onBack, onDetails, onEdit, onUseAs, onAddTo)
