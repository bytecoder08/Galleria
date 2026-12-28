package com.bytecoder.galleria.feature.profile

import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.bytecoder.galleria.domain.model.BackupAccount
import com.bytecoder.galleria.domain.model.LocalProfile
import com.bytecoder.galleria.domain.model.StorageSummary
import com.bytecoder.galleria.domain.repository.CloudAuthRepository
import com.bytecoder.galleria.domain.repository.ProfileRepository
import com.bytecoder.galleria.domain.usecase.GetStorageSummaryUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ProfileViewModel(
    private val repository: ProfileRepository,
    getStorageSummary: GetStorageSummaryUseCase,
    private val cloudAuthRepository: CloudAuthRepository? = null,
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
    val account: StateFlow<BackupAccount> = cloudAuthRepository?.account
        ?: MutableStateFlow(BackupAccount()).asStateFlow()

    private val _preview = MutableStateFlow<Bitmap?>(null)
    val preview: StateFlow<Bitmap?> = _preview.asStateFlow()

    init {
        // Keep the cached Google profile photo URL in sync with the connected account.
        cloudAuthRepository?.let { auth ->
            viewModelScope.launch {
                auth.account.collect { acc ->
                    if (acc.isConnected && !acc.photoUrl.isNullOrBlank()) {
                        repository.updateGooglePhotoUrl(acc.photoUrl)
                    }
                }
            }
        }
    }

    fun loadPreview(uri: Uri) {
        viewModelScope.launch { _preview.value = repository.loadPreview(uri) as? Bitmap }
    }

    fun updateName(name: String) {
        viewModelScope.launch { repository.updateName(name) }
    }

    fun updatePhoto(path: String) {
        viewModelScope.launch { repository.updatePhoto(path) }
    }

    fun useLocalPhotoSource() {
        viewModelScope.launch { repository.setPhotoSource(LocalProfile.PHOTO_SOURCE_LOCAL) }
    }

    fun useGooglePhotoSource(): Boolean {
        val url = account.value.photoUrl?.takeIf { it.isNotBlank() }
            ?: profile.value.googlePhotoUrl?.takeIf { it.isNotBlank() }
        if (url == null) return false
        repository.updateGooglePhotoUrl(url)
        repository.setPhotoSource(LocalProfile.PHOTO_SOURCE_GOOGLE)
        return true
    }

    fun removePhoto() {
        viewModelScope.launch { repository.removePhoto() }
    }

    fun signOut(onSignedOut: () -> Unit = {}) {
        viewModelScope.launch {
            cloudAuthRepository?.disconnect()
            repository.updateGooglePhotoUrl(null)
            if (profile.value.photoSource == LocalProfile.PHOTO_SOURCE_GOOGLE) {
                repository.setPhotoSource(LocalProfile.PHOTO_SOURCE_LOCAL)
            }
            onSignedOut()
        }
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
    private val cloudAuthRepository: CloudAuthRepository? = null,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T =
        ProfileViewModel(repository, getStorageSummary, cloudAuthRepository) as T
}
