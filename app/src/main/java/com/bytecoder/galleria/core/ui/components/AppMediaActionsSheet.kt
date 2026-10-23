package com.bytecoder.galleria.core.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddToPhotos
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable

@Composable
fun AppMediaActionsSheetContent(
    onOpen: () -> Unit,
    onFavorite: () -> Unit,
    onArchive: () -> Unit,
    onAddToAlbum: () -> Unit,
    onDetails: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit,
    onCopy: () -> Unit,
    onCut: () -> Unit,
) {
    AppActionRow("Open", "View this media", leadingContent = { Icon(Icons.Default.OpenInNew, null) }, onClick = onOpen)
    AppActionRow("Favorite", "Save this media to Favorites", leadingContent = { Icon(Icons.Default.Favorite, null, tint = MaterialTheme.colorScheme.secondary) }, onClick = onFavorite)
    AppActionRow("Add to album", "Organize this media", leadingContent = { Icon(Icons.Default.AddToPhotos, null) }, onClick = onAddToAlbum)
    AppActionRow("Archive", "Hide this media from Recent", leadingContent = { Icon(Icons.Default.Archive, null) }, onClick = onArchive)
    AppActionRow("Details", "View metadata and file information", leadingContent = { Icon(Icons.Default.Info, null) }, onClick = onDetails)
    AppActionRow("Share", "Send this media to another app", leadingContent = { Icon(Icons.Default.Share, null) }, onClick = onShare)
    AppActionRow("Copy", "Keep the original and copy this file", leadingContent = { Icon(Icons.Default.ContentCopy, null) }, onClick = onCopy)
    AppActionRow("Cut", "Move this file to another folder", leadingContent = { Icon(Icons.Default.ContentCut, null) }, onClick = onCut)
    AppActionRow("Delete", "Move this media to Recycle Bin", leadingContent = { Icon(Icons.Default.Delete, null, tint = MaterialTheme.colorScheme.error) }, onClick = onDelete)
}
