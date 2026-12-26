package com.bytecoder.galleria.core.di

import android.content.Context
import com.bytecoder.galleria.data.datasource.local.MediaStoreDataSource
import com.bytecoder.galleria.data.datasource.local.MediaStoreCollectionDataSource
import com.bytecoder.galleria.data.datasource.local.MediaStoreStorageDataSource
import com.bytecoder.galleria.data.datasource.local.MediaStatePreferencesDataSource
import com.bytecoder.galleria.data.datasource.local.CustomAlbumPreferencesDataSource
import com.bytecoder.galleria.data.datasource.local.AppLockPreferencesDataSource
import com.bytecoder.galleria.data.datasource.local.AlbumMembershipPreferencesDataSource
import com.bytecoder.galleria.data.datasource.local.SettingsPreferencesDataSource
import com.bytecoder.galleria.data.datasource.local.MediaStoreDuplicateDataSource
import com.bytecoder.galleria.data.datasource.local.EncryptedVaultDataSource
import com.bytecoder.galleria.data.datasource.local.SearchHistoryPreferencesDataSource
import com.bytecoder.galleria.data.datasource.local.MediaMetadataDataSource
import com.bytecoder.galleria.data.datasource.local.MediaEditorDataSource
import com.bytecoder.galleria.data.datasource.local.MediaFileOperationsDataSource
import com.bytecoder.galleria.data.datasource.local.ProfilePreferencesDataSource
import com.bytecoder.galleria.data.mapper.MediaItemMapper
import com.bytecoder.galleria.data.mapper.MediaCollectionMapper
import com.bytecoder.galleria.data.mapper.StorageSummaryMapper
import com.bytecoder.galleria.data.mapper.SettingsMapper
import com.bytecoder.galleria.data.repository.MediaRepositoryImpl
import com.bytecoder.galleria.data.repository.MediaCollectionRepositoryImpl
import com.bytecoder.galleria.data.repository.StorageRepositoryImpl
import com.bytecoder.galleria.data.repository.MediaStateRepositoryImpl
import com.bytecoder.galleria.data.repository.AppLockRepositoryImpl
import com.bytecoder.galleria.data.repository.AlbumMembershipRepositoryImpl
import com.bytecoder.galleria.data.repository.SettingsRepositoryImpl
import com.bytecoder.galleria.data.repository.DuplicateRepositoryImpl
import com.bytecoder.galleria.data.repository.VaultRepositoryImpl
import com.bytecoder.galleria.data.repository.SearchHistoryRepositoryImpl
import com.bytecoder.galleria.data.repository.ProfileRepositoryImpl
import com.bytecoder.galleria.data.repository.MediaMetadataRepositoryImpl
import com.bytecoder.galleria.data.repository.MediaEditorRepositoryImpl
import com.bytecoder.galleria.data.repository.MediaFileOperationsRepositoryImpl
import com.bytecoder.galleria.domain.repository.MediaRepository
import com.bytecoder.galleria.domain.repository.MediaCollectionRepository
import com.bytecoder.galleria.domain.repository.StorageRepository
import com.bytecoder.galleria.domain.repository.MediaStateRepository
import com.bytecoder.galleria.domain.repository.AppLockRepository
import com.bytecoder.galleria.domain.repository.AlbumMembershipRepository
import com.bytecoder.galleria.domain.repository.SettingsRepository
import com.bytecoder.galleria.domain.repository.DuplicateRepository
import com.bytecoder.galleria.domain.repository.VaultRepository
import com.bytecoder.galleria.domain.repository.SearchHistoryRepository
import com.bytecoder.galleria.domain.repository.ProfileRepository
import com.bytecoder.galleria.domain.repository.ListDisplayPreferencesRepository
import com.bytecoder.galleria.data.repository.ListDisplayPreferencesRepositoryImpl
import com.bytecoder.galleria.data.datasource.local.WallpaperDataSource
import com.bytecoder.galleria.data.repository.WallpaperRepositoryImpl
import com.bytecoder.galleria.domain.usecase.GetAlbumsUseCase
import com.bytecoder.galleria.domain.usecase.GetCollectionMediaUseCase
import com.bytecoder.galleria.domain.usecase.SearchMediaUseCase
import com.bytecoder.galleria.domain.usecase.GetRecentMediaUseCase
import com.bytecoder.galleria.domain.usecase.GetStorageSummaryUseCase
import com.bytecoder.galleria.domain.usecase.CreateAlbumUseCase
import com.bytecoder.galleria.domain.usecase.RenameAlbumUseCase
import com.bytecoder.galleria.domain.usecase.DeleteAlbumUseCase
import com.bytecoder.galleria.domain.usecase.GetMediaItemUseCase
import com.bytecoder.galleria.domain.usecase.GetMediaStateCollectionUseCase
import com.bytecoder.galleria.domain.usecase.SetMediaStateUseCase
import com.bytecoder.galleria.domain.usecase.SetAppLockPinUseCase
import com.bytecoder.galleria.domain.usecase.VerifyAppLockPinUseCase
import com.bytecoder.galleria.domain.usecase.GetAlbumMediaUseCase
import com.bytecoder.galleria.domain.usecase.AddMediaToAlbumUseCase
import com.bytecoder.galleria.domain.usecase.GetSettingsUseCase
import com.bytecoder.galleria.core.navigation.ViewerSession
import com.bytecoder.galleria.domain.usecase.UpdateSettingsUseCase
import com.bytecoder.galleria.domain.usecase.FindDuplicatesUseCase
import com.bytecoder.galleria.domain.usecase.ObserveVaultMediaUseCase
import com.bytecoder.galleria.domain.usecase.AddMediaToVaultUseCase
import com.bytecoder.galleria.domain.usecase.RemoveMediaFromVaultUseCase
import com.bytecoder.galleria.domain.usecase.GetRecentSearchesUseCase
import com.bytecoder.galleria.domain.usecase.SaveRecentSearchUseCase
import com.bytecoder.galleria.domain.usecase.RemoveRecentSearchUseCase
import com.bytecoder.galleria.domain.usecase.ClearRecentSearchesUseCase
import com.bytecoder.galleria.domain.usecase.GetMediaMetadataUseCase
import com.bytecoder.galleria.domain.usecase.ExportEditedImageUseCase
import com.bytecoder.galleria.domain.usecase.PermanentlyDeleteMediaUseCase
import com.bytecoder.galleria.domain.usecase.CopyMediaToFolderUseCase
import com.bytecoder.galleria.domain.usecase.MoveMediaToFolderUseCase
import com.bytecoder.galleria.core.clipboard.MediaClipboard
import com.bytecoder.galleria.domain.usecase.SetWallpaperUseCase
import com.bytecoder.galleria.data.mapper.DuplicateSummaryMapper

