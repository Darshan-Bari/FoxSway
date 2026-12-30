package com.example.foxsway.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.foxsway.R
import com.example.foxsway.model.MusicService
import com.example.foxsway.model.OpenMode
import com.example.foxsway.ui.theme.FoxOrange
import com.example.foxsway.ui.theme.TextSecondary

internal val OpenMode.label: String
    @Composable get() = when (this) {
        OpenMode.APP -> "App or browser"
        OpenMode.BROWSER -> "Browser"
        OpenMode.EMBEDDED -> stringResource(R.string.app_name)
    }

internal val MusicService.logo: Int
    get() = when (this) {
        MusicService.SPOTIFY -> R.drawable.ic_service_spotify
        MusicService.YOUTUBE_MUSIC -> R.drawable.ic_service_music
        MusicService.YOUTUBE -> R.drawable.youtube
    }

@Composable
fun ServiceCard(
    service: MusicService,
    preferred: OpenMode,
    favorite: Boolean,
    accountMode: Boolean,
    onOpenDefault: () -> Unit,
    onAccounts: () -> Unit,
    onOpen: (OpenMode) -> Unit,
    onFavorite: () -> Unit,
    onPrefer: (OpenMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    var choosingDefault by remember { mutableStateOf(false) }
    if (choosingDefault) {
        AlertDialog(
            onDismissRequest = { choosingDefault = false },
            title = { Text("Open ${service.displayName} with") },
            text = {
                Column {
                    OpenMode.entries.forEach { mode ->
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable(role = Role.RadioButton) {
                                onPrefer(mode)
                                choosingDefault = false
                            }.padding(vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            RadioButton(selected = preferred == mode, onClick = null)
                            Text(mode.label)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { choosingDefault = false }) { Text("Cancel") } },
        )
    }
    Surface(
        onClick = onOpenDefault,
        modifier = modifier.fillMaxWidth(),
        color = Color(0xFF1B1B20),
        shape = RoundedCornerShape(20.dp),
    ) {
        Row(
            Modifier.heightIn(min = 74.dp).padding(start = 16.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Image(painterResource(service.logo), null, Modifier.size(42.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(service.displayName, style = MaterialTheme.typography.titleMedium,
                    fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                if (accountMode || favorite || preferred != service.initialMode) {
                    val destination = if (accountMode) "Account tab" else preferred.label
                    Text(
                        text = if (favorite) "★  $destination" else destination,
                        color = if (favorite) FoxOrange else TextSecondary,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
            Box {
                IconButton(onClick = { expanded = true }) {
                    Icon(Icons.Default.MoreVert, "More ways to open ${service.displayName}", tint = TextSecondary)
                }
                DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                    DropdownMenuItem(
                        text = { Text(if (accountMode) "Account settings" else "Sign in with Google") },
                        onClick = {
                            expanded = false
                            onAccounts()
                        },
                    )
                    OpenMode.entries.forEach { mode ->
                        val label = when (mode) {
                            OpenMode.APP -> "Open app or browser"
                            OpenMode.BROWSER -> "Open in browser"
                            OpenMode.EMBEDDED -> stringResource(R.string.browse_in_app, mode.label)
                        }
                        DropdownMenuItem(
                            text = { Text(label) },
                            onClick = {
                                expanded = false
                                onOpen(mode)
                            },
                        )
                    }
                    DropdownMenuItem(
                        text = { Text(if (favorite) "Remove from favorites" else "Add to favorites") },
                        onClick = {
                            expanded = false
                            onFavorite()
                        },
                    )
                    if (!accountMode) DropdownMenuItem(
                        text = { Text("Set default") },
                        onClick = {
                            expanded = false
                            choosingDefault = true
                        },
                    )
                }
            }
        }
    }
}
