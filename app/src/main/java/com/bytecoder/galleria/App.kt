package com.bytecoder.galleria

import android.app.Application
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.bytecoder.galleria.core.di.AppContainer
import com.bytecoder.galleria.core.ui.components.VideoThumbnailFetcher
import com.bytecoder.galleria.core.ui.components.VideoThumbnailKeyer
import com.bytecoder.galleria.data.worker.RecycleBinCleanupWorker
import java.util.concurrent.TimeUnit

/**
 * Application entry point. App-wide dependencies are created once here and
 * shared by activities, navigation, widgets, and feature ViewModels.
 */
class App : Application(), ImageLoaderFactory {
    lateinit var appContainer: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        appContainer = AppContainer(this)
        runCatching {
            val cleanupWork = PeriodicWorkRequestBuilder<RecycleBinCleanupWorker>(1, TimeUnit.DAYS).build()
            WorkManager.getInstance(this).enqueueUniquePeriodicWork(
                "recycle_bin_cleanup",
                ExistingPeriodicWorkPolicy.KEEP,
                cleanupWork,
            )
            com.bytecoder.galleria.data.worker.CloudBackupWorker.syncPeriodicSchedule(
                this,
                appContainer.backupPreferencesRepository.current(),
            )
            com.bytecoder.galleria.data.worker.SmartAlbumScanWorker.schedulePeriodic(this)
            if (com.bytecoder.galleria.core.permissions.MediaPermissionManager.hasAnyMediaAccess(this)) {
                com.bytecoder.galleria.data.worker.SmartAlbumScanWorker.enqueueNow(this)
            }
        }
    }

    override fun newImageLoader(): ImageLoader =
        ImageLoader.Builder(this)
            .components {
                add(VideoThumbnailKeyer())
                add(VideoThumbnailFetcher.Factory(this@App))
            }
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(0.25)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("image_cache"))
                    .maxSizeBytes(150L * 1024L * 1024L)
                    .build()
            }
            .allowRgb565(true)
            .crossfade(false)
            .build()
}
