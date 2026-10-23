package com.bytecoder.galleria.feature.empty

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.bytecoder.galleria.core.ui.components.AppEmptyState

@Composable
fun EmptyGalleryScreen(onBack: () -> Unit) { Column(Modifier.fillMaxSize()) { AppEmptyState("Nothing here yet", "Your gallery will appear here when media is available"); Text("Back", modifier = Modifier.padding(20.dp).clickable(onClick = onBack)) } }
