package com.bytecoder.galleria.core.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.DriveFileMove
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp

enum class SelectionContext {
    RECENT,
    ALBUM_DETAIL,
    DEVICE_COLLECTION,
    SMART_ALBUM,
    FAVORITES,
    ARCHIVED,
    RECYCLE_BIN,
    LIBRARY_COLLECTION,
    VAULT,
    ADD_TO_VAULT,
    SEARCH,
    BACKUP_HISTORY,
}

data class SelectionActionItem(
    val label: String,
    val icon: ImageVector? = null,
    val onClick: () -> Unit,
    val isDestructive: Boolean = false,
    val enabled: Boolean = true,
)

@Stable
class SharedSelectionState {
    var activeContext: SelectionContext? by mutableStateOf(null)
        private set

    var selectedIds: Set<Long> by mutableStateOf(emptySet())
        private set

    var moreMenuExpanded: Boolean by mutableStateOf(false)
        private set

    fun idsFor(context: SelectionContext): Set<Long> =
        if (activeContext == context) selectedIds else emptySet()

    fun isSelectionMode(context: SelectionContext): Boolean =
        activeContext == context && selectedIds.isNotEmpty()

    fun isMoreExpanded(context: SelectionContext): Boolean =
        activeContext == context && moreMenuExpanded

    fun setMoreExpanded(context: SelectionContext, expanded: Boolean) {
        if (expanded && activeContext != context) {
            activeContext = context
            selectedIds = emptySet()
        }
        if (activeContext == context) {
            moreMenuExpanded = expanded
        }
    }

    fun toggle(context: SelectionContext, id: Long) {
        val current = if (activeContext == context) selectedIds else emptySet()
        activeContext = context
        val updated = if (id in current) current - id else current + id
        selectedIds = updated
        if (updated.isEmpty()) {
            moreMenuExpanded = false
            activeContext = null
        }
    }

    fun selectSingle(context: SelectionContext, id: Long) {
        if (activeContext != context) {
            moreMenuExpanded = false
        }
        activeContext = context
        selectedIds = setOf(id)
    }

    fun selectAll(context: SelectionContext, visibleIds: Set<Long>) {
        if (visibleIds.isEmpty()) {
            clear(context)
            return
        }
        if (activeContext != context) {
            moreMenuExpanded = false
        }
        activeContext = context
        selectedIds = visibleIds
    }

    fun pruneTo(context: SelectionContext, visibleIds: Set<Long>) {
        if (activeContext != context) return
        val pruned = selectedIds.intersect(visibleIds)
        if (pruned != selectedIds) {
            selectedIds = pruned
            if (pruned.isEmpty()) {
                moreMenuExpanded = false
                activeContext = null
            }
        }
    }

    fun clear(context: SelectionContext? = null) {
        if (context == null || activeContext == context) {
            selectedIds = emptySet()
            moreMenuExpanded = false
            activeContext = null
        }
    }
}

