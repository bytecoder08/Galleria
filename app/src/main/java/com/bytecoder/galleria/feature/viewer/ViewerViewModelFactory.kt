package com.bytecoder.galleria.feature.viewer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.bytecoder.galleria.core.di.AppContainer

class ViewerViewModelFactory(private val mediaId: Long, private val appContainer: AppContainer) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T = ViewerViewModel(
        mediaId = mediaId,
        getMediaItem = appContainer.getMediaItemUseCase,
        getMediaStateCollection = appContainer.getMediaStateCollectionUseCase,
        setMediaState = appContainer.setMediaStateUseCase,
    ) as T
}
