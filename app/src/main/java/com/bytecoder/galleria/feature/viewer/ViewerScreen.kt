package com.bytecoder.galleria.feature.viewer

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Share
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bytecoder.galleria.core.di.AppContainer
import com.bytecoder.galleria.domain.model.MediaItem
import coil.compose.AsyncImage
import android.widget.VideoView
import android.widget.MediaController
import kotlinx.coroutines.delay

@Composable
fun ViewerRoute(appContainer: AppContainer, mediaId: Long, onBack: () -> Unit, onDetails: () -> Unit, onShare: () -> Unit, onEdit: () -> Unit, onWallpaper: () -> Unit, onAddToAlbum: () -> Unit) {
    var currentMediaId by rememberSaveable { mutableStateOf(mediaId) }
    val recentMedia by appContainer.getRecentMediaUseCase().collectAsStateWithLifecycle(initialValue = emptyList<MediaItem>())
    val sourceMedia = appContainer.viewerSession.items
        .takeIf { items -> items.any { it.id == currentMediaId } }
        ?: recentMedia
    val currentIndex = sourceMedia.indexOfFirst { it.id == currentMediaId }
    val viewModel: ViewerViewModel = viewModel(key = "viewer-$currentMediaId", factory = ViewerViewModelFactory(currentMediaId, appContainer))
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    ViewerScreen(
        uiState, viewModel::onEvent, onBack, onDetails, onShare, onEdit, onWallpaper, onAddToAlbum,
        positionLabel = if (currentIndex >= 0) "${currentIndex + 1} of ${sourceMedia.size}" else null,
        onPrevious = if (currentIndex > 0) ({ currentMediaId = sourceMedia[currentIndex - 1].id }) else null,
        onNext = if (currentIndex >= 0 && currentIndex < sourceMedia.lastIndex) ({ currentMediaId = sourceMedia[currentIndex + 1].id }) else null,
    )
}

