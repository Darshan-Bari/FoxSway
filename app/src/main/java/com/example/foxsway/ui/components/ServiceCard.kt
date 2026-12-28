package com.example.foxsway.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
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
        MusicService.SPOTIFY -> R.drawable.spotify
        MusicService.YOUTUBE_MUSIC -> R.drawable.yt_music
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
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val hovered by interactionSource.collectIsHoveredAsState()

    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.965f else 1f,
        label = "serviceCardScale",
    )
    val elevation by animateDpAsState(
        targetValue =
            when {
                pressed -> 8.dp
                hovered -> 22.dp
                else -> 14.dp
            },
        label = "serviceCardElevation",
    )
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
    val logoRes = service.logo

    GlassCard(
        modifier =
            modifier
                .scale(scale)
                .shadow(
                    elevation = elevation,
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(24.dp),
                    clip = false,
                )
                .fillMaxWidth()
                .clickable(
                    interactionSource = interactionSource,
                    indication = LocalIndication.current,
                    role = Role.Button,
                    onClick = onOpenDefault,
                ),
        cornerRadius = 24.dp,
        shadowElevation = 0.dp,
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier =
                    Modifier
                        .size(58.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors =
                                    listOf(
                                        Color(service.accentColor).copy(alpha = 0.35f),
                                        Color.White.copy(alpha = 0.10f),
                                    ),
                            ),
                        ),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    painter = painterResource(logoRes),
                    contentDescription = null,
                    modifier = Modifier.size(36.dp),
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = service.displayName,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val destination = if (accountMode) "Account tab" else preferred.label
                Text(
                    text = if (favorite) "★  $destination" else destination,
                    color = if (favorite) FoxOrange else TextSecondary,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Box {
                IconButton(onClick = { expanded = true }) {
                    Icon(Icons.Default.MoreVert, "More ways to open ${service.displayName}", tint = Color.White)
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
