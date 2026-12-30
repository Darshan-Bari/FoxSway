package com.example.foxsway.ui.components

import androidx.compose.foundation.Image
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.foxsway.R
import com.example.foxsway.model.MusicService
import com.example.foxsway.ui.theme.FoxOrange
import com.example.foxsway.ui.theme.TextSecondary

internal val MusicService.logo: Int
    get() = when (this) {
        MusicService.YOUTUBE_MUSIC -> R.drawable.ic_service_music
        MusicService.YOUTUBE -> R.drawable.youtube
    }

@Composable
fun ServiceCard(
    service: MusicService,
    favorite: Boolean,
    onOpen: () -> Unit,
    onAccounts: () -> Unit,
    onFavorite: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    Surface(
        onClick = onOpen,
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
                if (favorite) {
                    Text("★  Favorite", color = FoxOrange, style = MaterialTheme.typography.bodySmall)
                }
            }
            Box {
                IconButton(onClick = { expanded = true }) {
                    Icon(Icons.Default.MoreVert, "${service.displayName} options", tint = TextSecondary)
                }
                DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                    DropdownMenuItem(
                        text = { Text("Sign in with Google") },
                        onClick = {
                            expanded = false
                            onAccounts()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(if (favorite) "Remove from favorites" else "Add to favorites") },
                        onClick = {
                            expanded = false
                            onFavorite()
                        },
                    )
                }
            }
        }
    }
}
