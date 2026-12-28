package com.bytecoder.galleria.feature.profile

import android.net.Uri
import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloat
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.RemoveCircleOutline
import androidx.compose.material.icons.filled.Rotate90DegreesCw
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.StarOutline
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.bytecoder.galleria.core.di.AppContainer
import com.bytecoder.galleria.core.ui.components.AppActionRow
import com.bytecoder.galleria.core.ui.components.AppLogo
import com.bytecoder.galleria.core.ui.components.AppProfileAvatar
import com.bytecoder.galleria.core.ui.components.AppProfileRing
import com.bytecoder.galleria.core.ui.components.AppTopBar
import com.bytecoder.galleria.domain.model.StorageSummary
import kotlin.math.min

@androidx.compose.material3.ExperimentalMaterial3Api
@Composable
fun ProfileScreen(title: String = "Profile", onBack: () -> Unit, onAction: (String) -> Unit = {}, appContainer: AppContainer) {
    val profileViewModel: ProfileViewModel = viewModel(
        factory = ProfileViewModelFactory(
            repository = appContainer.profileRepository,
            getStorageSummary = appContainer.getStorageSummaryUseCase,
            cloudAuthRepository = appContainer.cloudAuthRepository,
        ),
    )
    val profile by profileViewModel.profile.collectAsStateWithLifecycle()
    val account by profileViewModel.account.collectAsStateWithLifecycle()
    val profileName = profile.name
    val profileImageModel = profile.activePhotoModel
    val photoRevision = profile.photoRevision
    val previewBitmap by profileViewModel.preview.collectAsStateWithLifecycle()
    var showNameEditor by rememberSaveable { mutableStateOf(false) }
    var showPhotoActions by rememberSaveable { mutableStateOf(false) }
    var showCropDialog by rememberSaveable { mutableStateOf(false) }
    var showSignOutConfirm by rememberSaveable { mutableStateOf(false) }
    var pendingUri by remember { mutableStateOf<Uri?>(null) }
    var editedName by rememberSaveable { mutableStateOf(profileName) }
    var feedback by remember { mutableStateOf<String?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            pendingUri = uri
            profileViewModel.loadPreview(uri)
            showPhotoActions = false
            showCropDialog = true
        }
    }
    val storage by profileViewModel.storage.collectAsStateWithLifecycle()

    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        AppTopBar(title = title, onBack = onBack)
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(contentAlignment = Alignment.Center) {
                AppProfileRing(profileImageModel, outerSize = 180.dp, ringWidth = 7.dp, photoRevision = photoRevision)
                Surface(
                    onClick = { showPhotoActions = true },
                    modifier = Modifier.align(Alignment.BottomEnd).size(36.dp),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                ) {
                    androidx.compose.material3.Icon(
                        Icons.Default.Edit,
                        "Edit profile photo",
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.padding(8.dp),
                    )
                }
            }
            Text(profileName, style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 12.dp))
            if (account.isConnected && account.email.isNotBlank()) {
                Text(
                    text = account.email,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp),
                )
            } else {
                Text(
                    text = "Local profile · No Google account connected",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
        }
        feedback?.let {
            Text(
                it,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 2.dp),
            )
        }
        AppActionRow(
            title = "Name",
            subtitle = profileName,
            modifier = Modifier.padding(horizontal = 20.dp),
            onClick = {
                editedName = profileName
                showNameEditor = true
            },
        )
        AppActionRow(
            title = "E-Mail",
            subtitle = if (account.isConnected && account.email.isNotBlank()) {
                account.email
            } else {
                "Not signed in"
            },
            leadingContent = {
                androidx.compose.material3.Icon(
                    Icons.Default.Email,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
            },
            modifier = Modifier.padding(horizontal = 20.dp),
            onClick = {},
        )
        if (account.isConnected) {
            AppActionRow(
                title = "Sign out",
                subtitle = "Disconnect ${account.email.ifBlank { "Google account" }} (keeps all local media)",
                leadingContent = {
                    androidx.compose.material3.Icon(
                        Icons.AutoMirrored.Filled.Logout,
                        null,
                        tint = MaterialTheme.colorScheme.error,
                    )
                },
                modifier = Modifier.padding(horizontal = 20.dp),
                onClick = { showSignOutConfirm = true },
            )
        } else {
            AppActionRow(
                title = "Connect Google account",
                subtitle = "Manage Google Drive backup and account photo",
                leadingContent = {
                    androidx.compose.material3.Icon(
                        Icons.Default.Cloud,
                        null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                },
                modifier = Modifier.padding(horizontal = 20.dp),
                onClick = { onAction("Cloud Backup") },
            )
        }
        Spacer(Modifier.weight(1f))
        StorageUsageDisc(storage, Modifier.padding(bottom = 24.dp))
    }

    if (showPhotoActions) {
        ModalBottomSheet(onDismissRequest = { showPhotoActions = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
                    .padding(bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    "Edit profile photo",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(bottom = 4.dp),
                )
                AppActionRow(
                    "Choose local photo",
                    "Select and crop an image from device storage",
                    leadingContent = { androidx.compose.material3.Icon(Icons.Default.Image, null) },
                    onClick = { picker.launch("image/*") },
                )
                if (profile.photoPath != null) {
                    AppActionRow(
                        "Use saved local photo",
                        "Switch back to your local profile picture",
                        leadingContent = { androidx.compose.material3.Icon(Icons.Default.Image, null) },
                        onClick = {
                            profileViewModel.useLocalPhotoSource()
                            feedback = "Switched to local profile photo"
                            showPhotoActions = false
                        },
                    )
                }
                AppActionRow(
                    "Use Google account photo",
                    if (account.isConnected && !account.photoUrl.isNullOrBlank()) {
                        "Use picture from ${account.email}"
                    } else {
                        "Connect a Google account with a profile photo first"
                    },
                    leadingContent = { androidx.compose.material3.Icon(Icons.Default.AccountCircle, null) },
                    onClick = {
                        val switched = profileViewModel.useGooglePhotoSource()
                        feedback = if (switched) {
                            "Switched to Google account photo"
                        } else {
                            "Google profile photo is unavailable. Connect your Google account in Cloud Backup."
                        }
                        showPhotoActions = false
                    },
                )
                if (profile.photoPath != null || profile.photoSource == com.bytecoder.galleria.domain.model.LocalProfile.PHOTO_SOURCE_GOOGLE) {
                    AppActionRow(
                        "Remove local photo",
                        "Use the default GL profile avatar",
                        leadingContent = { androidx.compose.material3.Icon(Icons.Default.RemoveCircleOutline, null) },
                        onClick = {
                            profileViewModel.removePhoto()
                            feedback = "Profile photo removed"
                            showPhotoActions = false
                        },
                    )
                }
            }
        }
    }
    if (showSignOutConfirm) {
        AlertDialog(
            onDismissRequest = { showSignOutConfirm = false },
            title = { Text("Sign out of Google?") },
            text = {
                Text("This will disconnect your Google account and pause cloud backup operations. Your local photos, videos, albums, and existing Google Drive backups will NOT be deleted.")
            },
            confirmButton = {
                Button(onClick = {
                    showSignOutConfirm = false
                    profileViewModel.signOut {
                        feedback = "Signed out of Google account"
                    }
                }) { Text("Sign out") }
            },
            dismissButton = {
                TextButton(onClick = { showSignOutConfirm = false }) { Text("Cancel") }
            },
        )
    }
    if (showCropDialog && pendingUri != null) {
        CropProfilePhotoDialog(
            uri = pendingUri!!,
            bitmap = previewBitmap,
            onDismiss = { showCropDialog = false; pendingUri = null },
            onSet = { selection ->
                val uri = pendingUri ?: return@CropProfilePhotoDialog
                profileViewModel.saveCroppedPhoto(
                    sourceUri = uri,
                    rotationDegrees = selection.rotationDegrees,
                    cropCenterX = selection.centerX,
                    cropCenterY = selection.centerY,
                    cropSize = selection.size,
                ) { saved ->
                    if (saved) feedback = "Profile photo updated"
                    showCropDialog = false
                    pendingUri = null
                }
            },
        )
    }
    if (showNameEditor) AlertDialog(
        onDismissRequest = { showNameEditor = false },
        title = { Text("Profile name") },
        text = { OutlinedTextField(value = editedName, onValueChange = { editedName = it }, label = { Text("Name") }, singleLine = true) },
        confirmButton = { Button(onClick = {
            val name = editedName.trim().ifBlank { "Guest profile" }
            profileViewModel.updateName(name)
            feedback = "Name saved"
            showNameEditor = false
        }) { Text("Save") } },
        dismissButton = { TextButton(onClick = { showNameEditor = false }) { Text("Cancel") } },
    )
}