@Composable
fun ViewerScreen(
    uiState: ViewerUiState,
    onEvent: (ViewerEvent) -> Unit,
    onBack: () -> Unit,
    onDetails: () -> Unit,
    onShare: () -> Unit,
    onEdit: () -> Unit,
    onWallpaper: () -> Unit,
    onAddToAlbum: () -> Unit,
    positionLabel: String? = null,
    onPrevious: (() -> Unit)? = null,
    onNext: (() -> Unit)? = null,
) {
    val favoriteScale by animateFloatAsState(if (uiState.isFavorite) 1.18f else 1f, animationSpec = spring(), label = "favoriteScale")
    var imageScale by remember { mutableStateOf(1f) }
    var imageOffsetX by remember { mutableStateOf(0f) }
    var imageOffsetY by remember { mutableStateOf(0f) }
    var chromeVisible by remember { mutableStateOf(true) }
    var swipeDistanceX by remember { mutableStateOf(0f) }
    var swipeDistanceY by remember { mutableStateOf(0f) }
    var swipeTriggered by remember { mutableStateOf(false) }
    LaunchedEffect(uiState.item?.id) {
        chromeVisible = true
        imageScale = 1f
        imageOffsetX = 0f
        imageOffsetY = 0f
        swipeDistanceX = 0f
        swipeDistanceY = 0f
        swipeTriggered = false
    }
    val transformState = rememberTransformableState { zoomChange, panChange, _ ->
        val atFitScale = imageScale <= 1.05f
        if (atFitScale && zoomChange == 1f && !swipeTriggered) {
            swipeDistanceX += panChange.x
            swipeDistanceY += panChange.y
            val horizontal = kotlin.math.abs(swipeDistanceX)
            val vertical = kotlin.math.abs(swipeDistanceY)
            if (horizontal > 120f || vertical > 120f) {
                swipeTriggered = true
                if (horizontal > vertical) {
                    if (swipeDistanceX < 0f) onNext?.invoke() else onPrevious?.invoke()
                } else {
                    if (swipeDistanceY > 0f) onBack() else onDetails()
                }
            }
        } else {
            imageScale = (imageScale * zoomChange).coerceIn(1f, 10f)
            if (imageScale <= 1.01f) {
                imageScale = 1f
                imageOffsetX = 0f
                imageOffsetY = 0f
            } else {
                imageOffsetX += panChange.x
                imageOffsetY += panChange.y
            }
        }
    }
    Box(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            if (uiState.item != null) {
                if (uiState.item.mimeType?.startsWith("video/") == true) {
                    VideoPreview(
                        uiState.item.uri,
                        Modifier
                            .fillMaxSize()
                            .padding(bottom = 112.dp)
                            .pointerInput(Unit) { detectTapGestures(onTap = { chromeVisible = !chromeVisible }) },
                        chromeVisible = chromeVisible,
                        onPrevious = onPrevious,
                        onNext = onNext,
                        onBack = onBack,
                        onDetails = onDetails,
                    )
                } else {
                    AsyncImage(
                        model = uiState.item.uri,
                        contentDescription = uiState.item.displayName,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(12.dp)
                            .graphicsLayer {
                                scaleX = imageScale
                                scaleY = imageScale
                                translationX = imageOffsetX
                                translationY = imageOffsetY
                            }
                            .transformable(transformState)
                            .pointerInput(Unit) {
                                detectTapGestures(onDoubleTap = {
                                    imageScale = if (imageScale > 1f) 1f else 2f
                                    if (imageScale == 1f) {
                                        imageOffsetX = 0f
                                        imageOffsetY = 0f
                                    }
                                }, onTap = { chromeVisible = !chromeVisible })
                            },
                        contentScale = ContentScale.Fit,
                    )
                }
            } else {
                ViewerOutlinedText(if (uiState.isLoading) "Loading media…" else "Media unavailable", MaterialTheme.typography.headlineSmall)
            }
        }
        AnimatedVisibility(
            visible = chromeVisible,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack) { ViewerOutlinedIcon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
                Column(Modifier.weight(1f)) {
                    ViewerOutlinedText(uiState.title, MaterialTheme.typography.titleMedium)
                    if (positionLabel != null) ViewerOutlinedText(positionLabel, MaterialTheme.typography.labelSmall)
                }
                IconButton(onClick = { onEvent(ViewerEvent.ToggleFavorite) }) {
                    ViewerOutlinedIcon(if (uiState.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder, "Favorite", Modifier.graphicsLayer { scaleX = favoriteScale; scaleY = favoriteScale })
                }
            }
        }
        AnimatedVisibility(
            visible = chromeVisible,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                shape = RoundedCornerShape(24.dp),
                color = Color.Transparent,
                tonalElevation = 0.dp,
            ) {
                Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                    ViewerAction(Icons.Default.Share, "Share", onClick = onShare)
                    ViewerAction(Icons.Default.Edit, "Edit", onClick = onEdit)
                    ViewerAction(Icons.Default.Info, "Details", onClick = onDetails)
                    ViewerAction(Icons.Default.Add, "Add to album", onClick = onAddToAlbum)
                    ViewerAction(Icons.Default.Wallpaper, "Wallpaper", onClick = onWallpaper)
                    ViewerAction(Icons.Default.Archive, "Archive", onClick = { onEvent(ViewerEvent.Archive); onBack() })
                    ViewerAction(Icons.Default.Delete, "Delete", tint = MaterialTheme.colorScheme.secondary, onClick = { onEvent(ViewerEvent.MoveToRecycleBin); onBack() })
                }
            }
        }
    }
}

