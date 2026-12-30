package com.example.foxsway.ui.screens

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.foxsway.FoxSwayApplication
import com.example.foxsway.model.MusicService
import com.example.foxsway.ui.components.ServiceSurface
import com.example.foxsway.ui.components.BrowserPane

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

    val requestAccounts by rememberUpdatedState(onAccounts)
    BackHandler { if (browser?.goBack() != true) onClose() }
    ServiceSurface(
        service = service,
        fullscreen = fullscreen,
        loading = loading,
        failure = failure,
        onRetry = {
            loading = true
            failure = context.offlineMessage()
        },
        onRefresh = { browser?.refresh() },
        onHome = onHome,
        onAccounts = onAccounts,
        modifier = modifier,
    ) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                app.filters
                BrowserPane(ctx, owner, service, app.adBlocker,
                    onLoading = { loading = it },
                    onFailure = { failure = context.offlineMessage() ?: it },
                    onFullscreenChanged = { fullscreen = it },
                    onAccounts = { requestAccounts() },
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
    }
}
