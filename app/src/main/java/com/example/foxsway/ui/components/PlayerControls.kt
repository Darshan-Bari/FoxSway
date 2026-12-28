package com.example.foxsway.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.foxsway.R
import com.example.foxsway.engine.MediaSessionBridge
import com.example.foxsway.engine.Playback
import com.example.foxsway.model.playbackTime
import com.example.foxsway.ui.theme.*

@Composable
private fun Record(modifier: Modifier) {
    Canvas(modifier) {
        val radius = size.minDimension / 2
        val dark = Color(0xFF111115)
        val light = Color(0xFF434046)
        drawCircle(Brush.sweepGradient(listOf(dark, light, dark, dark, light, dark)))
        for (groove in 9..21) {
            drawCircle(Color.White.copy(alpha = 0.09f), radius * groove / 22, style = Stroke(radius * 0.008f))
        }
        drawCircle(FoxOrange, radius * 0.36f)
        drawCircle(Color(0xFF9F4000), radius * 0.29f, style = Stroke(radius * 0.009f))
        drawCircle(AmoledBlack, radius * 0.07f)
    }
}

@Composable
private fun PlayPause(state: Playback, onClick: () -> Unit, large: Boolean = false) {
    FilledIconButton(
        onClick = onClick,
        modifier = Modifier.size(if (large) 72.dp else 48.dp),
        shape = CircleShape,
        colors = IconButtonDefaults.filledIconButtonColors(containerColor = FoxOrange, contentColor = AmoledBlack),
    ) {
        val iconSize = Modifier.size(if (large) 38.dp else 24.dp)
        if (state.playing) Icon(painterResource(R.drawable.ic_pause), "Pause", iconSize)
        else Icon(Icons.Default.PlayArrow, if (state.error) "Retry track" else "Play", iconSize)
    }
}

@Composable
fun MiniPlayer(player: MediaSessionBridge, onExpand: () -> Unit) {
    val state by player.playback.collectAsState()
    val track = state.track ?: return
    Surface(
        color = Color(0xFF262326),
        contentColor = Color.White,
        shape = RoundedCornerShape(22.dp),
        shadowElevation = 8.dp,
        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth().clickable(onClickLabel = "Show player", onClick = onExpand)
                    .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Record(Modifier.size(44.dp))
                Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                    Text(track.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        when {
                            state.error -> "Can’t play • Tap for help"
                            state.buffering -> "Loading…"
                            state.playing -> "Playing • ${playbackTime(state.position)}"
                            else -> "Paused • ${playbackTime(state.position)}"
                        },
                        style = MaterialTheme.typography.bodySmall, color = TextSecondary, maxLines = 1,
                    )
                }
                PlayPause(state, player::toggle)
                IconButton(onClick = { player.skip(1) }, enabled = state.hasNext) {
                    Icon(painterResource(R.drawable.ic_next), "Next track")
                }
            }
            if (state.duration > 0L) {
                LinearProgressIndicator(
                    progress = { state.progress },
                    modifier = Modifier.fillMaxWidth().height(3.dp),
                    color = FoxOrange, trackColor = SurfaceElevated,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NowPlaying(player: MediaSessionBridge, dismiss: () -> Unit) {
    val state by player.playback.collectAsState()
    val library by player.store.library.collectAsState()
    val track = state.track
    if (track == null) {
        LaunchedEffect(Unit) { dismiss() }
        return
    }
    val index = library.tracks.indexOfFirst { it.uri == track.uri }
    val favorite = track.uri in library.favorites
    var scrub by remember(track.uri) { mutableStateOf<Float?>(null) }
    val duration = state.duration
    val progress = scrub ?: state.progress
    ModalBottomSheet(
        onDismissRequest = dismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = SurfaceDark,
        contentColor = Color.White,
    ) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("NOW PLAYING  •  ${index + 1} / ${library.tracks.size}",
                color = FoxOrange, style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(22.dp))
            Record(Modifier.widthIn(max = 236.dp).fillMaxWidth(0.78f).aspectRatio(1f))
            Spacer(Modifier.height(24.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(track.title, modifier = Modifier.weight(1f), maxLines = 2,
                    overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold)
                IconButton(onClick = { player.store.toggleFavorite(track.uri) }) {
                    Icon(if (favorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        if (favorite) "Remove from favorites" else "Add to favorites",
                        tint = if (favorite) FoxOrange else TextSecondary)
                }
            }
            if (state.error) {
                Text("This file may have moved or its format may be unsupported. Retry, or remove it from Library and choose it again.",
                    color = ErrorDestructive, style = MaterialTheme.typography.bodyMedium)
            }
            Slider(
                value = if (state.duration > 0) progress else 0f,
                onValueChange = { scrub = it },
                onValueChangeFinished = {
                    scrub?.let { player.seek((duration * it).toLong()) }
                    scrub = null
                },
                enabled = state.canSeek && !state.error,
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(playbackTime(if (scrub == null) state.position else (duration * progress).toLong()), color = TextSecondary)
                Text(if (state.duration > 0) playbackTime(state.duration) else "–:––", color = TextSecondary)
            }
            Row(
                Modifier.fillMaxWidth().padding(vertical = 16.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = { player.skip(-1) }) {
                    Icon(painterResource(R.drawable.ic_previous), "Previous track or restart", Modifier.size(30.dp))
                }
                PlayPause(state, player::toggle, large = true)
                IconButton(onClick = { player.skip(1) }, enabled = state.hasNext) {
                    Icon(painterResource(R.drawable.ic_next), "Next track", Modifier.size(30.dp))
                }
            }
            TextButton(onClick = {
                player.stop()
                dismiss()
            }) { Text("Stop playback") }
            Spacer(Modifier.height(18.dp))
        }
    }
}
