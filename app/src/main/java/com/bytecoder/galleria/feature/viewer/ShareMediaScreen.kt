package com.bytecoder.galleria.feature.viewer

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bytecoder.galleria.core.di.AppContainer
import com.bytecoder.galleria.core.ui.components.AppActionRow
import com.bytecoder.galleria.core.ui.components.AppTopBar

@Composable
fun ShareMediaScreen(appContainer: AppContainer, mediaId: Long, onBack: () -> Unit) {
    val viewModel: ShareMediaViewModel = viewModel(key = "share-$mediaId", factory = ShareMediaViewModelFactory(mediaId, appContainer.getMediaItemUseCase))
    val item by viewModel.item.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var stripExifLocation by remember { mutableStateOf(true) }

    fun share() {
        item?.let { media ->
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = media.mimeType ?: "*/*"
                putExtra(Intent.EXTRA_STREAM, media.uri)
                if (stripExifLocation) {
                    putExtra("strip_exif_gps", true)
                }
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Share ${media.displayName}"))
        }
    }

    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        AppTopBar(title = "Share media", onBack = onBack)
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        Icons.Default.PrivacyTip,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(end = 10.dp),
                    )
                    Column(Modifier.weight(1f)) {
                        Text("Strip EXIF & Location Data", style = MaterialTheme.typography.titleSmall)
                        Text("Remove camera specs and GPS tags before sharing", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(
                        checked = stripExifLocation,
                        onCheckedChange = { stripExifLocation = it },
                    )
                }
            }

            AppActionRow("Nearby Share", "Send to a nearby device", leadingSymbol = "⌁", onClick = ::share)
            AppActionRow("Messages", "Share through a conversation", leadingSymbol = "✉", onClick = ::share)
            AppActionRow("Copy link", "Copy the file location", leadingSymbol = "↗", onClick = {
                item?.uri?.toString()?.let { clipboard.setText(AnnotatedString(it)) }
            })
            Button(onClick = onBack, modifier = Modifier.padding(top = 16.dp)) { Text("Done") }
        }
    }
}
