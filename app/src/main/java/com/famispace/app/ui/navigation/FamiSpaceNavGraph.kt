package com.famispace.app.ui.navigation

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.famispace.app.ui.components.LocalIsDarkTheme
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.navArgument
import com.famispace.app.data.local.NotificationHelper
import com.famispace.app.data.repository.FamiSpaceRepository
import com.famispace.app.ui.components.FamiSpaceBottomBar
import com.famispace.app.ui.components.ParentNavSection
import com.famispace.app.ui.components.ParentalGateDialog
import com.famispace.app.ui.components.QuickParentSheet
import com.famispace.app.ui.components.ShareYouTubeApproveSheet
import com.famispace.app.ui.screens.channels.ChannelDetailScreen
import com.famispace.app.ui.screens.channels.ChannelsScreen
import com.famispace.app.ui.screens.favorites.FavoritesScreen
import com.famispace.app.ui.screens.home.HomeScreen
import com.famispace.app.ui.screens.home.HomeViewModel
import com.famispace.app.ui.screens.library.LibraryScreen
import com.famispace.app.ui.screens.login.LoginScreen
import com.famispace.app.ui.screens.notifications.NotificationsScreen
import com.famispace.app.ui.screens.parental.ParentDashboardScreen
import com.famispace.app.ui.screens.parental.ParentalSettingsScreen
import com.famispace.app.ui.screens.player.LiveTvPlayerScreen
import com.famispace.app.ui.screens.player.PlayerScreen
import com.famispace.app.ui.screens.player.PlayerViewModel
import com.famispace.app.ui.screens.player.ToddlerTvPlayerScreen
import com.famispace.app.ui.screens.profile.ProfilePickerScreen
import com.famispace.app.ui.screens.profile.ProfileScreen
import com.famispace.app.ui.screens.search.SearchScreen
import kotlinx.coroutines.delay

