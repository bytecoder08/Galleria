package com.bytecoder.galleria.data.mapper

import com.bytecoder.galleria.data.datasource.local.DuplicateSummaryRecord
import com.bytecoder.galleria.domain.model.DuplicateSummary

class DuplicateSummaryMapper {
    fun toDomain(record: DuplicateSummaryRecord) = DuplicateSummary(
        duplicateFileCount = record.duplicateFileCount,
        duplicateGroupCount = record.duplicateGroupCount,
        reclaimableBytes = record.reclaimableBytes,
    )
}
