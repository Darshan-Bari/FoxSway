package com.example.foxsway.ui.navigation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import android.net.Uri
import com.example.foxsway.FoxSwayApplication
import com.example.foxsway.model.BrowserDestination
import com.example.foxsway.ui.components.ExtensionConsent
import com.example.foxsway.engine.MediaSessionBridge
import com.example.foxsway.ui.components.AccountDialog
import com.example.foxsway.ui.components.YouTubeAccountDialog
import com.example.foxsway.model.MusicService
import com.example.foxsway.ui.components.FoxSwayBottomBar
import com.example.foxsway.ui.components.MiniPlayer
import com.example.foxsway.ui.components.NowPlaying
import com.example.foxsway.ui.screens.GeckoScreen
import com.example.foxsway.ui.screens.HomeScreen
import com.example.foxsway.ui.screens.LibraryScreen
import com.example.foxsway.ui.screens.SettingsScreen
import com.example.foxsway.ui.theme.AmoledBlack

object Routes {
    const val HOME = "home"
    const val LIBRARY = "library"
    const val BROWSER = "browser/{serviceId}?url={url}"
    const val SETTINGS = "settings"
    fun browser(serviceId: String) = "browser/$serviceId"
}

@Composable
fun FoxSwayNavHost(
    modifier: Modifier = Modifier,
    player: MediaSessionBridge = viewModel(),
    pending: BrowserDestination? = null,
    onHandled: () -> Unit = {},
) {
    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route ?: Routes.HOME
    val owner = LocalLifecycleOwner.current
    val context = LocalContext.current
    var expanded by rememberSaveable { mutableStateOf(false) }
    var accountService by remember { mutableStateOf<MusicService?>(null) }
    // Never restore an interrupted sign-in from saved instance state.
    var websiteSignIn by remember { mutableStateOf<MusicService?>(null) }
    val snackbars = remember { SnackbarHostState() }

    DisposableEffect(owner, player) {
        owner.lifecycle.addObserver(player)
        onDispose {
            owner.lifecycle.removeObserver(player)
            player.disconnect()
        }
    }
    LaunchedEffect(player) {
        player.message.collect { message ->
            if (message != null) {
                snackbars.showSnackbar(message)
                player.clearMessage()
            }
        }
    }

    fun launch(service: MusicService) {
        nav.navigate(Routes.browser(service.id)) { launchSingleTop = true }
        player.pause()
        player.store.opened(service.id)
    }

    accountService?.let { service ->
        AccountDialog(
            service = service,
            onService = { accountService = it },
            onSignIn = {
                accountService = null
                websiteSignIn = service
            },
            onDismiss = { accountService = null },
        )
    }

    websiteSignIn?.let { service ->
        YouTubeAccountDialog(
            service = service,
            onClose = { websiteSignIn = null },
            onReturn = {
                websiteSignIn = null
                val current = entry?.arguments?.getString("serviceId")
                val engine = (context.applicationContext as FoxSwayApplication).runningEngine
                engine?.accountChanged()
                if (current != service.id) {
                    if (route == Routes.BROWSER) nav.popBackStack(Routes.HOME, inclusive = false)
                    launch(service)
                }
            },
        )
    }

    ExtensionConsent((context.applicationContext as FoxSwayApplication).runningEngine?.blocker)
    LaunchedEffect(pending) {
        if (pending != null) {
            expanded = false
            websiteSignIn = null
            accountService = null
            player.pause()
            val url = pending.url?.let { "?url=" + Uri.encode(it) }.orEmpty()
            nav.navigate(Routes.browser(pending.service.id) + url) {
                popUpTo(Routes.HOME)
                launchSingleTop = true
            }
            player.store.opened(pending.service.id)
            onHandled()
        }
    }

    Scaffold(
        modifier = modifier,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = AmoledBlack,
        snackbarHost = { SnackbarHost(snackbars) },
        bottomBar = {
            if (route != Routes.BROWSER) {
                val dock = route == Routes.HOME || route == Routes.LIBRARY
                val playback by player.playback.collectAsState()
                if (dock || playback.track != null) {
                    Column(Modifier.navigationBarsPadding()) {
                        if (playback.track != null) {
                            Box(Modifier.padding(horizontal = 16.dp)) {
                                MiniPlayer(player, onExpand = { expanded = true })
                            }
                        }
                        if (dock) {
                            FoxSwayBottomBar(
                                librarySelected = route == Routes.LIBRARY,
                                onHomeClick = { nav.popBackStack(Routes.HOME, inclusive = false) },
                                onLibraryClick = { nav.navigate(Routes.LIBRARY) { launchSingleTop = true } },
                                onSettingsClick = { nav.navigate(Routes.SETTINGS) { launchSingleTop = true } },
                            )
                        }
                    }
                }
            }
        },
    ) { insets ->
        // A SurfaceView is composited separately. Don't crossfade either side of its transition.
        NavHost(
            navController = nav,
            startDestination = Routes.HOME,
            modifier = Modifier.fillMaxSize(),
            enterTransition = {
                if (initialState.destination.route == Routes.BROWSER || targetState.destination.route == Routes.BROWSER)
                    EnterTransition.None else fadeIn()
            },
            exitTransition = {
                if (initialState.destination.route == Routes.BROWSER || targetState.destination.route == Routes.BROWSER)
                    ExitTransition.None else fadeOut()
            },
        ) {
            composable(Routes.HOME) {
                val library by player.store.library.collectAsState()
                HomeScreen(
                    library = library,
                    bottomInset = insets.calculateBottomPadding(),
                    onOpen = ::launch,
                    onAccounts = { accountService = it },
                    onSettings = { nav.navigate(Routes.SETTINGS) { launchSingleTop = true } },
                    onFavorite = player.store::toggleFavorite,
                )
            }
            composable(Routes.LIBRARY) {
                LibraryScreen(
                    player = player,
                    bottomInset = insets.calculateBottomPadding(),
                    openService = ::launch,
                    showPlayer = { expanded = true },
                )
            }
            composable(
                route = Routes.BROWSER,
                arguments = listOf(
                    navArgument("serviceId") { type = NavType.StringType },
                    navArgument("url") { type = NavType.StringType; nullable = true; defaultValue = null },
                ),
            ) { backStack ->
                val id = backStack.arguments?.getString("serviceId") ?: return@composable
                val service = MusicService.findById(id)
                if (service == null) {
                    // An upgraded app may restore a destination that is no longer available.
                    LaunchedEffect(id) { nav.popBackStack(Routes.HOME, inclusive = false) }
                    return@composable
                }
                GeckoScreen(
                    service = service,
                    initialUrl = backStack.arguments?.getString("url"),
                    accountOpen = accountService != null || websiteSignIn != null,
                    onClose = { nav.popBackStack() },
                    onAccounts = { accountService = service },
                    onHome = { nav.popBackStack(Routes.HOME, inclusive = false) },
                )
            }
            composable(Routes.SETTINGS) {
                SettingsScreen(
                    onBack = { nav.popBackStack() },
                    modifier = Modifier.padding(insets).consumeWindowInsets(insets),
                )
            }
        }
    }
    if (expanded) NowPlaying(player, dismiss = { expanded = false })
}
