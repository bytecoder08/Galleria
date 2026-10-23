package com.bytecoder.galleria.feature.folders.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import com.bytecoder.galleria.core.ui.components.AppActionRow
import com.bytecoder.galleria.core.di.AppContainer
import com.bytecoder.galleria.feature.folders.FolderInformationViewModel
import com.bytecoder.galleria.feature.folders.FolderInformationViewModelFactory
import java.util.Locale

@Composable
fun FolderInformationSheetContent(folder: String, appContainer: AppContainer) {
    val viewModel: FolderInformationViewModel = viewModel(
        key = "folder-information-$folder",
        factory = FolderInformationViewModelFactory(folder, appContainer.getCollectionMediaUseCase),
    )
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val clipboard = LocalClipboardManager.current
    val location = "/storage/emulated/0/$folder"
    val size = if (state.isLoading) "Loading…" else String.format(Locale.getDefault(), "%.1f MB", state.sizeBytes / (1024.0 * 1024.0))
    val lastUpdated = if (state.lastModifiedSeconds > 0L) {
        java.text.SimpleDateFormat("MMM d, yyyy h:mm a", Locale.getDefault()).format(java.util.Date(state.lastModifiedSeconds * 1000L))
    } else if (state.isLoading) "Loading…" else "Unavailable"
    Column(Modifier.padding(bottom = 20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Folder information", modifier = Modifier.padding(vertical = 12.dp))
        AppActionRow("Location", location, onClick = { clipboard.setText(AnnotatedString(location)) })
        AppActionRow("Media", if (state.isLoading) "Loading…" else "${state.itemCount} items", onClick = {
            clipboard.setText(AnnotatedString("${state.itemCount} items in $folder"))
        })
        AppActionRow("Size", size, onClick = { clipboard.setText(AnnotatedString(size)) })
        AppActionRow("Last updated", lastUpdated, onClick = { clipboard.setText(AnnotatedString(lastUpdated)) })
    }
}
