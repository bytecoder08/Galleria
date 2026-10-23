package com.bytecoder.galleria.feature.settings.storage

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
import com.bytecoder.galleria.core.ui.components.AppLogo
import com.bytecoder.galleria.core.ui.components.AppActionRow
import com.bytecoder.galleria.core.ui.components.AppTopBar
import com.bytecoder.galleria.core.di.AppContainer
import java.util.Locale
import androidx.compose.material.icons.filled.Storage

@Composable
fun StorageAnalyzerScreen(appContainer: AppContainer, onBack: () -> Unit) {
    val viewModel: StorageAnalyzerViewModel = viewModel(factory = StorageAnalyzerViewModelFactory(appContainer.getStorageSummaryUseCase, appContainer.findDuplicatesUseCase))
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val clipboard = LocalClipboardManager.current
    val summary = state.summary
    fun formatBytes(bytes: Long): String {
        if (bytes < 1024L) return "$bytes B"
        if (bytes < 1024L * 1024L) return String.format(Locale.getDefault(), "%.1f KB", bytes / 1024.0)
        if (bytes < 1024L * 1024L * 1024L) return String.format(Locale.getDefault(), "%.1f MB", bytes / (1024.0 * 1024.0))
        return String.format(Locale.getDefault(), "%.1f GB", bytes / (1024.0 * 1024.0 * 1024.0))
    }
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        AppTopBar(title = "Storage analyzer", onBack = onBack)
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
        Text("Understand what is using space")
        AppActionRow("Photos", if (state.isLoading) "Loading…" else "${formatBytes(summary?.photoBytes ?: 0L)} · ${summary?.photoCount ?: 0} items", onClick = {
            clipboard.setText(AnnotatedString("Photos: ${summary?.photoCount ?: 0} items, ${formatBytes(summary?.photoBytes ?: 0L)}"))
        })
        AppActionRow("Videos", if (state.isLoading) "Loading…" else "${formatBytes(summary?.videoBytes ?: 0L)} · ${summary?.videoCount ?: 0} items", onClick = {
            clipboard.setText(AnnotatedString("Videos: ${summary?.videoCount ?: 0} items, ${formatBytes(summary?.videoBytes ?: 0L)}"))
        })
        AppActionRow("Documents", if (state.isLoading) "Loading…" else formatBytes(summary?.documentBytes ?: 0L), onClick = {
            clipboard.setText(AnnotatedString("Documents: ${formatBytes(summary?.documentBytes ?: 0L)}"))
        })
        AppActionRow("Other files", if (state.isLoading) "Loading…" else formatBytes(summary?.otherBytes ?: 0L), onClick = {
            clipboard.setText(AnnotatedString("Other files: ${formatBytes(summary?.otherBytes ?: 0L)}"))
        })
        AppActionRow("Duplicates", if (state.isLoading) "Analyzing…" else "${state.duplicates?.duplicateFileCount ?: 0} files in ${state.duplicates?.duplicateGroupCount ?: 0} groups", onClick = {
            clipboard.setText(AnnotatedString("Duplicates: ${state.duplicates?.duplicateFileCount ?: 0} files in ${state.duplicates?.duplicateGroupCount ?: 0} groups"))
        })
        AppActionRow("Large files", if (state.isLoading) "Loading…" else "${summary?.largeFileCount ?: 0} files over 50 MB", onClick = {
            clipboard.setText(AnnotatedString("Large files: ${summary?.largeFileCount ?: 0} files over 50 MB"))
        })
        }
    }
}