private data class CropSelection(
    val rotationDegrees: Int,
    val centerX: Float,
    val centerY: Float,
    val size: Float,
)

@Composable
private fun CropProfilePhotoDialog(
    uri: Uri,
    bitmap: Bitmap?,
    onDismiss: () -> Unit,
    onSet: (CropSelection) -> Unit,
) {
    var rotationDegrees by remember(uri) { mutableIntStateOf(0) }
    var zoom by remember(uri) { mutableFloatStateOf(1f) }
    var pan by remember(uri) { mutableStateOf(Offset.Zero) }
    var workspaceSize by remember(uri) { mutableStateOf(androidx.compose.ui.unit.IntSize.Zero) }
    // Keep the control predictable across image resolutions. The crop engine
    // still clamps the selected source rectangle to valid bitmap bounds.
    val maxZoom = 10f

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text("Crop & rotate", style = MaterialTheme.typography.headlineSmall)
                Box(
                    modifier = Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(16.dp)).background(Color(0xFF111111)),
                    contentAlignment = Alignment.Center,
                ) {
                    bitmap?.let { image ->
                        CropWorkspace(
                            bitmap = image,
                            rotationDegrees = rotationDegrees,
                            zoom = zoom,
                            pan = pan,
                            onPan = { gesturePan ->
                                pan = constrainCropPan(
                                    bitmap = image,
                                    rotationDegrees = rotationDegrees,
                                    zoom = zoom,
                                    pan = pan + gesturePan,
                                    workspaceSize = workspaceSize,
                                )
                            },
                            onSizeChanged = { workspaceSize = it },
                        )
                    } ?: Text("Loading image…", color = Color.White)
                }
                Text("Drag to position", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Column(Modifier.fillMaxWidth()) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Image zoom", style = MaterialTheme.typography.labelMedium)
                        Text("${(zoom * 10f).toInt() / 10f}×", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    }
                    Slider(
                        value = zoom,
                        onValueChange = { nextZoom ->
                            zoom = nextZoom
                            bitmap?.let { image ->
                                pan = constrainCropPan(image, rotationDegrees, nextZoom, pan, workspaceSize)
                            }
                        },
                        valueRange = 1f..maxZoom,
                        steps = 0,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Button(onClick = {
                        rotationDegrees = (rotationDegrees + 90) % 360
                        pan = Offset.Zero
                    }) {
                        androidx.compose.material3.Icon(Icons.Default.Rotate90DegreesCw, contentDescription = null)
                        Spacer(Modifier.size(8.dp))
                        Text("Rotate")
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                    Button(onClick = {
                        bitmap?.let { image ->
                            onSet(calculateCropSelection(image, rotationDegrees, zoom, pan, workspaceSize))
                        }
                    }) { Text("Set") }
                }
            }
        }
    }
}

