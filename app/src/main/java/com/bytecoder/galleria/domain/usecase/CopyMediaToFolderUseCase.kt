package com.bytecoder.galleria.domain.usecase

import android.net.Uri
import com.bytecoder.galleria.domain.repository.MediaFileOperationsRepository

class CopyMediaToFolderUseCase(private val repository: MediaFileOperationsRepository) {
    suspend operator fun invoke(source: Uri, destinationRelativePath: String): Uri? = repository.copyToFolder(source, destinationRelativePath)
}
