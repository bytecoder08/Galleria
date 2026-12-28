package com.bytecoder.galleria.core.ui.components

import android.content.Context
import android.graphics.drawable.BitmapDrawable
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.util.Size
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BrokenImage
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.core.net.toUri
import coil.ImageLoader
import coil.compose.SubcomposeAsyncImage
import coil.decode.DataSource
import coil.fetch.DrawableResult
import coil.fetch.FetchResult
import coil.fetch.Fetcher
import coil.key.Keyer
import coil.request.ImageRequest
import coil.request.Options
import coil.size.pxOrElse

@Immutable
data class VideoThumbnailRequest(val uri: Uri)

class VideoThumbnailKeyer : Keyer<VideoThumbnailRequest> {
    override fun key(data: VideoThumbnailRequest, options: Options): String =
        "video_thumb:${data.uri}:${options.size.width}:${options.size.height}"
}

class VideoThumbnailFetcher(
    private val context: Context,
    private val data: VideoThumbnailRequest,
    private val options: Options,
) : Fetcher {
    override suspend fun fetch(): FetchResult? {
        val width = options.size.width.pxOrElse { 360 }.coerceIn(64, 512)
        val height = options.size.height.pxOrElse { 360 }.coerceIn(64, 512)
        val bitmap = runCatching {
            context.contentResolver.loadThumbnail(data.uri, Size(width, height), null)
        }.getOrNull() ?: runCatching {
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(context, data.uri)
                retriever.getScaledFrameAtTime(
                    0L,
                    MediaMetadataRetriever.OPTION_CLOSEST_SYNC,
                    width,
                    height,
                )
            } finally {
                retriever.release()
            }
        }.getOrNull() ?: return null

        return DrawableResult(
            drawable = BitmapDrawable(context.resources, bitmap),
            isSampled = true,
            dataSource = DataSource.DISK,
        )
    }

    class Factory(private val context: Context) : Fetcher.Factory<VideoThumbnailRequest> {
        override fun create(
            data: VideoThumbnailRequest,
            options: Options,
            imageLoader: ImageLoader,
        ): Fetcher = VideoThumbnailFetcher(context.applicationContext, data, options)
    }
}

@Composable
fun AppMediaThumbnail(
    model: Any?,
    isVideo: Boolean,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
) {
    if (model == null) {
        Box(
            modifier = modifier.background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (isVideo) Icons.Default.PlayCircle else Icons.Default.BrokenImage,
                contentDescription = if (isVideo) "Video" else null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
            )
        }
        return
    }

    val context = LocalContext.current
    val request = remember(model, isVideo, context) {
        val data = if (isVideo) {
            val uri = model as? Uri ?: runCatching { model.toString().toUri() }.getOrNull()
            uri?.let(::VideoThumbnailRequest) ?: model
        } else {
            model
        }
        ImageRequest.Builder(context)
            .data(data)
            .size(360)
            .crossfade(false)
            .build()
    }

    SubcomposeAsyncImage(
        model = request,
        contentDescription = contentDescription,
        modifier = modifier.background(MaterialTheme.colorScheme.surfaceVariant),
        contentScale = contentScale,
        error = {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.background(MaterialTheme.colorScheme.surfaceVariant)) {
                Icon(
                    imageVector = if (isVideo) Icons.Default.PlayCircle else Icons.Default.BrokenImage,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                )
            }
        },
    )
}
