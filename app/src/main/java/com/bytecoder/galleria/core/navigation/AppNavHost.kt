package com.bytecoder.galleria.core.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.DisposableEffect
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.ui.platform.LocalContext
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.Scaffold
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.compose.currentBackStackEntryAsState
import com.bytecoder.galleria.core.ui.components.AppBottomBar
import com.bytecoder.galleria.core.ui.components.AppNavigationItem
import com.bytecoder.galleria.core.ui.components.AppModalBottomSheet
import com.bytecoder.galleria.core.ui.components.AppMediaActionsSheetContent
import com.bytecoder.galleria.core.permissions.MediaPermissionManager
import com.bytecoder.galleria.core.di.AppContainer
import com.bytecoder.galleria.core.navigation.AppShellViewModel
import com.bytecoder.galleria.core.navigation.AppShellViewModelFactory
import com.bytecoder.galleria.feature.albums.AlbumsScreen
import com.bytecoder.galleria.feature.albums.AlbumDetailScreen
import com.bytecoder.galleria.feature.albums.component.CreateAlbumSheetContent
import com.bytecoder.galleria.feature.albums.AddToAlbumScreen
import com.bytecoder.galleria.feature.folders.FoldersScreen
import com.bytecoder.galleria.feature.folders.FolderMediaScreen
import com.bytecoder.galleria.feature.folders.component.FolderInformationSheetContent
import com.bytecoder.galleria.feature.library.component.LibraryCollectionScreen
import com.bytecoder.galleria.feature.favourite.FavouriteScreen
import com.bytecoder.galleria.feature.memories.MemoriesScreen
import com.bytecoder.galleria.feature.people.PeopleScreen
import com.bytecoder.galleria.feature.places.PlacesScreen
import com.bytecoder.galleria.feature.downloads.DownloadsScreen
import com.bytecoder.galleria.feature.archived.ArchivedScreen
import com.bytecoder.galleria.feature.recyclebin.RecycleBinScreen
import com.bytecoder.galleria.feature.camera.CameraScreen
import com.bytecoder.galleria.feature.whatsapp.WhatsAppScreen
import com.bytecoder.galleria.feature.more.MoreScreen
import com.bytecoder.galleria.feature.more.MoreDetailScreen
import com.bytecoder.galleria.feature.more.whatsnew.WhatsNewScreen
import com.bytecoder.galleria.feature.about.AboutScreen
import com.bytecoder.galleria.feature.onboarding.OnboardingScreen
import com.bytecoder.galleria.feature.splash.SplashScreen
import com.bytecoder.galleria.feature.permissions.PermissionScreen
import com.bytecoder.galleria.feature.empty.EmptyGalleryScreen
import com.bytecoder.galleria.feature.recent.RecentRoute
import com.bytecoder.galleria.feature.search.SearchRoute
import com.bytecoder.galleria.feature.search.component.SearchFiltersSheetContent
import com.bytecoder.galleria.feature.settings.SettingsScreen
import com.bytecoder.galleria.feature.settings.detail.SettingsDetailScreen
import com.bytecoder.galleria.feature.settings.storage.StorageAnalyzerScreen
import com.bytecoder.galleria.feature.settings.widget.WidgetSettingsScreen
import com.bytecoder.galleria.feature.vault.VaultScreen
import com.bytecoder.galleria.feature.vault.lock.AppLockScreen
import com.bytecoder.galleria.feature.viewer.ViewerRoute
import com.bytecoder.galleria.feature.viewer.MediaDetailsScreen
import com.bytecoder.galleria.feature.viewer.MediaInformationScreen
import com.bytecoder.galleria.feature.viewer.WallpaperScreen
import com.bytecoder.galleria.feature.viewer.ShareMediaScreen
import com.bytecoder.galleria.feature.viewer.EditMediaScreen
import com.bytecoder.galleria.feature.viewer.ViewerEvent
import com.bytecoder.galleria.feature.viewer.ViewerViewModel
import com.bytecoder.galleria.feature.viewer.ViewerViewModelFactory
import com.bytecoder.galleria.domain.model.MediaItem
import kotlinx.coroutines.launch