class AppContainer(context: Context) {
    val viewerSession = ViewerSession()
    val mediaClipboard = MediaClipboard()
    val mediaRepository: MediaRepository = MediaRepositoryImpl(
        mediaStoreDataSource = MediaStoreDataSource(context.contentResolver),
        mediaItemMapper = MediaItemMapper(),
    )

    private val albumMembershipDataSource = AlbumMembershipPreferencesDataSource(
        context.getSharedPreferences("album_memberships", Context.MODE_PRIVATE),
    )

    private val mediaCollectionRepository: MediaCollectionRepository = MediaCollectionRepositoryImpl(
        dataSource = MediaStoreCollectionDataSource(context.contentResolver),
        mapper = MediaCollectionMapper(),
        customAlbums = CustomAlbumPreferencesDataSource(
            context.getSharedPreferences("custom_albums", Context.MODE_PRIVATE),
        ),
        membershipDataSource = albumMembershipDataSource,
        mediaRepository = mediaRepository,
    )

    private val storageRepository: StorageRepository = StorageRepositoryImpl(
        dataSource = MediaStoreStorageDataSource(context.contentResolver),
        mapper = StorageSummaryMapper(),
    )

    private val mediaStateRepository: MediaStateRepository = MediaStateRepositoryImpl(
        mediaRepository = mediaRepository,
        stateDataSource = MediaStatePreferencesDataSource(
            context.getSharedPreferences("media_state", Context.MODE_PRIVATE),
        ),
    )

    val appLockRepository: AppLockRepository = AppLockRepositoryImpl(
        AppLockPreferencesDataSource(context.getSharedPreferences("app_lock", Context.MODE_PRIVATE)),
    )

    private val albumMembershipRepository: AlbumMembershipRepository = AlbumMembershipRepositoryImpl(
        mediaRepository = mediaRepository,
        membershipDataSource = albumMembershipDataSource,
    )

    private val settingsRepository: SettingsRepository = SettingsRepositoryImpl(
        SettingsPreferencesDataSource(context.getSharedPreferences("settings", Context.MODE_PRIVATE)),
        SettingsMapper(),
    )

    private val duplicateRepository: DuplicateRepository = DuplicateRepositoryImpl(
        dataSource = MediaStoreDuplicateDataSource(context.contentResolver),
        mapper = DuplicateSummaryMapper(),
    )

