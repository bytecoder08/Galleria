package com.bytecoder.galleria.core.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp

@Composable
fun AppSelectionToolbar(
    selectedCount: Int,
    onCancel: () -> Unit,
    moreExpanded: Boolean,
    onMoreExpandedChange: (Boolean) -> Unit,
    onSelectAll: () -> Unit,
    onClearSelection: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onCancel) { Icon(Icons.Default.Close, contentDescription = "Cancel selection") }
        Text(
            text = if (selectedCount == 0) "Select media" else "$selectedCount selected",
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.weight(1f),
        )
        Box {
            IconButton(onClick = { onMoreExpandedChange(true) }) { Icon(Icons.Default.MoreVert, contentDescription = "Selection options") }
            DropdownMenu(expanded = moreExpanded, onDismissRequest = { onMoreExpandedChange(false) }) {
                DropdownMenuItem(text = { Text("Select all") }, onClick = { onMoreExpandedChange(false); onSelectAll() })
                DropdownMenuItem(text = { Text("Clear selection") }, onClick = { onMoreExpandedChange(false); onClearSelection() })
            }
        }
    }
}

@Composable
fun AppSelectionActionBar(
    moreExpanded: Boolean,
    onMoreExpandedChange: (Boolean) -> Unit,
    onShare: () -> Unit,
    onArchive: () -> Unit,
    onDelete: () -> Unit,
    onFavorite: () -> Unit,
    onCopy: () -> Unit,
    onMove: () -> Unit,
    onAddToAlbum: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth().navigationBarsPadding(),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 4.dp,
    ) {
        Box(Modifier.fillMaxWidth()) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SelectionAction(Icons.Default.Share, "Share", onShare)
                SelectionAction(Icons.Default.Archive, "Archive", onArchive)
                SelectionAction(Icons.Default.Delete, "Delete", onDelete, tint = MaterialTheme.colorScheme.error)
                SelectionAction(Icons.Default.Favorite, "Favorite", onFavorite)
                SelectionAction(Icons.Default.MoreVert, "More", onClick = { onMoreExpandedChange(true) })
            }
            DropdownMenu(expanded = moreExpanded, onDismissRequest = { onMoreExpandedChange(false) }) {
                DropdownMenuItem(text = { Text("Copy") }, onClick = { onMoreExpandedChange(false); onCopy() }, leadingIcon = { Icon(Icons.Default.ContentCopy, null) })
                DropdownMenuItem(text = { Text("Move") }, onClick = { onMoreExpandedChange(false); onMove() }, leadingIcon = { Icon(Icons.Default.ContentCut, null) })
                DropdownMenuItem(text = { Text("Add to album") }, onClick = { onMoreExpandedChange(false); onAddToAlbum() })
            }
        }
    }
}

@Composable
private fun SelectionAction(icon: ImageVector, label: String, onClick: () -> Unit, tint: Color = MaterialTheme.colorScheme.onSurface) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        IconButton(onClick = onClick) { Icon(icon, contentDescription = label, tint = tint) }
        Text(label, style = MaterialTheme.typography.labelSmall, color = tint)
    }
}
