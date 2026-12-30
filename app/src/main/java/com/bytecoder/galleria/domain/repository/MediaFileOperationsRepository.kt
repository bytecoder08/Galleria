package com.bytecoder.galleria.domain.repository

import android.net.Uri

sealed interface MoveMediaResult {
    data class Success(val uri: Uri) : MoveMediaResult
    data class PermissionRequired(val sourceUri: Uri) : MoveMediaResult
    data class NeedsSourceDeletePermission(val sourceUri: Uri, val copiedUri: Uri) : MoveMediaResult
    data object Failed : MoveMediaResult
}

interface MediaFileOperationsRepository {
    suspend fun copyToFolder(source: Uri, destinationRelativePath: String): Uri?
    suspend fun moveToFolder(source: Uri, destinationRelativePath: String): Uri?
    suspend fun moveToFolderWithResult(source: Uri, destinationRelativePath: String): MoveMediaResult {
        val moved = moveToFolder(source, destinationRelativePath)
        return if (moved != null) MoveMediaResult.Success(moved) else MoveMediaResult.Failed
    }
}
