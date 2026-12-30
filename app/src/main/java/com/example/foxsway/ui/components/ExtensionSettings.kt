package com.example.foxsway.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.foxsway.FoxSwayApplication
import com.example.foxsway.R
import com.example.foxsway.engine.UBlockManager
import com.example.foxsway.ui.theme.FoxOrange
import com.example.foxsway.ui.theme.SurfaceElevated
import com.example.foxsway.ui.theme.TextSecondary

@Composable
fun ExtensionConsent(manager: UBlockManager?) {
    val request = manager?.request ?: return
    AlertDialog(
        onDismissRequest = { request.respond(false) },
        title = { Text(if (request.update) "Allow new permissions?" else "Install uBlock Origin?") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(stringResource(R.string.extension_consent, stringResource(R.string.app_name)))
                Spacer(Modifier.height(12.dp))
                Text("Requested by the extension", style = MaterialTheme.typography.titleSmall)
                request.permissions.forEach { Text(it, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = { TextButton(onClick = { request.respond(true) }) {
            Text(if (request.update) "Allow update" else "Allow and install")
        } },
        dismissButton = { TextButton(onClick = { request.respond(false) }) { Text("Cancel") } },
    )
}

@Composable
fun ExtensionSettings(app: FoxSwayApplication) {
    val engine = remember(app) { runCatching { app.gecko }.getOrNull() }
    val manager = engine?.blocker
    var removing by remember { mutableStateOf(false) }
    var clearing by remember { mutableStateOf(false) }
    var confirmingSignOut by remember { mutableStateOf(false) }
    var cacheMessage by remember { mutableStateOf<String?>(null) }
    if (manager == null) {
        Text(stringResource(R.string.gecko_unavailable, stringResource(R.string.app_name)))
        return
    }
    if (confirmingSignOut) AlertDialog(
        onDismissRequest = { confirmingSignOut = false },
        title = { Text("Clear YouTube sign-in?") },
        text = { Text("Deletes cookies for the built-in player, including YouTube and Music. This keeps uBlock Origin, Spotify and separate browser tabs unchanged.") },
        confirmButton = {
            TextButton(onClick = {
                confirmingSignOut = false
                clearing = true
                cacheMessage = null
                engine.clearPlayerCookies().accept({
                    engine.accountChanged()
                    cacheMessage = "Player cookies cleared."
                    clearing = false
                }, {
                    cacheMessage = "Couldn’t clear cookies. Try again."
                    clearing = false
                })
            }) { Text("Clear cookies") }
        },
        dismissButton = { TextButton(onClick = { confirmingSignOut = false }) { Text("Cancel") } },
    )
    if (removing) AlertDialog(
        onDismissRequest = { removing = false },
        title = { Text("Remove uBlock Origin?") },
        text = { Text("This also deletes the extension’s settings and filter data.") },
        confirmButton = { TextButton(onClick = { removing = false; manager.remove() }) { Text("Remove") } },
        dismissButton = { TextButton(onClick = { removing = false }) { Text("Cancel") } },
    )

    Card(colors = CardDefaults.cardColors(containerColor = SurfaceElevated), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("uBlock Origin", style = MaterialTheme.typography.titleLarge)
            Text(manager.busy ?: when {
                !manager.checked -> "Status unavailable"
                manager.version == null -> "Not installed"
                manager.enabled -> "Enabled · ${manager.version}"
                else -> "Disabled · ${manager.version}"
            }, color = FoxOrange)
            Text(stringResource(R.string.extension_scope, stringResource(R.string.app_name)),
                style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            if (manager.busy != null) {
                LinearProgressIndicator(Modifier.fillMaxWidth())
            } else if (!manager.checked) {
                Button(onClick = manager::refresh) { Text("Retry") }
            } else if (manager.version == null) {
                Button(onClick = manager::install) { Text("Get uBlock Origin") }
            } else {
                Button(onClick = { manager.setEnabled(!manager.enabled) }) {
                    Text(if (manager.enabled) "Disable extension" else "Enable extension")
                }
                TextButton(onClick = manager::update) { Text("Check for updates") }
                TextButton(onClick = { removing = true }) { Text("Remove extension") }
            }
            manager.message?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text("Player storage", style = MaterialTheme.typography.titleMedium)
        Text("Clear cached pages and images. This keeps your extension settings and leaves account tabs alone.",
            style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        OutlinedButton(enabled = !clearing, onClick = {
            clearing = true
            cacheMessage = null
            engine.clearCache().accept({
                cacheMessage = "Browser cache cleared."
                clearing = false
            }, {
                cacheMessage = "Couldn’t clear cache. Try again."
                clearing = false
            })
        }) { Text(if (clearing) "Clearing…" else "Clear browser cache") }
        OutlinedButton(enabled = !clearing, onClick = { confirmingSignOut = true }) {
            Text("Clear YouTube sign-in")
        }
        cacheMessage?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
    }
}
