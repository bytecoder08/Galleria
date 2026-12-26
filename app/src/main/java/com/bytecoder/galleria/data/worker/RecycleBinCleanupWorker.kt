package com.bytecoder.galleria.data.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ListenableWorker.Result
import androidx.work.WorkerParameters
import com.bytecoder.galleria.App

class RecycleBinCleanupWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        return runCatching {
            val appContainer = (applicationContext as App).appContainer
            appContainer.purgeExpiredRecycleBinItemsUseCase()
            Result.success()
        }.getOrElse {
            Result.retry()
        }
    }
}
