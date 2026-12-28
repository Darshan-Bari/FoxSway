package com.example.foxsway.ui.screens

import android.app.Activity
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.foxsway.FoxSwayApplication
import com.example.foxsway.engine.openService
import com.example.foxsway.model.MusicService
import com.example.foxsway.ui.components.BrowserPane
import com.example.foxsway.ui.components.FloatingDraggableMenu
import com.example.foxsway.ui.theme.AmoledBlack
import com.example.foxsway.ui.theme.FoxOrange

private fun Context.offlineMessage(): String? {
    val network = getSystemService(ConnectivityManager::class.java) ?: return null
    val capabilities = network.getNetworkCapabilities(network.activeNetwork)
    return if (capabilities?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true) null
    else "You’re offline. Connect to the internet and try again."
}

@Composable
fun BrowserScreen(
    service: MusicService,
    onClose: () -> Unit,
    onHome: () -> Unit,
    onAccounts: () -> Unit,
    modifier: Modifier = Modifier,
    initialUrl: String? = null,
) {
    if (service.usesGecko) {
        GeckoScreen(service, initialUrl, onClose, onHome, onAccounts, modifier)
        return
    }
    val context = LocalContext.current
    val app = context.applicationContext as FoxSwayApplication
    val owner = LocalLifecycleOwner.current
    var browser by remember(service) { mutableStateOf<BrowserPane?>(null) }
    var loading by remember(service) { mutableStateOf(true) }
    var fullscreen by remember(service) { mutableStateOf(false) }
    var failure by remember(service) { mutableStateOf(context.offlineMessage()) }

    val view = LocalView.current
    DisposableEffect(view) {
        val window = (context as? Activity)?.window ?: return@DisposableEffect onDispose {}
        val controller = WindowCompat.getInsetsController(window, view)
        val behavior = controller.systemBarsBehavior
        controller.hide(WindowInsetsCompat.Type.systemBars())
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        onDispose {
            controller.systemBarsBehavior = behavior
            controller.show(WindowInsetsCompat.Type.systemBars())
        }
    }

    fun openBrowser() {
        if (!context.openService(service, browserOnly = true)) {
            Toast.makeText(context, "No browser is available.", Toast.LENGTH_LONG).show()
        }
    }

    BackHandler {
        if (browser?.goBack() != true) onClose()
    }

    Box(modifier = modifier.fillMaxSize().background(AmoledBlack)) {
        val message = failure
        if (message != null) {
            Column(
                modifier = Modifier.align(Alignment.Center).verticalScroll(rememberScrollState()).padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(service.displayName, style = MaterialTheme.typography.headlineMedium)
                Text(message, textAlign = TextAlign.Center)
                Button(onClick = {
                    loading = true
                    failure = context.offlineMessage()
                }) { Text("Retry") }
                OutlinedButton(onClick = ::openBrowser) { Text("Open in browser") }
                OutlinedButton(onClick = onAccounts) { Text("Sign in with Google") }
                TextButton(onClick = onHome) { Text("Home") }
            }
        } else {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    app.filters // Start loading any saved WebView rules.
                    BrowserPane(ctx, owner, service, app.adBlocker,
                        onLoading = { loading = it },
                        onFailure = { failure = context.offlineMessage() ?: it },
                        onFullscreenChanged = { fullscreen = it },
                    ).also { pane ->
                        browser = pane
                        pane.start()
                    }
                },
                onRelease = { pane ->
                    pane.release()
                    if (browser === pane) browser = null
                },
            )
            if (!fullscreen) {
                if (loading) LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter),
                    color = FoxOrange,
                )
                FloatingDraggableMenu(
                    onHome = onHome,
                    onRefresh = { browser?.refresh() },
                    onBrowser = ::openBrowser,
                    onAccounts = onAccounts,
                )
            }
        }
    }
}