@Composable
private fun CropWorkspace(
    bitmap: Bitmap,
    rotationDegrees: Int,
    zoom: Float,
    pan: Offset,
    onPan: (Offset) -> Unit,
    onSizeChanged: (androidx.compose.ui.unit.IntSize) -> Unit,
) {
    Canvas(
        modifier = Modifier.fillMaxSize()
            .onSizeChanged(onSizeChanged)
            .pointerInput(bitmap, rotationDegrees) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    onPan(dragAmount)
                }
            },
    ) {
        val rotatedWidth = if (rotationDegrees % 180 == 0) bitmap.width else bitmap.height
        val rotatedHeight = if (rotationDegrees % 180 == 0) bitmap.height else bitmap.width
        val baseScale = min(size.width / rotatedWidth, size.height / rotatedHeight)
        val imageScale = baseScale * zoom
        val imageWidth = rotatedWidth * imageScale
        val imageHeight = rotatedHeight * imageScale
        val imageLeft = (size.width - imageWidth) / 2f + pan.x
        val imageTop = (size.height - imageHeight) / 2f + pan.y
        val baseImageWidth = rotatedWidth * baseScale
        val baseImageHeight = rotatedHeight * baseScale
        val cropSize = min(size.width, min(size.height, min(baseImageWidth, baseImageHeight)))
        val cropLeft = (size.width - cropSize) / 2f
        val cropTop = (size.height - cropSize) / 2f
        // Pan is stored in screen coordinates. Convert it back to the
        // unrotated canvas coordinates before drawing the rotated bitmap.
        val drawPan = rotateOffset(pan, -rotationDegrees)

        withTransform({ rotate(rotationDegrees.toFloat(), Offset(size.width / 2f, size.height / 2f)) }) {
            val originalWidth = bitmap.width * imageScale
            val originalHeight = bitmap.height * imageScale
            drawImage(
                bitmap.asImageBitmap(),
                dstOffset = androidx.compose.ui.unit.IntOffset(
                    ((size.width - originalWidth) / 2f + drawPan.x).toInt(),
                    ((size.height - originalHeight) / 2f + drawPan.y).toInt(),
                ),
                dstSize = androidx.compose.ui.unit.IntSize(originalWidth.toInt(), originalHeight.toInt()),
            )
        }

        val scrim = Color.Black.copy(alpha = 0.54f)
        drawRect(scrim, topLeft = Offset.Zero, size = androidx.compose.ui.geometry.Size(size.width, cropTop))
        drawRect(scrim, topLeft = Offset(0f, cropTop + cropSize), size = androidx.compose.ui.geometry.Size(size.width, size.height - cropTop - cropSize))
        drawRect(scrim, topLeft = Offset(0f, cropTop), size = androidx.compose.ui.geometry.Size(cropLeft, cropSize))
        drawRect(scrim, topLeft = Offset(cropLeft + cropSize, cropTop), size = androidx.compose.ui.geometry.Size(size.width - cropLeft - cropSize, cropSize))
        drawRect(Color.White, topLeft = Offset(cropLeft, cropTop), size = androidx.compose.ui.geometry.Size(cropSize, cropSize), style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.dp.toPx()))
    }
}

