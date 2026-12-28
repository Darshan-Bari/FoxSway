package com.example.foxsway.engine

import android.app.Application
import android.content.ComponentName
import android.net.Uri
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.viewModelScope
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.foxsway.FoxSwayApplication
import com.example.foxsway.model.Bookmark
import com.example.foxsway.model.Track
import com.example.foxsway.service.MediaPlaybackService
import com.example.foxsway.service.mediaItem
import com.google.common.util.concurrent.ListenableFuture
import java.util.concurrent.ExecutionException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class Playback(
    val track: Track? = null,
    val position: Long = 0,
    val duration: Long = 0,
    val playing: Boolean = false,
    val buffering: Boolean = false,
    val canSeek: Boolean = false,
    val hasNext: Boolean = false,
    val error: Boolean = false,
) {
    // Compose may still query progress for accessibility while Stop clears the queue.
    val progress: Float
        get() = if (duration <= 0L) 0f else (position.toFloat() / duration).coerceIn(0f, 1f)
}

/** An activity-scoped client. Releasing it never releases the service's player. */
class MediaSessionBridge(application: Application) : AndroidViewModel(application), DefaultLifecycleObserver {
    val store = (application as FoxSwayApplication).libraryStore
    private val token = SessionToken(application, ComponentName(application, MediaPlaybackService::class.java))
    private var future: ListenableFuture<MediaController>? = null
    private var controller: MediaController? = null
    private var ticker: Job? = null
    private val state = MutableStateFlow(Playback())
    val playback = state.asStateFlow()
    private val failure = MutableStateFlow(false)
    val connectionFailed = failure.asStateFlow()
    private val busy = MutableStateFlow(false)
    val importing = busy.asStateFlow()
    private val notice = MutableStateFlow<String?>(null)
    val message = notice.asStateFlow()

    private val listener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            if (player === controller) refresh()
        }
    }

    override fun onStart(owner: LifecycleOwner) = connect()
    override fun onStop(owner: LifecycleOwner) = disconnect()
    override fun onCleared() = disconnect()

    fun connect() {
        if (future != null) return
        val context = getApplication<Application>()
        failure.value = false
        val pending = MediaController.Builder(context, token)
            .setListener(object : MediaController.Listener {
                override fun onDisconnected(controller: MediaController) {
                    if (this@MediaSessionBridge.controller === controller) {
                        disconnect()
                        failure.value = true
                    }
                }
            }).buildAsync()
        future = pending
        pending.addListener({
            if (future !== pending) return@addListener
            try {
                val player = pending.get()
                controller = player
                player.addListener(listener)
                appendMissingTracks(player)
                refresh()
            } catch (_: ExecutionException) {
                disconnect()
                failure.value = true
            } catch (_: java.util.concurrent.CancellationException) {
                disconnect()
                failure.value = true
            }
        }, ContextCompat.getMainExecutor(context))
    }

    fun disconnect() {
        ticker?.cancel()
        ticker = null
        controller?.removeListener(listener)
        controller = null
        val pending = future
        future = null
        if (pending != null) MediaController.releaseFuture(pending)
    }

    private fun appendMissingTracks(player: MediaController) {
        if (player.mediaItemCount == 0) return
        val queued = (0 until player.mediaItemCount).mapTo(hashSetOf()) { player.getMediaItemAt(it).mediaId }
        val additions = store.library.value.tracks.filterNot { it.uri in queued }
        if (additions.isNotEmpty()) player.addMediaItems(additions.map { it.mediaItem() })
    }

    private fun refresh() {
        val player = controller ?: return
        if (!player.isPlaying) {
            ticker?.cancel()
            ticker = null
        } else if (ticker == null) {
            ticker = viewModelScope.launch {
                while (true) {
                    delay(500)
                    state.value = state.value.copy(position = player.currentPosition.coerceAtLeast(0))
                }
            }
        }
        val library = store.library.value
        val bookmark = store.bookmark.value
        val active = player.currentMediaItem?.mediaId
        val index = library.tracks.indexOfFirst { it.uri == (active ?: bookmark?.uri) }
        val track = library.tracks.getOrNull(index)
        state.value = Playback(
            track = track,
            position = if (active == null) bookmark?.positionMs ?: 0L else player.currentPosition.coerceAtLeast(0),
            duration = if (active == null) 0L else player.duration.coerceAtLeast(0),
            playing = player.playWhenReady && player.playbackState != Player.STATE_ENDED && player.playerError == null,
            buffering = player.playbackState == Player.STATE_BUFFERING,
            canSeek = player.isCurrentMediaItemSeekable && player.duration > 0,
            hasNext = index >= 0 && index < library.tracks.lastIndex,
            error = player.playerError != null,
        )
    }

    fun play(track: Track) {
        val player = controller ?: return unavailable()
        val library = store.library.value
        val index = library.tracks.indexOfFirst { it.uri == track.uri }
        if (index < 0) return
        if (player.currentMediaItem?.mediaId != track.uri) {
            val position = library.resumePosition(track.uri, store.bookmark.value)
            if (index < player.mediaItemCount && player.getMediaItemAt(index).mediaId == track.uri) {
                player.seekTo(index, position)
            } else {
                player.setMediaItems(library.tracks.map { it.mediaItem() }, index, position)
            }
        } else if (player.playbackState == Player.STATE_ENDED || player.playerError != null) {
            player.seekTo(0)
        }
        player.prepare()
        player.play()
    }

    fun toggle() {
        val track = state.value.track ?: return
        if (state.value.playing) controller?.pause() else play(track)
    }

    fun pause() {
        controller?.pause()
    }

    fun seek(position: Long) {
        controller?.seekTo(position.coerceIn(0, state.value.duration))
    }

    fun skip(delta: Int) {
        val tracks = store.library.value.tracks
        val index = tracks.indexOfFirst { it.uri == state.value.track?.uri }
        if (index < 0) return
        if (delta < 0 && (index == 0 || state.value.position > 3000)) {
            val player = controller ?: return unavailable()
            if (player.currentMediaItem == null) {
                store.saveBookmark(Bookmark(tracks[index].uri, 0))
            } else {
                player.seekTo(0)
            }
            state.value = state.value.copy(position = 0)
        } else {
            tracks.getOrNull(index + delta)?.let(::play)
        }
    }

    fun stop() {
        val player = controller ?: return unavailable()
        player.pause()
        player.stop()
        player.clearMediaItems()
        store.saveBookmark(null)
        state.value = Playback()
    }

    fun remove(track: Track) {
        if (busy.value) return
        if (track == state.value.track) stop()
        controller?.let { player ->
            val index = (0 until player.mediaItemCount).firstOrNull { player.getMediaItemAt(it).mediaId == track.uri }
            if (index != null) player.removeMediaItem(index)
        }
        busy.value = true
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) { store.remove(track) }
                refresh()
            } finally {
                busy.value = false
            }
        }
    }

    fun importAudio(uris: List<Uri>) {
        if (uris.isEmpty() || busy.value) return
        busy.value = true
        viewModelScope.launch {
            try {
                val failed = withContext(Dispatchers.IO) { store.importAudio(uris) }
                if (failed > 0) notice.value = "Some files couldn’t be saved. Choose accessible audio files and try again."
                controller?.let(::appendMissingTracks)
                refresh()
            } finally {
                busy.value = false
            }
        }
    }

    private fun unavailable() {
        if (failure.value) connect()
        notice.value = "Connecting to the player. Try again in a moment."
    }

    fun clearMessage() {
        notice.value = null
    }
}
