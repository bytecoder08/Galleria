package com.bytecoder.galleria.data.repository

import android.net.Uri
import com.bytecoder.galleria.data.datasource.local.MediaFileOperationsDataSource
import com.bytecoder.galleria.domain.repository.MediaFileOperationsRepository
import com.bytecoder.galleria.domain.repository.MoveMediaResult

class MediaFileOperationsRepositoryImpl(private val dataSource: MediaFileOperationsDataSource) : MediaFileOperationsRepository {
    override suspend fun copyToFolder(source: Uri, destinationRelativePath: String): Uri? = dataSource.copyToFolder(source, destinationRelativePath)
    override suspend fun moveToFolder(source: Uri, destinationRelativePath: String): Uri? = dataSource.moveToFolder(source, destinationRelativePath)
    override suspend fun moveToFolderWithResult(source: Uri, destinationRelativePath: String): MoveMediaResult =
        dataSource.moveToFolderWithResult(source, destinationRelativePath)
}
