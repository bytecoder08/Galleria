package com.bytecoder.galleria.data.datasource.local

data class DuplicateSummaryRecord(
    val duplicateFileCount: Int,
    val duplicateGroupCount: Int,
    val reclaimableBytes: Long,
)
