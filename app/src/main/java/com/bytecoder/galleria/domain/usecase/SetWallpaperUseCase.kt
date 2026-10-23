package com.bytecoder.galleria.domain.usecase

import com.bytecoder.galleria.domain.repository.WallpaperRepository

class SetWallpaperUseCase(private val repository: WallpaperRepository) {
    suspend operator fun invoke(uri: String): Boolean = repository.setWallpaper(uri)
}
