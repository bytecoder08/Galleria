package com.bytecoder.galleria.feature.viewer.photo

import androidx.compose.runtime.Composable
import com.bytecoder.galleria.core.di.AppContainer
import com.bytecoder.galleria.feature.viewer.ViewerRoute

/** Photo viewer entry point. The shared viewer shell handles actions and media state. */
@Composable
fun PhotoViewerScreen(
    appContainer: AppContainer,
    mediaId: Long,
    onBack: () -> Unit,
    onDetails: (Long) -> Unit,
    onEdit: (Long) -> Unit,
    onUseAs: (Long) -> Unit,
    onAddTo: (Long) -> Unit,
) = ViewerRoute(appContainer, mediaId, onBack, onDetails, onEdit, onUseAs, onAddTo)
