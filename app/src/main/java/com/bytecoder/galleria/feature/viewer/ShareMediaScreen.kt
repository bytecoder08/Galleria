package com.bytecoder.galleria.feature.viewer

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import android.content.Intent
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import com.bytecoder.galleria.core.ui.components.AppActionRow
import com.bytecoder.galleria.core.ui.components.AppTopBar
import com.bytecoder.galleria.core.di.AppContainer

@Composable
fun ShareMediaScreen(appContainer: AppContainer, mediaId: Long, onBack: () -> Unit) {
    val viewModel: ShareMediaViewModel = viewModel(key = "share-$mediaId", factory = ShareMediaViewModelFactory(mediaId, appContainer.getMediaItemUseCase))
    val item by viewModel.item.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    fun share() {
        item?.let { media ->
            context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
                type = media.mimeType ?: "*/*"
                putExtra(Intent.EXTRA_STREAM, media.uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }, "Share ${media.displayName}"))
        }
    }
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        AppTopBar(title = "Share media", onBack = onBack)
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
            Text("Choose how you want to share this memory", modifier = Modifier.padding(vertical = 12.dp))
            AppActionRow("Nearby Share", "Send to a nearby device", leadingSymbol = "⌁", onClick = ::share)
            AppActionRow("Messages", "Share through a conversation", leadingSymbol = "✉", onClick = ::share)
            AppActionRow("Copy link", "Copy the file location", leadingSymbol = "↗", onClick = {
                item?.uri?.toString()?.let { clipboard.setText(AnnotatedString(it)) }
            })
            Button(onClick = onBack, modifier = Modifier.padding(top = 16.dp)) { Text("Done") }
        }
    }
}
