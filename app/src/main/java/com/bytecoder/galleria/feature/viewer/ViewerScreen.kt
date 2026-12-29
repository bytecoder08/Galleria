package com.bytecoder.galleria.feature.viewer

import android.app.Activity
import android.os.Build
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.runtime.rememberCoroutineScope
import androidx.media3.common.MediaItem as Media3MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.RemoveCircleOutline
import androidx.compose.material.icons.filled.RestoreFromTrash
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.bytecoder.galleria.core.di.AppContainer
import com.bytecoder.galleria.domain.model.MediaItem
import com.bytecoder.galleria.domain.model.MediaState
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ViewerRoute(
    appContainer: AppContainer,
    mediaId: Long,
    onBack: () -> Unit,
    onDetails: (Long) -> Unit,
    onEdit: (Long) -> Unit,
    onUseAs: (Long) -> Unit,
    onAddTo: (Long) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var currentMediaId by rememberSaveable { mutableStateOf(mediaId) }
    var swipeDirection by remember { mutableStateOf(1) }
    val pendingClipboard by appContainer.mediaClipboard.pending.collectAsStateWithLifecycle()
    var showPasteDialog by remember { mutableStateOf(false) }
    var pasteFolderInput by remember { mutableStateOf("Pictures/Galleria") }
    var isPasting by remember { mutableStateOf(false) }
    var pendingDeleteItem by remember { mutableStateOf<MediaItem?>(null) }
    var pendingMoveDeleteCount by remember { mutableStateOf(0) }
    var pendingMoveDest by remember { mutableStateOf("") }

    val deleteRequestLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            if (pendingMoveDeleteCount > 0) {
                appContainer.mediaClipboard.clear()
                Toast.makeText(context, "Moved $pendingMoveDeleteCount item(s) to $pendingMoveDest", Toast.LENGTH_SHORT).show()
                pendingMoveDeleteCount = 0
                pendingMoveDest = ""
                onBack()
            } else {
                val deletedId = pendingDeleteItem?.id
                pendingDeleteItem = null
                if (deletedId != null) {
                    scope.launch {
                        appContainer.setMediaStateUseCase(deletedId, MediaState.FAVORITE, false)
                        appContainer.setMediaStateUseCase(deletedId, MediaState.ARCHIVED, false)
                        appContainer.setMediaStateUseCase(deletedId, MediaState.RECYCLE_BIN, false)
                        appContainer.removeMediaFromVaultUseCase(deletedId)
                    }
                }
                Toast.makeText(context, "Deleted from device", Toast.LENGTH_SHORT).show()
                onBack()
            }
        } else {
            if (pendingMoveDeleteCount > 0) {
                appContainer.mediaClipboard.clear()
                Toast.makeText(context, "Copied to $pendingMoveDest (original kept)", Toast.LENGTH_SHORT).show()
                pendingMoveDeleteCount = 0
                pendingMoveDest = ""
            }
            pendingDeleteItem = null
        }
    }

    fun executePermanentDelete(item: MediaItem) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            pendingDeleteItem = item
            runCatching {
                val pendingIntent = MediaStore.createDeleteRequest(context.contentResolver, listOf(item.uri))
                deleteRequestLauncher.launch(IntentSenderRequest.Builder(pendingIntent.intentSender).build())
            }.onFailure {
                scope.launch {
                    val deleted = appContainer.permanentlyDeleteMediaUseCase(item.uri)
                    if (deleted) {
                        appContainer.setMediaStateUseCase(item.id, MediaState.FAVORITE, false)
                        appContainer.setMediaStateUseCase(item.id, MediaState.ARCHIVED, false)
                        appContainer.setMediaStateUseCase(item.id, MediaState.RECYCLE_BIN, false)
                        appContainer.removeMediaFromVaultUseCase(item.id)
                    }
                    Toast.makeText(
                        context,
                        if (deleted) "Deleted from device" else "Unable to delete this file",
                        Toast.LENGTH_SHORT,
                    ).show()
                    pendingDeleteItem = null
                    if (deleted) onBack()
                }
            }
        } else {
            scope.launch {
                val deleted = appContainer.permanentlyDeleteMediaUseCase(item.uri)
                if (deleted) {
                    appContainer.setMediaStateUseCase(item.id, MediaState.FAVORITE, false)
                    appContainer.setMediaStateUseCase(item.id, MediaState.ARCHIVED, false)
                    appContainer.setMediaStateUseCase(item.id, MediaState.RECYCLE_BIN, false)
                    appContainer.removeMediaFromVaultUseCase(item.id)
                }
                Toast.makeText(
                    context,
                    if (deleted) "Deleted from device" else "Unable to delete this file",
                    Toast.LENGTH_SHORT,
                ).show()
                pendingDeleteItem = null
                if (deleted) onBack()
            }
        }
    }

    val sessionItems = appContainer.viewerSession.items
    val hasInSession = remember(sessionItems, currentMediaId) { sessionItems.any { it.id == currentMediaId } }
    val recentMedia = if (hasInSession) {
        emptyList()
    } else {
        val loaded by appContainer.getRecentMediaUseCase().collectAsStateWithLifecycle(initialValue = emptyList())
        loaded
    }
    val sourceMedia = if (hasInSession) sessionItems else recentMedia

    // Preload adjacent photos smoothly without loading the entire collection into memory.
    LaunchedEffect(currentMediaId, sourceMedia.size) {
        val index = sourceMedia.indexOfFirst { it.id == currentMediaId }
        if (index >= 0) {
            val loader = coil.Coil.imageLoader(context)
            listOfNotNull(
                sourceMedia.getOrNull(index - 1),
                sourceMedia.getOrNull(index + 1),
            ).filter { it.mimeType?.startsWith("video/") != true }.forEach { neighbor ->
                loader.enqueue(
                    coil.request.ImageRequest.Builder(context)
                        .data(neighbor.uri)
                        .build(),
                )
            }
        }
    }

    // Keep ViewerScreen persistent (background, top bar, bottom bar, overflow menu never recreate);
    // only the media content inside ViewerScreen animates on swipe.
    val targetMediaId = currentMediaId
    val itemIndex = sourceMedia.indexOfFirst { it.id == targetMediaId }
    val itemViewModel: ViewerViewModel = viewModel(
        key = "viewer-$targetMediaId",
        factory = ViewerViewModelFactory(targetMediaId, appContainer),
    )
    val itemUiState by itemViewModel.uiState.collectAsStateWithLifecycle()
    val item = sourceMedia.firstOrNull { it.id == targetMediaId } ?: itemUiState.item
    ViewerScreen(
        uiState = itemUiState,
        onEvent = itemViewModel::onEvent,
        onBack = onBack,
        onDetails = { onDetails(targetMediaId) },
        onShare = { item?.let { shareMediaWithSystemSheet(context, it) } },
        onEdit = { onEdit(targetMediaId) },
        onUseAs = { onUseAs(targetMediaId) },
        onAddTo = { onAddTo(targetMediaId) },
        onCopy = {
                item?.let {
                    appContainer.mediaClipboard.copy(it.uri)
                    Toast.makeText(context, "Copied! Use overflow menu → Paste to choose a folder.", Toast.LENGTH_SHORT).show()
                }
            },
            onCut = {
                item?.let {
                    appContainer.mediaClipboard.cut(it.uri)
                    Toast.makeText(context, "Cut! Use overflow menu → Paste to move to a folder.", Toast.LENGTH_SHORT).show()
                }
            },
            pasteCount = pendingClipboard?.sources?.size ?: 0,
            pasteIsCut = pendingClipboard?.cut == true,
            onPaste = {
                if (pendingClipboard != null) {
                    showPasteDialog = true
                }
            },
            onPermanentDelete = {
                item?.let { target ->
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        executePermanentDelete(target)
                    } else {
                        pendingDeleteItem = target
                    }
                }
            },
            onBackUpToDrive = {
                item?.let { target ->
                    val prefs = appContainer.backupPreferencesRepository.current()
                    if (!appContainer.cloudAuthRepository.account.value.isConnected) {
                        Toast.makeText(context, "Connect Google Drive in Settings → Cloud Backup first.", Toast.LENGTH_LONG).show()
                    } else if (!prefs.enabled) {
                        Toast.makeText(context, "Enable Cloud Backup in Settings → Cloud Backup first.", Toast.LENGTH_LONG).show()
                    } else {
                        scope.launch {
                            val queued = appContainer.queueMediaBackupUseCase(listOf(target))
                            if (queued > 0) {
                                com.bytecoder.galleria.data.worker.CloudBackupWorker.enqueueImmediate(context, prefs)
                                Toast.makeText(context, "Queued ${target.displayName} for Google Drive backup", Toast.LENGTH_SHORT).show()
                            } else {
                                Toast.makeText(context, "${target.displayName} is already backed up", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                }
            },
            onArchive = {
                scope.launch {
                    val archivedList = appContainer.getMediaStateCollectionUseCase(MediaState.ARCHIVED)
                        .firstOrNull().orEmpty()
                    val currentlyArchived = archivedList.any { it.id == targetMediaId }
                    appContainer.setMediaStateUseCase(targetMediaId, MediaState.ARCHIVED, !currentlyArchived)
                    Toast.makeText(
                        context,
                        if (currentlyArchived) "Unarchived" else "Moved to Archive",
                        Toast.LENGTH_SHORT,
                    ).show()
                    if (!currentlyArchived) onBack()
                }
            },
            onMoveToBin = {
                scope.launch {
                    val binList = appContainer.getMediaStateCollectionUseCase(MediaState.RECYCLE_BIN)
                        .firstOrNull().orEmpty()
                    val inBin = binList.any { it.id == targetMediaId }
                    appContainer.setMediaStateUseCase(targetMediaId, MediaState.RECYCLE_BIN, !inBin)
                    Toast.makeText(
                        context,
                        if (inBin) "Restored from Recycle Bin" else "Moved to Recycle Bin",
                        Toast.LENGTH_SHORT,
                    ).show()
                    if (!inBin) onBack()
                }
            },
            onToggleVault = {
                scope.launch {
                    val vaultIds = appContainer.observeVaultMediaUseCase().firstOrNull().orEmpty()
                    val inVault = targetMediaId in vaultIds
                    if (inVault) {
                        appContainer.removeMediaFromVaultUseCase(targetMediaId)
                        Toast.makeText(context, "Removed from Vault", Toast.LENGTH_SHORT).show()
                    } else {
                        appContainer.addMediaToVaultUseCase(targetMediaId)
                        Toast.makeText(context, "Moved to Vault", Toast.LENGTH_SHORT).show()
                        onBack()
                    }
                }
            },
            isArchived = appContainer.getMediaStateCollectionUseCase(MediaState.ARCHIVED)
                .collectAsStateWithLifecycle(initialValue = emptyList()).value.any { it.id == targetMediaId },
            isInRecycleBin = appContainer.getMediaStateCollectionUseCase(MediaState.RECYCLE_BIN)
                .collectAsStateWithLifecycle(initialValue = emptyList()).value.any { it.id == targetMediaId },
            isInVault = targetMediaId in appContainer.observeVaultMediaUseCase()
                .collectAsStateWithLifecycle(initialValue = emptySet()).value,
            smartAlbumCategories = appContainer.smartAlbumRepository.observeCategoriesForMedia(targetMediaId)
                .collectAsStateWithLifecycle(initialValue = emptyList()).value,
            onRemoveFromSmartAlbum = { category ->
                scope.launch {
                    appContainer.smartAlbumRepository.removeFromCategory(targetMediaId, category)
                    Toast.makeText(
                        context,
                        "Removed from ${category.displayName} (original kept)",
                        Toast.LENGTH_SHORT,
                    ).show()
                }
            },
        currentItem = item,
        positionLabel = if (itemIndex >= 0) "${itemIndex + 1} of ${sourceMedia.size}" else null,
        swipeDirection = swipeDirection,
        onPrevious = if (itemIndex > 0) ({
            swipeDirection = -1
            currentMediaId = sourceMedia[itemIndex - 1].id
        }) else null,
        onNext = if (itemIndex >= 0 && itemIndex < sourceMedia.lastIndex) ({
            swipeDirection = 1
            currentMediaId = sourceMedia[itemIndex + 1].id
        }) else null,
    )

    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
        pendingDeleteItem?.let { item ->
            AlertDialog(
                onDismissRequest = { pendingDeleteItem = null },
                title = { Text("Delete from device?") },
                text = { Text("Permanently delete \"${item.displayName}\"? This action cannot be undone.") },
                confirmButton = {
                    Button(onClick = { executePermanentDelete(item) }) {
                        Text("Delete permanently")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { pendingDeleteItem = null }) {
                        Text("Cancel")
                    }
                },
            )
        }
    }

    if (showPasteDialog && pendingClipboard != null) {
        val op = pendingClipboard!!
        val presetFolders = remember { listOf("Pictures", "Pictures/Galleria", "DCIM/Camera", "Download") }
        AlertDialog(
            onDismissRequest = { if (!isPasting) showPasteDialog = false },
            title = { Text(if (op.cut) "Move to folder" else "Copy to folder") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Choose a destination folder for ${op.sources.size} item(s):",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        presetFolders.forEach { folder ->
                            SuggestionChip(
                                onClick = { pasteFolderInput = folder },
                                label = { Text(folder) },
                            )
                        }
                    }
                    OutlinedTextField(
                        value = pasteFolderInput,
                        onValueChange = { pasteFolderInput = it },
                        label = { Text("Folder path") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = pasteFolderInput.isNotBlank() && !isPasting,
                    onClick = {
                        val dest = pasteFolderInput.trim()
                        isPasting = true
                        scope.launch {
                            if (op.cut) {
                                val copiedUris = mutableListOf<android.net.Uri>()
                                val needsPromptDelete = mutableListOf<android.net.Uri>()
                                var movedSilently = 0
                                op.sources.forEach { uri ->
                                    val copied = appContainer.copyMediaToFolderUseCase(uri, dest)
                                    if (copied != null) {
                                        copiedUris += uri
                                        val deleted = appContainer.permanentlyDeleteMediaUseCase(uri)
                                        if (deleted) {
                                            movedSilently += 1
                                        } else {
                                            needsPromptDelete += uri
                                        }
                                    }
                                }
                                isPasting = false
                                showPasteDialog = false
                                when {
                                    needsPromptDelete.isNotEmpty() && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R -> {
                                        pendingMoveDeleteCount = copiedUris.size
                                        pendingMoveDest = dest
                                        runCatching {
                                            val pendingIntent = MediaStore.createDeleteRequest(context.contentResolver, needsPromptDelete)
                                            deleteRequestLauncher.launch(IntentSenderRequest.Builder(pendingIntent.intentSender).build())
                                        }.onFailure {
                                            pendingMoveDeleteCount = 0
                                            pendingMoveDest = ""
                                            appContainer.mediaClipboard.clear()
                                            Toast.makeText(context, "Copied to $dest (original kept)", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                    movedSilently > 0 -> {
                                        appContainer.mediaClipboard.clear()
                                        Toast.makeText(context, "Moved $movedSilently item(s) to $dest", Toast.LENGTH_SHORT).show()
                                        onBack()
                                    }
                                    copiedUris.isNotEmpty() -> {
                                        appContainer.mediaClipboard.clear()
                                        Toast.makeText(context, "Copied ${copiedUris.size} item(s) to $dest (original kept)", Toast.LENGTH_SHORT).show()
                                    }
                                    else -> {
                                        Toast.makeText(context, "Unable to move file", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            } else {
                                var succeeded = 0
                                op.sources.forEach { uri ->
                                    if (appContainer.copyMediaToFolderUseCase(uri, dest) != null) succeeded += 1
                                }
                                isPasting = false
                                showPasteDialog = false
                                if (succeeded > 0) {
                                    appContainer.mediaClipboard.clear()
                                    Toast.makeText(context, "Copied $succeeded item(s) to $dest", Toast.LENGTH_SHORT).show()
                                } else {
                                    Toast.makeText(context, "Unable to copy file", Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                    },
                ) {
                    Text(if (isPasting) "Working…" else if (op.cut) "Move here" else "Copy here")
                }
            },
            dismissButton = {
                TextButton(enabled = !isPasting, onClick = { showPasteDialog = false }) {
                    Text("Cancel")
                }
            },
        )
    }
}

@Composable
fun ViewerScreen(
    uiState: ViewerUiState,
    onEvent: (ViewerEvent) -> Unit,
    onBack: () -> Unit,
    onDetails: () -> Unit,
    onShare: () -> Unit,
    onEdit: () -> Unit,
    onUseAs: () -> Unit,
    onAddTo: () -> Unit,
    onCopy: () -> Unit = {},
    onCut: () -> Unit = {},
    pasteCount: Int = 0,
    pasteIsCut: Boolean = false,
    onPaste: () -> Unit = {},
    onPermanentDelete: () -> Unit = {},
    onBackUpToDrive: (() -> Unit)? = null,
    onToggleVault: (() -> Unit)? = null,
    isArchived: Boolean = false,
    isInRecycleBin: Boolean = false,
    isInVault: Boolean = false,
    smartAlbumCategories: List<com.bytecoder.galleria.domain.model.SmartAlbumCategory> = emptyList(),
    onRemoveFromSmartAlbum: ((com.bytecoder.galleria.domain.model.SmartAlbumCategory) -> Unit)? = null,
    swipeDirection: Int = 1,
    onArchive: (() -> Unit)? = null,
    onMoveToBin: (() -> Unit)? = null,
    currentItem: MediaItem? = null,
    positionLabel: String? = null,
    onPrevious: (() -> Unit)? = null,
    onNext: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val activeItem = currentItem ?: uiState.item
    val favoriteScale by animateFloatAsState(if (uiState.isFavorite) 1.18f else 1f, animationSpec = spring(), label = "favoriteScale")
    val headerDateTime = remember(activeItem?.dateAddedSeconds, uiState.title) {
        val ts = activeItem?.dateAddedSeconds ?: 0L
        if (ts > 0L) {
            val date = Date(ts * 1000L)
            val dateStr = SimpleDateFormat("d MMM", Locale.getDefault()).format(date)
            val timeStr = SimpleDateFormat("h:mm a", Locale.getDefault()).format(date).lowercase(Locale.getDefault())
            dateStr to timeStr
        } else {
            uiState.title to positionLabel.orEmpty()
        }
    }
    var imageScale by remember { mutableStateOf(1f) }
    var imageOffsetX by remember { mutableStateOf(0f) }
    var imageOffsetY by remember { mutableStateOf(0f) }
    var chromeVisible by remember { mutableStateOf(true) }
    var swipeDistanceX by remember { mutableStateOf(0f) }
    var swipeDistanceY by remember { mutableStateOf(0f) }
    var swipeTriggered by remember { mutableStateOf(false) }
    var overflowExpanded by remember { mutableStateOf(false) }

    val density = LocalDensity.current
    val configuration = LocalConfiguration.current
    val screenWidthPx = with(density) { configuration.screenWidthDp.dp.toPx() }
    val screenHeightPx = with(density) { configuration.screenHeightDp.dp.toPx() }
    val currentOnNext by androidx.compose.runtime.rememberUpdatedState(onNext)
    val currentOnPrevious by androidx.compose.runtime.rememberUpdatedState(onPrevious)
    val currentOnBack by androidx.compose.runtime.rememberUpdatedState(onBack)
    val currentOnDetails by androidx.compose.runtime.rememberUpdatedState(onDetails)
    var lastSwipeTimeMs by remember { mutableLongStateOf(0L) }

    fun triggerSwipeNext() {
        val now = System.currentTimeMillis()
        if (now - lastSwipeTimeMs < 320L) return
        val callback = currentOnNext ?: return
        lastSwipeTimeMs = now
        callback()
    }

    fun triggerSwipePrevious() {
        val now = System.currentTimeMillis()
        if (now - lastSwipeTimeMs < 320L) return
        val callback = currentOnPrevious ?: return
        lastSwipeTimeMs = now
        callback()
    }

    LaunchedEffect(activeItem?.id) {
        imageScale = 1f
        imageOffsetX = 0f
        imageOffsetY = 0f
        swipeDistanceX = 0f
        swipeDistanceY = 0f
        swipeTriggered = false
        overflowExpanded = false
    }

    val transformState = rememberTransformableState { zoomChange, panChange, _ ->
        val atFitScale = imageScale <= 1.05f
        if (!atFitScale || zoomChange != 1f) {
            imageScale = (imageScale * zoomChange).coerceIn(1f, 10f)
            if (imageScale <= 1.01f) {
                imageScale = 1f
                imageOffsetX = 0f
                imageOffsetY = 0f
            } else {
                val maxOffsetX = ((imageScale - 1f) * screenWidthPx / 2f).coerceAtLeast(0f)
                val maxOffsetY = ((imageScale - 1f) * screenHeightPx / 2f).coerceAtLeast(0f)
                imageOffsetX = (imageOffsetX + panChange.x * 2.2f).coerceIn(-maxOffsetX, maxOffsetX)
                imageOffsetY = (imageOffsetY + panChange.y * 2.2f).coerceIn(-maxOffsetY, maxOffsetY)
            }
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black),
    ) {
        // Media-only swipe transition: background, top bar, bottom bar, and menus stay persistent.
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            androidx.compose.animation.AnimatedContent(
                targetState = activeItem,
                contentKey = { it?.id ?: -1L },
                transitionSpec = {
                    val spec = tween<androidx.compose.ui.unit.IntOffset>(
                        durationMillis = 220,
                        easing = androidx.compose.animation.core.FastOutSlowInEasing,
                    )
                    val fadeSpec = tween<Float>(
                        durationMillis = 200,
                        easing = androidx.compose.animation.core.FastOutSlowInEasing,
                    )
                    if (swipeDirection >= 0) {
                        (slideInHorizontally(animationSpec = spec) { it } + fadeIn(animationSpec = fadeSpec)) togetherWith
                            (slideOutHorizontally(animationSpec = spec) { -it } + fadeOut(animationSpec = fadeSpec))
                    } else {
                        (slideInHorizontally(animationSpec = spec) { -it } + fadeIn(animationSpec = fadeSpec)) togetherWith
                            (slideOutHorizontally(animationSpec = spec) { it } + fadeOut(animationSpec = fadeSpec))
                    }
                },
                label = "viewerMediaContentOnly",
            ) { displayedItem ->
                if (displayedItem != null) {
                    if (displayedItem.mimeType?.startsWith("video/") == true) {
                        VideoPreview(
                            displayedItem.uri,
                            Modifier
                                .fillMaxSize()
                                .pointerInput(displayedItem.id) { detectTapGestures(onTap = { chromeVisible = !chromeVisible }) },
                            chromeVisible = chromeVisible,
                            onPrevious = ::triggerSwipePrevious.takeIf { onPrevious != null },
                            onNext = ::triggerSwipeNext.takeIf { onNext != null },
                            onBack = currentOnBack,
                            onDetails = currentOnDetails,
                        )
                    } else {
                        AsyncImage(
                            model = displayedItem.uri,
                            contentDescription = displayedItem.displayName,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    scaleX = imageScale
                                    scaleY = imageScale
                                    translationX = imageOffsetX
                                    translationY = imageOffsetY
                                }
                                .transformable(transformState)
                                .pointerInput(displayedItem.id, imageScale) {
                                    if (imageScale > 1.05f) {
                                        detectDragGestures { change, dragAmount ->
                                            change.consume()
                                            val maxOffsetX = ((imageScale - 1f) * screenWidthPx / 2f).coerceAtLeast(0f)
                                            val maxOffsetY = ((imageScale - 1f) * screenHeightPx / 2f).coerceAtLeast(0f)
                                            imageOffsetX = (imageOffsetX + dragAmount.x * 1.5f).coerceIn(-maxOffsetX, maxOffsetX)
                                            imageOffsetY = (imageOffsetY + dragAmount.y * 1.5f).coerceIn(-maxOffsetY, maxOffsetY)
                                        }
                                    } else {
                                        var dx = 0f
                                        var dy = 0f
                                        detectDragGestures(
                                            onDragStart = { dx = 0f; dy = 0f },
                                            onDrag = { change, amount ->
                                                change.consume()
                                                dx += amount.x
                                                dy += amount.y
                                            },
                                            onDragEnd = {
                                                val h = kotlin.math.abs(dx)
                                                val v = kotlin.math.abs(dy)
                                                when {
                                                    h > 100f && h > v -> if (dx < 0f) triggerSwipeNext() else triggerSwipePrevious()
                                                    v > 120f && v > h -> if (dy > 0f) currentOnBack() else currentOnDetails()
                                                }
                                                dx = 0f
                                                dy = 0f
                                            },
                                            onDragCancel = { dx = 0f; dy = 0f },
                                        )
                                    }
                                }
                                .pointerInput(displayedItem.id) {
                                    detectTapGestures(
                                        onDoubleTap = {
                                            imageScale = if (imageScale > 1f) 1f else 2.5f
                                            imageOffsetX = 0f
                                            imageOffsetY = 0f
                                        },
                                        onTap = { chromeVisible = !chromeVisible },
                                    )
                                },
                            contentScale = ContentScale.Fit,
                        )
                    }
                } else {
                    Text(
                        text = if (uiState.isLoading) "Loading media…" else "Media unavailable",
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White,
                    )
                }
            }
        }

        // Top Transparent Overlay (Google Photos style gradient)
        AnimatedVisibility(
            visible = chromeVisible,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(180)),
            modifier = Modifier.align(Alignment.TopCenter),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Black.copy(alpha = 0.7f), Color.Transparent),
                        ),
                    )
                    .statusBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = Color.White,
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = headerDateTime.first,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (headerDateTime.second.isNotBlank()) {
                            Text(
                                text = headerDateTime.second,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.8f),
                                maxLines = 1,
                            )
                        }
                    }
                    IconButton(onClick = { onEvent(ViewerEvent.ToggleFavorite) }) {
                        Icon(
                            imageVector = if (uiState.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = "Favorite",
                            tint = if (uiState.isFavorite) Color(0xFFFF5252) else Color.White,
                            modifier = Modifier.graphicsLayer { scaleX = favoriteScale; scaleY = favoriteScale },
                        )
                    }
                    Box {
                        IconButton(onClick = { overflowExpanded = true }) {
                            Icon(
                                Icons.Default.MoreVert,
                                contentDescription = "More options",
                                tint = Color.White,
                            )
                        }
                        DropdownMenu(
                            expanded = overflowExpanded,
                            onDismissRequest = { overflowExpanded = false },
                            modifier = Modifier.background(Color(0xFF1F2224)),
                        ) {
                            DropdownMenuItem(
                                text = { Text("File details", color = Color.White) },
                                onClick = { overflowExpanded = false; onDetails() },
                                leadingIcon = { Icon(Icons.Default.Info, null, tint = Color.White) },
                            )
                            HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
                            DropdownMenuItem(
                                text = { Text("Copy", color = Color.White) },
                                onClick = { overflowExpanded = false; onCopy() },
                                leadingIcon = { Icon(Icons.Default.ContentCopy, null, tint = Color.White) },
                            )
                            DropdownMenuItem(
                                text = { Text("Cut", color = Color.White) },
                                onClick = { overflowExpanded = false; onCut() },
                                leadingIcon = { Icon(Icons.Default.ContentCut, null, tint = Color.White) },
                            )
                            if (pasteCount > 0) {
                                DropdownMenuItem(
                                    text = { Text(if (pasteIsCut) "Paste (Move $pasteCount)" else "Paste (Copy $pasteCount)", color = Color.White) },
                                    onClick = { overflowExpanded = false; onPaste() },
                                    leadingIcon = { Icon(Icons.Default.ContentPaste, null, tint = Color.White) },
                                )
                            }
                            HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        if (uiState.isFavorite) "Remove from Favorites" else "Add to Favorites",
                                        color = Color.White,
                                    )
                                },
                                onClick = {
                                    overflowExpanded = false
                                    onEvent(ViewerEvent.ToggleFavorite)
                                    Toast.makeText(
                                        context,
                                        if (uiState.isFavorite) "Removed from Favorites" else "Added to Favorites",
                                        Toast.LENGTH_SHORT,
                                    ).show()
                                },
                                leadingIcon = {
                                    Icon(
                                        if (uiState.isFavorite) Icons.Default.FavoriteBorder else Icons.Default.Favorite,
                                        null,
                                        tint = Color.White,
                                    )
                                },
                            )
                            DropdownMenuItem(
                                text = { Text(if (isArchived) "Unarchive" else "Archive", color = Color.White) },
                                onClick = {
                                    overflowExpanded = false
                                    if (onArchive != null) {
                                        onArchive()
                                    } else {
                                        onEvent(ViewerEvent.Archive)
                                        Toast.makeText(context, "Moved to Archive", Toast.LENGTH_SHORT).show()
                                        onBack()
                                    }
                                },
                                leadingIcon = {
                                    Icon(
                                        if (isArchived) Icons.Default.Unarchive else Icons.Default.Archive,
                                        null,
                                        tint = Color.White,
                                    )
                                },
                            )
                            onToggleVault?.let { callback ->
                                DropdownMenuItem(
                                    text = { Text(if (isInVault) "Remove from Vault" else "Move to Vault", color = Color.White) },
                                    onClick = { overflowExpanded = false; callback() },
                                    leadingIcon = {
                                        Icon(
                                            if (isInVault) Icons.Default.LockOpen else Icons.Default.Lock,
                                            null,
                                            tint = Color.White,
                                        )
                                    },
                                )
                            }
                            DropdownMenuItem(
                                text = { Text(if (isInRecycleBin) "Restore from Recycle Bin" else "Move to Recycle Bin", color = Color.White) },
                                onClick = {
                                    overflowExpanded = false
                                    if (onMoveToBin != null) {
                                        onMoveToBin()
                                    } else {
                                        onEvent(ViewerEvent.MoveToRecycleBin)
                                        Toast.makeText(context, "Moved to Recycle Bin", Toast.LENGTH_SHORT).show()
                                        onBack()
                                    }
                                },
                                leadingIcon = {
                                    Icon(
                                        if (isInRecycleBin) Icons.Default.RestoreFromTrash else Icons.Default.Delete,
                                        null,
                                        tint = Color.White,
                                    )
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Use as", color = Color.White) },
                                onClick = { overflowExpanded = false; onUseAs() },
                                leadingIcon = { Icon(Icons.AutoMirrored.Filled.OpenInNew, null, tint = Color.White) },
                            )
                            onBackUpToDrive?.let { callback ->
                                DropdownMenuItem(
                                    text = { Text("Back up to Google Drive", color = Color.White) },
                                    onClick = { overflowExpanded = false; callback() },
                                    leadingIcon = { Icon(Icons.Default.CloudUpload, null, tint = Color.White) },
                                )
                            }
                            if (smartAlbumCategories.isNotEmpty() && onRemoveFromSmartAlbum != null) {
                                smartAlbumCategories.forEach { category ->
                                    DropdownMenuItem(
                                        text = { Text("Remove from ${category.displayName}", color = Color.White) },
                                        onClick = {
                                            overflowExpanded = false
                                            onRemoveFromSmartAlbum(category)
                                        },
                                        leadingIcon = { Icon(Icons.Default.RemoveCircleOutline, null, tint = Color.White) },
                                    )
                                }
                            }
                            HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
                            DropdownMenuItem(
                                text = { Text("Delete from device", color = Color(0xFFFF6B6B)) },
                                onClick = { overflowExpanded = false; onPermanentDelete() },
                                leadingIcon = { Icon(Icons.Default.DeleteForever, null, tint = Color(0xFFFF6B6B)) },
                            )
                        }
                    }
                }
            }
        }

        // Bottom Transparent Action Bar (Reference UI - 4 Clean Actions: Share, Edit, Add to, Bin)
        AnimatedVisibility(
            visible = chromeVisible,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(180)),
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.85f)),
                        ),
                    )
                    .navigationBarsPadding()
                    .padding(vertical = 12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ViewerAction(Icons.Default.Share, "Share", onClick = onShare)
                    ViewerAction(Icons.Default.Tune, "Edit", onClick = onEdit)
                    ViewerAction(Icons.Default.Add, "Add to", onClick = onAddTo)
                    ViewerAction(
                        Icons.Default.Delete,
                        "Bin",
                        onClick = {
                            if (onMoveToBin != null) {
                                onMoveToBin()
                            } else {
                                onEvent(ViewerEvent.MoveToRecycleBin)
                                Toast.makeText(context, "Moved to Recycle Bin", Toast.LENGTH_SHORT).show()
                                onBack()
                            }
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun VideoPreview(
    uri: android.net.Uri,
    modifier: Modifier,
    chromeVisible: Boolean,
    onPrevious: (() -> Unit)?,
    onNext: (() -> Unit)?,
    onBack: () -> Unit,
    onDetails: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var durationMs by remember { mutableLongStateOf(0L) }
    var isPlaying by remember { mutableStateOf(false) }
    var isMuted by remember { mutableStateOf(false) }
    var isLooping by remember { mutableStateOf(false) }
    var speed by remember { mutableFloatStateOf(1.0f) }
    var seekNotice by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf(false) }

    val exoPlayer = remember(context) {
        ExoPlayer.Builder(context).build().apply {
            playWhenReady = true
        }
    }

    LaunchedEffect(exoPlayer, uri) {
        error = false
        durationMs = 0L
        exoPlayer.setMediaItem(Media3MediaItem.fromUri(uri))
        exoPlayer.prepare()
        exoPlayer.playWhenReady = true
    }

    LaunchedEffect(seekNotice) {
        if (seekNotice != null) {
            delay(1000L)
            seekNotice = null
        }
    }

    DisposableEffect(exoPlayer, lifecycleOwner) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY) {
                    durationMs = exoPlayer.duration.coerceAtLeast(0L)
                } else if (playbackState == Player.STATE_ENDED && !isLooping) {
                    isPlaying = false
                }
            }

            override fun onPlayerError(playerError: PlaybackException) {
                error = true
                isPlaying = false
            }
        }
        val lifecycleObserver = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) {
                exoPlayer.pause()
            }
        }
        exoPlayer.addListener(listener)
        lifecycleOwner.lifecycle.addObserver(lifecycleObserver)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(lifecycleObserver)
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    val latestOnNext by androidx.compose.runtime.rememberUpdatedState(onNext)
    val latestOnPrevious by androidx.compose.runtime.rememberUpdatedState(onPrevious)
    val latestOnBack by androidx.compose.runtime.rememberUpdatedState(onBack)
    val latestOnDetails by androidx.compose.runtime.rememberUpdatedState(onDetails)

    Box(
        modifier
            .pointerInput(uri) {
                var distanceX = 0f
                var distanceY = 0f
                var triggered = false
                detectDragGestures(
                    onDragStart = {
                        distanceX = 0f
                        distanceY = 0f
                        triggered = false
                    },
                    onDrag = { change, amount ->
                        change.consume()
                        distanceX += amount.x
                        distanceY += amount.y
                    },
                    onDragEnd = {
                        if (!triggered) {
                            val horizontal = kotlin.math.abs(distanceX)
                            val vertical = kotlin.math.abs(distanceY)
                            when {
                                horizontal > 120f && horizontal > vertical -> {
                                    triggered = true
                                    if (distanceX < 0f) latestOnNext?.invoke() else latestOnPrevious?.invoke()
                                }
                                vertical > 120f && vertical > horizontal -> {
                                    triggered = true
                                    if (distanceY > 0f) latestOnBack() else latestOnDetails()
                                }
                            }
                        }
                        distanceX = 0f
                        distanceY = 0f
                    },
                    onDragCancel = {
                        distanceX = 0f
                        distanceY = 0f
                        triggered = false
                    },
                )
            }
            .pointerInput(exoPlayer, durationMs) {
                detectTapGestures(
                    onDoubleTap = { offset ->
                        val cur = exoPlayer.currentPosition
                        if (offset.x < size.width / 2) {
                            exoPlayer.seekTo((cur - 10_000L).coerceAtLeast(0L))
                            seekNotice = "-10s"
                        } else {
                            val max = if (durationMs > 0L) durationMs else Long.MAX_VALUE
                            exoPlayer.seekTo((cur + 10_000L).coerceAtMost(max))
                            seekNotice = "+10s"
                        }
                    },
                )
            },
    ) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                PlayerView(ctx).apply {
                    useController = false
                    player = exoPlayer
                }
            },
            update = { view ->
                if (view.player !== exoPlayer) {
                    view.player = exoPlayer
                }
            },
        )

        seekNotice?.let { notice ->
            Surface(
                modifier = Modifier.align(Alignment.Center),
                shape = RoundedCornerShape(16.dp),
                color = Color.Black.copy(alpha = 0.75f),
            ) {
                Text(
                    text = notice,
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                )
            }
        }

        if (error) {
            Text(
                text = "Unable to play this video",
                style = MaterialTheme.typography.bodyLarge,
                color = Color.White,
                modifier = Modifier.align(Alignment.Center),
            )
        } else {
            AnimatedVisibility(
                visible = chromeVisible,
                enter = fadeIn(tween(180)),
                exit = fadeOut(tween(180)),
                modifier = Modifier.align(Alignment.BottomCenter),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.85f)),
                            ),
                        )
                        .padding(bottom = 76.dp)
                        .padding(horizontal = 16.dp),
                ) {
                    VideoControls(
                        exoPlayer = exoPlayer,
                        durationMs = durationMs,
                        isPlaying = isPlaying,
                        isMuted = isMuted,
                        isLooping = isLooping,
                        speed = speed,
                        onTogglePlay = {
                            if (exoPlayer.isPlaying) {
                                exoPlayer.pause()
                            } else {
                                if (exoPlayer.playbackState == Player.STATE_ENDED) {
                                    exoPlayer.seekTo(0L)
                                }
                                exoPlayer.play()
                            }
                        },
                        onToggleMute = {
                            isMuted = !isMuted
                            exoPlayer.volume = if (isMuted) 0f else 1f
                        },
                        onToggleLoop = {
                            isLooping = !isLooping
                            exoPlayer.repeatMode = if (isLooping) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
                        },
                        onCycleSpeed = {
                            speed = when (speed) { 1.0f -> 1.5f; 1.5f -> 2.0f; 2.0f -> 0.5f; else -> 1.0f }
                            exoPlayer.setPlaybackSpeed(speed)
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun VideoControls(
    exoPlayer: ExoPlayer,
    durationMs: Long,
    isPlaying: Boolean,
    isMuted: Boolean,
    isLooping: Boolean,
    speed: Float,
    onTogglePlay: () -> Unit,
    onToggleMute: () -> Unit,
    onToggleLoop: () -> Unit,
    onCycleSpeed: () -> Unit,
) {
    var positionMs by remember { mutableLongStateOf(0L) }
    var isSeeking by remember { mutableStateOf(false) }

    LaunchedEffect(exoPlayer, isPlaying, isSeeking) {
        while (true) {
            if (!isSeeking) {
                positionMs = exoPlayer.currentPosition.coerceAtLeast(0L)
            }
            if (!isPlaying) break
            delay(250L)
        }
    }

    Column(Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) {
        Slider(
            value = if (durationMs > 0L) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f,
            onValueChange = { value ->
                isSeeking = true
                positionMs = (value * durationMs).toLong()
            },
            onValueChangeFinished = {
                exoPlayer.seekTo(positionMs)
                isSeeking = false
            },
            modifier = Modifier.fillMaxWidth().height(28.dp),
            colors = SliderDefaults.colors(
                thumbColor = Color.White,
                activeTrackColor = Color.White,
                inactiveTrackColor = Color.White.copy(alpha = 0.35f),
            ),
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onTogglePlay) {
                Icon(
                    imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = if (isPlaying) "Pause" else "Play",
                    tint = Color.White,
                )
            }
            Text(
                text = "${formatVideoTime(positionMs)} / ${formatVideoTime(durationMs)}",
                style = MaterialTheme.typography.labelMedium,
                color = Color.White,
            )
            Spacer(Modifier.weight(1f))
            TextButton(onClick = onToggleMute) {
                Text(if (isMuted) "Muted" else "Sound", color = Color.White)
            }
            TextButton(onClick = onToggleLoop) {
                Text(if (isLooping) "Loop: On" else "Loop: Off", color = Color.White)
            }
            TextButton(onClick = onCycleSpeed) {
                Text("${speed}x", color = Color.White)
            }
        }
    }
}

private fun formatVideoTime(milliseconds: Long): String {
    val totalSeconds = (milliseconds / 1000L).coerceAtLeast(0L)
    return "%d:%02d".format(totalSeconds / 60L, totalSeconds % 60L)
}

@Composable
private fun ViewerAction(
    icon: ImageVector,
    label: String,
    tint: Color = Color.White,
    onClick: () -> Unit,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        IconButton(onClick = onClick) {
            Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(24.dp))
        }
        Text(label, style = MaterialTheme.typography.labelSmall, color = tint)
    }
}