private const val RECENT_ROUTE = "recent"
private const val ALBUMS_ROUTE = "albums"
private const val FOLDERS_ROUTE = "folders"
private const val FOLDER_ROUTE = "folder/{name}"
private const val MORE_ROUTE = "more"
private const val SEARCH_ROUTE = "search"
private const val VIEWER_ROUTE = "viewer/{mediaId}"
private const val SETTINGS_ROUTE = "settings"
private const val VAULT_ROUTE = "vault"
private const val ONBOARDING_ROUTE = "onboarding"
private const val LIBRARY_ROUTE = "library/{title}"
private const val ALBUM_DETAIL_ROUTE = "album/{name}"
private const val SPLASH_ROUTE = "splash"
private const val PERMISSION_ROUTE = "onboarding/permission"
private const val EMPTY_ROUTE = "empty"
private const val APP_LOCK_ROUTE = "app/lock"
private const val APP_UNLOCK_ROUTE = "app/unlock"
private const val CAMERA_ROUTE = "collection/camera"
private const val WHATSAPP_ROUTE = "collection/whatsapp"
private const val STORAGE_ANALYZER_ROUTE = "settings/storage-analyzer"
private const val WIDGET_SETTINGS_ROUTE = "settings/widgets"
private const val WHATS_NEW_ROUTE = "more/whats-new"
private const val ABOUT_ROUTE = "more/about"

private enum class AppSheet {
    SearchFilters, CreateAlbum, FolderInfo,
    SettingsDetail, MoreDetail, MediaActions, MediaDetails, ShareMedia, EditMedia,
    MediaInformation, Wallpaper, AddToAlbum,
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppNavHost(appContainer: AppContainer) {
    val context = LocalContext.current
    val shellViewModel: AppShellViewModel = viewModel(factory = AppShellViewModelFactory(appContainer.profileRepository))
    val profile by shellViewModel.profile.collectAsStateWithLifecycle()
    val startDestination = remember { if (MediaPermissionManager.hasMediaAccess(context)) RECENT_ROUTE else SPLASH_ROUTE }
    val navController = rememberNavController()
    val lifecycleOwner = LocalLifecycleOwner.current
    var activeSheet by remember { mutableStateOf<AppSheet?>(null) }
    var selectedFolder by remember { mutableStateOf("") }
    var selectedDetailTitle by remember { mutableStateOf("") }
    var selectedMediaId by remember { mutableStateOf<Long?>(null) }
    var selectedMediaIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var selectedMediaForAction by remember { mutableStateOf<MediaItem?>(null) }
    var selectedSearchType by remember { mutableStateOf("All") }
    var selectedSearchDateRange by remember { mutableStateOf("Any time") }
    var permissionDenied by remember { mutableStateOf(false) }
    var shouldLockOnResume by remember { mutableStateOf(false) }

    fun openExternalUrl(url: String) {
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        }
    }