@Composable
private fun VideoPreview(
    uri: android.net.Uri,
    modifier: Modifier,
    chromeVisible: Boolean,
    onPrevious: (() -> Unit)?,
    onNext: (() -> Unit)?,
    onBack: () -> Unit,
    onDetails: () -> Unit,
) {
    val context = LocalContext.current
    var player by remember { mutableStateOf<VideoView?>(null) }
    var durationMs by remember { mutableIntStateOf(0) }
    var positionMs by remember { mutableIntStateOf(0) }
    var isPlaying by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf(false) }

    LaunchedEffect(player) {
        while (true) {
            player?.let { positionMs = it.currentPosition }
            delay(250L)
        }
    }
    DisposableEffect(Unit) {
        onDispose { player?.stopPlayback() }
    }

    Box(
        modifier
            .pointerInput(Unit) {
                var distanceX = 0f
                var distanceY = 0f
                detectDragGestures(
                    onDrag = { change, amount ->
                        change.consume()
                        distanceX += amount.x
                        distanceY += amount.y
                    },
                    onDragEnd = {
                        val horizontal = kotlin.math.abs(distanceX)
                        val vertical = kotlin.math.abs(distanceY)
                        when {
                            horizontal > 120f && horizontal > vertical -> if (distanceX < 0f) onNext?.invoke() else onPrevious?.invoke()
                            vertical > 120f && vertical > horizontal -> if (distanceY > 0f) onBack() else onDetails()
                        }
                        distanceX = 0f
                        distanceY = 0f
                    },
                    onDragCancel = { distanceX = 0f; distanceY = 0f },
                )
            },
    ) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = {
                VideoView(context).apply {
                    setVideoURI(uri)
                    setOnPreparedListener { mediaPlayer ->
                        durationMs = mediaPlayer.duration.coerceAtLeast(0)
                        mediaPlayer.isLooping = false
                        start()
                        isPlaying = true
                    }
                    setOnCompletionListener { isPlaying = false; positionMs = durationMs }
                    setOnErrorListener { _, _, _ -> error = true; isPlaying = false; true }
                    player = this
                    tag = uri.toString()
                }
            },
            update = { view -> if (view.tag != uri.toString()) { view.tag = uri.toString(); view.setVideoURI(uri) } },
        )
        if (error) {
            ViewerOutlinedText("Unable to play this video", MaterialTheme.typography.bodyLarge, Modifier.align(Alignment.Center))
        } else {
            AnimatedVisibility(
                visible = chromeVisible,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.BottomCenter),
            ) {
                Surface(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    shape = RoundedCornerShape(18.dp),
                    color = Color.Transparent,
                ) {
                Column(Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                    androidx.compose.material3.Slider(
                        value = if (durationMs > 0) positionMs.toFloat() / durationMs else 0f,
                        onValueChange = { value -> positionMs = (value * durationMs).toInt() },
                        onValueChangeFinished = { player?.seekTo(positionMs) },
                        modifier = Modifier.fillMaxWidth().height(28.dp),
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = {
                            player?.let { view ->
                                if (view.isPlaying) { view.pause(); isPlaying = false } else { view.start(); isPlaying = true }
                            }
                        }) {
                            ViewerOutlinedIcon(if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow, if (isPlaying) "Pause" else "Play")
                        }
                        ViewerOutlinedText("${formatVideoTime(positionMs)} / ${formatVideoTime(durationMs)}", MaterialTheme.typography.labelMedium)
                    }
                }
                }
            }
        }
    }
}

private fun formatVideoTime(milliseconds: Int): String {
    val totalSeconds = (milliseconds / 1000).coerceAtLeast(0)
    return "%d:%02d".format(totalSeconds / 60, totalSeconds % 60)
}

@Composable
private fun ViewerAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color? = null,
    onClick: () -> Unit,
) {
    androidx.compose.foundation.layout.Column(horizontalAlignment = Alignment.CenterHorizontally) {
        IconButton(onClick = onClick) { ViewerOutlinedIcon(icon, label, Modifier.size(24.dp)) }
        ViewerOutlinedText(label, MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun ViewerOutlinedIcon(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
) {
    Box(modifier, contentAlignment = Alignment.Center) {
        Icon(icon, contentDescription = null, tint = Color.Black, modifier = Modifier.size(28.dp))
        Icon(icon, contentDescription = contentDescription, tint = Color.White, modifier = Modifier.size(22.dp))
    }
}

@Composable
private fun ViewerOutlinedText(
    text: String,
    style: TextStyle,
    modifier: Modifier = Modifier,
) {
    Box(modifier) {
        Text(text, style = style.copy(color = Color.Black, drawStyle = Stroke(width = 4f)), maxLines = 1)
        Text(text, style = style.copy(color = Color.White), maxLines = 1)
    }
}
