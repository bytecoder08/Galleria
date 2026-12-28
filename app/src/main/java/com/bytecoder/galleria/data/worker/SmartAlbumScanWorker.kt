package com.bytecoder.galleria.data.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.bytecoder.galleria.App
import java.util.concurrent.TimeUnit

class SmartAlbumScanWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val appContainer = (applicationContext as App).appContainer
        return runCatching {
            appContainer.smartAlbumRepository.scanNewAndChangedMedia(
                maxItemsPerRun = 200,
                retryUnrecognized = false,
            )
            Result.success()
        }.getOrElse {
            Result.retry()
        }
    }

    companion object {
        private const val UNIQUE_PERIODIC = "galleria_smart_album_periodic_scan"
        private const val UNIQUE_ONE_TIME = "galleria_smart_album_scan_now"

        fun schedulePeriodic(context: Context) {
            val work = PeriodicWorkRequestBuilder<SmartAlbumScanWorker>(12, TimeUnit.HOURS).build()
            WorkManager.getInstance(context)
                .enqueueUniquePeriodicWork(UNIQUE_PERIODIC, ExistingPeriodicWorkPolicy.KEEP, work)
        }

        fun enqueueNow(context: Context) {
            val work = OneTimeWorkRequestBuilder<SmartAlbumScanWorker>().build()
            WorkManager.getInstance(context)
                .enqueueUniqueWork(UNIQUE_ONE_TIME, ExistingWorkPolicy.KEEP, work)
        }
    }
}