    fun openAboutAction(action: String) {
        when (action) {
            "Website" -> openExternalUrl("https://galleria.app")
            "Support" -> openExternalUrl("mailto:help@galleria.app")
            "Rate Us" -> {
                val marketIntent = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=${context.packageName}"))
                runCatching { context.startActivity(marketIntent) }
                    .onFailure { openExternalUrl("https://play.google.com/store/apps/details?id=${context.packageName}") }
            }
            "Share App" -> {
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_SUBJECT, "Galleria")
                    putExtra(Intent.EXTRA_TEXT, "Discover Galleria, a modern gallery for your memories.")
                }
                runCatching { context.startActivity(Intent.createChooser(shareIntent, "Share Galleria")) }
            }
            "What’s new" -> navController.navigate(WHATS_NEW_ROUTE)
            "Licenses" -> openExternalUrl("https://galleria.app/licenses")
            "Privacy Policy" -> openExternalUrl("https://galleria.app/privacy")
            "Terms of Service" -> openExternalUrl("https://galleria.app/terms")
        }
    }

    DisposableEffect(lifecycleOwner, appContainer) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> {
                    if (appContainer.hasAppLockPin && navController.currentDestination?.route !in setOf(APP_LOCK_ROUTE, APP_UNLOCK_ROUTE)) {
                        shouldLockOnResume = true
                    }
                }
                Lifecycle.Event.ON_START -> {
                    if (shouldLockOnResume && navController.currentDestination?.route !in setOf(APP_LOCK_ROUTE, APP_UNLOCK_ROUTE)) {
                        shouldLockOnResume = false
                        navController.navigate(APP_UNLOCK_ROUTE)
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val mediaPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        if (MediaPermissionManager.hasAnyMediaAccess(context)) {
            permissionDenied = false
            navController.navigate(RECENT_ROUTE) {
                popUpTo(SPLASH_ROUTE) { inclusive = true }
            }
        } else {
            permissionDenied = true
        }
    }
    val items = listOf(
        AppNavigationItem(RECENT_ROUTE, "Recent", "◷"),
        AppNavigationItem(ALBUMS_ROUTE, "Albums", "▦"),
        AppNavigationItem(FOLDERS_ROUTE, "Folders", "▰"),
        AppNavigationItem(MORE_ROUTE, "More", "•••"),
    )
    val currentRoute = navController.currentBackStackEntryAsState().value?.destination?.route ?: RECENT_ROUTE
    var selectionModeActive by remember { mutableStateOf(false) }
    LaunchedEffect(currentRoute) {
        if (currentRoute !in setOf(RECENT_ROUTE, FOLDER_ROUTE)) selectionModeActive = false
    }
    val showBottomBar = currentRoute in setOf(RECENT_ROUTE, ALBUMS_ROUTE, FOLDERS_ROUTE, MORE_ROUTE) && !selectionModeActive
    Scaffold(
        bottomBar = if (showBottomBar) {
            {
            AppBottomBar(currentRoute, items) { route ->
                navController.navigate(route) { launchSingleTop = true }
            }
            }
        } else {
            {}
        },
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = startDestination,
            modifier = androidx.compose.ui.Modifier.fillMaxSize().padding(padding),
        ) {
            composable(SPLASH_ROUTE) {
                SplashScreen(onContinue = { navController.navigate(ONBOARDING_ROUTE) })
            }
            composable(ONBOARDING_ROUTE) {
                OnboardingScreen(onContinue = {
                    navController.navigate(PERMISSION_ROUTE) {
                        popUpTo(ONBOARDING_ROUTE) { inclusive = true }
                    }
                })
            }
            composable(PERMISSION_ROUTE) {
                PermissionScreen(
                    hasAccess = MediaPermissionManager.hasAnyMediaAccess(context),
                    permissionDenied = permissionDenied,
                    onContinue = { mediaPermissionLauncher.launch(MediaPermissionManager.requiredPermissions()) },
                    onOpenSettings = {
                        context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}")))
                    },
                    onBack = { navController.popBackStack() },
                )
            }
            composable(RECENT_ROUTE) {
                RecentRoute(
                    appContainer = appContainer,
                    profile = profile,
                    onOpenSearch = { navController.navigate(SEARCH_ROUTE) },
                    onOpenViewer = { media ->
                        selectedMediaId = media.id
                        navController.navigate("viewer/${media.id}")
                    },
                    onMediaLongPressed = { media ->
                        Unit
                    },
                    onAddSelectedToAlbum = { ids ->
                        selectedMediaIds = ids
                        activeSheet = AppSheet.AddToAlbum
                    },
                    onSelectionModeChanged = { selectionModeActive = it },
                    onProfileItemSelected = { item ->
                        when (item) {
                            "Settings" -> navController.navigate(SETTINGS_ROUTE)
                            "What's new" -> navController.navigate(WHATS_NEW_ROUTE)
                            "About" -> navController.navigate(ABOUT_ROUTE)
                            else -> { selectedDetailTitle = item; activeSheet = AppSheet.MoreDetail }
                        }
                    },
                    onRequestPermission = { mediaPermissionLauncher.launch(MediaPermissionManager.requiredPermissions()) },
                )
            }
            composable(ALBUMS_ROUTE) {
                AlbumsScreen(
                    appContainer = appContainer,
                    profile = profile,
                    onOpenAlbum = { name -> navController.navigate("album/${name.replace(" ", "_")}") },
                    onCreateAlbum = { activeSheet = AppSheet.CreateAlbum },
                    onSearch = { navController.navigate(SEARCH_ROUTE) },
                    onProfileItemSelected = { item ->
                        when (item) {
                            "Settings" -> navController.navigate(SETTINGS_ROUTE)
                            "What's new" -> navController.navigate(WHATS_NEW_ROUTE)
                            "About" -> navController.navigate(ABOUT_ROUTE)
                            else -> { selectedDetailTitle = item; activeSheet = AppSheet.MoreDetail }
                        }
                    },
                )
            }
            composable(FOLDERS_ROUTE) {
                FoldersScreen(appContainer = appContainer, profile = profile, onOpenInformation = { name ->
                    selectedFolder = name
                    activeSheet = AppSheet.FolderInfo
                }, onOpenFolder = { name ->
                    navController.navigate("folder/${Uri.encode(name)}")
                }, onProfileItemSelected = { item ->
                    when (item) {
                        "Settings" -> navController.navigate(SETTINGS_ROUTE)
                        "What's new" -> navController.navigate(WHATS_NEW_ROUTE)
                        "About" -> navController.navigate(ABOUT_ROUTE)
                        else -> { selectedDetailTitle = item; activeSheet = AppSheet.MoreDetail }
                    }
                }, onSearch = { navController.navigate(SEARCH_ROUTE) })
            }
            composable(MORE_ROUTE) {
                MoreScreen(
                    appContainer = appContainer,
                    profile = profile,
                    onOpenLibrary = { title -> navController.navigate("library/${title.replace(" ", "_")}") },
                    onOpenVault = { navController.navigate(VAULT_ROUTE) },
                    onOpenSettings = { navController.navigate(SETTINGS_ROUTE) },
                    onOpenDetail = { title ->
                        if (title == "About") {
                            navController.navigate(ABOUT_ROUTE)
                        } else {
                            selectedDetailTitle = title
                            activeSheet = AppSheet.MoreDetail
                        }
                    },
                    onOpenSpecial = { title ->
                        when (title) {
                            "Camera collection" -> navController.navigate(CAMERA_ROUTE)
                            "WhatsApp collection" -> navController.navigate(WHATSAPP_ROUTE)
                            "App lock" -> navController.navigate(APP_LOCK_ROUTE)
                            "Storage analyzer" -> navController.navigate(STORAGE_ANALYZER_ROUTE)
                            "What’s new" -> navController.navigate(WHATS_NEW_ROUTE)
                        }
                    },
                    onSearch = { navController.navigate(SEARCH_ROUTE) },
                )
            }
            composable(SEARCH_ROUTE) { SearchRoute(appContainer = appContainer, onBack = { navController.popBackStack() }, onFilters = { activeSheet = AppSheet.SearchFilters }, onOpenViewer = { media -> selectedMediaId = media.id; navController.navigate("viewer/${media.id}") }, filterType = selectedSearchType, dateRange = selectedSearchDateRange, onAddSelectedToAlbum = { ids -> selectedMediaIds = ids; activeSheet = AppSheet.AddToAlbum }) }
            composable(VIEWER_ROUTE) { entry ->
                val mediaId = entry.arguments?.getString("mediaId")?.toLongOrNull() ?: -1L
                ViewerRoute(
                    appContainer = appContainer,
                    mediaId = mediaId,
                    onBack = { navController.popBackStack() },
                    onDetails = { activeSheet = AppSheet.MediaDetails },
                    onShare = { activeSheet = AppSheet.ShareMedia },
                    onEdit = { activeSheet = AppSheet.EditMedia },
                    onWallpaper = { activeSheet = AppSheet.Wallpaper },
                    onAddToAlbum = { activeSheet = AppSheet.AddToAlbum },
                )
            }
            composable(SETTINGS_ROUTE) {
                SettingsScreen(
                    onBack = { navController.popBackStack() },
                    onOpenDetail = { title ->
                        if (title == "App lock") {
                            navController.navigate(APP_LOCK_ROUTE)
                        } else if (title == "What's new") {
                            navController.navigate(WHATS_NEW_ROUTE)
                        } else if (title == "Widgets") {
                            navController.navigate(WIDGET_SETTINGS_ROUTE)
                        } else if (title == "About") {
                            navController.navigate(ABOUT_ROUTE)
                        } else {
                            selectedDetailTitle = title
                            activeSheet = AppSheet.SettingsDetail
                        }
                    },
                )
            }
            composable(VAULT_ROUTE) {
                // Vault is always gated. First-time users create a PIN here; returning
                // users must verify their existing PIN before any protected media is shown.
                var unlocked by remember { mutableStateOf(false) }
                if (unlocked) {
                    VaultScreen(
                        appContainer = appContainer,
                        onBack = { navController.popBackStack() },
                        onSetPin = { navController.navigate(APP_LOCK_ROUTE) },
                        onOpenViewer = { media ->
                            selectedMediaId = media.id
                            navController.navigate("viewer/${media.id}")
                        },
                        onAddSelectedToAlbum = { ids -> selectedMediaIds = ids; activeSheet = AppSheet.AddToAlbum },
                    )
                } else {
                    AppLockScreen(
                        appContainer = appContainer,
                        onBack = { navController.popBackStack() },
                        // Existing PINs unlock the vault; a missing PIN starts creation.
                        allowChange = !appContainer.hasAppLockPin,
                        onSuccess = { unlocked = true },
                    )
                }
            }
            composable(APP_LOCK_ROUTE) { AppLockScreen(appContainer = appContainer, onBack = { navController.popBackStack() }) }
            composable(APP_UNLOCK_ROUTE) { AppLockScreen(appContainer = appContainer, onBack = { navController.popBackStack() }, allowChange = false) }
            composable(EMPTY_ROUTE) { EmptyGalleryScreen(onBack = { navController.popBackStack() }) }
            composable(LIBRARY_ROUTE) { entry ->
                val title = entry.arguments?.getString("title")?.replace("_", " ") ?: "Library"
                val onBack: () -> Unit = { navController.popBackStack(); Unit }
                val onOpenViewer: (com.bytecoder.galleria.domain.model.MediaItem) -> Unit = { media ->
                    selectedMediaId = media.id
                    navController.navigate("viewer/${media.id}")
                }
                when (title) {
                    "Favorites" -> FavouriteScreen(appContainer, onBack, onOpenViewer)
                    "Memories" -> MemoriesScreen(appContainer, onBack, onOpenViewer)
                    "People" -> PeopleScreen(appContainer, onBack, onOpenViewer)
                    "Places" -> PlacesScreen(appContainer, onBack, onOpenViewer)
                    "Downloads" -> DownloadsScreen(appContainer, onBack, onOpenViewer)
                    "Archived" -> ArchivedScreen(appContainer, onBack, onOpenViewer)
                    "Recycle Bin" -> RecycleBinScreen(appContainer, onBack, onOpenViewer)
                    else -> LibraryCollectionScreen(appContainer, title, onBack, onOpenViewer, onAddSelectedToAlbum = { ids -> selectedMediaIds = ids; activeSheet = AppSheet.AddToAlbum })
                }
            }
            composable(ALBUM_DETAIL_ROUTE) { entry ->
                val name = entry.arguments?.getString("name")?.replace("_", " ") ?: "Album"
                AlbumDetailScreen(
                    appContainer,
                    name,
                    onBack = { navController.popBackStack() },
                    onOpenViewer = { media ->
                        selectedMediaId = media.id
                        navController.navigate("viewer/${media.id}")
                    },
                    onAddSelectedToAlbum = { ids -> selectedMediaIds = ids; activeSheet = AppSheet.AddToAlbum },
                )
            }
            composable(CAMERA_ROUTE) {
                CameraScreen(appContainer, onBack = { navController.popBackStack() }, onOpenViewer = { media ->
                    selectedMediaId = media.id
                    navController.navigate("viewer/${media.id}")
                })
            }
            composable(WHATSAPP_ROUTE) {
                WhatsAppScreen(appContainer, onBack = { navController.popBackStack() }, onOpenViewer = { media ->
                    selectedMediaId = media.id
                    navController.navigate("viewer/${media.id}")
                })
            }
            composable(FOLDER_ROUTE) { entry ->
                val folderName = Uri.decode(entry.arguments?.getString("name").orEmpty())
                FolderMediaScreen(
                    appContainer = appContainer,
                    folderPath = folderName,
                    onBack = { navController.popBackStack() },
                    onOpenFolder = { childPath -> navController.navigate("folder/${Uri.encode(childPath)}") },
                    onOpenInformation = { path ->
                        selectedFolder = path
                        activeSheet = AppSheet.FolderInfo
                    },
                    onMediaLongPressed = { media ->
                        Unit
                    },
                    onAddSelectedToAlbum = { ids ->
                        selectedMediaIds = ids
                        activeSheet = AppSheet.AddToAlbum
                    },
                    onSelectionModeChanged = { selectionModeActive = it },
                    onOpenViewer = { media ->
                        selectedMediaId = media.id
                        navController.navigate("viewer/${media.id}")
                    },
                )
            }
            composable(STORAGE_ANALYZER_ROUTE) { StorageAnalyzerScreen(appContainer = appContainer, onBack = { navController.popBackStack() }) }
            composable(WIDGET_SETTINGS_ROUTE) { WidgetSettingsScreen(onBack = { navController.popBackStack() }) }
            composable(WHATS_NEW_ROUTE) { WhatsNewScreen(onBack = { navController.popBackStack() }) }
            composable(ABOUT_ROUTE) { AboutScreen(onBack = { navController.popBackStack() }, onAction = ::openAboutAction) }
        }
    }
    if (activeSheet != null) {
        val sheet = activeSheet
        AppModalBottomSheet(
            title = when (sheet) {
                AppSheet.SearchFilters -> "Search filters"
                AppSheet.CreateAlbum -> "Create album"
                AppSheet.FolderInfo -> selectedFolder
                AppSheet.SettingsDetail, AppSheet.MoreDetail -> selectedDetailTitle
                AppSheet.MediaActions -> "Media actions"
                AppSheet.MediaDetails -> "Media details"
                AppSheet.ShareMedia -> "Share media"
                AppSheet.EditMedia -> "Edit photo"
                AppSheet.MediaInformation -> "Media information"
                AppSheet.Wallpaper -> "Set as wallpaper"
                AppSheet.AddToAlbum -> "Add to album"
                null -> ""
            },
            onDismissRequest = { activeSheet = null },
            showDismissButton = !(sheet == AppSheet.MoreDetail && selectedDetailTitle == "Profile"),
            onBack = if (sheet == AppSheet.MoreDetail && selectedDetailTitle == "Profile") {
                { activeSheet = null }
            } else {
                null
            },
        ) {
            when (sheet) {
                AppSheet.SearchFilters -> SearchFiltersSheetContent(initialType = selectedSearchType, initialRange = selectedSearchDateRange, onChanged = { type, range -> selectedSearchType = type; selectedSearchDateRange = range })
                AppSheet.CreateAlbum -> CreateAlbumSheetContent(appContainer = appContainer, onCreated = { activeSheet = null })
                AppSheet.FolderInfo -> FolderInformationSheetContent(selectedFolder, appContainer)
                AppSheet.SettingsDetail -> SettingsDetailScreen(appContainer = appContainer, title = selectedDetailTitle, onBack = { activeSheet = null })
                AppSheet.MoreDetail -> MoreDetailScreen(
                    title = selectedDetailTitle,
                    onBack = { activeSheet = null },
                    onAction = {},
                    appContainer = appContainer,
                )
                AppSheet.MediaActions -> {
                    val actionViewModel: ViewerViewModel = viewModel(
                        key = "media-actions-${selectedMediaId ?: -1L}",
                        factory = ViewerViewModelFactory(selectedMediaId ?: -1L, appContainer),
                    )
                    AppMediaActionsSheetContent(
                        onOpen = {
                            val id = selectedMediaId
                            activeSheet = null
                            if (id != null) navController.navigate("viewer/$id")
                        },
                        onFavorite = {
                            actionViewModel.onEvent(ViewerEvent.ToggleFavorite)
                            activeSheet = null
                        },
                        onArchive = {
                            actionViewModel.onEvent(ViewerEvent.Archive)
                            activeSheet = null
                        },
                        onDelete = {
                            actionViewModel.onEvent(ViewerEvent.MoveToRecycleBin)
                            activeSheet = null
                        },
                        onAddToAlbum = {
                            selectedMediaIds = selectedMediaId?.let(::setOf) ?: emptySet()
                            activeSheet = AppSheet.AddToAlbum
                        },
                        onDetails = { activeSheet = AppSheet.MediaDetails },
                        onShare = { activeSheet = AppSheet.ShareMedia },
                        onCopy = {
                            selectedMediaForAction?.let { appContainer.mediaClipboard.copy(it.uri) }
                            activeSheet = null
                        },
                        onCut = {
                            selectedMediaForAction?.let { appContainer.mediaClipboard.cut(it.uri) }
                            activeSheet = null
                        },
                    )
                }
                AppSheet.MediaDetails -> MediaDetailsScreen(
                    appContainer = appContainer,
                    mediaId = selectedMediaId ?: -1L,
                    onBack = { activeSheet = null },
                    onInformation = { activeSheet = AppSheet.MediaInformation },
                )
                AppSheet.ShareMedia -> ShareMediaScreen(appContainer = appContainer, mediaId = selectedMediaId ?: -1L, onBack = { activeSheet = null })
                AppSheet.EditMedia -> EditMediaScreen(appContainer = appContainer, mediaId = selectedMediaId ?: -1L, onBack = { activeSheet = null })
                AppSheet.MediaInformation -> MediaInformationScreen(appContainer = appContainer, mediaId = selectedMediaId ?: -1L, onBack = { activeSheet = null })
                AppSheet.Wallpaper -> WallpaperScreen(appContainer = appContainer, mediaId = selectedMediaId ?: -1L, onBack = { activeSheet = null })
                AppSheet.AddToAlbum -> AddToAlbumScreen(appContainer = appContainer, mediaIds = selectedMediaIds.ifEmpty { selectedMediaId?.let(::setOf) ?: emptySet() }, onBack = { activeSheet = null })
                null -> Unit
            }
        }
    }
}
