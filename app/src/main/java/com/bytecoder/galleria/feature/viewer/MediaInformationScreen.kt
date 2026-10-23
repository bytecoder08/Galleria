package com.bytecoder.galleria.feature.viewer

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import com.bytecoder.galleria.core.ui.components.AppActionRow
import com.bytecoder.galleria.core.ui.components.AppTopBar
import com.bytecoder.galleria.core.di.AppContainer

@Composable
fun MediaInformationScreen(appContainer: AppContainer, mediaId: Long, onBack: () -> Unit) {
    val viewModel: MediaMetadataViewModel = viewModel(key = "information-$mediaId", factory = MediaMetadataViewModelFactory(mediaId, appContainer.getMediaItemUseCase, appContainer.getMediaMetadataUseCase))
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val item = state.item
    val clipboard = LocalClipboardManager.current
    val modified = item?.dateModifiedSeconds?.takeIf { it > 0L }?.let { SimpleDateFormat("MMM d, yyyy h:mm a", Locale.getDefault()).format(Date(it * 1000L)) } ?: "Unavailable"
    val duration = item?.durationMs?.takeIf { it > 0L }?.let { "%d:%02d".format(it / 60000L, (it / 1000L) % 60L) } ?: "Not a video"
    val path = item?.uri?.path ?: "Unavailable"
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        AppTopBar(title = "Media information", onBack = onBack)
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
            Text("Technical information", modifier = Modifier.padding(vertical = 12.dp))
            AppActionRow("File name", item?.displayName ?: if (state.isLoading) "Loading…" else "Unavailable", onClick = { item?.displayName?.let { clipboard.setText(AnnotatedString(it)) } })
            AppActionRow("Format", item?.mimeType ?: "Unavailable", onClick = { item?.mimeType?.let { clipboard.setText(AnnotatedString(it)) } })
            AppActionRow("Dimensions", item?.let { "${it.width} × ${it.height}" } ?: "Unavailable", onClick = { item?.let { clipboard.setText(AnnotatedString("${it.width} × ${it.height}")) } })
            AppActionRow("Duration", duration, onClick = { clipboard.setText(AnnotatedString(duration)) })
            AppActionRow("Collection", item?.collectionName ?: "Unavailable", onClick = { item?.collectionName?.let { clipboard.setText(AnnotatedString(it)) } })
            AppActionRow("Modified", modified, onClick = { clipboard.setText(AnnotatedString(modified)) })
            AppActionRow("File path", path, onClick = { clipboard.setText(AnnotatedString(path)) })
            AppActionRow("Location", state.metadata.location ?: "Not available", onClick = { clipboard.setText(AnnotatedString(state.metadata.location ?: "Location metadata unavailable")) })
            state.metadata.cameraModel?.let { model -> AppActionRow("Camera", listOfNotNull(state.metadata.cameraMake, model).joinToString(" "), onClick = { clipboard.setText(AnnotatedString(listOfNotNull(state.metadata.cameraMake, model).joinToString(" "))) }) }
        }
    }
}
