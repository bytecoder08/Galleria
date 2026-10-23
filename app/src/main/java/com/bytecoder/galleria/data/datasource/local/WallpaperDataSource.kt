package com.bytecoder.galleria.data.datasource.local

import android.app.WallpaperManager
import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class WallpaperDataSource(private val context: Context) {
    suspend fun set(uriString: String): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val uri = Uri.parse(uriString)
            val bitmap = context.contentResolver.openInputStream(uri)?.use(BitmapFactory::decodeStream)
                ?: return@runCatching false
            WallpaperManager.getInstance(context).setBitmap(bitmap)
            bitmap.recycle()
            true
        }.getOrDefault(false)
    }
}
