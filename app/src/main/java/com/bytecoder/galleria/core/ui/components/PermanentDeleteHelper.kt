package com.bytecoder.galleria.core.ui.components

import android.app.Activity
import android.os.Build
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.bytecoder.galleria.core.di.AppContainer
import com.bytecoder.galleria.core.ui.util.AppToast
import com.bytecoder.galleria.domain.model.MediaItem
import com.bytecoder.galleria.domain.model.MediaState
import kotlinx.coroutines.launch

class PermanentDeleteController internal constructor(
    private val onRequest: (items: List<MediaItem>, skipConfirmDialog: Boolean) -> Unit,
) {
    fun requestDelete(items: List<MediaItem>, skipConfirmDialog: Boolean = false) {
        if (items.isNotEmpty()) onRequest(items, skipConfirmDialog)
    }
}

/**
 * Coordinates permanent deletion with Galleria's warning dialog preserved on all Android versions.
 * After confirmation, deletes directly when permitted (app-owned files or MANAGE_MEDIA on API 31+)
 * and falls back to MediaStore.createDeleteRequest() only for items Android refuses to delete directly.
 */
@Composable
fun rememberPermanentDeleteController(
    appContainer: AppContainer,
    onCompleted: (deletedIds: Set<Long>) -> Unit = {},
): PermanentDeleteController {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val manageMediaController = rememberManageMediaAccessController(appContainer, "permanently delete media")

    var pendingConfirmItems by remember { mutableStateOf<List<MediaItem>>(emptyList()) }
    var showConfirmDialog by remember { mutableStateOf(false) }
    var pendingSystemDeleteItems by remember { mutableStateOf<List<MediaItem>>(emptyList()) }
    var pendingAlreadyDeletedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }

    suspend fun cleanupDeletedIds(ids: Set<Long>) {
        ids.forEach { id ->
            appContainer.setMediaStateUseCase(id, MediaState.FAVORITE, false)
            appContainer.setMediaStateUseCase(id, MediaState.ARCHIVED, false)
            appContainer.setMediaStateUseCase(id, MediaState.RECYCLE_BIN, false)
            appContainer.removeMediaFromVaultUseCase(id)
        }
    }

    val deleteLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult(),
    ) { result ->
        val items = pendingSystemDeleteItems
        val alreadyDeleted = pendingAlreadyDeletedIds
        pendingSystemDeleteItems = emptyList()
        pendingAlreadyDeletedIds = emptySet()

        if (result.resultCode == Activity.RESULT_OK && items.isNotEmpty()) {
            val newlyDeleted = items.map { it.id }.toSet()
            val allDeleted = alreadyDeleted + newlyDeleted
            scope.launch {
                cleanupDeletedIds(newlyDeleted)
                AppToast.show(context, "Deleted ${allDeleted.size} item(s) from device", Toast.LENGTH_SHORT)
                onCompleted(allDeleted)
            }
        } else {
            val message = when {
                alreadyDeleted.isNotEmpty() -> "Deleted ${alreadyDeleted.size} item(s), cancelled ${items.size}"
                else -> "Delete cancelled — permission denied"
            }
            AppToast.show(context, message, Toast.LENGTH_SHORT)
            if (alreadyDeleted.isNotEmpty()) {
                onCompleted(alreadyDeleted)
            }
        }
    }

    fun executeDelete(items: List<MediaItem>) {
        scope.launch {
            val deletedIds = mutableSetOf<Long>()
            val remainingForSystemPrompt = mutableListOf<MediaItem>()

            items.forEach { item ->
                val deleted = appContainer.permanentlyDeleteMediaUseCase(item.uri)
                if (deleted) {
                    deletedIds += item.id
                } else {
                    remainingForSystemPrompt += item
                }
            }

            if (deletedIds.isNotEmpty()) {
                cleanupDeletedIds(deletedIds)
            }

            if (remainingForSystemPrompt.isNotEmpty() && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                pendingSystemDeleteItems = remainingForSystemPrompt
                pendingAlreadyDeletedIds = deletedIds
                runCatching {
                    val pendingIntent = MediaStore.createDeleteRequest(
                        context.contentResolver,
                        remainingForSystemPrompt.map { it.uri },
                    )
                    deleteLauncher.launch(IntentSenderRequest.Builder(pendingIntent.intentSender).build())
                }.onFailure {
                    pendingSystemDeleteItems = emptyList()
                    pendingAlreadyDeletedIds = emptySet()
                    val message = when {
                        deletedIds.isEmpty() -> "Unable to delete selected item(s)"
                        else -> "Deleted ${deletedIds.size} item(s), failed ${remainingForSystemPrompt.size}"
                    }
                    AppToast.show(context, message, Toast.LENGTH_SHORT)
                    if (deletedIds.isNotEmpty()) onCompleted(deletedIds)
                }
            } else {
                val failed = remainingForSystemPrompt.size
                val message = when {
                    deletedIds.isEmpty() -> "Unable to delete selected item(s)"
                    failed > 0 -> "Deleted ${deletedIds.size} item(s), failed $failed"
                    else -> "Deleted ${deletedIds.size} item(s) from device"
                }
                AppToast.show(context, message, Toast.LENGTH_SHORT)
                if (deletedIds.isNotEmpty()) {
                    onCompleted(deletedIds)
                }
            }
        }
    }

    if (showConfirmDialog) {
        val items = pendingConfirmItems
        AlertDialog(
            onDismissRequest = {
                showConfirmDialog = false
                pendingConfirmItems = emptyList()
            },
            title = { Text("Delete from device?") },
            text = {
                Text(
                    if (items.size == 1) {
                        "Permanently delete \"${items.first().displayName}\" from your device? This action cannot be undone."
                    } else {
                        "Permanently delete ${items.size} item(s) from your device? This action cannot be undone."
                    },
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showConfirmDialog = false
                        pendingConfirmItems = emptyList()
                        manageMediaController.runWithAccessCheck {
                            executeDelete(items)
                        }
                    },
                ) {
                    Text("Delete permanently", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showConfirmDialog = false
                        pendingConfirmItems = emptyList()
                    },
                ) {
                    Text("Cancel")
                }
            },
        )
    }

    return remember(context, appContainer) {
        PermanentDeleteController { items, skipConfirmDialog ->
            if (items.isEmpty()) return@PermanentDeleteController
            if (skipConfirmDialog) {
                manageMediaController.runWithAccessCheck {
                    executeDelete(items)
                }
            } else {
                pendingConfirmItems = items
                showConfirmDialog = true
            }
        }
    }
}
