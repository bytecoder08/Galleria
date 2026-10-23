package com.bytecoder.galleria.data.mapper

import com.bytecoder.galleria.data.datasource.local.StorageSummaryRecord
import com.bytecoder.galleria.domain.model.StorageSummary

class StorageSummaryMapper {
    fun toDomain(record: StorageSummaryRecord): StorageSummary = StorageSummary(
        totalBytes = record.totalBytes,
        freeBytes = record.freeBytes,
        photoBytes = record.photoBytes,
        gifBytes = record.gifBytes,
        videoBytes = record.videoBytes,
        documentBytes = record.documentBytes,
        otherBytes = record.otherBytes,
        photoCount = record.photoCount,
        gifCount = record.gifCount,
        videoCount = record.videoCount,
        largeFileCount = record.largeFileCount,
    )
}
