package com.bytecoder.galleria.feature.viewer

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import com.bytecoder.galleria.core.ui.components.AppActionRow
import com.bytecoder.galleria.core.ui.components.AppTopBar
import com.bytecoder.galleria.core.di.AppContainer
import java.util.Locale

@Composable
fun MediaDetailsScreen(appContainer: AppContainer, mediaId: Long, onBack: () -> Unit, onInformation: () -> Unit = {}) {
    val viewModel: MediaMetadataViewModel = viewModel(key = "details-$mediaId", factory = MediaMetadataViewModelFactory(mediaId, appContainer.getMediaItemUseCase, appContainer.getMediaMetadataUseCase))
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val item = state.item
    val clipboard = LocalClipboardManager.current
    val date = item?.dateAddedSeconds?.let { java.text.SimpleDateFormat("MMM d, yyyy h:mm a", Locale.getDefault()).format(java.util.Date(it * 1000L)) } ?: "Unavailable"
    val dimensions = if (item != null) "${item.width} × ${item.height}" else "Unavailable"
    val size = item?.sizeBytes?.let { String.format(Locale.getDefault(), "%.1f MB", it / (1024.0 * 1024.0)) } ?: "Unavailable"
    val duration = item?.durationMs?.takeIf { it > 0L }?.let { "%d:%02d".format(it / 60000L, (it / 1000L) % 60L) } ?: "Not a video"
    val path = item?.uri?.path ?: "Unavailable"
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        AppTopBar(
            title = "Media details",
            onBack = onBack,
            actions = { TextButton(onClick = onInformation) { Text("Technical") } },
        )
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
            Text(item?.displayName ?: if (state.isLoading) "Loading…" else "Media unavailable", modifier = Modifier.padding(vertical = 12.dp))
            AppActionRow("Date", date, onClick = { clipboard.setText(AnnotatedString(date)) })
            AppActionRow("Location", state.metadata.location ?: "Not available", onClick = { clipboard.setText(AnnotatedString(state.metadata.location ?: "Location metadata unavailable")) })
            AppActionRow("Dimensions", dimensions, onClick = { clipboard.setText(AnnotatedString(dimensions)) })
            AppActionRow("Duration", duration, onClick = { clipboard.setText(AnnotatedString(duration)) })
            AppActionRow("File size", size, onClick = { clipboard.setText(AnnotatedString(size)) })
            AppActionRow("File path", path, onClick = { clipboard.setText(AnnotatedString(path)) })
        }
    }
}