@Composable
fun FamiSpaceNavGraph(
    navController: NavHostController,
    repository: FamiSpaceRepository,
    modifier: Modifier = Modifier
) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val prefs = remember { repository.getPreferences() }

    var unreadNotifications by remember { mutableIntStateOf(0) }
    var parentPendingCount by remember { mutableIntStateOf(0) }
    var parentActiveSection by remember { mutableIntStateOf(0) }
    var openAddChildImmediately by remember { mutableStateOf(false) }
    var showQuickParentPinGate by remember { mutableStateOf(false) }
    var showQuickParentSheet by remember { mutableStateOf(false) }
    var pendingSharedText by remember { mutableStateOf<String?>(null) }
    var showSharePinGate by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val ageFilter by prefs.ageFilterFlow.collectAsState()
    val sharedTextFromIntent by repository.sharedTextFlow.collectAsState()
    val isSimpleMode = ageFilter == "TODDLER"

    LaunchedEffect(sharedTextFromIntent) {
        val text = sharedTextFromIntent ?: return@LaunchedEffect
        if (repository.isParentMode()) {
            pendingSharedText = text
            repository.clearSharedText()
        } else if (prefs.hasParentBackupSession()) {
            pendingSharedText = text
            showSharePinGate = true
            repository.clearSharedText()
        } else {
            android.widget.Toast.makeText(
                context,
                "Sign in to a Parent account first to approve shared YouTube links.",
                android.widget.Toast.LENGTH_LONG
            ).show()
            repository.clearSharedText()
        }
    }

    var isPlayerFullscreen by remember { mutableStateOf(false) }

    val isPlayerRoute = currentRoute == Screen.Player.route ||
        currentRoute == Screen.ToddlerTvPlayer.route
    val isActiveFullscreen = isPlayerRoute && isPlayerFullscreen

    val showBottomBar = currentRoute != null &&
        currentRoute != Screen.Login.route &&
        currentRoute != Screen.ProfilePicker.route &&
        !isActiveFullscreen

    LaunchedEffect(currentRoute) {
        if (!isPlayerRoute) {
            isPlayerFullscreen = false
        }
        currentRoute?.let { com.famispace.app.util.CrashReporter.currentRoute = it }
        if (repository.isLoggedIn()) {
            while (true) {
                repository.getNotifications(50).onSuccess { data ->
                    unreadNotifications = data.unreadCount
                    NotificationHelper.showNewNotifications(context, data.items)
                }
                delay(30_000)
            }
        }
    }

    LaunchedEffect(isSimpleMode, currentRoute) {
        if (isSimpleMode && (currentRoute == Screen.Library.route || currentRoute == "playlists" || currentRoute == Screen.Search.route || currentRoute == Screen.Profile.route)) {
            navController.navigate(Screen.Home.route) {
                popUpTo(Screen.Home.route) { inclusive = false }
                launchSingleTop = true
            }
        }
    }

    val startDest = remember {
        when {
            !repository.isLoggedIn() -> Screen.Login.route
            repository.isParentMode() && prefs.getCachedChildren().isNotEmpty() -> Screen.ProfilePicker.route
            repository.isParentMode() -> Screen.ParentDashboard.route
            else -> Screen.Home.route
        }
    }

    var lastBackPressAt by remember { mutableLongStateOf(0L) }
    val isAtRootPage = navBackStackEntry != null && navController.previousBackStackEntry == null

    BackHandler(
        enabled = isAtRootPage || (currentRoute == Screen.ParentDashboard.route && parentActiveSection != 0)
    ) {
        if (currentRoute == Screen.ParentDashboard.route && parentActiveSection != 0) {
            parentActiveSection = 0
            return@BackHandler
        }
        if (navController.previousBackStackEntry != null) {
            navController.popBackStack()
            return@BackHandler
        }
        val now = System.currentTimeMillis()
        if (now - lastBackPressAt <= 2_000L) {
            context.findNavActivity()?.finish()
        } else {
            lastBackPressAt = now
            Toast.makeText(context, "Swipe back again to exit", Toast.LENGTH_SHORT).show()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = if (LocalIsDarkTheme.current) Color.Transparent else androidx.compose.material3.MaterialTheme.colorScheme.background,
            contentWindowInsets = if (isActiveFullscreen) WindowInsets(0, 0, 0, 0) else ScaffoldDefaults.contentWindowInsets,
            bottomBar = if (showBottomBar) {
                {
                    val isParentMode = currentRoute == Screen.ParentDashboard.route ||
                        currentRoute == Screen.ParentalSettings.route ||
                        (repository.isParentMode() && currentRoute !in listOf(
                            Screen.Home.route,
                            Screen.Channels.route,
                            Screen.Library.route,
                            Screen.Favorites.route,
                            Screen.Search.route,
                            Screen.Player.route,
                            Screen.ChannelDetail.route,
                            Screen.LiveTvPlayer.route,
                            Screen.ToddlerTvPlayer.route
                        ))
                    val activeBottomRoute = if (isParentMode && currentRoute == Screen.ParentDashboard.route) {
                        when (parentActiveSection) {
                            1 -> ParentNavSection.KIDS
                            2 -> ParentNavSection.CONTROLS
                            else -> ParentNavSection.APPROVALS
                        }
                    } else {
                        currentRoute
                    }
                    FamiSpaceBottomBar(
                        currentRoute = activeBottomRoute,
                        isSimpleMode = isSimpleMode,
                        isParentMode = isParentMode,
                        parentBadgeCount = parentPendingCount,
                        onNavigate = { route ->
                            when (route) {
                                ParentNavSection.APPROVALS -> {
                                    parentActiveSection = 0
                                    if (currentRoute != Screen.ParentDashboard.route) {
                                        navController.navigate(Screen.ParentDashboard.route) {
                                            popUpTo(Screen.ParentDashboard.route) { inclusive = true }
                                            launchSingleTop = true
                                        }
                                    }
                                }
                                ParentNavSection.KIDS -> {
                                    parentActiveSection = 1
                                    if (currentRoute != Screen.ParentDashboard.route) {
                                        navController.navigate(Screen.ParentDashboard.route) {
                                            popUpTo(Screen.ParentDashboard.route) { inclusive = true }
                                            launchSingleTop = true
                                        }
                                    }
                                }
                                ParentNavSection.CONTROLS -> {
                                    parentActiveSection = 2
                                    if (currentRoute != Screen.ParentDashboard.route) {
                                        navController.navigate(Screen.ParentDashboard.route) {
                                            popUpTo(Screen.ParentDashboard.route) { inclusive = true }
                                            launchSingleTop = true
                                        }
                                    }
                                }
                                else -> {
                                    navController.navigate(route) {
                                        val popDestination = if (isParentMode) Screen.ParentDashboard.route else Screen.Home.route
                                        popUpTo(popDestination) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            }
                        }
                    )
                }
            } else {
                {}
            }
        ) { innerPadding ->
            NavHost(
                navController = navController,
                startDestination = startDest,
                modifier = if (isActiveFullscreen) modifier.fillMaxSize() else modifier.padding(innerPadding)
            ) {
                composable(Screen.Login.route) {
                    LoginScreen(
                        repository = repository,
                        onLoginSuccess = {
                            val dest = if (repository.isParentMode()) {
                                Screen.ProfilePicker.route
                            } else {
                                Screen.Home.route
                            }
                            navController.navigate(dest) {
                                popUpTo(Screen.Login.route) { inclusive = true }
                            }
                        }
                    )
                }

                composable(Screen.ProfilePicker.route) {
                    ProfilePickerScreen(
                        repository = repository,
                        onChildSelected = {
                            navController.navigate(Screen.Home.route) {
                                popUpTo(0) { inclusive = true }
                            }
                        },
                        onOpenParentDashboard = {
                            parentActiveSection = 0
                            openAddChildImmediately = false
                            navController.navigate(Screen.ParentDashboard.route) {
                                popUpTo(Screen.ProfilePicker.route) { inclusive = true }
                            }
                        },
                        onAddFirstChild = {
                            parentActiveSection = 1
                            openAddChildImmediately = true
                            navController.navigate(Screen.ParentDashboard.route) {
                                popUpTo(Screen.ProfilePicker.route) { inclusive = true }
                            }
                        }
                    )
                }

                composable(Screen.ParentDashboard.route) {
                    val launchAddNow = openAddChildImmediately
                    if (launchAddNow) {
                        SideEffect { openAddChildImmediately = false }
                    }
                    ParentDashboardScreen(
                        repository = repository,
                        activeSection = parentActiveSection,
                        onOpenProfilePicker = {
                            navController.navigate(Screen.ProfilePicker.route)
                        },
                        onWatchAsChild = {
                            navController.navigate(Screen.Home.route) {
                                popUpTo(0) { inclusive = true }
                            }
                        },
                        onOpenAddChildImmediately = launchAddNow,
                        onPendingCountChanged = { parentPendingCount = it },
                        unreadNotifications = unreadNotifications,
                        onOpenNotifications = {
                            navController.navigate(Screen.Notifications.route)
                        },
                        onLogout = {
                            repository.logout()
                            navController.navigate(Screen.Login.route) {
                                popUpTo(0) { inclusive = true }
                            }
                        }
                    )
                }

                composable(Screen.Home.route) {
                    val homeViewModel = rememberHomeViewModel(repository)
                    HomeScreen(
                        viewModel = homeViewModel,
                        onVideoClick = { videoId ->
                            navController.navigate(Screen.Player.createRoute(videoId))
                        },
                        onChannelClick = { channelId ->
                            navController.navigate(Screen.ChannelDetail.createRoute(channelId))
                        },
                        onToddlerChannelClick = { topic ->
                            navController.navigate(Screen.ToddlerTvPlayer.createRoute(topic))
                        },
                        onOpenChannelsTab = {
                            navController.navigate(Screen.Channels.route) {
                                popUpTo(Screen.Home.route) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        unreadNotifications = unreadNotifications,
                        onNavigateToNotifications = {
                            navController.navigate(Screen.Notifications.route)
                        },
                        onProfileSwitcherClick = {
                            navController.navigate(Screen.ProfilePicker.route)
                        },
                        onParentLockClick = {
                            showQuickParentPinGate = true
                        }
                    )
                }

                composable(Screen.Notifications.route) {
                    NotificationsScreen(
                        repository = repository,
                        onBack = { navController.popBackStack() },
                        onUnreadCountChanged = { unreadNotifications = it }
                    )
                }

                composable(Screen.Profile.route) {
                    ProfileScreen(
                        repository = repository,
                        onBackClick = { navController.popBackStack() },
                        onNavigateToFavorites = {
                            navController.navigate(Screen.Favorites.route)
                        },
                        onVideoClick = { videoId ->
                            navController.navigate(Screen.Player.createRoute(videoId))
                        },
                        onNavigateToParental = {
                            navController.navigate(Screen.ParentalSettings.route)
                        },
                        onLoggedOut = {
                            navController.navigate(Screen.Login.route) {
                                popUpTo(0) { inclusive = true }
                            }
                        }
                    )
                }

                composable(Screen.Channels.route) {
                    ChannelsScreen(
                        repository = repository,
                        onChannelClick = { channel ->
                            navController.navigate(Screen.ChannelDetail.createRoute(channel.id))
                        },
                        onVideoClick = { videoId ->
                            navController.navigate(Screen.Player.createRoute(videoId))
                        }
                    )
                }

                composable(
                    route = Screen.ChannelDetail.route,
                    arguments = listOf(navArgument("channelId") { type = NavType.StringType })
                ) { backStack ->
                    val channelId = backStack.arguments?.getString("channelId") ?: ""
                    ChannelDetailScreen(
                        repository = repository,
                        channelId = channelId,
                        onBackClick = { navController.popBackStack() },
                        onVideoClick = { videoId ->
                            navController.navigate(Screen.Player.createRoute(videoId))
                        },
                        onWatchLive = { liveChannelId ->
                            navController.navigate(Screen.LiveTvPlayer.createRoute(liveChannelId))
                        }
                    )
                }

                composable(
                    route = Screen.LiveTvPlayer.route,
                    arguments = listOf(navArgument("channelId") { type = NavType.StringType })
                ) { backStack ->
                    val channelId = backStack.arguments?.getString("channelId") ?: ""
                    LiveTvPlayerScreen(
                        repository = repository,
                        channelId = channelId,
                        onBackClick = { navController.popBackStack() }
                    )
                }

                composable(
                    route = Screen.ToddlerTvPlayer.route,
                    arguments = listOf(navArgument("topic") { type = NavType.StringType })
                ) { backStack ->
                    val encodedTopic = backStack.arguments?.getString("topic") ?: ""
                    val topic = android.net.Uri.decode(encodedTopic)
                    ToddlerTvPlayerScreen(
                        repository = repository,
                        topic = topic,
                        onBackClick = { navController.popBackStack() },
                        isFullscreen = isActiveFullscreen,
                        onFullscreenChange = { isPlayerFullscreen = it }
                    )
                }

                composable(Screen.Library.route) {
                    if (isSimpleMode) {
                        FavoritesScreen(
                            repository = repository,
                            onVideoClick = { videoId ->
                                navController.navigate(Screen.Player.createRoute(videoId))
                            },
                            onChannelClick = { channelId ->
                                navController.navigate(Screen.ChannelDetail.createRoute(channelId))
                            },
                            onParentLockClick = { showQuickParentPinGate = true }
                        )
                    } else {
                        LibraryScreen(
                            repository = repository,
                            onVideoClick = { videoId ->
                                navController.navigate(Screen.Player.createRoute(videoId))
                            },
                            onChannelClick = { channelId ->
                                navController.navigate(Screen.ChannelDetail.createRoute(channelId))
                            }
                        )
                    }
                }

                composable("playlists") {
                    if (isSimpleMode) {
                        FavoritesScreen(
                            repository = repository,
                            onVideoClick = { videoId ->
                                navController.navigate(Screen.Player.createRoute(videoId))
                            },
                            onChannelClick = { channelId ->
                                navController.navigate(Screen.ChannelDetail.createRoute(channelId))
                            },
                            onParentLockClick = { showQuickParentPinGate = true }
                        )
                    } else {
                        LibraryScreen(
                            repository = repository,
                            onVideoClick = { videoId ->
                                navController.navigate(Screen.Player.createRoute(videoId))
                            },
                            onChannelClick = { channelId ->
                                navController.navigate(Screen.ChannelDetail.createRoute(channelId))
                            }
                        )
                    }
                }

                composable(Screen.Favorites.route) {
                    FavoritesScreen(
                        repository = repository,
                        onVideoClick = { videoId ->
                            navController.navigate(Screen.Player.createRoute(videoId))
                        },
                        onChannelClick = { channelId ->
                            navController.navigate(Screen.ChannelDetail.createRoute(channelId))
                        },
                        onParentLockClick = { showQuickParentPinGate = true }
                    )
                }

                composable(Screen.Search.route) {
                    SearchScreen(
                        repository = repository,
                        onBackClick = { navController.popBackStack() },
                        onVideoClick = { videoId ->
                            navController.navigate(Screen.Player.createRoute(videoId))
                        },
                        onChannelClick = { channelId ->
                            navController.navigate(Screen.ChannelDetail.createRoute(channelId))
                        }
                    )
                }

                composable(
                    route = Screen.Player.route,
                    arguments = listOf(navArgument("videoId") { type = NavType.StringType })
                ) { backStack ->
                    val videoId = backStack.arguments?.getString("videoId") ?: ""
                    val playerViewModel = rememberPlayerViewModel(repository, videoId)
                    PlayerScreen(
                        viewModel = playerViewModel,
                        onBackClick = { navController.popBackStack() },
                        onRelatedVideoClick = { relatedId ->
                            navController.navigate(Screen.Player.createRoute(relatedId)) {
                                popUpTo(Screen.Home.route)
                            }
                        },
                        onChannelClick = { channelId ->
                            navController.navigate(Screen.ChannelDetail.createRoute(channelId))
                        },
                        isFullscreen = isActiveFullscreen,
                        onFullscreenChange = { isPlayerFullscreen = it }
                    )
                }

                composable(Screen.ParentalSettings.route) {
                    ParentalSettingsScreen(
                        repository = repository,
                        onBackClick = { navController.popBackStack() },
                        onLogout = {
                            repository.logout()
                            navController.navigate(Screen.Login.route) {
                                popUpTo(0) { inclusive = true }
                            }
                        }
                    )
                }
            }
        }

        if (showQuickParentPinGate) {
            ParentalGateDialog(
                onDismiss = { showQuickParentPinGate = false },
                verifyPin = { pin -> prefs.verifyPin(pin) },
                onSuccess = {
                    showQuickParentPinGate = false
                    showQuickParentSheet = true
                }
            )
        }

        if (showQuickParentSheet) {
            QuickParentSheet(
                repository = repository,
                onDismiss = { showQuickParentSheet = false },
                onEnterParentDashboard = {
                    parentActiveSection = 0
                    navController.navigate(Screen.ParentDashboard.route) {
                        popUpTo(0) { inclusive = true }
                    }
                },
                onOpenDeviceSettings = {
                    navController.navigate(Screen.ParentalSettings.route)
                },
                onLoggedOut = {
                    navController.navigate(Screen.Login.route) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            )
        }

        if (showSharePinGate && pendingSharedText != null) {
            ParentalGateDialog(
                onDismiss = {
                    showSharePinGate = false
                    pendingSharedText = null
                },
                verifyPin = { pin -> prefs.verifyPin(pin) },
                onSuccess = {
                    showSharePinGate = false
                }
            )
        }

        if (!showSharePinGate && pendingSharedText != null) {
            ShareYouTubeApproveSheet(
                initialSharedText = pendingSharedText!!,
                repository = repository,
                onDismiss = { pendingSharedText = null }
            )
        }
    }
}

@Composable
fun rememberHomeViewModel(repository: FamiSpaceRepository): HomeViewModel {
    return androidx.lifecycle.viewmodel.compose.viewModel {
        HomeViewModel(repository)
    }
}

@Composable
fun rememberPlayerViewModel(repository: FamiSpaceRepository, videoId: String): PlayerViewModel {
    return androidx.lifecycle.viewmodel.compose.viewModel(key = videoId) {
        PlayerViewModel(repository, videoId)
    }
}

private tailrec fun Context.findNavActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findNavActivity()
    else -> null
}
