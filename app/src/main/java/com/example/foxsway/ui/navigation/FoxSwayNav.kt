package com.example.foxsway.ui.navigation

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import android.net.Uri
import com.example.foxsway.FoxSwayApplication
import com.example.foxsway.R
import com.example.foxsway.model.BrowserDestination
import com.example.foxsway.ui.components.ExtensionConsent
import com.example.foxsway.engine.MediaSessionBridge
import com.example.foxsway.engine.openAccountTab
import com.example.foxsway.engine.openService
import com.example.foxsway.ui.components.AccountDialog
import com.example.foxsway.ui.components.YouTubeAccountDialog
import com.example.foxsway.model.MusicService
import com.example.foxsway.model.OpenMode
import com.example.foxsway.ui.components.FoxSwayBottomBar
import com.example.foxsway.ui.components.MiniPlayer
import com.example.foxsway.ui.components.NowPlaying
import com.example.foxsway.ui.screens.BrowserScreen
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
    var failedService by remember { mutableStateOf<MusicService?>(null) }
    var accountService by rememberSaveable { mutableStateOf<MusicService?>(null) }
    var browserFailed by rememberSaveable { mutableStateOf(false) }
    var preferBrowser by rememberSaveable { mutableStateOf(false) }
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

    fun launch(service: MusicService, mode: OpenMode) {
        if (mode == OpenMode.EMBEDDED) {
            nav.navigate(Routes.browser(service.id)) { launchSingleTop = true }
        } else if (!context.openService(service, browserOnly = mode == OpenMode.BROWSER)) {
            failedService = service
            return
        }
        player.pause()
        player.store.opened(service.id)
    }

    fun showAccounts(service: MusicService) {
        accountService = service
        browserFailed = false
        preferBrowser = false
    }

    fun openAccount(
        destination: BrowserDestination,
        browser: String,
        signIn: Boolean = false,
        saveChoice: Boolean = false,
    ) {
        val service = destination.service
        if (!context.openAccountTab(destination, browser, signIn)) {
            accountService = service
            browserFailed = true
            return
        }
        // Opening a tab cannot confirm a login. Only persist an explicit routing preference.
        if (saveChoice) player.store.useAccountBrowser(service, browser)
        accountService = null
        if (route == Routes.BROWSER) {
            (context.applicationContext as FoxSwayApplication).runningEngine?.playbackTab?.pause()
            if (!signIn || saveChoice) nav.popBackStack(Routes.HOME, inclusive = false)
        }
        player.pause()
        player.store.opened(service.id)
    }

    fun launchDefault(service: MusicService) {
        val library = player.store.library.value
        val browser = library.accounts[service]
        if (browser != null) openAccount(BrowserDestination(service), browser)
        else launch(service, library.preferred(service))
    }

    accountService?.let { service ->
        val library by player.store.library.collectAsState()
        AccountDialog(
            service = service,
            savedBrowser = library.accounts[service],
            failed = browserFailed,
            preferBrowser = preferBrowser,
            onInApp = {
                accountService = null
                websiteSignIn = service
            },
            onService = ::showAccounts,
            onSignIn = { browser, save ->
                openAccount(BrowserDestination(service), browser, signIn = true, saveChoice = save)
            },
            onRestore = {
                player.store.useAccountBrowser(service, null)
                accountService = null
            },
            onDismiss = { accountService = null },
        )
    }

    websiteSignIn?.let { service ->
        YouTubeAccountDialog(
            service = service,
            onClose = { websiteSignIn = null },
            onBrowser = {
                websiteSignIn = null
                showAccounts(service)
                preferBrowser = true
            },
            onReturn = {
                websiteSignIn = null
                player.store.useBuiltInYouTube()
                val current = entry?.arguments?.getString("serviceId")
                val engine = (context.applicationContext as FoxSwayApplication).runningEngine
                engine?.accountChanged()
                if (current != service.id) {
                    if (route == Routes.BROWSER) nav.popBackStack(Routes.HOME, inclusive = false)
                    launch(service, OpenMode.EMBEDDED)
                }
            },
        )
    }

    ExtensionConsent((context.applicationContext as FoxSwayApplication).runningEngine?.blocker)
    LaunchedEffect(pending) {
        if (pending != null) {
            expanded = false
            websiteSignIn = null
            failedService = null
            accountService = null
            val browser = player.store.library.value.accounts[pending.service]
            if (browser != null) {
                openAccount(pending, browser)
                onHandled()
                return@LaunchedEffect
            }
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

    failedService?.let { service ->
        AlertDialog(
            onDismissRequest = { failedService = null },
            title = { Text("Couldn’t open ${service.displayName}") },
            text = { Text("No compatible app or browser is available. You can try the built-in browser instead.") },
            confirmButton = {
                TextButton(onClick = {
                    failedService = null
                    launch(service, OpenMode.EMBEDDED)
                }) { Text(stringResource(R.string.browse_in_app, stringResource(R.string.app_name))) }
            },
            dismissButton = { TextButton(onClick = { failedService = null }) { Text("Cancel") } },
        )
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
        NavHost(navController = nav, startDestination = Routes.HOME, modifier = Modifier.fillMaxSize()) {
            composable(Routes.HOME) {
                val library by player.store.library.collectAsState()
                HomeScreen(
                    library = library,
                    bottomInset = insets.calculateBottomPadding(),
                    onOpen = ::launch,
                    onOpenDefault = ::launchDefault,
                    onAccounts = ::showAccounts,
                    onSettings = { nav.navigate(Routes.SETTINGS) { launchSingleTop = true } },
                    onFavorite = player.store::toggleFavorite,
                    onPrefer = player.store::prefer,
                )
            }
            composable(Routes.LIBRARY) {
                LibraryScreen(
                    player = player,
                    bottomInset = insets.calculateBottomPadding(),
                    openService = ::launchDefault,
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
                val service = MusicService.findById(id) ?: return@composable
                BrowserScreen(
                    service = service,
                    initialUrl = backStack.arguments?.getString("url"),
                    onClose = { nav.popBackStack() },
                    onAccounts = { showAccounts(service) },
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
