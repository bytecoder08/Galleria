package com.bytecoder.galleria.core.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp

@Composable
fun AppMediaTile(
    model: Any?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    label: String? = null,
    selected: Boolean = false,
    isVideo: Boolean = false,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
) {
    val selectionScale by animateFloatAsState(if (selected) 0.96f else 1f, animationSpec = spring(), label = "mediaTileScale")
    val tileShape = RoundedCornerShape(12.dp)
    val haptic = LocalHapticFeedback.current

    Box(
        modifier = modifier
            .graphicsLayer { scaleX = selectionScale; scaleY = selectionScale }
            .clip(tileShape)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.18f), tileShape)
            .then(
                if (onClick != null || onLongClick != null) Modifier.combinedClickable(
                    onClick = onClick ?: {},
                    onLongClick = if (onLongClick != null) {
                        {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onLongClick()
                        }
                    } else null,
                ) else Modifier,
            ),
    ) {
        if (model != null) {
            AppMediaThumbnail(model = model, isVideo = isVideo, contentDescription = contentDescription, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        }
        if (selected) {
            Icon(Icons.Default.CheckCircle, contentDescription = "Selected", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.align(Alignment.TopEnd).padding(8.dp).background(MaterialTheme.colorScheme.surface, CircleShape))
        }
    }
}
