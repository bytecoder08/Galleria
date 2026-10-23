package com.bytecoder.galleria.data.datasource.local

data class StorageSummaryRecord(
    val totalBytes: Long,
    val freeBytes: Long,
    val photoBytes: Long,
    val gifBytes: Long,
    val videoBytes: Long,
    val documentBytes: Long,
    val otherBytes: Long,
    val photoCount: Int,
    val gifCount: Int,
    val videoCount: Int,
    val largeFileCount: Int,
)
