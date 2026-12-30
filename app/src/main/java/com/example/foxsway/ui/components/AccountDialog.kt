package com.example.foxsway.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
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
    preferBrowser: Boolean,
    onInApp: () -> Unit,
    onService: (MusicService) -> Unit,
    onSignIn: (String, Boolean) -> Unit,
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
    var external by rememberSaveable(service, savedBrowser, preferBrowser, failed) {
        mutableStateOf(spotify || preferBrowser || failed || savedBrowser != null)
    }
    var selected by rememberSaveable(service, savedBrowser) { mutableStateOf(savedBrowser) }
    var useByDefault by rememberSaveable(service, savedBrowser) { mutableStateOf(savedBrowser != null) }
    val browser = if (selected == null) browsers.firstOrNull() else browsers.find { it.packageName == selected }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Accounts", style = MaterialTheme.typography.headlineMedium) },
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
                if (!spotify) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = !external, onClick = { external = false }, label = { Text("In FoxSway") })
                        FilterChip(selected = external, onClick = { external = true }, label = { Text("Browser tab") })
                    }
                }
                if (!external) {
                    Text("Use YouTube’s own sign-in page. YouTube and Music share this profile and use uBlock Origin when enabled.")
                    Text("Google may decline sign-in here. You can switch to a separate browser tab.",
                        style = MaterialTheme.typography.bodySmall)
                    Text("Returning from sign-in sets both sites to open in FoxSway.",
                        style = MaterialTheme.typography.bodySmall)
                } else {
                    if (spotify) Text("Choose “Continue with Google” on Spotify. Use the email linked to your Spotify account.")
                    Text("Secure account tab", style = MaterialTheme.typography.titleSmall)
                    if (browsers.isEmpty()) {
                        Text("Install or enable a browser with Custom Tabs, such as Chrome, to sign in.")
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
                    if (browser != null && savedBrowser == null) {
                        Row(
                            Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                .toggleable(useByDefault, role = Role.Checkbox) { useByDefault = it },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Checkbox(checked = useByDefault, onCheckedChange = null)
                            Text(if (spotify) "Always open Spotify here" else "Always open both YouTube sites here")
                        }
                    }
                    Text(
                        "Sign-in stays in this tab’s browser. FoxSway’s filters and background controls only work in the built-in player.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    if (savedBrowser != null) {
                        Text(
                            "Sign out on the site. Restoring defaults only changes where links open.",
                            style = MaterialTheme.typography.bodySmall,
                        )
                        OutlinedButton(onClick = onRestore) {
                            Text(if (spotify) "Restore Spotify default" else "Restore both YouTube defaults")
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { if (external) browser?.let { onSignIn(it.packageName, useByDefault) } else onInApp() },
                enabled = !external || browser != null,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
            ) {
                Text("Sign in to ${service.displayName}")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Close") } },
    )
}
