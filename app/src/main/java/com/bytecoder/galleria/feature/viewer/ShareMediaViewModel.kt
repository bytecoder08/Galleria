package com.bytecoder.galleria.feature.viewer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.bytecoder.galleria.domain.model.MediaItem
import com.bytecoder.galleria.domain.usecase.GetMediaItemUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class ShareMediaViewModel(mediaId: Long, getMediaItem: GetMediaItemUseCase) : ViewModel() {
    private val _item = MutableStateFlow<MediaItem?>(null)
    val item: StateFlow<MediaItem?> = _item.asStateFlow()

    init { viewModelScope.launch { getMediaItem(mediaId).collect { _item.value = it } } }
}

class ShareMediaViewModelFactory(private val mediaId: Long, private val getMediaItem: GetMediaItemUseCase) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T = ShareMediaViewModel(mediaId, getMediaItem) as T
}
