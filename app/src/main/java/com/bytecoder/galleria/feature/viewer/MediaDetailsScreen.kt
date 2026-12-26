package com.bytecoder.galleria.feature.viewer

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bytecoder.galleria.core.di.AppContainer
import com.bytecoder.galleria.core.ui.components.AppActionRow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun MediaDetailsScreen(
    appContainer: AppContainer,
    mediaId: Long,
    onBack: () -> Unit = {},
    onInformation: () -> Unit = {},
) {
    val viewModel: MediaMetadataViewModel = viewModel(
        key = "details-$mediaId",
        factory = MediaMetadataViewModelFactory(mediaId, appContainer.getMediaItemUseCase, appContainer.getMediaMetadataUseCase),
    )
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val item = state.item
    val clipboard = LocalClipboardManager.current
    val date = item?.dateAddedSeconds?.let { SimpleDateFormat("MMM d, yyyy h:mm a", Locale.getDefault()).format(Date(it * 1000L)) } ?: "Unavailable"
    val mpCount = if (item != null && item.width > 0 && item.height > 0) {
        String.format(Locale.getDefault(), "%.1f MP", (item.width * item.height) / 1_000_000.0)
    } else null
    val dimensions = if (item != null) "${item.width} × ${item.height}" + (mpCount?.let { " ($it)" } ?: "") else "Unavailable"
    val size = item?.sizeBytes?.let { bytes ->
        when {
            bytes < 1024L -> "$bytes B"
            bytes < 1024L * 1024L -> String.format(Locale.getDefault(), "%.1f KB", bytes / 1024.0)
            bytes < 1024L * 1024L * 1024L -> String.format(Locale.getDefault(), "%.1f MB", bytes / (1024.0 * 1024.0))
            else -> String.format(Locale.getDefault(), "%.2f GB", bytes / (1024.0 * 1024.0 * 1024.0))
        }
    } ?: "Unavailable"
    val duration = item?.durationMs?.takeIf { it > 0L }?.let { "%d:%02d".format(it / 60000L, (it / 1000L) % 60L) } ?: "Not a video"
    val path = item?.let {
        val folder = it.collectionName?.takeIf(String::isNotBlank)
        if (folder != null) "$folder/${it.displayName}" else (it.uri.path ?: it.displayName)
    } ?: "Unavailable"
    val camera = listOfNotNull(state.metadata.cameraMake, state.metadata.cameraModel).joinToString(" ").takeIf { it.isNotBlank() }
    val exifSettings = listOfNotNull(
        state.metadata.aperture,
        state.metadata.shutterSpeed,
        state.metadata.focalLength,
        state.metadata.iso?.let { "ISO $it" },
    ).joinToString(" • ").takeIf { it.isNotBlank() }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(top = 4.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = item?.displayName ?: if (state.isLoading) "Loading…" else "Media unavailable",
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onInformation) {
                Text("Technical")
            }
        }
        AppActionRow("Date", date, onClick = { clipboard.setText(AnnotatedString(date)) })
        AppActionRow("Location", state.metadata.location ?: "Not available", onClick = { clipboard.setText(AnnotatedString(state.metadata.location ?: "Location metadata unavailable")) })
        AppActionRow("Dimensions", dimensions, onClick = { clipboard.setText(AnnotatedString(dimensions)) })
        camera?.let {
            AppActionRow("Camera", it, onClick = { clipboard.setText(AnnotatedString(it)) })
        }
        exifSettings?.let {
            AppActionRow("EXIF Settings", it, onClick = { clipboard.setText(AnnotatedString(it)) })
        }
        AppActionRow("Duration", duration, onClick = { clipboard.setText(AnnotatedString(duration)) })
        AppActionRow("File size", size, onClick = { clipboard.setText(AnnotatedString(size)) })
        AppActionRow("File path", path, onClick = { clipboard.setText(AnnotatedString(path)) })
    }
}