    val vaultRepository: VaultRepository = VaultRepositoryImpl(
        EncryptedVaultDataSource(context.getSharedPreferences("vault", Context.MODE_PRIVATE)),
    )

    private val searchHistoryRepository: SearchHistoryRepository = SearchHistoryRepositoryImpl(
        SearchHistoryPreferencesDataSource(context.getSharedPreferences("search_history", Context.MODE_PRIVATE)),
    )

    val profileRepository: ProfileRepository = ProfileRepositoryImpl(
        ProfilePreferencesDataSource(
            preferences = context.getSharedPreferences("local_profile", Context.MODE_PRIVATE),
            contentResolver = context.contentResolver,
            filesDir = context.filesDir,
        ),
    )
    val listDisplayPreferencesRepository: ListDisplayPreferencesRepository = ListDisplayPreferencesRepositoryImpl(
        context.getSharedPreferences("list_display_preferences", Context.MODE_PRIVATE),
    )

    val getRecentMediaUseCase = GetRecentMediaUseCase(mediaRepository, mediaStateRepository, vaultRepository)
    val getMediaItemUseCase = GetMediaItemUseCase(mediaRepository)
    val getMediaMetadataUseCase = GetMediaMetadataUseCase(MediaMetadataRepositoryImpl(MediaMetadataDataSource(context.contentResolver)))
    val exportEditedImageUseCase = ExportEditedImageUseCase(MediaEditorRepositoryImpl(MediaEditorDataSource(context.contentResolver)))
    private val mediaFileOperationsRepository = MediaFileOperationsRepositoryImpl(MediaFileOperationsDataSource(context.contentResolver))
    val copyMediaToFolderUseCase = CopyMediaToFolderUseCase(mediaFileOperationsRepository)
    val moveMediaToFolderUseCase = MoveMediaToFolderUseCase(mediaFileOperationsRepository)
    val permanentlyDeleteMediaUseCase = PermanentlyDeleteMediaUseCase(mediaRepository)
    val setWallpaperUseCase = SetWallpaperUseCase(WallpaperRepositoryImpl(WallpaperDataSource(context)))
    val getAlbumsUseCase = GetAlbumsUseCase(mediaCollectionRepository)
    val getCollectionMediaUseCase = GetCollectionMediaUseCase(mediaRepository, vaultRepository)
    val searchMediaUseCase = SearchMediaUseCase(mediaRepository, mediaStateRepository, vaultRepository)
    val getStorageSummaryUseCase = GetStorageSummaryUseCase(storageRepository)
    val createAlbumUseCase = CreateAlbumUseCase(mediaCollectionRepository)
    val renameAlbumUseCase = RenameAlbumUseCase(mediaCollectionRepository)
    val deleteAlbumUseCase = DeleteAlbumUseCase(mediaCollectionRepository)
    val getMediaStateCollectionUseCase = GetMediaStateCollectionUseCase(mediaStateRepository)
    val setMediaStateUseCase = SetMediaStateUseCase(mediaStateRepository)
    val purgeExpiredRecycleBinItemsUseCase = com.bytecoder.galleria.domain.usecase.PurgeExpiredRecycleBinItemsUseCase(mediaStateRepository)
    val setAppLockPinUseCase = SetAppLockPinUseCase(appLockRepository)
    val verifyAppLockPinUseCase = VerifyAppLockPinUseCase(appLockRepository)
    val hasAppLockPin: Boolean get() = appLockRepository.hasPin()
    val getAlbumMediaUseCase = GetAlbumMediaUseCase(albumMembershipRepository)
    val addMediaToAlbumUseCase = AddMediaToAlbumUseCase(albumMembershipRepository)
    val getSettingsUseCase = GetSettingsUseCase(settingsRepository)
    val updateSettingsUseCase = UpdateSettingsUseCase(settingsRepository)
    val findDuplicatesUseCase = FindDuplicatesUseCase(duplicateRepository)
    val observeVaultMediaUseCase = ObserveVaultMediaUseCase(vaultRepository)
    val addMediaToVaultUseCase = AddMediaToVaultUseCase(vaultRepository)
    val removeMediaFromVaultUseCase = RemoveMediaFromVaultUseCase(vaultRepository)
    val getRecentSearchesUseCase = GetRecentSearchesUseCase(searchHistoryRepository)
    val saveRecentSearchUseCase = SaveRecentSearchUseCase(searchHistoryRepository)
    val removeRecentSearchUseCase = RemoveRecentSearchUseCase(searchHistoryRepository)
    val clearRecentSearchesUseCase = ClearRecentSearchesUseCase(searchHistoryRepository)
}
