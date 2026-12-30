package com.bytecoder.galleria.core.ui.components

import com.bytecoder.galleria.domain.model.StoragePermissionMode
import org.junit.Assert.assertEquals
import org.junit.Test

class StoragePermissionModeTest {

    @Test
    fun preApi31AlwaysUsesPerOperationApproval() {
        assertEquals(
            StorageAccessDecision.USE_PER_OPERATION_APPROVAL,
            resolveStorageAccessDecision(
                supportsManageMedia = false,
                canManageMedia = false,
                mode = null,
                promptDeferredThisSession = false,
            ),
        )
        assertEquals(
            StorageAccessDecision.USE_PER_OPERATION_APPROVAL,
            resolveStorageAccessDecision(
                supportsManageMedia = false,
                canManageMedia = false,
                mode = StoragePermissionMode.ALLOW_MEDIA_MANAGEMENT,
                promptDeferredThisSession = false,
            ),
        )
    }

    @Test
    fun grantedManageMediaProceedsDirectly() {
        assertEquals(
            StorageAccessDecision.PROCEED_DIRECTLY,
            resolveStorageAccessDecision(
                supportsManageMedia = true,
                canManageMedia = true,
                mode = StoragePermissionMode.ALLOW_MEDIA_MANAGEMENT,
                promptDeferredThisSession = false,
            ),
        )
        assertEquals(
            StorageAccessDecision.PROCEED_DIRECTLY,
            resolveStorageAccessDecision(
                supportsManageMedia = true,
                canManageMedia = true,
                mode = null,
                promptDeferredThisSession = false,
            ),
        )
    }

    @Test
    fun firstTimeUnsetPromptsUserChoiceWhenNotGranted() {
        assertEquals(
            StorageAccessDecision.PROMPT_USER_CHOICE,
            resolveStorageAccessDecision(
                supportsManageMedia = true,
                canManageMedia = false,
                mode = null,
                promptDeferredThisSession = false,
            ),
        )
    }

    @Test
    fun approveIndividuallyNeverPromptsForSpecialAccessAgain() {
        assertEquals(
            StorageAccessDecision.USE_PER_OPERATION_APPROVAL,
            resolveStorageAccessDecision(
                supportsManageMedia = true,
                canManageMedia = false,
                mode = StoragePermissionMode.APPROVE_INDIVIDUALLY,
                promptDeferredThisSession = false,
            ),
        )
    }

    @Test
    fun allowMediaManagementWhenRevokedPromptsRevokedDialog() {
        assertEquals(
            StorageAccessDecision.PROMPT_REVOKED_ACCESS,
            resolveStorageAccessDecision(
                supportsManageMedia = true,
                canManageMedia = false,
                mode = StoragePermissionMode.ALLOW_MEDIA_MANAGEMENT,
                promptDeferredThisSession = false,
            ),
        )
    }

    @Test
    fun deferredSessionPromptFallsBackToPerOperationApproval() {
        assertEquals(
            StorageAccessDecision.USE_PER_OPERATION_APPROVAL,
            resolveStorageAccessDecision(
                supportsManageMedia = true,
                canManageMedia = false,
                mode = StoragePermissionMode.ALLOW_MEDIA_MANAGEMENT,
                promptDeferredThisSession = true,
            ),
        )
        assertEquals(
            StorageAccessDecision.USE_PER_OPERATION_APPROVAL,
            resolveStorageAccessDecision(
                supportsManageMedia = true,
                canManageMedia = false,
                mode = null,
                promptDeferredThisSession = true,
            ),
        )
    }
}
