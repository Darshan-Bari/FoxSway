package com.example.foxsway.ui.screens

import android.app.Activity
import android.app.PictureInPictureParams
import android.content.pm.PackageManager
import android.graphics.Rect
import android.os.Build
import android.view.MotionEvent
import androidx.compose.ui.platform.LocalView
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.foxsway.FoxSwayApplication
import com.example.foxsway.MainActivity
import com.example.foxsway.model.MusicService
import com.example.foxsway.ui.components.ServiceSurface
import org.mozilla.geckoview.GeckoView

@Composable
internal fun GeckoScreen(
    service: MusicService,
    initialUrl: String?,
    onClose: () -> Unit,
    onHome: () -> Unit,
    onAccounts: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val application = context.applicationContext as FoxSwayApplication
    val owner = LocalLifecycleOwner.current
    val view = LocalView.current
    var retry by remember(service) { mutableIntStateOf(0) }
    val engine = remember(retry) { runCatching { application.gecko }.getOrNull() }
    val tab = remember(engine, service) { engine?.tab(service) }
    var startupError by remember(retry) { mutableStateOf<String?>(null) }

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
                    startupError = "Couldn’t start the player. Try again."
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

    LaunchedEffect(tab, tab?.accountRequested) {
        if (tab?.accountRequested == true) {
            tab.accountRequested = false
            onAccounts()
        }
    }
    BackHandler { if (tab?.goBack() != true) onClose() }
    ServiceSurface(
        service = service,
        fullscreen = fullscreen,
        loading = tab?.awaitingContent == true,
        failure = if (tab == null) "Couldn’t start ${service.displayName}." else startupError ?: tab.failure,
        onRetry = { retry++ },
        onRefresh = { tab?.session?.reload() },
        onHome = onHome,
        onAccounts = onAccounts,
        modifier = modifier,
    ) {
        if (tab != null) key(tab, retry) {
            val drags = (context as? MainActivity)?.playerDrags
            AndroidView(
                factory = { ctx ->
                    object : GeckoView(ctx) {
                        override fun dispatchTouchEvent(event: MotionEvent): Boolean {
                            val handled = super.dispatchTouchEvent(event)
                            if (handled) drags?.accepted(this, event) else drags?.release(this)
                            return handled
                        }
                    }.apply { setSession(tab.session) }
                },
                onRelease = {
                    drags?.release(it)
                    it.releaseSession()
                },
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}
