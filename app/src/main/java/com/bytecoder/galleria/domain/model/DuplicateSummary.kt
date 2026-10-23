package com.bytecoder.galleria.domain.model

data class DuplicateSummary(
    val duplicateFileCount: Int = 0,
    val duplicateGroupCount: Int = 0,
    val reclaimableBytes: Long = 0L,
)