@Composable
fun AppSelectionToolbar(
    selectedCount: Int,
    onCancel: () -> Unit,
    moreExpanded: Boolean,
    onMoreExpandedChange: (Boolean) -> Unit,
    onSelectAll: () -> Unit,
    onClearSelection: () -> Unit,
    onAddToAlbum: (() -> Unit)? = null,
    onMoveToFolder: (() -> Unit)? = null,
    onMoveToVault: (() -> Unit)? = null,
    onSlideshow: (() -> Unit)? = null,
    onBackUp: (() -> Unit)? = null,
    onDeleteFromDevice: (() -> Unit)? = null,
    extraActions: List<SelectionActionItem> = emptyList(),
    selectAllEnabled: Boolean = true,
    trailingActions: @Composable RowScope.() -> Unit = {},
) {
    val hasExtraActions =
        onAddToAlbum != null ||
            onMoveToFolder != null ||
            onMoveToVault != null ||
            onSlideshow != null ||
            onBackUp != null ||
            onDeleteFromDevice != null ||
            extraActions.isNotEmpty()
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
            trailingActions()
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
                        enabled = selectAllEnabled,
                        onClick = { onMoreExpandedChange(false); onSelectAll() },
                    )
                    DropdownMenuItem(
                        text = { Text("Clear selection") },
                        enabled = selectedCount > 0,
                        onClick = { onMoreExpandedChange(false); onClearSelection() },
                    )
                    if (hasExtraActions) {
                        HorizontalDivider()
                    }
                    onAddToAlbum?.let { callback ->
                        DropdownMenuItem(
                            text = { Text("Add to album") },
                            onClick = { onMoreExpandedChange(false); callback() },
                            leadingIcon = { Icon(Icons.Default.PhotoLibrary, null) },
                        )
                    }
                    onMoveToFolder?.let { callback ->
                        DropdownMenuItem(
                            text = { Text("Move to folder") },
                            onClick = { onMoreExpandedChange(false); callback() },
                            leadingIcon = { Icon(Icons.Default.DriveFileMove, null) },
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
                    extraActions.forEach { action ->
                        val tint = when {
                            !action.enabled -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                            action.isDestructive -> MaterialTheme.colorScheme.error
                            else -> MaterialTheme.colorScheme.onSurface
                        }
                        DropdownMenuItem(
                            text = { Text(action.label, color = tint) },
                            enabled = action.enabled,
                            onClick = {
                                onMoreExpandedChange(false)
                                action.onClick()
                            },
                            leadingIcon = action.icon?.let { icon ->
                                { Icon(icon, null, tint = tint) }
                            },
                        )
                    }
                    onDeleteFromDevice?.let { callback ->
                        HorizontalDivider()
                        DropdownMenuItem(
                            text = { Text("Delete from device", color = MaterialTheme.colorScheme.error) },
                            onClick = { onMoreExpandedChange(false); callback() },
                            leadingIcon = { Icon(Icons.Default.DeleteForever, null, tint = MaterialTheme.colorScheme.error) },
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
    shareEnabled: Boolean = true,
    archiveEnabled: Boolean = true,
    deleteEnabled: Boolean = true,
    favoriteEnabled: Boolean = true,
    isFavorite: Boolean = false,
    isArchived: Boolean = false,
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
            SelectionAction(Icons.Default.Share, "Share", onShare, enabled = shareEnabled)
            SelectionAction(
                icon = if (isArchived) Icons.Default.Unarchive else Icons.Default.Archive,
                label = archiveActionLabel(isArchived),
                onClick = onArchive,
                enabled = archiveEnabled,
            )
            SelectionAction(
                Icons.Default.Delete,
                "Bin",
                onDelete,
                tint = MaterialTheme.colorScheme.error,
                enabled = deleteEnabled,
            )
            SelectionAction(
                icon = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                label = if (isFavorite) "Unfavorite" else "Favorite",
                onClick = onFavorite,
                tint = if (isFavorite) Color(0xFFFF5252) else MaterialTheme.colorScheme.onSurface,
                enabled = favoriteEnabled,
            )
        }
    }
}

@Composable
private fun SelectionAction(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    enabled: Boolean = true,
) {
    val effectiveTint = if (enabled) tint else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
        Icon(icon, contentDescription = label, tint = effectiveTint)
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = effectiveTint,
            modifier = Modifier.padding(top = 2.dp),
        )
    }
}

fun isAllSelectedFavorite(
    selectedIds: Set<Long>,
    favoriteIds: Set<Long>,
): Boolean = selectedIds.isNotEmpty() && selectedIds.all { it in favoriteIds }

fun favoriteActionLabel(
    selectedIds: Set<Long>,
    favoriteIds: Set<Long>,
): String = if (isAllSelectedFavorite(selectedIds, favoriteIds)) "Unfavorite" else "Favorite"

fun archiveActionLabel(isArchived: Boolean): String =
    if (isArchived) "Unarchive" else "Archive"

fun formatFavoriteToastMessage(
    selectedIds: Set<Long>,
    favoriteIds: Set<Long>,
    targetFavorite: Boolean,
): String = if (targetFavorite) {
    val addedCount = selectedIds.count { it !in favoriteIds }
    val skippedCount = selectedIds.size - addedCount
    when {
        addedCount == 0 -> "Skipped $skippedCount item(s) already in Favorites"
        skippedCount > 0 -> "Added $addedCount item(s) to Favorites, skipped $skippedCount already in Favorites"
        else -> "Added $addedCount item(s) to Favorites"
    }
} else {
    val removedCount = selectedIds.count { it in favoriteIds }
    "Removed $removedCount item(s) from Favorites"
}
