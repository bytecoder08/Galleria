package com.bytecoder.galleria.core.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.border
import androidx.compose.ui.Alignment
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import com.bytecoder.galleria.domain.model.LocalProfile
import coil.compose.AsyncImage
import coil.request.ImageRequest

/**
 * Shared local-profile avatar. The launcher/app logo is intentionally not used
 * as the default profile image; GL is the neutral local-profile identity.
 */
@Composable
fun AppProfileAvatar(
    profileImagePath: String?,
    size: Dp,
    contentDescription: String? = "Profile photo",
    photoRevision: Long = 0L,
) {
    val hasPhoto = profileImagePath != null
    if (hasPhoto) {
        val context = LocalContext.current
        val cacheKey = "profile-photo:${profileImagePath}:${photoRevision}"
        AsyncImage(
            model = ImageRequest.Builder(context)
                .data(profileImagePath)
                .memoryCacheKey(cacheKey)
                .diskCacheKey(cacheKey)
                .build(),
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(size).clip(CircleShape),
        )
    } else {
        androidx.compose.material3.Surface(
            modifier = Modifier.size(size),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
            border = androidx.compose.foundation.BorderStroke(
                1.dp,
                MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
            ),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    "GL",
                    style = when {
                        size >= 80.dp -> MaterialTheme.typography.headlineSmall
                        size >= 48.dp -> MaterialTheme.typography.titleSmall
                        else -> MaterialTheme.typography.labelMedium
                    },
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Composable
fun AppProfileRing(
    profileImagePath: String?,
    outerSize: Dp,
    ringWidth: Dp,
    photoRevision: Long = 0L,
) {
    val transition = rememberInfiniteTransition(label = "profile-ring")
    val rotation by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing), RepeatMode.Restart),
        label = "profile-ring-rotation",
    )
    val colors = listOf(
        Color(0xFF00A99A),
        Color(0xFFFF5F56),
        Color(0xFF7C4DFF),
        Color(0xFFFFC857),
        Color(0xFF00A99A),
    )
    Box(Modifier.size(outerSize), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize().graphicsLayer { rotationZ = rotation }) {
            drawCircle(
                brush = Brush.sweepGradient(colors),
                radius = size.minDimension / 2f - ringWidth.toPx() / 2f,
                style = Stroke(width = ringWidth.toPx()),
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.72f),
                radius = (ringWidth.value * 0.38f).dp.toPx(),
                center = Offset(size.width * 0.78f, size.height * 0.18f),
            )
        }
        Surface(
            modifier = Modifier.size(outerSize - ringWidth * 2),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp,
        ) {
            AppProfileAvatar(profileImagePath, outerSize - ringWidth * 2, photoRevision = photoRevision)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppProfileMenu(profile: LocalProfile, onItemSelected: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val profileName = profile.name
    val profileImagePath = profile.photoPath
    val photoRevision = profile.photoRevision
    val items = listOf("Profile", "Cloud Backup", "Settings", "About")
    Box {
        IconButton(onClick = { expanded = true }) {
            androidx.compose.material3.Surface(
                modifier = Modifier.size(38.dp),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    AppProfileAvatar(profileImagePath, 38.dp, photoRevision = photoRevision)
                }
            }
        }
        if (expanded) {
                ModalBottomSheet(
                    onDismissRequest = { expanded = false },
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 4.dp,
                    scrimColor = MaterialTheme.colorScheme.scrim.copy(alpha = 0.42f),
                ) {
                Column(Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                    Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically, modifier = Modifier.padding(bottom = 12.dp)) {
                        AppProfileRing(profileImagePath, outerSize = 62.dp, ringWidth = 3.dp, photoRevision = photoRevision)
                        Column(Modifier.padding(start = 12.dp)) {
                            Text("Galleria", style = MaterialTheme.typography.titleMedium)
                            Text(profileName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                    items.forEach { item ->
                        androidx.compose.material3.ListItem(
                            colors = androidx.compose.material3.ListItemDefaults.colors(
                                containerColor = MaterialTheme.colorScheme.surface,
                                headlineColor = MaterialTheme.colorScheme.onSurface,
                                leadingIconColor = MaterialTheme.colorScheme.primary,
                            ),
                            headlineContent = { Text(item, color = MaterialTheme.colorScheme.onSurface) },
                            supportingContent = if (item == "Cloud Backup") {
                                { Text("Google Drive · Backup and restore", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                            } else {
                                null
                            },
                            leadingContent = {
                                Icon(
                                    imageVector = when (item) {
                                        "Profile" -> Icons.Default.Person
                                        "Cloud Backup" -> Icons.Default.Cloud
                                        "Settings" -> Icons.Default.Settings
                                        else -> Icons.Default.Info
                                    },
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            },
                            modifier = Modifier.clickable {
                                expanded = false
                                onItemSelected(item)
                            },
                        )
                    }
                }
            }
        }
    }
}
