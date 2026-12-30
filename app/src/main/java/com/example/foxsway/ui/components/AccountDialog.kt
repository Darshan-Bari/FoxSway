package com.example.foxsway.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.foxsway.model.MusicService
import com.example.foxsway.ui.theme.FoxOrange
import com.example.foxsway.ui.theme.TextSecondary

@Composable
internal fun AccountDialog(
    service: MusicService,
    onService: (MusicService) -> Unit,
    onSignIn: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF1B1B20),
        title = { Text("Your YouTube account", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text("YouTube and Music share one sign-in inside FoxSway. Choose where to start.")
                Row(
                    Modifier.fillMaxWidth().selectableGroup(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    MusicService.entries.forEach { item ->
                        val selected = item == service
                        Surface(
                            selected = selected, onClick = { onService(item) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(16.dp),
                            color = if (selected) FoxOrange.copy(alpha = 0.16f) else Color(0xFF101013),
                        ) {
                            Column(
                                Modifier.padding(vertical = 14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Image(painterResource(item.logo), null, Modifier.size(32.dp))
                                Text(
                                    if (item == MusicService.YOUTUBE_MUSIC) "Music" else "YouTube",
                                    color = if (selected) FoxOrange else Color.White,
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            }
                        }
                    }
                }
                Text("Check for accounts.google.com before entering your details. Google may limit in-app sign-in.",
                    style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
        },
        confirmButton = {
            Button(onClick = onSignIn) { Text("Sign in to ${service.displayName}") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Close") } },
    )
}
