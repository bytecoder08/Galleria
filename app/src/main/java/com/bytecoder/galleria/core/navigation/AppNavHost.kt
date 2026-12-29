package com.bytecoder.galleria.core.navigation

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.bytecoder.galleria.core.di.AppContainer
import com.bytecoder.galleria.core.permissions.MediaPermissionManager
import com.bytecoder.galleria.core.ui.components.AppActionRow
import com.bytecoder.galleria.core.ui.components.AppBottomBar
import com.bytecoder.galleria.core.ui.components.AppMediaActionsSheet
import com.bytecoder.galleria.core.ui.components.AppModalBottomSheet
import com.bytecoder.galleria.core.ui.components.AppNavigationItem
import com.bytecoder.galleria.domain.model.LocalProfile
import com.bytecoder.galleria.domain.model.MediaItem
import com.bytecoder.galleria.feature.viewer.shareMediaWithSystemSheet
import com.bytecoder.galleria.feature.viewer.useMediaAsWithSystemChooser
import com.bytecoder.galleria.feature.about.AboutScreen
import com.bytecoder.galleria.feature.albums.AddToAlbumScreen
import com.bytecoder.galleria.feature.albums.AlbumDetailScreen
import com.bytecoder.galleria.feature.albums.AlbumsScreen
import com.bytecoder.galleria.feature.albums.component.CreateAlbumSheet
import com.bytecoder.galleria.feature.archived.ArchivedScreen
import com.bytecoder.galleria.feature.camera.CameraScreen
import com.bytecoder.galleria.feature.downloads.DownloadsScreen
import com.bytecoder.galleria.feature.empty.EmptyGalleryScreen
import com.bytecoder.galleria.feature.favourite.FavouriteScreen
import com.bytecoder.galleria.feature.library.LibraryCollectionScreen
import com.bytecoder.galleria.feature.memories.MemoriesScreen
import com.bytecoder.galleria.feature.more.MoreDetailScreen
import com.bytecoder.galleria.feature.more.MoreScreen
import com.bytecoder.galleria.feature.more.whatsnew.WhatsNewScreen
import com.bytecoder.galleria.feature.onboarding.OnboardingScreen
import com.bytecoder.galleria.feature.people.PeopleScreen
import com.bytecoder.galleria.feature.permissions.PermissionScreen
import com.bytecoder.galleria.feature.places.PlacesScreen
import com.bytecoder.galleria.feature.recent.RecentRoute
import com.bytecoder.galleria.feature.recyclebin.RecycleBinScreen
import com.bytecoder.galleria.feature.search.SearchRoute
import com.bytecoder.galleria.feature.search.component.SearchFiltersSheet
import com.bytecoder.galleria.feature.settings.SettingsScreen
import com.bytecoder.galleria.feature.settings.detail.SettingsDetailScreen
import com.bytecoder.galleria.feature.settings.widget.WidgetSettingsScreen
import com.bytecoder.galleria.feature.splash.SplashScreen
import com.bytecoder.galleria.feature.vault.VaultScreen
import com.bytecoder.galleria.feature.vault.lock.AppLockScreen
import com.bytecoder.galleria.feature.viewer.EditMediaScreen
import com.bytecoder.galleria.feature.viewer.MediaDetailsScreen
import com.bytecoder.galleria.feature.viewer.MediaInformationScreen
import com.bytecoder.galleria.feature.viewer.ShareMediaScreen
import com.bytecoder.galleria.feature.viewer.ViewerEvent
import com.bytecoder.galleria.feature.viewer.ViewerRoute
import com.bytecoder.galleria.feature.viewer.ViewerViewModel
import com.bytecoder.galleria.feature.viewer.ViewerViewModelFactory
import com.bytecoder.galleria.feature.viewer.WallpaperScreen
import com.bytecoder.galleria.feature.whatsapp.WhatsAppScreen
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch

private const val RECENT_ROUTE = "recent"
private const val ALBUMS_ROUTE = "albums"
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
private const val WIDGET_SETTINGS_ROUTE = "settings/widgets"
private const val CLOUD_BACKUP_ROUTE = "settings/cloud_backup"
private const val BACKUP_HISTORY_ROUTE = "settings/cloud_backup/history"
private const val PROFILE_ROUTE = "profile"
private const val PRIVACY_POLICY_ROUTE = "settings/privacy"
private const val SECURITY_ROUTE = "settings/security"
private const val TERMS_ROUTE = "settings/terms"
private const val SUPPORT_ROUTE = "settings/support"
private const val SMART_ALBUM_ROUTE = "smart_album/{category}"
private const val WHATS_NEW_ROUTE = "more/whats-new"
private const val ABOUT_ROUTE = "more/about"

