package com.bytecoder.galleria.domain.repository

interface WallpaperRepository {
    suspend fun setWallpaper(uri: String): Boolean
}
