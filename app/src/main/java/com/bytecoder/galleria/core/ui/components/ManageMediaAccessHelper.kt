package com.bytecoder.galleria.core.ui.components

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.bytecoder.galleria.core.di.AppContainer
import com.bytecoder.galleria.core.permissions.MediaPermissionManager
import com.bytecoder.galleria.core.ui.util.AppToast
import com.bytecoder.galleria.domain.model.StoragePermissionMode
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

enum class StorageAccessDecision {
    PROCEED_DIRECTLY,
    USE_PER_OPERATION_APPROVAL,
    PROMPT_USER_CHOICE,
    PROMPT_REVOKED_ACCESS,
}

fun resolveStorageAccessDecision(
    supportsManageMedia: Boolean,
    canManageMedia: Boolean,
    mode: StoragePermissionMode?,
    promptDeferredThisSession: Boolean,
): StorageAccessDecision = when {
    !supportsManageMedia -> StorageAccessDecision.USE_PER_OPERATION_APPROVAL
    canManageMedia -> StorageAccessDecision.PROCEED_DIRECTLY
    mode == StoragePermissionMode.APPROVE_INDIVIDUALLY -> StorageAccessDecision.USE_PER_OPERATION_APPROVAL
    promptDeferredThisSession -> StorageAccessDecision.USE_PER_OPERATION_APPROVAL
    mode == StoragePermissionMode.ALLOW_MEDIA_MANAGEMENT -> StorageAccessDecision.PROMPT_REVOKED_ACCESS
    else -> StorageAccessDecision.PROMPT_USER_CHOICE
}

class ManageMediaAccessController internal constructor(
    private val checkOrPrompt: (onProceed: () -> Unit) -> Unit,
) {
    fun runWithAccessCheck(onProceed: () -> Unit) {
        checkOrPrompt(onProceed)
    }
}

private var manageMediaPromptDeferredThisSession = false

/**
 * Coordinates the user's persisted storage permission mode (Approve individually vs.
 * Allow media management) against live Android MANAGE_MEDIA permission state.
 * Always rechecks MediaStore.canManageMedia() before every operation and on ON_RESUME.
 */
@Composable
fun rememberManageMediaAccessController(
    appContainer: AppContainer,
    operationDescription: String = "move or permanently delete media",
): ManageMediaAccessController {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current
    var activePrompt by remember { mutableStateOf<StorageAccessDecision?>(null) }
    var awaitingSettingsReturn by remember { mutableStateOf(false) }
    var pendingAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    DisposableEffect(lifecycleOwner, awaitingSettingsReturn) {
        if (!awaitingSettingsReturn) {
            return@DisposableEffect onDispose {}
        }
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                awaitingSettingsReturn = false
                val action = pendingAction
                pendingAction = null
                if (MediaPermissionManager.canManageMedia(context)) {
                    manageMediaPromptDeferredThisSession = false
                    action?.invoke()
                } else {
                    manageMediaPromptDeferredThisSession = true
                    AppToast.show(
                        context,
                        "Media management access not enabled — system confirmation will be used",
                        Toast.LENGTH_SHORT,
                    )
                    action?.invoke()
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    fun persistMode(mode: StoragePermissionMode) {
        scope.launch {
            val current = appContainer.getSettingsUseCase().first()
            if (current.storagePermissionMode != mode) {
                appContainer.updateSettingsUseCase(current.copy(storagePermissionMode = mode))
            }
        }
    }

    val prompt = activePrompt
    if (prompt == StorageAccessDecision.PROMPT_USER_CHOICE ||
        prompt == StorageAccessDecision.PROMPT_REVOKED_ACCESS
    ) {
        val isRevoked = prompt == StorageAccessDecision.PROMPT_REVOKED_ACCESS
        AlertDialog(
            onDismissRequest = {
                activePrompt = null
                pendingAction = null
            },
            title = {
                Text(if (isRevoked) "Media management access is off" else "Choose permission mode")
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        if (isRevoked) {
                            "Galleria was set to allow media management, but access is currently turned off in Android Settings. " +
                                "Re-enable it to $operationDescription without repeated prompts, or switch to individual approval."
                        } else {
                            "Choose how Galleria should $operationDescription on protected files. " +
                                "You can change this anytime in Settings → Permissions."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(
                        "• Allow media management: grant ongoing access in Android Settings to avoid repeated system confirmations.\n" +
                            "• Approve individually: approve each protected operation with Android's confirmation dialog.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        activePrompt = null
                        persistMode(StoragePermissionMode.ALLOW_MEDIA_MANAGEMENT)
                        val opened = MediaPermissionManager.openManageMediaSettings(context)
                        if (opened) {
                            awaitingSettingsReturn = true
                        } else {
                            manageMediaPromptDeferredThisSession = true
                            val action = pendingAction
                            pendingAction = null
                            AppToast.show(
                                context,
                                "Media management settings unavailable — using individual approval",
                                Toast.LENGTH_SHORT,
                            )
                            action?.invoke()
                        }
                    },
                ) {
                    Text(if (isRevoked) "Open Settings" else "Allow media management")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        activePrompt = null
                        manageMediaPromptDeferredThisSession = false
                        persistMode(StoragePermissionMode.APPROVE_INDIVIDUALLY)
                        val action = pendingAction
                        pendingAction = null
                        action?.invoke()
                    },
                ) {
                    Text("Approve individually")
                }
            },
        )
    }

    return remember(context, appContainer) {
        ManageMediaAccessController { onProceed ->
            scope.launch {
                val settings = appContainer.getSettingsUseCase().first()
                val canManage = MediaPermissionManager.canManageMedia(context)
                if (canManage) {
                    manageMediaPromptDeferredThisSession = false
                }
                val decision = resolveStorageAccessDecision(
                    supportsManageMedia = MediaPermissionManager.supportsManageMedia(),
                    canManageMedia = canManage,
                    mode = settings.storagePermissionMode,
                    promptDeferredThisSession = manageMediaPromptDeferredThisSession,
                )
                when (decision) {
                    StorageAccessDecision.PROCEED_DIRECTLY,
                    StorageAccessDecision.USE_PER_OPERATION_APPROVAL,
                    -> onProceed()
                    StorageAccessDecision.PROMPT_USER_CHOICE,
                    StorageAccessDecision.PROMPT_REVOKED_ACCESS,
                    -> {
                        pendingAction = onProceed
                        activePrompt = decision
                    }
                }
            }
        }
    }
}
