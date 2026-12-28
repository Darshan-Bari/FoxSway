package com.example.foxtune.ui.navigation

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
import com.example.foxtune.FoxSwayApplication
import com.example.foxtune.R
import com.example.foxtune.model.BrowserDestination
import com.example.foxtune.ui.components.ExtensionConsent
import com.example.foxtune.engine.MediaSessionBridge
import com.example.foxtune.engine.openService
import com.example.foxtune.model.MusicService
import com.example.foxtune.model.OpenMode
import com.example.foxtune.ui.components.GlassBottomBar
import com.example.foxtune.ui.components.MiniPlayer
import com.example.foxtune.ui.components.NowPlaying
import com.example.foxtune.ui.screens.BrowserScreen
import com.example.foxtune.ui.screens.HomeScreen
import com.example.foxtune.ui.screens.LibraryScreen
import com.example.foxtune.ui.screens.SettingsScreen
import com.example.foxtune.ui.theme.AmoledBlack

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

    ExtensionConsent((context.applicationContext as FoxSwayApplication).runningEngine?.blocker)
    LaunchedEffect(pending) {
        if (pending != null) {
            expanded = false
            failedService = null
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
                    Column(Modifier.navigationBarsPadding().padding(horizontal = 18.dp, vertical = 10.dp)) {
                        MiniPlayer(player, onExpand = { expanded = true })
                        if (dock) {
                            GlassBottomBar(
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
                    onSettings = { nav.navigate(Routes.SETTINGS) { launchSingleTop = true } },
                    onFavorite = player.store::toggleFavorite,
                    onPrefer = player.store::prefer,
                )
            }
            composable(Routes.LIBRARY) {
                LibraryScreen(
                    player = player,
                    bottomInset = insets.calculateBottomPadding(),
                    openService = { launch(it, player.store.library.value.preferred(it)) },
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
