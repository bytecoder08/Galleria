package com.bytecoder.galleria.core.ui.components

import android.Manifest
import android.app.Activity
import android.os.Build
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bytecoder.galleria.core.di.AppContainer
import com.bytecoder.galleria.core.permissions.MediaPermissionManager
import com.bytecoder.galleria.core.ui.util.AppToast
import com.bytecoder.galleria.domain.model.MediaCollection
import com.bytecoder.galleria.domain.model.MediaItem
import com.bytecoder.galleria.domain.repository.MoveMediaResult
import kotlinx.coroutines.launch

class MoveToFolderController internal constructor(
    private val onRequest: (List<MediaItem>) -> Unit,
) {
    fun requestMove(items: List<MediaItem>) {
        if (items.isNotEmpty()) onRequest(items)
    }
}

class MediaFolderMover internal constructor(
    private val onMove: (List<MediaItem>, MediaCollection) -> Unit,
) {
    fun moveToDestination(items: List<MediaItem>, destination: MediaCollection) {
        if (items.isNotEmpty()) onMove(items, destination)
    }
}

/**
 * Shared physical file mover for Device Albums.
 *
 * Uses direct MediaStore operations first (which succeed with zero system prompts when
 * MANAGE_MEDIA is granted on API 31+ or when files are app-owned). Falls back to
 * createWriteRequest / createDeleteRequest only when Android raises SecurityException.
 */
