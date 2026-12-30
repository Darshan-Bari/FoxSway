package com.example.foxsway.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.SecureFlagPolicy
import com.example.foxsway.FoxSwayApplication
import com.example.foxsway.engine.YouTubeAccountTab
import com.example.foxsway.model.MusicService
import com.example.foxsway.model.YouTubeSignIn
import com.example.foxsway.ui.theme.AmoledBlack
import org.mozilla.geckoview.GeckoView
import kotlinx.coroutines.delay

@Composable
internal fun YouTubeAccountDialog(
    service: MusicService,
    onClose: () -> Unit,
    onReturn: () -> Unit,
) {
    val app = LocalContext.current.applicationContext as FoxSwayApplication
    val engine = remember { runCatching { app.gecko }.getOrNull() }
    var attempt by remember { mutableIntStateOf(0) }

    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(
            usePlatformDefaultWidth = false, dismissOnClickOutside = false,
            securePolicy = SecureFlagPolicy.SecureOn, decorFitsSystemWindows = false,
        ),
    ) {
        key(service, attempt) {
            val tab = remember { YouTubeAccountTab(YouTubeSignIn(service)) }
            var slow by remember { mutableStateOf(false) }
            LaunchedEffect(tab.loading) {
                slow = false
                if (tab.loading) {
                    delay(15_000)
                    slow = true
                }
            }
            val error = if (engine == null) "Couldn’t start FoxSway." else tab.error
            LaunchedEffect(tab.returned) { if (tab.returned && error == null) onReturn() }
            Surface(Modifier.fillMaxSize(), color = AmoledBlack) {
                Column(Modifier.safeDrawingPadding().imePadding().testTag("youtube_account")) {
                    Row(Modifier.fillMaxWidth().padding(end = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onClose) {
                            Icon(Icons.Default.Close, contentDescription = "Close sign-in")
                        }
                        Column(Modifier.weight(1f)) {
                            Text(tab.origin ?: "Opening " + service.displayName,
                                style = MaterialTheme.typography.titleSmall)
                            Text("In FoxSway", style = MaterialTheme.typography.labelSmall)
                        }
                        if (slow && tab.loading && error == null) {
                            TextButton(onClick = { attempt++ }) { Text("Restart") }
                        }
                    }
                    if (error == null && engine != null && !tab.returned) {
                        Box(Modifier.fillMaxSize()) {
                            AndroidView(
                                factory = { context -> GeckoView(context).also { tab.attach(it, engine) } },
                                onRelease = tab::release,
                                modifier = Modifier.fillMaxSize(),
                            )
                            if (tab.origin == null) {
                                Box(Modifier.fillMaxSize().background(AmoledBlack), contentAlignment = Alignment.Center) {
                                    CircularProgressIndicator()
                                }
                            } else if (tab.loading) LinearProgressIndicator(Modifier.fillMaxWidth())
                        }
                    } else if (error != null) {
                        Column(
                            Modifier.fillMaxSize().padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
                        ) {
                            Text(error, textAlign = TextAlign.Center)
                            if (engine != null) Button(onClick = { attempt++ }) { Text("Retry") }
                            OutlinedButton(onClick = onClose) { Text("Back to FoxSway") }
                        }
                    }
                }
            }
        }
    }
}
