package com.example.foxsway.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaMetadata
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import androidx.core.content.ContextCompat
import com.example.foxsway.FoxSwayApplication
import com.example.foxsway.MainActivity
import com.example.foxsway.R
import com.example.foxsway.engine.SiteTab
import org.mozilla.geckoview.MediaSession as GeckoMedia

/** Android transport controls for the selected Gecko tab. Gecko owns the actual stream. */
class BrowserPlaybackService : Service() {
    private val engine get() = (application as FoxSwayApplication).runningEngine
    private val tab get() = engine?.playbackTab
    private val handler = Handler(Looper.getMainLooper())
    private val releaseFailedPlay = Runnable { engine?.releaseIdlePlayback() }
    private val expire = Runnable { if (tab?.playing != true) stopSelf() }
    private lateinit var controls: MediaSession
    private val audio by lazy { getSystemService(AudioManager::class.java) }
    private var hasFocus = false
    private var interrupted = false
    private var lastNotification: Triple<String, String, Boolean>? = null
    private var lastDurationMs: Long? = null
    private val positions = PlaybackPositionUpdates(
        clock = SystemClock::elapsedRealtime,
        schedule = { task, delay -> handler.postDelayed(task, delay) },
        cancel = { handler.removeCallbacks(it) },
        publish = { sampleTime ->
            val state = lastNotification
            val current = tab
            if (current != null && state != null) {
                updateTransport(current, state.first, state.second, sampleTime)
            }
        },
    )

