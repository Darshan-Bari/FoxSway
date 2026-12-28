package com.example.foxsway.ui.screens

import android.content.ActivityNotFoundException
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.foxsway.R
import com.example.foxsway.engine.MediaSessionBridge
import com.example.foxsway.model.MusicService
import com.example.foxsway.model.Track
import com.example.foxsway.ui.theme.*
import com.example.foxsway.ui.components.label
import com.example.foxsway.ui.components.logo

private enum class LibraryTab(val title: String) { TRACKS("Tracks"), FAVORITES("Favorites"), RECENT("Recent") }

@Composable
fun LibraryScreen(
    player: MediaSessionBridge,
    bottomInset: Dp,
    openService: (MusicService) -> Unit,
    showPlayer: () -> Unit,
) {
    val context = LocalContext.current
    val library by player.store.library.collectAsState()
    val busy by player.importing.collectAsState()
    val playback by player.playback.collectAsState()
    val connectionFailed by player.connectionFailed.collectAsState()
    var tab by rememberSaveable { mutableStateOf(LibraryTab.TRACKS) }
    var removing by remember { mutableStateOf<Track?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) {
            tab = LibraryTab.TRACKS
            player.importAudio(uris)
        }
    }

    fun selectAudio() {
        try {
            picker.launch(arrayOf("audio/*"))
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(context, "No file picker is available on this device.", Toast.LENGTH_LONG).show()
        }
    }

    removing?.let { item ->
        AlertDialog(
            onDismissRequest = { removing = null },
            title = { Text("Remove from Library?") },
            text = { Text("The original file will stay on your device.\n\n${item.title}", maxLines = 5, overflow = TextOverflow.Ellipsis) },
            confirmButton = {
                TextButton(onClick = {
                    removing = null
                    player.remove(item)
                }) { Text("Remove") }
            },
            dismissButton = { TextButton(onClick = { removing = null }) { Text("Cancel") } },
        )
    }

    val tracks = remember(library.tracks) { library.tracks.associateBy { it.uri } }
    val ids = remember(library, tab) {
        when (tab) {
            LibraryTab.TRACKS -> library.tracks.map { it.uri }
            LibraryTab.FAVORITES -> (MusicService.entries.map { it.id } + tracks.keys).filter { it in library.favorites }
            LibraryTab.RECENT -> library.recent
        }
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize().background(AmoledBlack).statusBarsPadding().padding(bottom = bottomInset),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Library", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f))
                FilledTonalButton(onClick = ::selectAudio, enabled = !busy) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Text("Add audio")
                }
            }
            Row(
                modifier = Modifier.padding(top = 16.dp).horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                LibraryTab.entries.forEach { entry ->
                    FilterChip(
                        selected = tab == entry,
                        onClick = { tab = entry },
                        label = { Text(entry.title) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = FoxOrange,
                            selectedLabelColor = AmoledBlack,
                        ),
                    )
                }
            }
            if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
            if (connectionFailed) {
                Text("Couldn’t connect to the player.")
                TextButton(onClick = player::connect) { Text("Reconnect") }
            }
        }
        if (ids.isEmpty() && !busy) {
            item {
                Surface(color = SurfaceElevated, shape = RoundedCornerShape(24.dp)) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(painterResource(R.drawable.ic_notification), contentDescription = null,
                            modifier = Modifier.size(44.dp), tint = FoxOrange)
                        Text(when (tab) {
                            LibraryTab.TRACKS -> "Your audio, in one place"
                            LibraryTab.FAVORITES -> "No favorites yet"
                            LibraryTab.RECENT -> "Nothing opened yet"
                        }, style = MaterialTheme.typography.titleLarge)
                        Text(when (tab) {
                            LibraryTab.TRACKS -> "Choose audio files to play here and from your lock screen. You keep the originals."
                            LibraryTab.FAVORITES -> "Tap the heart on a track or use a service’s three-dot menu to add a favorite."
                            LibraryTab.RECENT -> "Services you open and audio you play will appear here."
                        }, color = TextSecondary, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                        if (tab == LibraryTab.TRACKS) {
                            Button(onClick = ::selectAudio) { Text("Choose audio files") }
                        }
                    }
                }
            }
        } else if (tab == LibraryTab.RECENT && ids.isNotEmpty()) {
            item {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Recently opened", modifier = Modifier.weight(1f), color = TextSecondary)
                    TextButton(onClick = player.store::clearRecent) { Text("Clear history") }
                }
            }
        }
        items(ids, key = { it }) { id ->
            val track = tracks[id]
            val service = MusicService.findById(id)
            val current = playback.track?.uri == id
            val favorite = id in library.favorites
            val title = track?.title ?: service?.displayName ?: return@items
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = if (current) FoxOrange.copy(alpha = 0.14f) else SurfaceDark,
            ) {
                Row(
                    modifier = Modifier.clickable {
                        if (track != null) {
                            if (current && playback.playing) showPlayer() else player.play(track)
                        } else if (service != null) openService(service)
                    }.padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(38.dp).background(FoxOrange.copy(alpha = 0.12f), CircleShape),
                        contentAlignment = Alignment.Center) {
                        if (service != null) {
                            Icon(painterResource(service.logo), null, tint = androidx.compose.ui.graphics.Color.Unspecified,
                                modifier = Modifier.size(24.dp))
                        } else {
                            Icon(Icons.Default.PlayArrow, null, tint = FoxOrange)
                        }
                    }
                    Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                        Text(title, maxLines = 2, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.SemiBold)
                        Text(
                            text = when {
                                service != null && library.accounts[service] != null -> "Account tab"
                                service != null -> library.preferred(service).label
                                current && playback.error -> "Tap to retry"
                                current && playback.playing -> "Now playing"
                                current -> "Tap to resume"
                                else -> "Local audio"
                            },
                            color = if (current) FoxOrange else TextSecondary,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    IconButton(onClick = { player.store.toggleFavorite(id) }) {
                        Icon(if (favorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            if (favorite) "Unfavorite $title" else "Favorite $title",
                            tint = if (favorite) FoxOrange else TextSecondary)
                    }
                    if (track != null && tab == LibraryTab.TRACKS) {
                        IconButton(onClick = { removing = track }, enabled = !busy) {
                            Icon(Icons.Default.Delete, "Remove $title", tint = TextSecondary)
                        }
                    }
                }
            }
        }
    }
}
