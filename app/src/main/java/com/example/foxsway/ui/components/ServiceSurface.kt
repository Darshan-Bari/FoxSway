package com.example.foxsway.ui.components

import android.app.Activity
import android.view.KeyEvent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.example.foxsway.data.AppPreferences
import com.example.foxsway.model.MusicService
import com.example.foxsway.ui.theme.AmoledBlack
import com.example.foxsway.ui.theme.FoxOrange
import com.example.foxsway.ui.theme.SurfaceElevated
import kotlinx.coroutines.delay

// Observe before the AndroidView consumes input. Leave ordinary taps, scrolling and pinch zoom alone.
private fun Modifier.twoFingerTap(open: () -> Unit) = pointerInput(Unit) {
    awaitEachGesture {
        val first = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        val slop = viewConfiguration.touchSlop
        var second: PointerInputChange? = null
        // Once a drag starts, awaitEachGesture waits for release without tracking the path.
        do {
            val changes = awaitPointerEvent(PointerEventPass.Initial).changes
            var pressed = false
            for (index in changes.indices) {
                val change = changes[index]
                if (change.uptimeMillis - first.uptimeMillis > 300) return@awaitEachGesture
                val start = when {
                    change.id == first.id -> first
                    second == null -> {
                        second = change
                        change
                    }
                    change.id == second.id && change.previousPressed -> second
                    else -> return@awaitEachGesture
                }
                if ((change.position - start.position).getDistanceSquared() > slop * slop) {
                    return@awaitEachGesture
                }
                pressed = pressed || change.pressed
            }
        } while (pressed)
        if (second != null) open()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ServiceSurface(
    service: MusicService,
    fullscreen: Boolean,
    loading: Boolean,
    failure: String?,
    onRetry: () -> Unit,
    onRefresh: () -> Unit,
    onHome: () -> Unit,
    onAccounts: () -> Unit,
    modifier: Modifier = Modifier,
    onPictureInPicture: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val immersive = fullscreen && failure == null
    var menu by remember(service, immersive, failure) { mutableStateOf(false) }
    val prefs = remember { AppPreferences(context.applicationContext) }
    var hint by remember { mutableStateOf(false) }

    DisposableEffect(view, immersive) {
        val window = (context as? Activity)?.window
        if (!immersive || window == null) return@DisposableEffect onDispose {}
        val bars = WindowCompat.getInsetsController(window, view)
        val previous = bars.systemBarsBehavior
        bars.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        bars.hide(WindowInsetsCompat.Type.systemBars())
        onDispose {
            bars.systemBarsBehavior = previous
            bars.show(WindowInsetsCompat.Type.systemBars())
        }
    }
    LaunchedEffect(loading, immersive, failure, menu) {
        hint = false
        if (!loading && !immersive && failure == null && !menu && !prefs.menuHintSeen) {
            hint = true
            delay(3200)
            prefs.menuHintSeen = true
            hint = false
        }
    }
    fun openMenu() {
        prefs.menuHintSeen = true
        menu = true
    }

    val controls = if (immersive || failure != null) Modifier else Modifier
        .testTag("service_surface")
        .twoFingerTap(::openMenu)
        .onPreviewKeyEvent {
            if (it.nativeKeyEvent.keyCode != KeyEvent.KEYCODE_MENU) false else {
                if (it.nativeKeyEvent.action == KeyEvent.ACTION_UP) openMenu()
                true
            }
        }
        .semantics {
            customActions = listOf(CustomAccessibilityAction("Open FoxSway controls") { openMenu(); true })
        }
    Box(modifier.fillMaxSize().background(AmoledBlack)
        .then(if (immersive) Modifier else Modifier.safeDrawingPadding()).then(controls)) {
        if (failure == null) {
            content()
            // Match the native surface until the first page paints. Do not cover later navigation.
            if (loading && !immersive) {
                var delayed by remember { mutableStateOf(false) }
                LaunchedEffect(Unit) {
                    delay(12_000)
                    delayed = true
                }
                Box(
                    Modifier.fillMaxSize().background(AmoledBlack).testTag("service_launch")
                        .pointerInput(Unit) {
                            // Avoid taps on invisible page controls while keeping the parent menu gesture.
                            awaitPointerEventScope {
                                while (true) awaitPointerEvent().changes.forEach { it.consume() }
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(
                        Modifier.size(88.dp), color = FoxOrange, strokeWidth = 2.dp,
                        trackColor = SurfaceElevated,
                    )
                    Image(painterResource(service.logo), "Opening ${service.displayName}", Modifier.size(54.dp))
                    if (delayed && !menu) {
                        Row(
                            Modifier.align(Alignment.BottomCenter).padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            TextButton(onClick = onHome) { Text("Back to FoxSway") }
                            OutlinedButton(onClick = onRefresh) { Text("Reload") }
                        }
                    }
                }
            }
            if (hint && !immersive && !menu) {
                Surface(
                    Modifier.align(Alignment.BottomCenter).padding(24.dp),
                    color = SurfaceElevated,
                    shape = RoundedCornerShape(24.dp),
                ) {
                    Text("Tap with two fingers for FoxSway controls", Modifier.padding(16.dp, 12.dp),
                        style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
                }
            }
        } else {
            Column(
                Modifier.align(Alignment.Center).verticalScroll(rememberScrollState()).padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Image(painterResource(service.logo), null, Modifier.size(48.dp))
                Text(service.displayName, style = MaterialTheme.typography.headlineMedium)
                Text(failure, textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyMedium)
                Button(onClick = onRetry) { Text("Retry") }
                OutlinedButton(onClick = onAccounts) { Text("Sign in with Google") }
                TextButton(onClick = onHome) { Text("Home") }
            }
        }
    }
    if (menu) {
        ModalBottomSheet(
            onDismissRequest = { menu = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        ) {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = 12.dp)) {
                Row(Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Image(painterResource(service.logo), null, Modifier.size(32.dp))
                    Text(service.displayName, Modifier.padding(start = 16.dp), style = MaterialTheme.typography.titleLarge)
                }
                if (onPictureInPicture != null) {
                    ServiceAction(Icons.Filled.PlayArrow, "Picture-in-picture") {
                        menu = false
                        onPictureInPicture()
                    }
                }
                ServiceAction(Icons.Filled.Home, "Home") { menu = false; onHome() }
                ServiceAction(Icons.Filled.Refresh, "Refresh") { menu = false; onRefresh() }
                ServiceAction(Icons.Filled.AccountCircle, "Accounts") { menu = false; onAccounts() }
            }
        }
    }
}

@Composable
private fun ServiceAction(icon: ImageVector, label: String, perform: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = perform).padding(horizontal = 28.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = FoxOrange)
        Text(label, Modifier.padding(start = 20.dp), style = MaterialTheme.typography.bodyLarge)
    }
}
