@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.bytecoder.galleria.feature.favourite

import androidx.compose.runtime.Composable
import com.bytecoder.galleria.core.di.AppContainer
import com.bytecoder.galleria.domain.model.MediaItem
import com.bytecoder.galleria.feature.library.component.LibraryCollectionScreen

@Composable
fun FavouriteScreen(appContainer: AppContainer, onBack: () -> Unit, onOpenViewer: (MediaItem) -> Unit) =
    LibraryCollectionScreen(appContainer, "Favorites", onBack, onOpenViewer)
