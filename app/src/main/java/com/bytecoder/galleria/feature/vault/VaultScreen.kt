package com.bytecoder.galleria.feature.vault

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Photo
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bytecoder.galleria.core.di.AppContainer
import com.bytecoder.galleria.core.ui.components.AppActionRow
import com.bytecoder.galleria.core.ui.components.AppMediaTile
import com.bytecoder.galleria.core.ui.components.AppModalBottomSheet
import com.bytecoder.galleria.core.ui.components.AppSelectionToolbar
import com.bytecoder.galleria.core.ui.components.AppTopBar
import com.bytecoder.galleria.domain.model.MediaItem
import kotlin.math.abs

@androidx.compose.material3.ExperimentalMaterial3Api
@Composable
fun VaultScreen(
    appContainer: AppContainer,
    onBack: () -> Unit,
    onSetPin: () -> Unit,
    onOpenViewer: (MediaItem) -> Unit,
    onAddSelectedToAlbum: (Set<Long>) -> Unit = {},
) {
    val viewModel: VaultViewModel = viewModel(
        factory = VaultViewModelFactory(
            appContainer.observeVaultMediaUseCase,
            appContainer.mediaRepository.observeRecentMedia(),
            appContainer.getRecentMediaUseCase,
            appContainer.addMediaToVaultUseCase,
            appContainer.removeMediaFromVaultUseCase,
            appContainer.setMediaStateUseCase,
            appContainer.mediaClipboard,
        ),
    )
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var mediaFilter by remember { mutableStateOf("Photos") }
    var showAdd by remember { mutableStateOf(false) }
    var showVaultSettings by remember { mutableStateOf(false) }
    var showSecurityQuestionSetupDialog by remember { mutableStateOf(false) }

    var customQuestionInput by remember { mutableStateOf(appContainer.appLockRepository.getSecurityQuestion() ?: "") }
    var customAnswerInput by remember { mutableStateOf("") }

    var selectedItem by remember { mutableStateOf<MediaItem?>(null) }
    var selectedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var toolbarMoreExpanded by remember { mutableStateOf(false) }
    val selectionMode = selectedIds.isNotEmpty()
    BackHandler(enabled = selectionMode) { selectedIds = emptySet() }
    val selectedMedia = remember(state.media, selectedIds) { state.media.filter { it.id in selectedIds } }
    val context = LocalContext.current
    var newestFirst by remember { mutableStateOf(true) }
    val visibleMedia = remember(state.media, mediaFilter, newestFirst) {
        state.media
            .filter { (mediaFilter == "Photos" && it.mimeType?.startsWith("image/") == true) || (mediaFilter == "Videos" && it.mimeType?.startsWith("video/") == true) }
            .let { if (newestFirst) it.sortedByDescending(MediaItem::dateAddedSeconds) else it.sortedBy(MediaItem::dateAddedSeconds) }
    }

    Column(Modifier.fillMaxSize()) {
        if (selectionMode) {
            AppSelectionToolbar(
                selectedCount = selectedIds.size,
                onCancel = { selectedIds = emptySet() },
                moreExpanded = toolbarMoreExpanded,
                onMoreExpandedChange = { toolbarMoreExpanded = it },
                onSelectAll = { selectedIds = state.media.map { it.id }.toSet() },
                onClearSelection = { selectedIds = emptySet() },
            )
        } else {
            AppTopBar(
                title = "Vault",
                onBack = onBack,
                modifier = Modifier.padding(horizontal = 0.dp),
                actions = {
                    IconButton(onClick = { showVaultSettings = true }) { Icon(Icons.Default.Settings, contentDescription = "Vault settings") }
                    IconButton(onClick = { showAdd = true }) { Icon(Icons.Default.Add, contentDescription = "Add to vault") }
                },
            )
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Your private media", style = MaterialTheme.typography.titleMedium)
                Text("${state.media.size} protected items", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.Default.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        }
        Surface(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.padding(end = 8.dp), tint = MaterialTheme.colorScheme.primary)
                Text(
                    "Vault hides selected items from gallery views. The Vault index is encrypted with AES-256-GCM via Android Keystore.",
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        }
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("${visibleMedia.size} ${mediaFilter.lowercase()}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                if (newestFirst) "Date added ↓" else "Date added ↑",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = 8.dp).clickable { newestFirst = !newestFirst },
            )
        }
        Box(
            Modifier.weight(1f).pointerInput(mediaFilter) {
                var dragDistance = 0f
                detectHorizontalDragGestures(
                    onHorizontalDrag = { _, amount -> dragDistance += amount },
                    onDragEnd = {
                        if (abs(dragDistance) >= 72f) {
                            mediaFilter = if (dragDistance < 0f) "Videos" else "Photos"
                        }
                        dragDistance = 0f
                    },
                    onDragCancel = { dragDistance = 0f },
                )
            },
        ) {
            if (visibleMedia.isEmpty()) {
                Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    Icon(Icons.Default.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(12.dp))
                    Text(
                        text = if (state.media.isEmpty()) "Your vault is empty" else "No ${mediaFilter.lowercase()} in vault",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = if (state.media.isEmpty()) {
                            "Add photos or videos to keep them private"
                        } else {
                            "Switch tab below to view your saved media"
                        },
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                    Button(onClick = { showAdd = true }, modifier = Modifier.padding(top = 16.dp)) { Text("Add media") }
                }
            } else {
                AnimatedContent(
                    targetState = mediaFilter,
                    transitionSpec = {
                        val isMovingToPhotos = targetState == "Photos"
                        if (isMovingToPhotos) {
                            (slideInHorizontally(tween(220)) { -it / 3 } + fadeIn(tween(220))) togetherWith
                                (slideOutHorizontally(tween(180)) { it / 3 } + fadeOut(tween(180)))
                        } else {
                            (slideInHorizontally(tween(220)) { it / 3 } + fadeIn(tween(220))) togetherWith
                                (slideOutHorizontally(tween(180)) { -it / 3 } + fadeOut(tween(180)))
                        }
                    },
                    label = "vaultTabSwipeAnimation",
                ) { currentFilter ->
                    val tabItems = remember(state.media, currentFilter, newestFirst) {
                        state.media
                            .filter { (currentFilter == "Photos" && it.mimeType?.startsWith("image/") == true) || (currentFilter == "Videos" && it.mimeType?.startsWith("video/") == true) }
                            .let { if (newestFirst) it.sortedByDescending(MediaItem::dateAddedSeconds) else it.sortedBy(MediaItem::dateAddedSeconds) }
                    }
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(4),
                        contentPadding = PaddingValues(top = 12.dp, bottom = 72.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        items(tabItems, key = { it.id }, contentType = { "media" }) { item ->
                            AppMediaTile(
                                model = item.uri,
                                contentDescription = item.displayName,
                                selected = item.id in selectedIds,
                                isVideo = item.mimeType?.startsWith("video/") == true,
                                onClick = {
                                    if (selectionMode) {
                                        selectedIds = selectedIds.toggle(item.id)
                                    } else {
                                        appContainer.viewerSession.open(tabItems)
                                        onOpenViewer(item)
                                    }
                                },
                                onLongClick = {
                                    selectedIds = if (item.id in selectedIds) selectedIds - item.id else selectedIds + item.id
                                },
                                modifier = Modifier.aspectRatio(1f),
                            )
                        }
                    }
                }
            }

            // Google Photos Floating Pill Switcher at Bottom
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 12.dp),
            ) {
                VaultMediaSwitcher(mediaFilter) { mediaFilter = it }
            }
        }
        if (selectionMode) {
            Surface(
                modifier = Modifier.fillMaxWidth().navigationBarsPadding(),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                tonalElevation = 4.dp,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Button(
                        onClick = {
                            viewModel.removeMedia(selectedIds)
                            selectedIds = emptySet()
                        },
                        modifier = Modifier.weight(1f).padding(end = 6.dp),
                    ) {
                        Text("Remove from Vault (${selectedIds.size})")
                    }
                    Button(
                        onClick = {
                            val intent = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                                type = "*/*"
                                putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(selectedMedia.map { it.uri }))
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            context.startActivity(Intent.createChooser(intent, "Share selected media"))
                        },
                        colors = ButtonDefaults.outlinedButtonColors(),
                        modifier = Modifier.padding(start = 6.dp),
                    ) {
                        Text("Share")
                    }
                }
            }
        }
    }

    if (showVaultSettings) {
        AppModalBottomSheet(
            title = "Vault Security & Settings",
            onDismissRequest = { showVaultSettings = false },
        ) {
            Column(Modifier.fillMaxWidth().padding(bottom = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                AppActionRow(
                    title = "Change Vault PIN",
                    subtitle = "Update your 4-digit password",
                    leadingContent = { Icon(Icons.Default.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                    onClick = {
                        showVaultSettings = false
                        onSetPin()
                    },
                )

                AppActionRow(
                    title = "Security Question & Recovery",
                    subtitle = if (appContainer.appLockRepository.hasSecurityQuestion()) "Question set (Active)" else "Not set — Add recovery question",
                    leadingContent = { Icon(Icons.Default.Security, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                    onClick = {
                        showVaultSettings = false
                        showSecurityQuestionSetupDialog = true
                    },
                )

                Text(
                    text = "Enabled Authentication Modes",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(top = 8.dp),
                )
                Text(
                    text = "Select any combination. Priority: Biometric → Device Security → Vault PIN",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                listOf(
                    "Biometric" to "Fingerprint or Face unlock",
                    "Device Security" to "System Android PIN / Pattern",
                    "In-App PIN" to "4-digit Vault PIN & Security Question",
                ).forEach { (mode, description) ->
                    var isEnabled by remember { mutableStateOf(appContainer.appLockRepository.isAuthModeEnabled(mode)) }
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = if (isEnabled) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                        onClick = {
                            val updated = !isEnabled
                            isEnabled = updated
                            appContainer.appLockRepository.setAuthModeEnabled(mode, updated)
                        },
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(
                                checked = isEnabled,
                                onCheckedChange = { updated ->
                                    isEnabled = updated
                                    appContainer.appLockRepository.setAuthModeEnabled(mode, updated)
                                },
                            )
                            Column(Modifier.padding(start = 8.dp)) {
                                Text(mode, style = MaterialTheme.typography.titleMedium, color = if (isEnabled) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface)
                                Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSecurityQuestionSetupDialog) {
        AlertDialog(
            onDismissRequest = { showSecurityQuestionSetupDialog = false },
            title = { Text("Set Security Question & Answer") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        "Create a custom security question and answer to recover your Vault PIN without losing data.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = customQuestionInput,
                        onValueChange = { customQuestionInput = it },
                        label = { Text("Custom Security Question") },
                        placeholder = { Text("e.g. What is the name of my first pet?") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = customAnswerInput,
                        onValueChange = { customAnswerInput = it },
                        label = { Text("Custom Security Answer") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        appContainer.appLockRepository.setSecurityQuestion(customQuestionInput, customAnswerInput)
                        showSecurityQuestionSetupDialog = false
                    },
                    enabled = customQuestionInput.isNotBlank() && customAnswerInput.isNotBlank(),
                ) {
                    Text("Save Question")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSecurityQuestionSetupDialog = false }) {
                    Text("Cancel")
                }
            },
        )
    }

    if (showAdd) {
        var addSelectedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
        val candidates = state.mediaIds
        val availableMedia = remember(state.allMedia, candidates) {
            state.allMedia.filter { it.id !in candidates }
        }
        AppModalBottomSheet(
            title = "Add to Vault",
            onDismissRequest = { showAdd = false },
        ) {
            Column(Modifier.fillMaxWidth().padding(bottom = 16.dp)) {
                if (availableMedia.isEmpty()) {
                    Text(
                        text = "All gallery media is already in Vault",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 16.dp),
                    )
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        contentPadding = PaddingValues(bottom = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp)
                            .aspectRatio(0.9f),
                    ) {
                        items(availableMedia, key = { it.id }) { item ->
                            AppMediaTile(
                                model = item.uri,
                                contentDescription = item.displayName,
                                label = item.displayName,
                                selected = item.id in addSelectedIds,
                                isVideo = item.mimeType?.startsWith("video/") == true,
                                onClick = {
                                    addSelectedIds = if (item.id in addSelectedIds) addSelectedIds - item.id else addSelectedIds + item.id
                                },
                                modifier = Modifier.aspectRatio(1f),
                            )
                        }
                    }
                    Button(
                        onClick = {
                            viewModel.addMedia(addSelectedIds)
                            showAdd = false
                            addSelectedIds = emptySet()
                        },
                        enabled = addSelectedIds.isNotEmpty(),
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    ) {
                        Text("Add to Vault (${addSelectedIds.size})")
                    }
                }
            }
        }
    }

    selectedItem?.let { item ->
        AppModalBottomSheet(title = item.displayName, onDismissRequest = { selectedItem = null }) {
            AppActionRow("Open media", "View this protected item", onClick = { selectedItem = null; onOpenViewer(item) })
            AppActionRow("Remove from vault", "Return it to your gallery", onClick = {
                viewModel.removeMedia(item.id)
                selectedItem = null
            })
        }
    }
}

private fun Set<Long>.toggle(id: Long): Set<Long> = if (id in this) this - id else this + id

@Composable
private fun VaultMediaSwitcher(selected: String, onSelected: (String) -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        tonalElevation = 2.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            listOf("Photos" to Icons.Default.Photo, "Videos" to Icons.Default.Videocam).forEach { (label, icon) ->
                val active = label == selected
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 2.dp),
                    shape = CircleShape,
                    color = if (active) MaterialTheme.colorScheme.primary else androidx.compose.ui.graphics.Color.Transparent,
                    onClick = { onSelected(label) },
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            icon,
                            contentDescription = label,
                            tint = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp).padding(end = 6.dp),
                        )
                        Text(
                            text = label,
                            color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (active) androidx.compose.ui.text.font.FontWeight.SemiBold else androidx.compose.ui.text.font.FontWeight.Normal,
                        )
                    }
                }
            }
        }
    }
}
