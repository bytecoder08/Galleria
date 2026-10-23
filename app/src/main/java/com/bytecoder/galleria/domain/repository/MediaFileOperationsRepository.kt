package com.bytecoder.galleria.domain.repository

import android.net.Uri

interface MediaFileOperationsRepository {
    suspend fun copyToFolder(source: Uri, destinationRelativePath: String): Uri?
    suspend fun moveToFolder(source: Uri, destinationRelativePath: String): Uri?
}
