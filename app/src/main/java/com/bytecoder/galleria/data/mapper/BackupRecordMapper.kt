package com.bytecoder.galleria.data.mapper

import com.bytecoder.galleria.data.datasource.local.BackupRecordEntity
import com.bytecoder.galleria.domain.model.BackupRecord
import com.bytecoder.galleria.domain.model.BackupStatus

class BackupRecordMapper {
    fun toDomain(entity: BackupRecordEntity): BackupRecord = BackupRecord(
        localMediaId = entity.localMediaId,
        localUri = entity.localUri,
        driveFileId = entity.driveFileId,
        fileName = entity.fileName,
        mimeType = entity.mimeType,
        sizeBytes = entity.sizeBytes,
        albumName = entity.albumName,
        folderPath = entity.folderPath,
        backupTimestampMillis = entity.backupTimestampMillis,
        status = runCatching { BackupStatus.valueOf(entity.status) }.getOrDefault(BackupStatus.PENDING),
        lastModifiedSeconds = entity.lastModifiedSeconds,
        uploadedBytes = entity.uploadedBytes,
        uploadSessionUri = entity.uploadSessionUri,
        errorMessage = entity.errorMessage,
        accountEmail = entity.accountEmail,
        isVideo = entity.isVideo,
        dateAddedSeconds = entity.dateAddedSeconds,
    )

    fun toEntity(model: BackupRecord): BackupRecordEntity = BackupRecordEntity(
        localMediaId = model.localMediaId,
        localUri = model.localUri,
        driveFileId = model.driveFileId,
        fileName = model.fileName,
        mimeType = model.mimeType,
        sizeBytes = model.sizeBytes,
        albumName = model.albumName,
        folderPath = model.folderPath,
        backupTimestampMillis = model.backupTimestampMillis,
        status = model.status.name,
        lastModifiedSeconds = model.lastModifiedSeconds,
        uploadedBytes = model.uploadedBytes,
        uploadSessionUri = model.uploadSessionUri,
        errorMessage = model.errorMessage,
        accountEmail = model.accountEmail,
        isVideo = model.isVideo,
        dateAddedSeconds = model.dateAddedSeconds,
    )
}
