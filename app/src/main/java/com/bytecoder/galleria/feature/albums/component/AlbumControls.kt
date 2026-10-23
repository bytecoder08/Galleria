package com.bytecoder.galleria.feature.albums.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

@Composable
fun AlbumFolderControls(columns: Int, onView: () -> Unit, onSort: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = androidx.compose.foundation.layout.Arrangement.End) {
        IconButton(onClick = onView) { Icon(Icons.Default.GridView, contentDescription = "Change album view ($columns columns)") }
        IconButton(onClick = onSort) { Icon(Icons.Default.Tune, contentDescription = "Sort albums") }
    }
}

@Composable
fun AlbumCategorySwitcher(selected: String, onSelected: (String) -> Unit) {
    val categories = listOf("My Albums", "Device Albums", "Smart Albums")
    Surface(Modifier.fillMaxWidth().padding(top = 12.dp), shape = androidx.compose.foundation.shape.RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surfaceContainer) {
        Row(Modifier.fillMaxWidth().padding(3.dp)) {
            categories.forEach { category ->
                val active = category == selected
                Text(category, modifier = Modifier.weight(1f).background(if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh, androidx.compose.foundation.shape.RoundedCornerShape(15.dp)).clickable { onSelected(category) }.padding(vertical = 8.dp), textAlign = TextAlign.Center, style = MaterialTheme.typography.labelMedium, color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
