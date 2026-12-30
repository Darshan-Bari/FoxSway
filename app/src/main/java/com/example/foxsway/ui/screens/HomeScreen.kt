package com.example.foxsway.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.foxsway.FoxSwayApplication
import com.example.foxsway.R
import com.example.foxsway.model.Library
import com.example.foxsway.model.MusicService
import com.example.foxsway.model.OpenMode
import com.example.foxsway.ui.components.ServiceCard
import com.example.foxsway.ui.theme.FoxOrange
import com.example.foxsway.ui.theme.TextSecondary

private val HomeBackground = Color(0xFF0D0D10)

@Composable
fun HomeScreen(
    library: Library,
    bottomInset: Dp,
    onOpen: (MusicService, OpenMode) -> Unit,
    onOpenDefault: (MusicService) -> Unit,
    onAccounts: (MusicService) -> Unit,
    onSettings: () -> Unit,
    onFavorite: (String) -> Unit,
    onPrefer: (MusicService, OpenMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier.fillMaxSize().background(HomeBackground)
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
            .padding(bottom = bottomInset)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        BrandHeader { onAccounts(MusicService.YOUTUBE) }
        Column(
            Modifier.widthIn(max = 600.dp).fillMaxWidth().padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("Services", Modifier.padding(bottom = 2.dp),
                style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            listOf(MusicService.YOUTUBE, MusicService.YOUTUBE_MUSIC, MusicService.SPOTIFY).forEach { service ->
                ServiceCard(
                    service = service,
                    preferred = library.preferred(service),
                    accountMode = library.accounts[service] != null,
                    onOpenDefault = { onOpenDefault(service) },
                    onAccounts = { onAccounts(service) },
                    favorite = service.id in library.favorites,
                    onOpen = { onOpen(service, it) },
                    onFavorite = { onFavorite(service.id) },
                    onPrefer = { onPrefer(service, it) },
                )
            }
            ProtectionRow(onSettings)
            Spacer(Modifier.height(4.dp))
        }
    }
}

@Composable
private fun BrandHeader(onAccounts: () -> Unit) {
    Box(Modifier.fillMaxWidth()) {
        Box(Modifier.widthIn(max = 680.dp).fillMaxWidth().align(Alignment.TopCenter)
            .statusBarsPadding().padding(top = 22.dp).aspectRatio(2.2f)) {
            Image(painterResource(R.drawable.foxsway_dusk), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(
                0f to HomeBackground, 0.24f to Color.Transparent,
                0.71f to Color.Transparent, 1f to HomeBackground,
            )))
        }
        Row(
            Modifier.align(Alignment.TopCenter).widthIn(max = 600.dp).fillMaxWidth()
                .statusBarsPadding().padding(horizontal = 20.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                Image(painterResource(R.drawable.ic_foxsway), null, Modifier.size(38.dp))
                Image(painterResource(R.drawable.foxsway_wordmark), stringResource(R.string.app_name),
                    Modifier.padding(start = 5.dp, end = 8.dp).widthIn(max = 110.dp))
            }
            TextButton(onClick = onAccounts, colors = ButtonDefaults.textButtonColors(contentColor = Color.White)) {
                Icon(Icons.Filled.AccountCircle, null, Modifier.size(21.dp))
                Text("Accounts", Modifier.padding(start = 6.dp), style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun ProtectionRow(onSettings: () -> Unit) {
    val blocker = (LocalContext.current.applicationContext as FoxSwayApplication).runningEngine?.blocker
    val enabled = blocker?.enabled == true
    val status = when {
        blocker == null -> "Set up for YouTube and Music"
        blocker.busy != null -> blocker.busy.orEmpty()
        !blocker.checked -> "Check status in Settings"
        enabled -> "On for YouTube and Music"
        blocker.version != null -> "Off · Tap to manage"
        else -> "Set up for YouTube and Music"
    }
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
            .clickable(role = Role.Button, onClick = onSettings).padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Box(Modifier.size(44.dp), contentAlignment = Alignment.Center) {
            Icon(painterResource(R.drawable.ic_shield), null, Modifier.size(28.dp),
                tint = if (enabled) Color(0xFF63D8A0) else FoxOrange)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text("uBlock Origin", style = MaterialTheme.typography.titleMedium)
            Text(status, color = TextSecondary, style = MaterialTheme.typography.bodySmall)
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = TextSecondary)
    }
}
