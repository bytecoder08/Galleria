package com.bytecoder.galleria.domain.usecase

import android.net.Uri
import com.bytecoder.galleria.domain.repository.MediaFileOperationsRepository
import com.bytecoder.galleria.domain.repository.MoveMediaResult

class MoveMediaToFolderUseCase(private val repository: MediaFileOperationsRepository) {
    suspend operator fun invoke(source: Uri, destinationRelativePath: String): Uri? = repository.moveToFolder(source, destinationRelativePath)
    suspend fun withResult(source: Uri, destinationRelativePath: String): MoveMediaResult =
        repository.moveToFolderWithResult(source, destinationRelativePath)
}