@Composable
fun rememberMediaFolderMover(
    appContainer: AppContainer,
    onCompleted: (movedIds: Set<Long>) -> Unit = {},
    onStatusChanged: (isMoving: Boolean, statusMessage: String?, errorMessage: String?) -> Unit = { _, _, _ -> },
): MediaFolderMover {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val manageMediaController = rememberManageMediaAccessController(appContainer, "move files between folders")

    var pendingWriteItems by remember { mutableStateOf<List<MediaItem>>(emptyList()) }
    var pendingWriteDestination by remember { mutableStateOf<MediaCollection?>(null) }
    var pendingWriteMovedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var pendingWriteFailedCount by remember { mutableStateOf(0) }
    var pendingDeleteCopies by remember { mutableStateOf<List<Pair<MediaItem, android.net.Uri>>>(emptyList()) }
    var pendingDeleteDestination by remember { mutableStateOf<MediaCollection?>(null) }
    var pendingDeleteMovedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var pendingDeleteFailedCount by remember { mutableStateOf(0) }
    var awaitingLocationItems by remember { mutableStateOf<List<MediaItem>>(emptyList()) }
    var awaitingLocationDestination by remember { mutableStateOf<MediaCollection?>(null) }

    fun finishMove(destination: MediaCollection, movedIds: Set<Long>, failed: Int) {
        onStatusChanged(false, null, null)
        val message = when {
            movedIds.isEmpty() -> "Could not move selected item(s) to ${destination.title}"
            failed > 0 -> "Moved ${movedIds.size} item(s) to ${destination.title}, failed $failed"
            else -> "Moved ${movedIds.size} item(s) to ${destination.title}"
        }
        if (movedIds.isEmpty() || failed > 0) {
            onStatusChanged(false, null, message)
        } else {
            onStatusChanged(false, message, null)
        }
        AppToast.show(context, message, Toast.LENGTH_SHORT)
        if (movedIds.isNotEmpty()) {
            onCompleted(movedIds)
        }
    }

    val deleteSourceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult(),
    ) { result ->
        val copies = pendingDeleteCopies
        val destination = pendingDeleteDestination
        val alreadyMoved = pendingDeleteMovedIds
        val priorFailed = pendingDeleteFailedCount
        pendingDeleteCopies = emptyList()
        pendingDeleteDestination = null
        pendingDeleteMovedIds = emptySet()
        pendingDeleteFailedCount = 0

        if (destination == null) return@rememberLauncherForActivityResult

        if (result.resultCode == Activity.RESULT_OK) {
            val totalMoved = alreadyMoved + copies.map { it.first.id }
            finishMove(destination, totalMoved, priorFailed)
        } else {
            // User denied deleting the original source files: clean up temporary copies so nothing is duplicated.
            scope.launch {
                copies.forEach { (_, copiedUri) ->
                    runCatching { appContainer.permanentlyDeleteMediaUseCase(copiedUri) }
                }
                val message = if (alreadyMoved.isNotEmpty()) {
                    "Moved ${alreadyMoved.size} item(s) to ${destination.title}, cancelled ${copies.size}"
                } else {
                    "Move cancelled — permission denied"
                }
                onStatusChanged(false, if (alreadyMoved.isNotEmpty()) message else null, if (alreadyMoved.isEmpty()) message else null)
                AppToast.show(context, message, Toast.LENGTH_SHORT)
                if (alreadyMoved.isNotEmpty()) onCompleted(alreadyMoved)
            }
        }
    }

    lateinit var executeMove: (List<MediaItem>, MediaCollection, Boolean, Set<Long>, Int) -> Unit

    val writePermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult(),
    ) { result ->
        val items = pendingWriteItems
        val destination = pendingWriteDestination
        val alreadyMoved = pendingWriteMovedIds
        val priorFailed = pendingWriteFailedCount
        pendingWriteItems = emptyList()
        pendingWriteDestination = null
        pendingWriteMovedIds = emptySet()
        pendingWriteFailedCount = 0

        if (destination == null) return@rememberLauncherForActivityResult

        if (result.resultCode == Activity.RESULT_OK && items.isNotEmpty()) {
            executeMove(items, destination, true, alreadyMoved, priorFailed)
        } else {
            val message = if (alreadyMoved.isNotEmpty()) {
                "Moved ${alreadyMoved.size} item(s) to ${destination.title}, cancelled ${items.size}"
            } else {
                "Move cancelled — permission denied"
            }
            onStatusChanged(false, if (alreadyMoved.isNotEmpty()) message else null, if (alreadyMoved.isEmpty()) message else null)
            AppToast.show(context, message, Toast.LENGTH_SHORT)
            if (alreadyMoved.isNotEmpty()) onCompleted(alreadyMoved)
        }
    }

    val mediaLocationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { _ ->
        val items = awaitingLocationItems
        val destination = awaitingLocationDestination
        awaitingLocationItems = emptyList()
        awaitingLocationDestination = null
        if (items.isNotEmpty() && destination != null) {
            executeMove(items, destination, false, emptySet(), 0)
        }
    }

    fun launchWriteRequest(
        items: List<MediaItem>,
        destination: MediaCollection,
        alreadyMoved: Set<Long>,
        priorFailed: Int,
    ) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            finishMove(destination, alreadyMoved, priorFailed + items.size)
            return
        }
        pendingWriteItems = items
        pendingWriteDestination = destination
        pendingWriteMovedIds = alreadyMoved
        pendingWriteFailedCount = priorFailed
        runCatching {
            val pendingIntent = MediaStore.createWriteRequest(
                context.contentResolver,
                items.map { it.uri },
            )
            writePermissionLauncher.launch(IntentSenderRequest.Builder(pendingIntent.intentSender).build())
        }.onFailure {
            pendingWriteItems = emptyList()
            pendingWriteDestination = null
            pendingWriteMovedIds = emptySet()
            pendingWriteFailedCount = 0
            finishMove(destination, alreadyMoved, priorFailed + items.size)
        }
    }

    fun launchDeleteSourceRequest(
        copies: List<Pair<MediaItem, android.net.Uri>>,
        destination: MediaCollection,
        alreadyMoved: Set<Long>,
        priorFailed: Int,
    ) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            scope.launch {
                copies.forEach { (_, copiedUri) ->
                    runCatching { appContainer.permanentlyDeleteMediaUseCase(copiedUri) }
                }
                finishMove(destination, alreadyMoved, priorFailed + copies.size)
            }
            return
        }
        pendingDeleteCopies = copies
        pendingDeleteDestination = destination
        pendingDeleteMovedIds = alreadyMoved
        pendingDeleteFailedCount = priorFailed
        runCatching {
            val pendingIntent = MediaStore.createDeleteRequest(
                context.contentResolver,
                copies.map { it.first.uri },
            )
            deleteSourceLauncher.launch(IntentSenderRequest.Builder(pendingIntent.intentSender).build())
        }.onFailure {
            pendingDeleteCopies = emptyList()
            pendingDeleteDestination = null
            pendingDeleteMovedIds = emptySet()
            pendingDeleteFailedCount = 0
            scope.launch {
                copies.forEach { (_, copiedUri) ->
                    runCatching { appContainer.permanentlyDeleteMediaUseCase(copiedUri) }
                }
                finishMove(destination, alreadyMoved, priorFailed + copies.size)
            }
        }
    }

    executeMove = { items, destination, isRetryAfterWriteGrant, initialMovedIds, initialFailed ->
        val destPath = destination.path.trim('/')
        if (destPath.isBlank()) {
            val msg = "Destination folder is unavailable"
            onStatusChanged(false, null, msg)
            AppToast.show(context, msg, Toast.LENGTH_SHORT)
        } else {
            onStatusChanged(true, null, null)
            scope.launch {
                val movedIds = initialMovedIds.toMutableSet()
                val permissionNeeded = mutableListOf<MediaItem>()
                val needsSourceDelete = mutableListOf<Pair<MediaItem, android.net.Uri>>()
                var failed = initialFailed

                for (item in items) {
                    when (val result = appContainer.moveMediaToFolderUseCase.withResult(item.uri, destPath)) {
                        is MoveMediaResult.Success -> movedIds += item.id
                        is MoveMediaResult.PermissionRequired -> {
                            if (isRetryAfterWriteGrant) {
                                failed++
                            } else {
                                permissionNeeded += item
                            }
                        }
                        is MoveMediaResult.NeedsSourceDeletePermission -> {
                            needsSourceDelete += item to result.copiedUri
                        }
                        MoveMediaResult.Failed -> failed++
                    }
                }

                when {
                    permissionNeeded.isNotEmpty() -> {
                        launchWriteRequest(permissionNeeded, destination, movedIds, failed)
                    }
                    needsSourceDelete.isNotEmpty() -> {
                        launchDeleteSourceRequest(needsSourceDelete, destination, movedIds, failed)
                    }
                    else -> finishMove(destination, movedIds, failed)
                }
            }
        }
    }

    return remember(context, appContainer) {
        MediaFolderMover { items, destination ->
            manageMediaController.runWithAccessCheck {
                if (MediaPermissionManager.canManageMedia(context) &&
                    !MediaPermissionManager.hasMediaLocationAccess(context)
                ) {
                    awaitingLocationItems = items
                    awaitingLocationDestination = destination
                    mediaLocationLauncher.launch(Manifest.permission.ACCESS_MEDIA_LOCATION)
                } else {
                    executeMove(items, destination, false, emptySet(), 0)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun rememberMoveToFolderController(
    appContainer: AppContainer,
    onCompleted: (movedIds: Set<Long>) -> Unit = {},
): MoveToFolderController {
    var showSheet by remember { mutableStateOf(false) }
    var pendingItems by remember { mutableStateOf<List<MediaItem>>(emptyList()) }

    val albums by appContainer.getAlbumsUseCase()
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val deviceAlbums = remember(albums) {
        albums
            .filter { !it.id.startsWith("custom:") && !it.id.startsWith("ai:") && it.path.isNotBlank() }
            .distinctBy { it.path.trim('/').lowercase() }
    }

    val mover = rememberMediaFolderMover(
        appContainer = appContainer,
        onCompleted = onCompleted,
    )

    if (showSheet) {
        val items = pendingItems
        AppModalBottomSheet(
            title = "Move to device folder",
            onDismissRequest = {
                showSheet = false
                pendingItems = emptyList()
            },
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(top = 6.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (deviceAlbums.isEmpty()) {
                    Text(
                        text = "No device folders found.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 8.dp),
                    )
                } else {
                    deviceAlbums.forEach { folder ->
                        AppActionRow(
                            title = folder.title,
                            subtitle = folder.path.ifBlank { "${folder.itemCount} items" },
                            leadingContent = {
                                Icon(Icons.Default.Folder, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            },
                            onClick = {
                                showSheet = false
                                pendingItems = emptyList()
                                mover.moveToDestination(items, folder)
                            },
                        )
                    }
                }
            }
        }
    }

    return remember(appContainer) {
        MoveToFolderController { items ->
            if (items.isNotEmpty()) {
                pendingItems = items
                showSheet = true
            }
        }
    }
}
