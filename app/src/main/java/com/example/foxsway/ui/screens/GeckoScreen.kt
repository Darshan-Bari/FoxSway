package com.example.foxsway.ui.screens

import android.app.Activity
import android.app.PictureInPictureParams
import android.content.pm.PackageManager
import android.graphics.Rect
import android.os.Build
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
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.foxsway.FoxSwayApplication
import com.example.foxsway.engine.openService
import com.example.foxsway.model.MusicService
import com.example.foxsway.ui.components.FloatingDraggableMenu
import com.example.foxsway.ui.theme.AmoledBlack
import com.example.foxsway.ui.theme.FoxOrange
import org.mozilla.geckoview.GeckoView

@Composable
internal fun GeckoScreen(
    service: MusicService,
    initialUrl: String?,
    onClose: () -> Unit,
    onHome: () -> Unit,
    onAccounts: () -> Unit,
    modifier: Modifier,
) {
    val context = LocalContext.current
    val application = context.applicationContext as FoxSwayApplication
    val owner = LocalLifecycleOwner.current
    val view = LocalView.current
    var retry by remember(service) { mutableIntStateOf(0) }
    val engine = remember(retry) { runCatching { application.gecko }.getOrNull() }
    val tab = remember(engine, service) { engine?.tab(service) }
    var startupError by remember(retry) { mutableStateOf<String?>(null) }

    fun external() {
        if (!context.openService(service, browserOnly = true)) {
            Toast.makeText(context, "No browser is available.", Toast.LENGTH_LONG).show()
        }
    }

    DisposableEffect(tab, owner, initialUrl, retry) {
        if (engine == null || tab == null) return@DisposableEffect onDispose {}
        val observer = object : DefaultLifecycleObserver {
            var first = true
            override fun onStart(owner: LifecycleOwner) {
                try {
                    engine.activate(tab)
                    tab.start(if (first && retry == 0) initialUrl else null)
                    first = false
                } catch (_: RuntimeException) {
                    engine.deactivate(tab)
                    startupError = "Couldn’t open the browser. Try again or open the site externally."
                }
            }
            override fun onStop(owner: LifecycleOwner) = engine.background(tab)
        }
        owner.lifecycle.addObserver(observer)
        onDispose {
            owner.lifecycle.removeObserver(observer)
            engine.deactivate(tab)
        }
    }

    val fullscreen = tab?.fullscreen == true
    val allowPip = fullscreen && tab.playing && tab.failure == null
    DisposableEffect(view, allowPip) {
        val activity = context as? Activity
        if (!allowPip || Build.VERSION.SDK_INT < 31 || activity == null ||
            !activity.packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)
        ) return@DisposableEffect onDispose {}

        val bounds = Rect()
        val params = PictureInPictureParams.Builder().setAutoEnterEnabled(true)
        if (view.getGlobalVisibleRect(bounds)) params.setSourceRectHint(bounds)
        runCatching { activity.setPictureInPictureParams(params.build()) }
        onDispose {
            // Leaving fullscreen or pausing must also turn off automatic entry.
            runCatching {
                activity.setPictureInPictureParams(
                    PictureInPictureParams.Builder().setAutoEnterEnabled(false).build()
                )
            }
        }
    }
    DisposableEffect(view, fullscreen) {
        val window = (context as? Activity)?.window ?: return@DisposableEffect onDispose {}
        val bars = WindowCompat.getInsetsController(window, view)
        val behavior = bars.systemBarsBehavior
        if (fullscreen) {
            bars.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            bars.hide(WindowInsetsCompat.Type.systemBars())
        }
        onDispose {
            if (fullscreen) {
                bars.systemBarsBehavior = behavior
                bars.show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    BackHandler { if (tab?.goBack() != true) onClose() }
    Box(modifier.fillMaxSize().background(AmoledBlack)
        .then(if (fullscreen) Modifier else Modifier.safeDrawingPadding())) {
        val problem = if (tab == null) "GeckoView is unavailable." else startupError ?: tab.failure
        if (problem != null || tab == null) {
            Column(
                modifier = Modifier.align(Alignment.Center).verticalScroll(rememberScrollState()).padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(service.displayName, style = MaterialTheme.typography.headlineMedium)
                Text(problem.orEmpty(), textAlign = TextAlign.Center)
                Button(onClick = { retry++ }) { Text("Retry") }
                OutlinedButton(onClick = ::external) { Text("Open in browser") }
                OutlinedButton(onClick = onAccounts) { Text("Sign in with Google") }
                TextButton(onClick = onHome) { Text("Home") }
            }
        } else {
            key(tab, retry) {
                AndroidView(
                    factory = { ctx ->
                        GeckoView(ctx).apply {
                            // Keep Compose controls above the page during navigation transitions.
                            setViewBackend(GeckoView.BACKEND_TEXTURE_VIEW)
                            setSession(tab.session)
                        }
                    },
                    onRelease = { it.releaseSession() },
                    modifier = Modifier.fillMaxSize(),
                )
            }
            if (!fullscreen) {
                if (tab.loading) LinearProgressIndicator(Modifier.fillMaxWidth(), color = FoxOrange)
                FloatingDraggableMenu(onHome, { tab.session.reload() }, ::external, onAccounts)
            }
        }
    }
}
