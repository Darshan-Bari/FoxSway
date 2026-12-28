package com.example.foxsway.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.example.foxsway.engine.AccountBrowser
import com.example.foxsway.engine.accountBrowsers
import com.example.foxsway.model.MusicService
import com.example.foxsway.ui.theme.FoxOrange

@Composable
internal fun AccountDialog(
    service: MusicService,
    savedBrowser: String?,
    failed: Boolean,
    onService: (MusicService) -> Unit,
    onSignIn: (String) -> Unit,
    onRestore: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    var browsers by remember { mutableStateOf<List<AccountBrowser>>(emptyList()) }
    LifecycleResumeEffect(failed) {
        browsers = context.accountBrowsers()
        onPauseOrDispose {}
    }
    val spotify = service == MusicService.SPOTIFY
    var selected by rememberSaveable(service, savedBrowser) { mutableStateOf(savedBrowser) }
    val browser = if (selected == null) browsers.firstOrNull() else browsers.find { it.packageName == selected }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Accounts") },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(MusicService.YOUTUBE, MusicService.YOUTUBE_MUSIC, MusicService.SPOTIFY).forEach { item ->
                        val chosen = item == service
                        Surface(
                            selected = chosen,
                            onClick = { onService(item) },
                            shape = MaterialTheme.shapes.medium,
                            color = if (chosen) FoxOrange.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surface,
                            modifier = Modifier.weight(1f),
                        ) {
                            Column(Modifier.padding(vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Image(painterResource(item.logo), null, Modifier.size(26.dp))
                                Text(
                                    if (item == MusicService.YOUTUBE_MUSIC) "Music" else item.displayName,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (chosen) FoxOrange else MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }
                Text(
                    if (spotify) "Choose “Continue with Google” on Spotify. Use the email linked to your Spotify account."
                    else "Sign in with Google for YouTube and YouTube Music.",
                )
                Text("Account browser", style = MaterialTheme.typography.titleSmall)
                if (browsers.isEmpty()) {
                    Text("Install or enable Firefox or Chrome to sign in, then return here.")
                } else {
                    if (failed || browser == null) {
                        Text("Browser unavailable. Choose another browser or try again.", color = MaterialTheme.colorScheme.error)
                    }
                    Column(Modifier.selectableGroup()) {
                        browsers.forEach { option ->
                            val active = option == browser
                            Row(
                                Modifier.fillMaxWidth().selectable(active, role = Role.RadioButton) {
                                    selected = option.packageName
                                }.padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                RadioButton(active, onClick = null)
                                Column {
                                    Text(option.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(option.packageName, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
                Text(
                    if (spotify) "Spotify will open in this browser."
                    else "Both sites, shortcuts and shared links will use this browser.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    "Your browser controls background playback and filtering. In Firefox, install uBlock Origin separately.",
                    style = MaterialTheme.typography.bodySmall,
                )
                if (savedBrowser != null) {
                    Text(
                        "To sign out, use the website. Restoring defaults only changes the browser choice.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    OutlinedButton(onClick = onRestore) {
                        Text(if (spotify) "Restore Spotify default" else "Restore both YouTube defaults")
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { browser?.let { onSignIn(it.packageName) } },
                enabled = browser != null,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
            ) {
                Text("Sign in to ${service.displayName}")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Close") } },
    )
}
