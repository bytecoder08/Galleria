package com.bytecoder.galleria.data.mapper

import com.bytecoder.galleria.data.datasource.local.BackupRecordEntity
import com.bytecoder.galleria.domain.model.BackupProgress
import com.bytecoder.galleria.domain.model.BackupStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BackupRecordMapperTest {

    private val mapper = BackupRecordMapper()

    @Test
    fun roundTripEntityAndDomainPreservesAllFields() {
        val entity = BackupRecordEntity(
            localMediaId = 42L,
            localUri = "content://media/external/images/media/42",
            driveFileId = "drive_abc_123",
            fileName = "IMG_2026.jpg",
            mimeType = "image/jpeg",
            sizeBytes = 2_048_000L,
            albumName = "Camera",
            folderPath = "DCIM/Camera",
            backupTimestampMillis = 1_700_000_000_000L,
            status = "COMPLETED",
            lastModifiedSeconds = 1_699_999_900L,
            uploadedBytes = 2_048_000L,
            uploadSessionUri = null,
            errorMessage = null,
            accountEmail = "user@example.com",
            isVideo = false,
            dateAddedSeconds = 1_699_999_800L,
        )

        val domain = mapper.toDomain(entity)
        assertEquals(BackupStatus.COMPLETED, domain.status)
        assertEquals("drive_abc_123", domain.driveFileId)
        assertEquals("Camera", domain.albumName)
        assertNull(domain.uploadSessionUri)

        val roundTripped = mapper.toEntity(domain)
        assertEquals(entity, roundTripped)
    }

    @Test
    fun unknownStatusDefaultsToPending() {
        val entity = BackupRecordEntity(
            localMediaId = 7L,
            localUri = "content://media/external/video/media/7",
            fileName = "VID.mp4",
            mimeType = "video/mp4",
            sizeBytes = 10_000L,
            albumName = "Videos",
            status = "UNKNOWN_STATUS",
            isVideo = true,
        )

        val domain = mapper.toDomain(entity)
        assertEquals(BackupStatus.PENDING, domain.status)
    }

    @Test
    fun backupProgressCalculatesAccuratePercentage() {
        val progress = BackupProgress(
            isRunning = true,
            currentFileName = "VID_2026.mp4",
            currentUploadedBytes = 1_300_000_000L,
            currentTotalBytes = 2_000_000_000L,
        )
        assertEquals(65, progress.currentPercent)
        assertEquals(0, BackupProgress().currentPercent)
    }
}