private fun constrainCropPan(
    bitmap: Bitmap,
    rotationDegrees: Int,
    zoom: Float,
    pan: Offset,
    workspaceSize: androidx.compose.ui.unit.IntSize,
): Offset {
    if (workspaceSize == androidx.compose.ui.unit.IntSize.Zero) return pan
    val width = workspaceSize.width.toFloat()
    val height = workspaceSize.height.toFloat()
    val rotatedWidth = if (rotationDegrees % 180 == 0) bitmap.width else bitmap.height
    val rotatedHeight = if (rotationDegrees % 180 == 0) bitmap.height else bitmap.width
    val baseScale = min(width / rotatedWidth, height / rotatedHeight)
    val imageScale = baseScale * zoom
    val imageWidth = rotatedWidth * imageScale
    val imageHeight = rotatedHeight * imageScale
    val baseImageWidth = rotatedWidth * baseScale
    val baseImageHeight = rotatedHeight * baseScale
    val cropSize = min(width, min(height, min(baseImageWidth, baseImageHeight)))
    val cropLeft = (width - cropSize) / 2f
    val cropTop = (height - cropSize) / 2f
    val centeredLeft = (width - imageWidth) / 2f
    val centeredTop = (height - imageHeight) / 2f
    val minPanX = cropLeft + cropSize - centeredLeft - imageWidth
    val maxPanX = cropLeft - centeredLeft
    val minPanY = cropTop + cropSize - centeredTop - imageHeight
    val maxPanY = cropTop - centeredTop
    return Offset(
        x = pan.x.coerceIn(minPanX, maxPanX),
        y = pan.y.coerceIn(minPanY, maxPanY),
    )
}

private fun rotateOffset(offset: Offset, degrees: Int): Offset {
    return when (((degrees % 360) + 360) % 360) {
        90 -> Offset(-offset.y, offset.x)
        180 -> Offset(-offset.x, -offset.y)
        270 -> Offset(offset.y, -offset.x)
        else -> offset
    }
}

