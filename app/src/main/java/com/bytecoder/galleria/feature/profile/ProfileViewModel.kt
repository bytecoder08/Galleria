package com.bytecoder.galleria.feature.profile

import android.net.Uri
import android.graphics.Bitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.bytecoder.galleria.domain.model.LocalProfile
import com.bytecoder.galleria.domain.repository.ProfileRepository
import com.bytecoder.galleria.domain.model.StorageSummary
import com.bytecoder.galleria.domain.usecase.GetStorageSummaryUseCase
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class ProfileViewModel(
    private val repository: ProfileRepository,
    getStorageSummary: GetStorageSummaryUseCase,
) : ViewModel() {
    val profile: StateFlow<LocalProfile> = repository.observeProfile().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = LocalProfile(),
    )
    val storage: StateFlow<StorageSummary> = getStorageSummary().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = StorageSummary(),
    )
    private val _preview = MutableStateFlow<Bitmap?>(null)
    val preview: StateFlow<Bitmap?> = _preview.asStateFlow()

    fun loadPreview(uri: Uri) {
        viewModelScope.launch { _preview.value = repository.loadPreview(uri) as? Bitmap }
    }

    fun updateName(name: String) {
        viewModelScope.launch { repository.updateName(name) }
    }

    fun updatePhoto(path: String) {
        viewModelScope.launch { repository.updatePhoto(path) }
    }

    fun removePhoto() {
        viewModelScope.launch { repository.removePhoto() }
    }

    fun saveCroppedPhoto(
        sourceUri: Uri,
        rotationDegrees: Int,
        cropCenterX: Float,
        cropCenterY: Float,
        cropSize: Float,
        onFinished: (Boolean) -> Unit,
    ) {
        viewModelScope.launch {
            val path = repository.cropAndSavePhoto(sourceUri, rotationDegrees, cropCenterX, cropCenterY, cropSize)
            if (path != null) repository.updatePhoto(path)
            onFinished(path != null)
        }
    }
}

class ProfileViewModelFactory(
    private val repository: ProfileRepository,
    private val getStorageSummary: GetStorageSummaryUseCase,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T = ProfileViewModel(repository, getStorageSummary) as T
}
