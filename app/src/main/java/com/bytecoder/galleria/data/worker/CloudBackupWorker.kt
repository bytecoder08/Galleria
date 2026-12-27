package com.bytecoder.galleria.data.worker

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.bytecoder.galleria.App
import com.bytecoder.galleria.domain.model.BackupPreferences
import java.util.concurrent.TimeUnit

class CloudBackupWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val appContainer = (applicationContext as App).appContainer
        val prefs = appContainer.backupPreferencesRepository.current()
        if (!prefs.enabled) return Result.success()
        if (!appContainer.cloudAuthRepository.account.value.isConnected) return Result.success()

        val discoverNew = inputData.getBoolean(KEY_DISCOVER_NEW, false) && prefs.autoBackup
        val ok = runCatching {
            appContainer.runCloudBackupUseCase(discoverNew = discoverNew)
        }.getOrElse {
            return Result.retry()
        }
        return if (ok) Result.success() else Result.retry()
    }

    companion object {
        private const val UNIQUE_ONE_TIME_WORK = "galleria_cloud_backup_now"
        private const val UNIQUE_PERIODIC_WORK = "galleria_cloud_backup_auto"
        private const val KEY_DISCOVER_NEW = "discover_new"

        fun enqueueImmediate(context: Context, prefs: BackupPreferences, discoverNew: Boolean = false) {
            if (!prefs.enabled) return
            val work = OneTimeWorkRequestBuilder<CloudBackupWorker>()
                .setInputData(workDataOf(KEY_DISCOVER_NEW to discoverNew))
                .setConstraints(buildConstraints(prefs))
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
                .build()
            WorkManager.getInstance(context)
                .enqueueUniqueWork(UNIQUE_ONE_TIME_WORK, ExistingWorkPolicy.APPEND_OR_REPLACE, work)
        }

        fun syncPeriodicSchedule(context: Context, prefs: BackupPreferences) {
            val wm = WorkManager.getInstance(context)
            if (!prefs.enabled || !prefs.autoBackup) {
                wm.cancelUniqueWork(UNIQUE_PERIODIC_WORK)
                if (!prefs.enabled) {
                    wm.cancelUniqueWork(UNIQUE_ONE_TIME_WORK)
                }
                return
            }
            val work = PeriodicWorkRequestBuilder<CloudBackupWorker>(6, TimeUnit.HOURS)
                .setInputData(workDataOf(KEY_DISCOVER_NEW to true))
                .setConstraints(buildConstraints(prefs))
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 1, TimeUnit.MINUTES)
                .build()
            wm.enqueueUniquePeriodicWork(
                UNIQUE_PERIODIC_WORK,
                ExistingPeriodicWorkPolicy.UPDATE,
                work,
            )
        }

        private fun buildConstraints(prefs: BackupPreferences): Constraints {
            val networkType = if (prefs.wifiOnly && !prefs.allowMobileData) {
                NetworkType.UNMETERED
            } else {
                NetworkType.CONNECTED
            }
            return Constraints.Builder()
                .setRequiredNetworkType(networkType)
                .setRequiresCharging(prefs.chargingOnly)
                .build()
        }
    }
}
