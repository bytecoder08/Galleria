package com.bytecoder.galleria.data.datasource.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Entity(
    tableName = "backup_records",
    indices = [
        Index(value = ["status"]),
        Index(value = ["albumName"]),
        Index(value = ["driveFileId"]),
    ],
)
data class BackupRecordEntity(
    @PrimaryKey
    val localMediaId: Long,
    val localUri: String,
    val driveFileId: String? = null,
    val fileName: String,
    val mimeType: String,
    val sizeBytes: Long,
    val albumName: String,
    val folderPath: String = "",
    val backupTimestampMillis: Long = 0L,
    val status: String = "PENDING",
    val lastModifiedSeconds: Long = 0L,
    val uploadedBytes: Long = 0L,
    val uploadSessionUri: String? = null,
    val errorMessage: String? = null,
    val accountEmail: String = "",
    val isVideo: Boolean = false,
    val dateAddedSeconds: Long = 0L,
)

@Entity(tableName = "cloud_folders")
data class CloudFolderEntity(
    @PrimaryKey
    val folderKey: String,
    val driveFolderId: String,
    val parentFolderKey: String? = null,
    val displayName: String,
)

@Dao
interface BackupDao {
    @Query("SELECT * FROM backup_records ORDER BY CASE WHEN backupTimestampMillis > 0 THEN backupTimestampMillis ELSE dateAddedSeconds * 1000 END DESC")
    fun observeAll(): Flow<List<BackupRecordEntity>>

    @Query("SELECT * FROM backup_records WHERE localMediaId = :localMediaId LIMIT 1")
    suspend fun getByLocalMediaId(localMediaId: Long): BackupRecordEntity?

    @Query("SELECT * FROM backup_records WHERE status IN ('PENDING', 'QUEUED', 'UPLOADING') ORDER BY dateAddedSeconds DESC")
    suspend fun getPendingOrQueued(): List<BackupRecordEntity>

    @Query("SELECT * FROM backup_records WHERE status = 'COMPLETED' AND albumName = :albumName ORDER BY dateAddedSeconds DESC")
    suspend fun getCompletedByAlbum(albumName: String): List<BackupRecordEntity>

    @Query("SELECT * FROM backup_records WHERE status = 'COMPLETED' AND driveFileId IS NOT NULL ORDER BY dateAddedSeconds DESC")
    suspend fun getAllCompleted(): List<BackupRecordEntity>

    @Query("SELECT * FROM backup_records WHERE status = 'FAILED'")
    suspend fun getFailed(): List<BackupRecordEntity>

    @Query("SELECT * FROM backup_records WHERE status = 'PAUSED'")
    suspend fun getPaused(): List<BackupRecordEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(record: BackupRecordEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(records: List<BackupRecordEntity>)

    @Update
    suspend fun update(record: BackupRecordEntity)

    @Query("UPDATE backup_records SET status = 'PAUSED' WHERE status IN ('PENDING', 'QUEUED', 'UPLOADING')")
    suspend fun pauseActiveItems()

    @Query("UPDATE backup_records SET status = 'QUEUED', errorMessage = NULL WHERE status = 'PAUSED'")
    suspend fun resumePausedItems()

    @Query("UPDATE backup_records SET status = 'QUEUED', errorMessage = NULL WHERE status = 'FAILED'")
    suspend fun requeueFailedItems(): Int

    @Query("UPDATE backup_records SET status = 'QUEUED', errorMessage = NULL WHERE status = 'UPLOADING'")
    suspend fun resetInterruptedUploads()

    @Query("DELETE FROM backup_records WHERE localMediaId = :localMediaId")
    suspend fun deleteByLocalMediaId(localMediaId: Long)

    @Query("DELETE FROM backup_records WHERE localMediaId IN (:localMediaIds)")
    suspend fun deleteByLocalMediaIds(localMediaIds: List<Long>): Int

    @Query("UPDATE backup_records SET status = 'QUEUED', errorMessage = NULL WHERE localMediaId IN (:localMediaIds) AND status IN ('FAILED', 'PAUSED', 'CANCELLED')")
    suspend fun requeueByLocalMediaIds(localMediaIds: List<Long>): Int

    @Query("DELETE FROM backup_records WHERE albumName = :albumName AND status = 'COMPLETED'")
    suspend fun deleteCompletedByAlbum(albumName: String)

    @Query("DELETE FROM backup_records WHERE status IN ('PENDING', 'QUEUED', 'PAUSED') AND driveFileId IS NULL")
    suspend fun clearPendingQueue(): Int
}

@Dao
interface CloudFolderDao {
    @Query("SELECT * FROM cloud_folders WHERE folderKey = :folderKey LIMIT 1")
    suspend fun getByKey(folderKey: String): CloudFolderEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(folder: CloudFolderEntity)

    @Query("DELETE FROM cloud_folders")
    suspend fun clearAll()
}

@Database(
    entities = [BackupRecordEntity::class, CloudFolderEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class GalleriaBackupDatabase : RoomDatabase() {
    abstract fun backupDao(): BackupDao
    abstract fun cloudFolderDao(): CloudFolderDao

    companion object {
        private const val DATABASE_NAME = "galleria_cloud_backup.db"

        fun create(context: Context): GalleriaBackupDatabase =
            Room.databaseBuilder(
                context.applicationContext,
                GalleriaBackupDatabase::class.java,
                DATABASE_NAME,
            ).build()
    }
}
