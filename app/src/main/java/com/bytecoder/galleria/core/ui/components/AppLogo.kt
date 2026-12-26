package com.bytecoder.galleria.core.ui.components

import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.core.graphics.drawable.toBitmap

private var cachedLogoBitmap: ImageBitmap? = null

/** Renders the existing adaptive launcher logo natively in Compose without AndroidView overhead. */
@Composable
fun AppLogo(
    modifier: Modifier = Modifier,
    contentDescription: String? = "Galleria logo",
) {
    val context = LocalContext.current
    val logoBitmap = remember(context) {
        cachedLogoBitmap ?: context.packageManager.getApplicationIcon(context.applicationInfo)
            .toBitmap(width = 192, height = 192)
            .asImageBitmap()
            .also { cachedLogoBitmap = it }
    }
    Image(
        bitmap = logoBitmap,
        contentDescription = contentDescription,
        modifier = modifier,
        contentScale = ContentScale.Fit,
    )
}
