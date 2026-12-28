package com.example.foxsway.service

import android.app.PendingIntent
import android.content.Intent
import android.os.Handler
import android.os.Looper
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.example.foxsway.FoxSwayApplication
import com.example.foxsway.MainActivity
import com.example.foxsway.R
import com.example.foxsway.model.Bookmark
import com.example.foxsway.model.Track
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture

internal fun Track.mediaItem(): MediaItem = MediaItem.Builder()
    .setMediaId(uri)
    .setUri(uri)
    .setMediaMetadata(MediaMetadata.Builder().setTitle(title).build())
    .build()

/** The service is the only owner of audio playback. Activities connect through MediaController. */
@OptIn(UnstableApi::class)
class MediaPlaybackService : MediaSessionService() {
    private val store get() = (application as FoxSwayApplication).libraryStore
    private lateinit var session: MediaSession
    private val handler = Handler(Looper.getMainLooper())
    private var recordedUri: String? = null

    private val checkpoint = object : Runnable {
        override fun run() {
            rememberPosition(session.player)
            if (session.player.isPlaying) handler.postDelayed(this, 10_000L)
        }
    }

    private fun rememberPosition(player: Player) {
        val item = player.currentMediaItem ?: return
        val position = if (player.playbackState == Player.STATE_ENDED) 0L else player.currentPosition.coerceAtLeast(0)
        store.saveBookmark(Bookmark(item.mediaId, position))
    }

    private val events = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            val uri = player.currentMediaItem?.mediaId
            // Clearing the session queue is an explicit Stop. Late pause events may
            // otherwise put back the bookmark that the controller just cleared.
            if (player.mediaItemCount == 0 && events.contains(Player.EVENT_TIMELINE_CHANGED)) {
                store.saveBookmark(null)
            }
            if (recordedUri != uri) recordedUri = null
            if (uri != null && player.isPlaying && recordedUri == null) {
                recordedUri = uri
                store.opened(uri)
            }
            if (events.containsAny(
                    Player.EVENT_IS_PLAYING_CHANGED, Player.EVENT_MEDIA_ITEM_TRANSITION,
                    Player.EVENT_POSITION_DISCONTINUITY, Player.EVENT_PLAYBACK_STATE_CHANGED,
                )
            ) {
                handler.removeCallbacks(checkpoint)
                checkpoint.run()
            }
        }
    }

    // Resolve IDs against the picker library. Never play a URI supplied by a remote controller.
    private val callback = object : MediaSession.Callback {
        override fun onAddMediaItems(
            mediaSession: MediaSession,
            controller: MediaSession.ControllerInfo,
            mediaItems: List<MediaItem>,
        ): ListenableFuture<List<MediaItem>> {
            val tracks = store.library.value.tracks.associateBy { it.uri }
            return Futures.immediateFuture(mediaItems.mapNotNull { tracks[it.mediaId]?.mediaItem() })
        }
    }

    override fun onCreate() {
        super.onCreate()
        setMediaNotificationProvider(DefaultMediaNotificationProvider(this).apply {
            setSmallIcon(R.drawable.ic_foxsway_mono)
        })
        val player = ExoPlayer.Builder(this)
            .setAudioAttributes(AudioAttributes.DEFAULT, true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_LOCAL)
            .build()
        val openApp = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        session = MediaSession.Builder(this, player)
            .setCallback(callback)
            .setSessionActivity(openApp)
            .build()
        player.addListener(events)
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession = session

    override fun onDestroy() {
        handler.removeCallbacks(checkpoint)
        val player = session.player
        rememberPosition(player)
        player.removeListener(events)
        session.release()
        player.release()
        super.onDestroy()
    }
}