private enum class AppSheet {
    SearchFilters, CreateAlbum,
    SettingsDetail, MoreDetail, MediaActions, MediaDetails, ShareMedia, EditMedia,
    MediaInformation, Wallpaper, AddToAlbum, AddTo, UseAs,
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppNavHost(appContainer: AppContainer) {
    val context = LocalContext.current
    val navScope = rememberCoroutineScope()
    val shellViewModel: AppShellViewModel = viewModel(factory = AppShellViewModelFactory(appContainer.profileRepository))
    val profile by shellViewModel.profile.collectAsStateWithLifecycle()
    val startDestination = remember { if (MediaPermissionManager.hasMediaAccess(context)) RECENT_ROUTE else SPLASH_ROUTE }
    val navController = rememberNavController()
    var activeSheet by remember { mutableStateOf<AppSheet?>(null) }
    var selectedDetailTitle by remember { mutableStateOf("") }
    var selectedMediaId by remember { mutableStateOf<Long?>(null) }
    var selectedMediaIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var permissionDenied by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    var selectedSearchType by remember { mutableStateOf("All") }
    var selectedSearchDateRange by remember { mutableStateOf("Any time") }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                if (navController.currentBackStackEntry != null) {
                    val currentRoute = navController.currentDestination?.route
                    if (currentRoute != null &&
                        !MediaPermissionManager.hasMediaAccess(context) &&
                        currentRoute != SPLASH_ROUTE &&
                        currentRoute != ONBOARDING_ROUTE &&
                        currentRoute != PERMISSION_ROUTE &&
                        currentRoute != CLOUD_BACKUP_ROUTE &&
                        currentRoute != BACKUP_HISTORY_ROUTE
                    ) {
                        runCatching {
                            navController.navigate(PERMISSION_ROUTE) {
                                launchSingleTop = true
                            }
                        }
                    }
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val mediaPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { permissions ->
        val granted = permissions.values.any { it } || MediaPermissionManager.hasMediaAccess(context)
        if (granted) {
            permissionDenied = false
            // Notify all active MediaStore observers immediately so Recent loads without restarting.
            runCatching {
                context.contentResolver.notifyChange(android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI, null)
                context.contentResolver.notifyChange(android.provider.MediaStore.Video.Media.EXTERNAL_CONTENT_URI, null)
                context.contentResolver.notifyChange(android.provider.MediaStore.Files.getContentUri("external"), null)
            }
            runCatching {
                com.bytecoder.galleria.data.worker.SmartAlbumScanWorker.enqueueNow(context)
            }
            navController.navigate(RECENT_ROUTE) {
                popUpTo(SPLASH_ROUTE) { inclusive = true }
            }
        } else {
            permissionDenied = true
        }
    }
    val items = remember {
        listOf(
            AppNavigationItem(RECENT_ROUTE, "Recent", "◷"),
            AppNavigationItem(ALBUMS_ROUTE, "Albums", "▦"),
            AppNavigationItem(MORE_ROUTE, "More", "•••"),
        )
    }
    val mainTabRoutes = remember { listOf(RECENT_ROUTE, ALBUMS_ROUTE, MORE_ROUTE) }
    val currentRoute = navController.currentBackStackEntryAsState().value?.destination?.route ?: RECENT_ROUTE
    var selectionModeActive by remember { mutableStateOf(false) }
    LaunchedEffect(currentRoute) {
        if (currentRoute != RECENT_ROUTE) selectionModeActive = false
    }
    val showBottomBar = currentRoute in mainTabRoutes && !selectionModeActive
    val isViewerRoute = currentRoute.startsWith("viewer/")

    Scaffold(
        bottomBar = if (showBottomBar) {
            {
                AppBottomBar(currentRoute, items) { route ->
                    if (navController.currentDestination != null) {
                        runCatching {
                            navController.navigate(route) {
                                popUpTo(RECENT_ROUTE) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    }
                }
            }
        } else {
            {}
        },
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = startDestination,
            modifier = if (isViewerRoute) {
                Modifier.fillMaxSize()
            } else {
                Modifier
                    .fillMaxSize()
                    .padding(
                        top = padding.calculateTopPadding(),
                        bottom = if (showBottomBar) padding.calculateBottomPadding() else 0.dp,
                    )
            },
            enterTransition = {
                val initialRoute = initialState.destination.route
                val targetRoute = targetState.destination.route
                val easing = androidx.compose.animation.core.FastOutSlowInEasing
                val offsetSpec = androidx.compose.animation.core.tween<androidx.compose.ui.unit.IntOffset>(240, easing = easing)
                val fadeSpec = androidx.compose.animation.core.tween<Float>(220, easing = easing)
                when {
                    initialRoute in mainTabRoutes && targetRoute in mainTabRoutes -> {
                        val initialIndex = mainTabRoutes.indexOf(initialRoute)
                        val targetIndex = mainTabRoutes.indexOf(targetRoute)
                        val dir = if (targetIndex > initialIndex) 1 else -1
                        androidx.compose.animation.slideInHorizontally(offsetSpec) { dir * it / 4 } + androidx.compose.animation.fadeIn(fadeSpec)
                    }
                    targetRoute?.startsWith("viewer/") == true -> androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(180))
                    else -> androidx.compose.animation.slideInHorizontally(offsetSpec) { it / 5 } + androidx.compose.animation.fadeIn(fadeSpec)
                }
            },
            exitTransition = {
                val initialRoute = initialState.destination.route
                val targetRoute = targetState.destination.route
                val easing = androidx.compose.animation.core.FastOutSlowInEasing
                val offsetSpec = androidx.compose.animation.core.tween<androidx.compose.ui.unit.IntOffset>(200, easing = easing)
                val fadeSpec = androidx.compose.animation.core.tween<Float>(180, easing = easing)
                when {
                    initialRoute in mainTabRoutes && targetRoute in mainTabRoutes -> {
                        val initialIndex = mainTabRoutes.indexOf(initialRoute)
                        val targetIndex = mainTabRoutes.indexOf(targetRoute)
                        val dir = if (targetIndex > initialIndex) -1 else 1
                        androidx.compose.animation.slideOutHorizontally(offsetSpec) { dir * it / 4 } + androidx.compose.animation.fadeOut(fadeSpec)
                    }
                    targetRoute?.startsWith("viewer/") == true -> androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(160))
                    else -> androidx.compose.animation.slideOutHorizontally(offsetSpec) { -it / 8 } + androidx.compose.animation.fadeOut(fadeSpec)
                }
            },
            popEnterTransition = {
                val initialRoute = initialState.destination.route
                val easing = androidx.compose.animation.core.FastOutSlowInEasing
                if (initialRoute?.startsWith("viewer/") == true) {
                    androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(180))
                } else {
                    androidx.compose.animation.slideInHorizontally(androidx.compose.animation.core.tween(220, easing = easing)) { -it / 8 } +
                        androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(200, easing = easing))
                }
            },
            popExitTransition = {
                val initialRoute = initialState.destination.route
                val easing = androidx.compose.animation.core.FastOutSlowInEasing
                if (initialRoute?.startsWith("viewer/") == true) {
                    androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(160))
                } else {
                    androidx.compose.animation.slideOutHorizontally(androidx.compose.animation.core.tween(220, easing = easing)) { it / 5 } +
                        androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(180, easing = easing))
                }
            },
        ) {
            composable(SPLASH_ROUTE) {
                SplashScreen(onContinue = {
                    val seen = appContainer.backupPreferencesRepository.current().onboardingSeen
                    val next = if (seen) PERMISSION_ROUTE else ONBOARDING_ROUTE
                    // Keep Splash on back stack so pressing Back during onboarding does not exit the app.
                    navController.navigate(next)
                })
            }
            composable(ONBOARDING_ROUTE) {
                androidx.activity.compose.BackHandler(enabled = true) {
                    if (navController.currentDestination?.route == ONBOARDING_ROUTE) {
                        val returnedToSplash = navController.popBackStack(SPLASH_ROUTE, inclusive = false)
                        if (!returnedToSplash) {
                            navController.navigate(SPLASH_ROUTE) {
                                launchSingleTop = true
                            }
                        }
                    }
                }
                OnboardingScreen(
                    onExploreCloudBackup = {
                        appContainer.backupPreferencesRepository.update { it.copy(onboardingSeen = true) }
                        // Keep Onboarding on back stack so Back from Cloud Backup returns to Onboarding.
                        navController.navigate(CLOUD_BACKUP_ROUTE)
                    },
                    onSkipCloudBackup = {
                        appContainer.backupPreferencesRepository.update { it.copy(onboardingSeen = true) }
                        // Keep Onboarding on back stack so Back from PermissionScreen returns to Onboarding.
                        navController.navigate(PERMISSION_ROUTE)
                    },
                )
            }
            composable(PERMISSION_ROUTE) {
                var permCheckTick by remember { mutableStateOf(0) }
                DisposableEffect(lifecycleOwner) {
                    val observer = LifecycleEventObserver { _, event ->
                        if (event == Lifecycle.Event.ON_RESUME) {
                            permCheckTick++
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
                }
                val hasAccess = remember(permCheckTick, permissionDenied) {
                    MediaPermissionManager.hasAnyMediaAccess(context)
                }
                val isPartial = remember(permCheckTick, permissionDenied) {
                    MediaPermissionManager.hasSelectedMediaAccess(context) &&
                        !MediaPermissionManager.hasFullMediaAccess(context)
                }
                LaunchedEffect(hasAccess) {
                    if (hasAccess) {
                        permissionDenied = false
                        runCatching {
                            context.contentResolver.notifyChange(android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI, null)
                            context.contentResolver.notifyChange(android.provider.MediaStore.Video.Media.EXTERNAL_CONTENT_URI, null)
                            context.contentResolver.notifyChange(android.provider.MediaStore.Files.getContentUri("external"), null)
                        }
                    }
                }
                val handlePermissionBack: () -> Unit = {
                    if (navController.currentDestination?.route == PERMISSION_ROUTE) {
                        val returnedToOnboarding = navController.popBackStack(ONBOARDING_ROUTE, inclusive = false)
                        if (!returnedToOnboarding) {
                            navController.navigate(ONBOARDING_ROUTE) {
                                popUpTo(SPLASH_ROUTE) { inclusive = false }
                                launchSingleTop = true
                            }
                        }
                    }
                }
                androidx.activity.compose.BackHandler(enabled = true) {
                    handlePermissionBack()
                }
                PermissionScreen(
                    hasAccess = hasAccess,
                    isPartialAccess = isPartial,
                    permissionDenied = permissionDenied && !hasAccess,
                    onContinue = {
                        if (hasAccess) {
                            navController.navigate(RECENT_ROUTE) {
                                popUpTo(SPLASH_ROUTE) { inclusive = true }
                                launchSingleTop = true
                            }
                        } else {
                            mediaPermissionLauncher.launch(MediaPermissionManager.requiredPermissions())
                        }
                    },
                    onOpenSettings = {
                        context.startActivity(
                            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}")),
                        )
                    },
                    onBack = handlePermissionBack,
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
                    onSelectionModeChanged = { selectionModeActive = it },
                    onProfileItemSelected = { item ->
                        when (item) {
                            "Profile" -> navController.navigate(PROFILE_ROUTE)
                            "Cloud Backup" -> navController.navigate(CLOUD_BACKUP_ROUTE)
                            "Settings" -> navController.navigate(SETTINGS_ROUTE)
                            "What's new" -> navController.navigate(WHATS_NEW_ROUTE)
                            else -> { selectedDetailTitle = item; activeSheet = AppSheet.MoreDetail }
                        }
                    },
                    onRequestPermission = { mediaPermissionLauncher.launch(MediaPermissionManager.requiredPermissions()) },
                    onAddSelectedToAlbum = { ids ->
                        selectedMediaIds = ids
                        activeSheet = AppSheet.AddToAlbum
                    },
                )
            }
            composable(ALBUMS_ROUTE) {
                AlbumsScreen(
                    appContainer = appContainer,
                    profile = profile,
                    onCreateAlbum = { activeSheet = AppSheet.CreateAlbum },
                    onOpenAlbum = { name -> navController.navigate("album/${Uri.encode(name)}") },
                    onOpenSmartAlbum = { category -> navController.navigate("smart_album/${Uri.encode(category)}") },
                    onProfileItemSelected = { item ->
                        when (item) {
                            "Profile" -> navController.navigate(PROFILE_ROUTE)
                            "Cloud Backup" -> navController.navigate(CLOUD_BACKUP_ROUTE)
                            "Settings" -> navController.navigate(SETTINGS_ROUTE)
                            "What's new" -> navController.navigate(WHATS_NEW_ROUTE)
                            else -> { selectedDetailTitle = item; activeSheet = AppSheet.MoreDetail }
                        }
                    },
                    onSearch = { navController.navigate(SEARCH_ROUTE) },
                )
            }
            composable(MORE_ROUTE) {
                MoreScreen(
                    appContainer = appContainer,
                    profile = profile,
                    onOpenLibrary = { title -> navController.navigate("library/${Uri.encode(title)}") },
                    onOpenVault = {
                        if (appContainer.appLockRepository.hasPrimaryAuthMode()) {
                            navController.navigate(APP_UNLOCK_ROUTE)
                        } else {
                            navController.navigate(APP_LOCK_ROUTE)
                        }
                    },
                    onOpenSettings = { navController.navigate(SETTINGS_ROUTE) },
                    onOpenDetail = { title -> selectedDetailTitle = title; activeSheet = AppSheet.MoreDetail },
                    onOpenSpecial = { title ->
                        when (title) {
                            "Profile" -> navController.navigate(PROFILE_ROUTE)
                            "Cloud Backup" -> navController.navigate(CLOUD_BACKUP_ROUTE)
                            "What's new" -> navController.navigate(WHATS_NEW_ROUTE)
                            "About" -> navController.navigate(ABOUT_ROUTE)
                        }
                    },
                    onSearch = { navController.navigate(SEARCH_ROUTE) },
                )
            }
            composable(SEARCH_ROUTE) {
                SearchRoute(
                    appContainer = appContainer,
                    onBack = { navController.popBackStack() },
                    onFilters = { activeSheet = AppSheet.SearchFilters },
                    onOpenViewer = { media ->
                        selectedMediaId = media.id
                        navController.navigate("viewer/${media.id}")
                    },
                )
            }
            composable(VIEWER_ROUTE) { entry ->
                val mediaId = entry.arguments?.getString("mediaId")?.toLongOrNull() ?: return@composable
                ViewerRoute(
                    appContainer = appContainer,
                    mediaId = mediaId,
                    onBack = { navController.popBackStack() },
                    onDetails = { activeId ->
                        selectedMediaId = activeId
                        activeSheet = AppSheet.MediaDetails
                    },
                    onEdit = { activeId ->
                        selectedMediaId = activeId
                        activeSheet = AppSheet.EditMedia
                    },
                    onUseAs = { activeId ->
                        selectedMediaId = activeId
                        activeSheet = AppSheet.UseAs
                    },
                    onAddTo = { activeId ->
                        selectedMediaId = activeId
                        selectedMediaIds = setOf(activeId)
                        activeSheet = AppSheet.AddTo
                    },
                )
            }
            composable(SETTINGS_ROUTE) {
                SettingsScreen(
                    onBack = { navController.popBackStack() },
                    onOpenDetail = { title ->
                        when (title) {
                            "Cloud Backup" -> navController.navigate(CLOUD_BACKUP_ROUTE)
                            "Privacy Policy" -> navController.navigate(PRIVACY_POLICY_ROUTE)
                            "Security" -> navController.navigate(SECURITY_ROUTE)
                            "Terms of Service" -> navController.navigate(TERMS_ROUTE)
                            "Support" -> navController.navigate(SUPPORT_ROUTE)
                            "Widgets" -> navController.navigate(WIDGET_SETTINGS_ROUTE)
                            "What's new" -> navController.navigate(WHATS_NEW_ROUTE)
                            "About" -> navController.navigate(ABOUT_ROUTE)
                            else -> { selectedDetailTitle = title; activeSheet = AppSheet.SettingsDetail }
                        }
                    },
                )
            }
            composable(VAULT_ROUTE) {
                VaultScreen(
                    appContainer = appContainer,
                    onBack = { navController.popBackStack() },
                    onSetPin = { navController.navigate(APP_LOCK_ROUTE) },
                    onOpenViewer = { media ->
                        selectedMediaId = media.id
                        navController.navigate("viewer/${media.id}")
                    },
                    onAddSelectedToAlbum = { ids ->
                        selectedMediaIds = ids
                        activeSheet = AppSheet.AddToAlbum
                    },
                )
            }
            composable(APP_LOCK_ROUTE) {
                AppLockScreen(
                    appContainer = appContainer,
                    onBack = { navController.popBackStack() },
                    allowChange = true,
                    onSuccess = {
                        navController.navigate(VAULT_ROUTE) {
                            popUpTo(APP_LOCK_ROUTE) { inclusive = true }
                        }
                    },
                )
            }
            composable(APP_UNLOCK_ROUTE) {
                AppLockScreen(
                    appContainer = appContainer,
                    onBack = { navController.popBackStack() },
                    allowChange = false,
                    onSuccess = {
                        navController.navigate(VAULT_ROUTE) {
                            popUpTo(APP_UNLOCK_ROUTE) { inclusive = true }
                        }
                    },
                )
            }
            composable(LIBRARY_ROUTE) { entry ->
                val title = Uri.decode(entry.arguments?.getString("title").orEmpty())
                when (title) {
                    "Favorites" -> FavouriteScreen(appContainer, onBack = { navController.popBackStack() }, onOpenViewer = { media -> selectedMediaId = media.id; navController.navigate("viewer/${media.id}") })
                    "Archived" -> ArchivedScreen(appContainer, onBack = { navController.popBackStack() }, onOpenViewer = { media -> selectedMediaId = media.id; navController.navigate("viewer/${media.id}") })
                    "Recycle Bin" -> RecycleBinScreen(appContainer, onBack = { navController.popBackStack() }, onOpenViewer = { media -> selectedMediaId = media.id; navController.navigate("viewer/${media.id}") })
                    "Memories" -> MemoriesScreen(appContainer, onBack = { navController.popBackStack() }, onOpenViewer = { media -> selectedMediaId = media.id; navController.navigate("viewer/${media.id}") })
                    "People" -> PeopleScreen(appContainer, onBack = { navController.popBackStack() }, onOpenViewer = { media -> selectedMediaId = media.id; navController.navigate("viewer/${media.id}") })
                    "Places" -> PlacesScreen(appContainer, onBack = { navController.popBackStack() }, onOpenViewer = { media -> selectedMediaId = media.id; navController.navigate("viewer/${media.id}") })
                    "Downloads" -> DownloadsScreen(appContainer, onBack = { navController.popBackStack() }, onOpenViewer = { media -> selectedMediaId = media.id; navController.navigate("viewer/${media.id}") })
                    else -> LibraryCollectionScreen(appContainer, title, onBack = { navController.popBackStack() }, onOpenViewer = { media -> selectedMediaId = media.id; navController.navigate("viewer/${media.id}") })
                }
            }
            composable(ALBUM_DETAIL_ROUTE) { entry ->
                val name = Uri.decode(entry.arguments?.getString("name").orEmpty())
                AlbumDetailScreen(
                    appContainer = appContainer,
                    albumName = name,
                    onBack = { navController.popBackStack() },
                    onOpenViewer = { media ->
                        selectedMediaId = media.id
                        navController.navigate("viewer/${media.id}")
                    },
                    onAddSelectedToAlbum = { ids ->
                        selectedMediaIds = ids
                        activeSheet = AppSheet.AddToAlbum
                    },
                )
            }
            composable(EMPTY_ROUTE) { EmptyGalleryScreen(onBack = { navController.popBackStack() }) }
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
            composable(WIDGET_SETTINGS_ROUTE) { WidgetSettingsScreen(onBack = { navController.popBackStack() }) }
            composable(CLOUD_BACKUP_ROUTE) {
                val cameFromOnboarding = remember(navController.currentBackStackEntry) {
                    val prev = navController.previousBackStackEntry?.destination?.route
                    prev == ONBOARDING_ROUTE || prev == null
                }
                val handleCloudBackupBack: () -> Unit = {
                    if (navController.currentDestination?.route == CLOUD_BACKUP_ROUTE) {
                        if (cameFromOnboarding) {
                            // Returning from Explore Cloud Backup during onboarding goes to PermissionScreen
                            // instead of closing the app.
                            navController.navigate(PERMISSION_ROUTE) {
                                popUpTo(ONBOARDING_ROUTE) { inclusive = false }
                                launchSingleTop = true
                            }
                        } else {
                            navController.popBackStack()
                        }
                    }
                }
                androidx.activity.compose.BackHandler(enabled = cameFromOnboarding) {
                    handleCloudBackupBack()
                }
                com.bytecoder.galleria.feature.cloudbackup.CloudBackupScreen(
                    appContainer = appContainer,
                    onBack = handleCloudBackupBack,
                    onOpenHistory = { navController.navigate(BACKUP_HISTORY_ROUTE) },
                )
            }
            composable(BACKUP_HISTORY_ROUTE) {
                com.bytecoder.galleria.feature.cloudbackup.BackupHistoryScreen(
                    appContainer = appContainer,
                    onBack = { navController.popBackStack() },
                )
            }
            composable(PROFILE_ROUTE) {
                com.bytecoder.galleria.feature.profile.ProfileScreen(
                    onBack = { navController.popBackStack() },
                    onAction = { action ->
                        if (action == "Cloud Backup") navController.navigate(CLOUD_BACKUP_ROUTE)
                    },
                    appContainer = appContainer,
                )
            }
            composable(PRIVACY_POLICY_ROUTE) {
                com.bytecoder.galleria.feature.settings.legal.PrivacyPolicyScreen(
                    onBack = { navController.popBackStack() },
                )
            }
            composable(SECURITY_ROUTE) {
                com.bytecoder.galleria.feature.settings.legal.SecurityScreen(
                    onBack = { navController.popBackStack() },
                )
            }
            composable(TERMS_ROUTE) {
                com.bytecoder.galleria.feature.settings.legal.TermsOfServiceScreen(
                    onBack = { navController.popBackStack() },
                )
            }
            composable(SUPPORT_ROUTE) {
                com.bytecoder.galleria.feature.settings.legal.SupportScreen(
                    onBack = { navController.popBackStack() },
                )
            }
            composable(SMART_ALBUM_ROUTE) { entry ->
                val category = entry.arguments?.getString("category")?.let(Uri::decode) ?: return@composable
                com.bytecoder.galleria.feature.smartalbums.SmartAlbumDetailScreen(
                    appContainer = appContainer,
                    categoryName = category,
                    onBack = { navController.popBackStack() },
                    onOpenViewer = { media ->
                        selectedMediaId = media.id
                        navController.navigate("viewer/${media.id}")
                    },
                )
            }
            composable(WHATS_NEW_ROUTE) { WhatsNewScreen(onBack = { navController.popBackStack() }) }
            composable(ABOUT_ROUTE) {
                AboutScreen(
                    onBack = { navController.popBackStack() },
                    onAction = { action ->
                        when (action) {
                            "Privacy Policy" -> navController.navigate(PRIVACY_POLICY_ROUTE)
                            "Terms of Service" -> navController.navigate(TERMS_ROUTE)
                            "Support" -> navController.navigate(SUPPORT_ROUTE)
                            "What's new" -> navController.navigate(WHATS_NEW_ROUTE)
                            else -> openAboutAction(context, action)
                        }
                    },
                )
            }
        }
    }
    if (activeSheet != null) {
        val sheet = activeSheet
        AppModalBottomSheet(
            title = when (sheet) {
                AppSheet.SearchFilters -> "Search filters"
                AppSheet.CreateAlbum -> "Create album"
                AppSheet.SettingsDetail, AppSheet.MoreDetail -> selectedDetailTitle
                AppSheet.MediaActions -> "Media actions"
                AppSheet.MediaDetails -> "Media details"
                AppSheet.ShareMedia -> "Share media"
                AppSheet.EditMedia -> "Edit photo"
                AppSheet.MediaInformation -> "Media information"
                AppSheet.Wallpaper -> "Set as wallpaper"
                AppSheet.AddToAlbum -> "Add to album"
                AppSheet.AddTo -> "Add to"
                AppSheet.UseAs -> "Use as"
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
                AppSheet.SearchFilters -> SearchFiltersSheet(initialType = selectedSearchType, initialRange = selectedSearchDateRange, onChanged = { type, range, _, _, _ -> selectedSearchType = type; selectedSearchDateRange = range })
                AppSheet.CreateAlbum -> CreateAlbumSheet(appContainer = appContainer, onCreated = { activeSheet = null })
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
                    AppMediaActionsSheet(
                        onOpen = {
                            selectedMediaId?.let { id -> navController.navigate("viewer/$id") }
                            activeSheet = null
                        },
                        onFavorite = {
                            actionViewModel.onEvent(ViewerEvent.ToggleFavorite)
                            activeSheet = null
                        },
                        onArchive = {
                            actionViewModel.onEvent(ViewerEvent.Archive)
                            activeSheet = null
                        },
                        onAddToAlbum = { activeSheet = AppSheet.AddToAlbum },
                        onDetails = { activeSheet = AppSheet.MediaDetails },
                        onShare = { activeSheet = AppSheet.ShareMedia },
                        onDelete = {
                            actionViewModel.onEvent(ViewerEvent.MoveToRecycleBin)
                            activeSheet = null
                        },
                        onCopy = {
                            actionViewModel.uiState.value.item?.let { item ->
                                appContainer.mediaClipboard.copy(item.uri)
                                Toast.makeText(context, "Copied to clipboard", Toast.LENGTH_SHORT).show()
                            }
                            activeSheet = null
                        },
                        onCut = {
                            actionViewModel.uiState.value.item?.let { item ->
                                appContainer.mediaClipboard.cut(item.uri)
                                Toast.makeText(context, "Ready to move", Toast.LENGTH_SHORT).show()
                            }
                            activeSheet = null
                        },
                    )
                }
                AppSheet.MediaDetails -> {
                    selectedMediaId?.let { id ->
                        MediaDetailsScreen(
                            appContainer = appContainer,
                            mediaId = id,
                            onBack = { activeSheet = null },
                            onInformation = { activeSheet = AppSheet.MediaInformation },
                        )
                    }
                }
                AppSheet.ShareMedia -> {
                    val shareId = selectedMediaId
                    LaunchedEffect(shareId) {
                        val item = shareId?.let { appContainer.getMediaItemUseCase(it).firstOrNull() }
                        if (item != null) {
                            shareMediaWithSystemSheet(context, item)
                        }
                        activeSheet = null
                    }
                }
                AppSheet.EditMedia -> {
                    selectedMediaId?.let { mediaId ->
                        EditMediaScreen(
                            appContainer = appContainer,
                            mediaId = mediaId,
                            onBack = { activeSheet = null },
                        )
                    }
                }
                AppSheet.MediaInformation -> {
                    selectedMediaId?.let { mediaId ->
                        MediaInformationScreen(
                            appContainer = appContainer,
                            mediaId = mediaId,
                            onBack = { activeSheet = AppSheet.MediaDetails },
                        )
                    }
                }
                AppSheet.Wallpaper -> {
                    selectedMediaId?.let { id ->
                        WallpaperScreen(
                            appContainer = appContainer,
                            mediaId = id,
                            onBack = { activeSheet = null },
                        )
                    }
                }
                AppSheet.AddToAlbum -> {
                    AddToAlbumScreen(
                        appContainer = appContainer,
                        mediaIds = selectedMediaIds,
                        onBack = { activeSheet = null },
                    )
                }
                AppSheet.AddTo -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(top = 6.dp, bottom = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        AppActionRow(
                            title = "Album",
                            subtitle = "Add to an existing or custom album",
                            leadingContent = {
                                Icon(Icons.Default.PhotoLibrary, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            },
                            onClick = { activeSheet = AppSheet.AddToAlbum },
                        )
                        AppActionRow(
                            title = "Vault",
                            subtitle = "Hide securely inside your private Vault",
                            leadingContent = {
                                Icon(Icons.Default.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            },
                            onClick = {
                                val ids = selectedMediaIds
                                activeSheet = null
                                navScope.launch {
                                    ids.forEach { id -> appContainer.addMediaToVaultUseCase(id) }
                                    Toast.makeText(context, "Moved to Vault", Toast.LENGTH_SHORT).show()
                                    if (isViewerRoute) {
                                        navController.popBackStack()
                                    }
                                }
                            },
                        )
                    }
                }
                AppSheet.UseAs -> {
                    val useAsViewModel: ViewerViewModel = viewModel(
                        key = "use-as-${selectedMediaId ?: -1L}",
                        factory = ViewerViewModelFactory(selectedMediaId ?: -1L, appContainer),
                    )
                    val useAsItem = useAsViewModel.uiState.collectAsStateWithLifecycle().value.item
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(top = 6.dp, bottom = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        AppActionRow(
                            title = "Set as wallpaper",
                            subtitle = "Preview and set as device wallpaper",
                            leadingContent = {
                                Icon(Icons.Default.Wallpaper, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            },
                            onClick = { activeSheet = AppSheet.Wallpaper },
                        )
                        AppActionRow(
                            title = "Use as with another app",
                            subtitle = "Contact photo, lock screen, or other apps",
                            leadingContent = {
                                Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            },
                            onClick = {
                                useAsItem?.let { useMediaAsWithSystemChooser(context, it) }
                                activeSheet = null
                            },
                        )
                    }
                }
                null -> Unit
            }
        }
    }
}

private fun openAboutAction(context: android.content.Context, action: String) {
    when (action) {
        "Website" -> runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://galleria.app")))
        }
        "Share App" -> runCatching {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, "Check out Galleria — a fast, private Android gallery app.")
            }
            context.startActivity(Intent.createChooser(intent, "Share Galleria"))
        }
        "Rate Us" -> runCatching {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=${context.packageName}")),
            )
        }
        "Licenses" -> Toast.makeText(
            context,
            "Built with Jetpack Compose, Material 3, Coil, Media3, Room, WorkManager, Play Services Auth, and ML Kit.",
            Toast.LENGTH_LONG,
        ).show()
    }
}