private fun calculateCropSelection(
    bitmap: Bitmap,
    rotationDegrees: Int,
    zoom: Float,
    pan: Offset,
    workspaceSize: androidx.compose.ui.unit.IntSize,
): CropSelection {
    val rotatedWidth = if (rotationDegrees % 180 == 0) bitmap.width else bitmap.height
    val rotatedHeight = if (rotationDegrees % 180 == 0) bitmap.height else bitmap.width
    if (workspaceSize == androidx.compose.ui.unit.IntSize.Zero) {
        return CropSelection(rotationDegrees, rotatedWidth / 2f, rotatedHeight / 2f, min(rotatedWidth, rotatedHeight).toFloat())
    }
    val width = workspaceSize.width.toFloat()
    val height = workspaceSize.height.toFloat()
    val baseScale = min(width / rotatedWidth, height / rotatedHeight)
    val imageScale = baseScale * zoom
    val imageWidth = rotatedWidth * imageScale
    val imageHeight = rotatedHeight * imageScale
    val imageLeft = (width - imageWidth) / 2f + pan.x
    val imageTop = (height - imageHeight) / 2f + pan.y
    val baseImageWidth = rotatedWidth * baseScale
    val baseImageHeight = rotatedHeight * baseScale
    val cropSize = min(width, min(height, min(baseImageWidth, baseImageHeight)))
    val cropLeft = (width - cropSize) / 2f
    val cropTop = (height - cropSize) / 2f
    return CropSelection(
        rotationDegrees = rotationDegrees,
        centerX = ((cropLeft + cropSize / 2f - imageLeft) / imageScale).coerceIn(0f, rotatedWidth.toFloat()),
        centerY = ((cropTop + cropSize / 2f - imageTop) / imageScale).coerceIn(0f, rotatedHeight.toFloat()),
        size = (cropSize / imageScale).coerceIn(1f, min(rotatedWidth, rotatedHeight).toFloat()),
    )
}

@Composable
private fun StorageUsageDisc(summary: StorageSummary, modifier: Modifier = Modifier) {
    val total = summary.totalBytes
    val free = summary.freeBytes
    val used = (total - free).coerceAtLeast(0L)
    val photos = summary.photoBytes.coerceAtMost(used)
    val gifs = summary.gifBytes.coerceAtMost((used - photos).coerceAtLeast(0L))
    val videos = summary.videoBytes.coerceAtMost((used - photos - gifs).coerceAtLeast(0L))
    val others = (summary.documentBytes + summary.otherBytes).coerceAtMost((used - photos - gifs - videos).coerceAtLeast(0L))
    val system = (used - photos - gifs - videos - others).coerceAtLeast(0L)
    val segments = listOf(
        Triple("Photos", photos, Color(0xFF0040FF)),
        Triple("Videos", videos, Color(0xFFFFF200)),
        Triple("GIFs", gifs, Color(0xFF4CFF00)),
        Triple("System", system, Color(0xFFFF00D5)),
        Triple("Others", others, Color(0xFF464646)),
        Triple("Free", free, Color(0xFF00FFFF)),
    )
    Column(
        modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text("Total storage ${formatBytes(total)}", style = MaterialTheme.typography.labelLarge)
        Row(
            Modifier.fillMaxWidth().height(30.dp).clip(RoundedCornerShape(15.dp)),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val rowScope = this
            segments.forEach { (_, bytes, color) ->
                with(rowScope) {
                    Box(
                        Modifier.weight(bytes.coerceAtLeast(1L).toFloat()).fillMaxHeight().background(color),
                    )
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            segments.take(3).forEach { (label, bytes, color) ->
                StorageBarLegend(label, bytes, color, Modifier.weight(1f))
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            segments.drop(3).forEach { (label, bytes, color) ->
                StorageBarLegend(label, bytes, color, Modifier.weight(1f))
            }
        }
        Text("Used ${formatBytes(used)}  •  Remaining ${formatBytes(free)}", style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(top = 8.dp))
    }
}

@Composable
private fun StorageBarLegend(label: String, bytes: Long, color: Color, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        Box(Modifier.size(9.dp).clip(CircleShape).background(color))
        Column {
            Text(label, style = MaterialTheme.typography.labelSmall)
            Text(formatBytes(bytes), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

private fun Color.darken(amount: Float): Color = copy(
    red = (red * amount).coerceIn(0f, 1f),
    green = (green * amount).coerceIn(0f, 1f),
    blue = (blue * amount).coerceIn(0f, 1f),
)

private fun formatBytes(bytes: Long): String {
    if (bytes < 1024L) return "${bytes} B"
    val units = arrayOf("KB", "MB", "GB", "TB")
    var value = bytes.toDouble()
    var index = -1
    while (value >= 1024 && index < units.lastIndex) { value /= 1024; index++ }
    return "%.1f %s".format(value, units[index])
}
