package com.bytecoder.galleria.data.repository

import com.bytecoder.galleria.data.datasource.local.WallpaperDataSource
import com.bytecoder.galleria.domain.repository.WallpaperRepository

class WallpaperRepositoryImpl(private val dataSource: WallpaperDataSource) : WallpaperRepository {
    override suspend fun setWallpaper(uri: String): Boolean = dataSource.set(uri)
}
