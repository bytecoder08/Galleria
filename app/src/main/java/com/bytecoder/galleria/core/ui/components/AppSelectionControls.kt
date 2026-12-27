package com.bytecoder.galleria.core.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
    onCopy: (() -> Unit)? = null,
    onMove: (() -> Unit)? = null,
    onAddToAlbum: (() -> Unit)? = null,
    onMoveToVault: (() -> Unit)? = null,
    onSlideshow: (() -> Unit)? = null,
    onBackUp: (() -> Unit)? = null,
) {
    val hasExtraActions = onCopy != null || onMove != null || onAddToAlbum != null || onMoveToVault != null || onSlideshow != null || onBackUp != null
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainer,
        tonalElevation = 2.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onCancel) {
                Icon(Icons.Default.Close, contentDescription = "Cancel selection")
            }
            Text(
                text = if (selectedCount == 0) "Select media" else "$selectedCount selected",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f).padding(start = 4.dp),
            )
            Box {
                IconButton(onClick = { onMoreExpandedChange(true) }) {
                    Icon(Icons.Default.MoreVert, contentDescription = "Selection options")
                }
                DropdownMenu(
                    expanded = moreExpanded,
                    onDismissRequest = { onMoreExpandedChange(false) },
                ) {
                    DropdownMenuItem(
                        text = { Text("Select all") },
                        onClick = { onMoreExpandedChange(false); onSelectAll() },
                    )
                    DropdownMenuItem(
                        text = { Text("Clear selection") },
                        onClick = { onMoreExpandedChange(false); onClearSelection() },
                    )
                    if (hasExtraActions) {
                        HorizontalDivider()
                    }
                    onCopy?.let { callback ->
                        DropdownMenuItem(
                            text = { Text("Copy") },
                            onClick = { onMoreExpandedChange(false); callback() },
                            leadingIcon = { Icon(Icons.Default.ContentCopy, null) },
                        )
                    }
                    onMove?.let { callback ->
                        DropdownMenuItem(
                            text = { Text("Cut / Move") },
                            onClick = { onMoreExpandedChange(false); callback() },
                            leadingIcon = { Icon(Icons.Default.ContentCut, null) },
                        )
                    }
                    onAddToAlbum?.let { callback ->
                        DropdownMenuItem(
                            text = { Text("Add to album") },
                            onClick = { onMoreExpandedChange(false); callback() },
                            leadingIcon = { Icon(Icons.Default.PhotoLibrary, null) },
                        )
                    }
                    onMoveToVault?.let { callback ->
                        DropdownMenuItem(
                            text = { Text("Move to vault") },
                            onClick = { onMoreExpandedChange(false); callback() },
                            leadingIcon = { Icon(Icons.Default.Lock, null) },
                        )
                    }
                    onSlideshow?.let { callback ->
                        DropdownMenuItem(
                            text = { Text("Slideshow") },
                            onClick = { onMoreExpandedChange(false); callback() },
                            leadingIcon = { Icon(Icons.Default.PlayArrow, null) },
                        )
                    }
                    onBackUp?.let { callback ->
                        DropdownMenuItem(
                            text = { Text("Back up selected items") },
                            onClick = { onMoreExpandedChange(false); callback() },
                            leadingIcon = { Icon(Icons.Default.CloudUpload, null) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AppSelectionActionBar(
    onShare: () -> Unit,
    onArchive: () -> Unit,
    onDelete: () -> Unit,
    onFavorite: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding(),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 4.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SelectionAction(Icons.Default.Share, "Share", onShare)
            SelectionAction(Icons.Default.Archive, "Archive", onArchive)
            SelectionAction(Icons.Default.Delete, "Bin", onDelete, tint = MaterialTheme.colorScheme.error)
            SelectionAction(Icons.Default.Favorite, "Favorite", onFavorite)
        }
    }
}

@Composable
private fun SelectionAction(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    tint: Color = MaterialTheme.colorScheme.onSurface,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
        Icon(icon, contentDescription = label, tint = tint)
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = tint,
            modifier = Modifier.padding(top = 2.dp),
        )
    }
}
