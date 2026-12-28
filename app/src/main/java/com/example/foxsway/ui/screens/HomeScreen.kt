package com.example.foxsway.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.foxsway.R
import com.example.foxsway.model.Library
import com.example.foxsway.model.MusicService
import com.example.foxsway.model.OpenMode
import com.example.foxsway.FoxSwayApplication
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import com.example.foxsway.ui.theme.SurfaceElevated
import com.example.foxsway.ui.components.ServiceCard
import com.example.foxsway.ui.theme.FoxOrange
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.delay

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
    val visibleState =
        remember {
            MutableTransitionState(false).apply { targetState = true }
        }
    val screenAlpha by animateFloatAsState(
        targetValue = if (visibleState.targetState) 1f else 0f,
        animationSpec = tween(durationMillis = 500),
        label = "homeScreenFade",
    )
    val headerOffset by animateDpAsState(
        targetValue = if (visibleState.targetState) 0.dp else 18.dp,
        animationSpec = tween(durationMillis = 450),
        label = "homeHeaderOffset",
    )
    LaunchedEffect(Unit) {
        visibleState.targetState = true
    }

    Box(modifier = modifier.fillMaxSize()) {
        Image(
            painter = painterResource(R.drawable.home_page),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )

        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.18f)),
        )
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors =
                                listOf(
                                    Color.Black.copy(alpha = 0.34f),
                                    Color.Black.copy(alpha = 0.08f),
                                    Color.Black.copy(alpha = 0.68f),
                                ),
                        ),
                    ),
        )
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors =
                                listOf(
                                    Color.Transparent,
                                    Color.Black.copy(alpha = 0.46f),
                                ),
                            radius = 980f,
                        ),
                    ),
        )

        Box(
            modifier =
                Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 18.dp, bottom = 120.dp)
                    .size(220.dp)
                    .background(
                        Brush.radialGradient(
                            colors =
                                listOf(
                                    FoxOrange.copy(alpha = 0.22f),
                                    Color.Transparent,
                                ),
                        ),
                    ),
        )

        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .alpha(screenAlpha)
                    .padding(WindowInsets.statusBars.asPaddingValues())
                    .padding(horizontal = 20.dp)
                    .padding(top = 16.dp, bottom = bottomInset + 8.dp)
                    .verticalScroll(rememberScrollState()),
        ) {
            HeaderSection(
                onAccounts = { onAccounts(MusicService.YOUTUBE) },
                modifier = Modifier.offset(y = headerOffset),
            )

            Spacer(modifier = Modifier.height(4.dp))

            AnimatedVisibility(
                visibleState = visibleState,
                enter =
                    fadeIn(animationSpec = tween(durationMillis = 420, delayMillis = 80)) +
                        slideInVertically(
                            animationSpec = tween(durationMillis = 420, delayMillis = 80),
                            initialOffsetY = { it / 5 },
                        ),
            ) {
                val blocker = (LocalContext.current.applicationContext as FoxSwayApplication).runningEngine?.blocker
                Card(
                    onClick = onSettings, modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = SurfaceElevated),
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Text("uBlock Origin", color = FoxOrange, fontWeight = FontWeight.SemiBold)
                        Text(when {
                            blocker == null -> "Set up or manage the Firefox extension"
                            blocker.busy != null -> blocker.busy.orEmpty()
                            !blocker.checked -> "Check extension status in Settings"
                            blocker.enabled -> stringResource(R.string.extension_enabled, stringResource(R.string.app_name))
                            blocker.version != null -> "Disabled · Tap to manage"
                            else -> "Not installed · Tap to set up"
                        }, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            listOf(MusicService.YOUTUBE, MusicService.YOUTUBE_MUSIC, MusicService.SPOTIFY).forEachIndexed { index, service ->
                AnimatedVisibility(
                    visibleState = visibleState,
                    enter =
                        fadeIn(
                            animationSpec =
                                tween(
                                    durationMillis = 340,
                                    delayMillis = 150 + index * 85,
                                ),
                        ) +
                            slideInVertically(
                                animationSpec =
                                    tween(
                                        durationMillis = 340,
                                        delayMillis = 150 + index * 85,
                                    ),
                                initialOffsetY = { it / 4 },
                            ),
                ) {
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
                        modifier = Modifier.padding(bottom = 10.dp),
                    )
                }
            }
        }

    }
}

@Composable
private fun HeaderSection(onAccounts: () -> Unit, modifier: Modifier = Modifier) {
    var now by remember { mutableStateOf(LocalDateTime.now()) }
    val dayDateFormatter = remember { DateTimeFormatter.ofPattern("EEEE, MMM d", Locale.getDefault()) }
    val timeFormatter = remember { DateTimeFormatter.ofPattern("h:mm a", Locale.getDefault()) }

    LaunchedEffect(Unit) {
        while (true) {
            now = LocalDateTime.now()
            delay(60_000L)
        }
    }

    Column(modifier = modifier) {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier.padding(end = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Image(
                    painter = painterResource(R.drawable.ic_foxsway),
                    contentDescription = null,
                    modifier = Modifier.size(56.dp),
                )
                Image(
                    painter = painterResource(R.drawable.foxsway_wordmark),
                    contentDescription = stringResource(R.string.app_name),
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = now.format(dayDateFormatter),
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.66f),
                    textAlign = TextAlign.End,
                )
                Text(
                    text = now.format(timeFormatter),
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White.copy(alpha = 0.82f),
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.End,
                )
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Your music universe",
                style = MaterialTheme.typography.titleMedium,
                color = Color.White.copy(alpha = 0.78f),
            )
            TextButton(onClick = onAccounts) {
                Icon(Icons.Filled.AccountCircle, null, Modifier.size(20.dp))
                Text("Accounts", Modifier.padding(start = 6.dp))
            }
        }
    }
}