    private val focusRequest by lazy {
        AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
            .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).build())
            // Let Android lower media volume for short alerts without stopping the page clock.
            .setWillPauseWhenDucked(false)
            .setOnAudioFocusChangeListener({ change ->
                when (change) {
                    AudioManager.AUDIOFOCUS_GAIN -> {
                        if (interrupted) tab?.media?.notifySystemAudioFocusChange(GeckoMedia.SYSTEM_AUDIO_FOCUS_GAIN)
                        interrupted = false
                    }
                    AudioManager.AUDIOFOCUS_LOSS -> {
                        interrupted = false
                        tab?.media?.notifySystemAudioFocusChange(GeckoMedia.SYSTEM_AUDIO_FOCUS_PERMANENT_LOSS)
                        pause()
                    }
                    AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> Unit
                    AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                        if (tab?.playing == true) {
                            interrupted = true
                            tab?.media?.notifySystemAudioFocusChange(GeckoMedia.SYSTEM_AUDIO_FOCUS_TRANSIENT_LOSS)
                        }
                    }
                }
            }, handler).build()
    }

    private val noisy = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action == AudioManager.ACTION_AUDIO_BECOMING_NOISY) pause()
        }
    }

    private val transport = object : MediaSession.Callback() {
        override fun onPlay() {
            // A site can refuse to play. Bound the time its page stays active in that case.
            handler.removeCallbacks(releaseFailedPlay)
            handler.postDelayed(releaseFailedPlay, 8_000L)
            engine?.requestPlay()
        }
        override fun onPause() = pause()
        override fun onStop() = finishPlayback()
        override fun onSkipToNext() { tab?.media?.nextTrack() }
        override fun onSkipToPrevious() { tab?.media?.previousTrack() }
        override fun onSeekTo(pos: Long) { tab?.media?.seekTo(pos.coerceAtLeast(0) / 1000.0, false) }
    }

    override fun onCreate() {
        super.onCreate()
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(CHANNEL, "Browser playback", NotificationManager.IMPORTANCE_LOW)
        )
        controls = MediaSession(this, "${getString(R.string.app_name)} browser").apply {
            setCallback(transport, handler)
            setSessionActivity(PendingIntent.getActivity(
                this@BrowserPlaybackService, 0,
                Intent(this@BrowserPlaybackService, MainActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            ))
        }
        ContextCompat.registerReceiver(this, noisy, IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY),
            ContextCompat.RECEIVER_NOT_EXPORTED)
        engine?.onPlaybackChanged = ::sync
        engine?.onPositionChanged = positions::changed
    }

    override fun onBind(intent: Intent) = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            PLAY -> transport.onPlay()
            PAUSE -> pause()
            STOP -> finishPlayback()
            else -> sync()
        }
        if (tab == null) stopSelf(startId)
        return START_NOT_STICKY
    }

    private fun sync() {
        positions.reset()
        val current = tab ?: return stopSelf()
        val playing = current.playing
        val title = current.metadata?.title?.takeIf { it.isNotBlank() }?.take(200)
            ?: current.service.displayName
        val artist = current.metadata?.artist?.takeIf { it.isNotBlank() }?.take(200)
            ?: current.service.displayName
        val state = Triple(title, artist, playing)
        updateTransport(current, title, artist, SystemClock.elapsedRealtime())
        if (lastNotification == null) controls.isActive = true
        if (lastNotification != state) {
            startForeground(ID, notification(title, artist, playing))
            lastNotification = state
        }
        handler.removeCallbacks(expire)
        if (playing) {
            handler.removeCallbacks(releaseFailedPlay)
            if (!hasFocus) {
                hasFocus = audio.requestAudioFocus(focusRequest) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
                if (!hasFocus) current.media?.pause()
            }
        } else {
            if (!interrupted) releaseFocus()
            // Let users resume from the lock screen without retaining an idle service indefinitely.
            handler.postDelayed(expire, 120_000L)
        }
    }

    private fun updateTransport(current: SiteTab, title: String, artist: String, sampleTime: Long) {
        val position = current.position
        val durationMs = position?.duration?.takeIf { it.isFinite() && it > 0 }?.let { (it * 1000).toLong() }
        val previous = lastNotification
        // Duration can arrive separately from the track details. Avoid resending unchanged metadata.
        if (previous?.first != title || previous.second != artist || lastDurationMs != durationMs) {
            controls.setMetadata(MediaMetadata.Builder().apply {
                putString(MediaMetadata.METADATA_KEY_TITLE, title)
                putString(MediaMetadata.METADATA_KEY_ARTIST, artist)
                if (durationMs != null) putLong(MediaMetadata.METADATA_KEY_DURATION, durationMs)
            }.build())
            lastDurationMs = durationMs
        }
        val playing = current.playing
        controls.setPlaybackState(PlaybackState.Builder()
            .setActions(actions(current))
            .setState(
                if (playing) PlaybackState.STATE_PLAYING else PlaybackState.STATE_PAUSED,
                position?.position?.takeIf { it.isFinite() && it >= 0 }?.let { (it * 1000).toLong() }
                    ?: PlaybackState.PLAYBACK_POSITION_UNKNOWN,
                if (playing) position?.playbackRate?.toFloat() ?: 1f else 0f,
                sampleTime,
            ).build())
    }

    private fun pause() {
        interrupted = false
        tab?.media?.pause()
        releaseFocus()
    }

    private fun releaseFocus() {
        if (hasFocus) audio.abandonAudioFocusRequest(focusRequest)
        hasFocus = false
    }

    private fun actions(current: SiteTab): Long {
        var actions = PlaybackState.ACTION_PLAY or PlaybackState.ACTION_PAUSE or
            PlaybackState.ACTION_PLAY_PAUSE or PlaybackState.ACTION_STOP
        if (current.features and GeckoMedia.Feature.NEXT_TRACK != 0L) actions = actions or PlaybackState.ACTION_SKIP_TO_NEXT
        if (current.features and GeckoMedia.Feature.PREVIOUS_TRACK != 0L) actions = actions or PlaybackState.ACTION_SKIP_TO_PREVIOUS
        if (current.features and GeckoMedia.Feature.SEEK_TO != 0L) actions = actions or PlaybackState.ACTION_SEEK_TO
        return actions
    }

    private fun notification(title: String, artist: String, playing: Boolean): Notification {
        fun command(action: String) = PendingIntent.getService(
            this, 0, Intent(this, BrowserPlaybackService::class.java).setAction(action), PendingIntent.FLAG_IMMUTABLE
        )
        return Notification.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_foxsway_mono)
            .setContentTitle(title).setContentText(artist)
            .setContentIntent(controls.controller.sessionActivity)
            .setOnlyAlertOnce(true).setOngoing(playing)
            .setDeleteIntent(command(STOP))
            .setStyle(Notification.MediaStyle().setMediaSession(controls.sessionToken).setShowActionsInCompactView(0, 1))
            .addAction(Notification.Action.Builder(
                android.graphics.drawable.Icon.createWithResource(this,
                    if (playing) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play),
                if (playing) "Pause" else "Play", command(if (playing) PAUSE else PLAY),
            ).build())
            .addAction(Notification.Action.Builder(
                android.graphics.drawable.Icon.createWithResource(this, android.R.drawable.ic_menu_close_clear_cancel),
                "Stop", command(STOP),
            ).build())
            .build()
    }

    private fun finishPlayback() {
        tab?.pause()
        stopSelf()
    }

    override fun onTaskRemoved(rootIntent: Intent?) = finishPlayback()

    override fun onDestroy() {
        engine?.releaseIdlePlayback()
        engine?.onPlaybackChanged = null
        engine?.onPositionChanged = null
        positions.reset()
        handler.removeCallbacksAndMessages(null)
        releaseFocus()
        unregisterReceiver(noisy)
        controls.isActive = false
        controls.release()
        stopForeground(STOP_FOREGROUND_REMOVE)
        super.onDestroy()
    }

    private companion object {
        const val CHANNEL = "browser_playback"
        const val ID = 4321
        const val PLAY = "browser.play"
        const val PAUSE = "browser.pause"
        const val STOP = "browser.stop"
    }
}
