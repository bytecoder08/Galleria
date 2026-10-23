package com.bytecoder.galleria.domain.model

data class StorageSummary(
    val totalBytes: Long = 0L,
    val freeBytes: Long = 0L,
    val photoBytes: Long = 0L,
    val gifBytes: Long = 0L,
    val videoBytes: Long = 0L,
    val documentBytes: Long = 0L,
    val otherBytes: Long = 0L,
    val photoCount: Int = 0,
    val gifCount: Int = 0,
    val videoCount: Int = 0,
    val largeFileCount: Int = 0,
)
