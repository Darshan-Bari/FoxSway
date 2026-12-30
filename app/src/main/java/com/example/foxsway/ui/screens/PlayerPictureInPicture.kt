package com.example.foxsway.ui.screens

import android.app.PictureInPictureParams
import android.content.pm.PackageManager
import android.graphics.Rect
import android.os.Build
import android.util.Log
import android.util.Rational
import android.widget.Toast
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.app.PictureInPictureModeChangedInfo
import androidx.core.util.Consumer
import com.example.foxsway.MainActivity
import com.example.foxsway.engine.SiteTab
import org.mozilla.geckoview.GeckoRuntime
import org.mozilla.geckoview.GeckoSession
import org.mozilla.geckoview.GeckoSessionSettings
import org.mozilla.geckoview.GeckoView
import org.mozilla.geckoview.PictureInPictureController

private fun MainActivity.videoPipParams(autoEnter: Boolean) = PictureInPictureParams.Builder().apply {
    val bounds = Rect()
    if (window.decorView.getGlobalVisibleRect(bounds)) setSourceRectHint(bounds)
    setAspectRatio(Rational(16, 9))
    if (Build.VERSION.SDK_INT >= 31) setAutoEnterEnabled(autoEnter)
}.build()

/** Owns Android PiP only for the lifetime of the visible video destination. */
@androidx.annotation.OptIn(org.mozilla.geckoview.ExperimentalGeckoViewApi::class)
internal class PlayerPictureInPicture(
    private val activity: MainActivity,
    private val tab: SiteTab,
    private val runtime: GeckoRuntime,
) : PictureInPictureController.SessionPictureInPicture.Delegate {
    private val source get() = tab.session
    private val supported = activity.packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)
    private val modeChanged = Consumer<PictureInPictureModeChangedInfo> { info ->
        changeMode(info.isInPictureInPictureMode)
    }
    var inPip by mutableStateOf(false)
        private set
    private var autoEnabled = false
    private val leaveHint = Runnable {
        if (autoEnabled && tab.canEnterPictureInPicture) {
            runCatching { activity.enterPictureInPictureMode(activity.videoPipParams(false)) }
        }
    }
    private var requested = false
    private var player by mutableStateOf<GeckoSession?>(null)

    fun attach() {
        if (!supported) return
        if (Build.VERSION.SDK_INT < 31) activity.addOnUserLeaveHintListener(leaveHint)
        source.pictureInPictureDelegate = this
        activity.addOnPictureInPictureModeChangedListener(modeChanged)
        if (activity.isInPictureInPictureMode) changeMode(true)
    }

    fun detach() {
        if (!supported) return
        if (Build.VERSION.SDK_INT < 31) activity.removeOnUserLeaveHintListener(leaveHint)
        activity.removeOnPictureInPictureModeChangedListener(modeChanged)
        if (source.pictureInPictureDelegate === this) source.pictureInPictureDelegate = null
        changeMode(false)
        autoEnter(false)
    }

    fun autoEnter(enabled: Boolean) {
        autoEnabled = enabled
        if (!supported || Build.VERSION.SDK_INT < 31) return
        try {
            activity.setPictureInPictureParams(activity.videoPipParams(enabled))
        } catch (e: IllegalStateException) {
            Log.w("FoxSway", "Android declined automatic picture-in-picture", e)
        }
    }

    fun enter() {
        if (!tab.canEnterPictureInPicture || inPip) return
        val entered = supported && runCatching {
            activity.enterPictureInPictureMode(activity.videoPipParams(true))
        }.getOrDefault(false)
        if (!entered) {
            Toast.makeText(activity, "Check picture-in-picture access for FoxSway in Android settings.", Toast.LENGTH_LONG).show()
        }
    }

    private fun changeMode(enabled: Boolean) {
        if (inPip == enabled) return
        inPip = enabled
        if (!enabled) {
            if (requested && source.isOpen) {
                source.sessionPictureInPicture.exit().accept({}, { Log.w("FoxSway", "Could not exit video PiP", it) })
            }
            requested = false
            closePlayer()
        } else if (tab.canEnterPictureInPicture && !tab.fullscreen) {
            // A fullscreen tab already occupies the whole window. For an inline player,
            // ask Gecko to show just the video instead of shrinking the entire website.
            requested = true
            source.sessionPictureInPicture.request().accept({}, {
                Log.w("FoxSway", "Gecko could not present the inline video", it)
            })
        }
    }

    override fun onEnterPictureInPicture(session: GeckoSession, placementToken: String) {
        if (!inPip || !requested || session !== source || player != null) return
        val projection = GeckoSession(GeckoSessionSettings.Builder().pictureInPictureToken(placementToken).build())
        try {
            // Give the cloned video its own paint events without changing the source's
            // loading state. No site or user URL is ever loaded in this session.
            projection.progressDelegate = object : GeckoSession.ProgressDelegate {}
            projection.permissionDelegate = tab
            projection.open(runtime)
            projection.setActive(true)
            // Gecko's initial empty document alone never paints the cloned video.
            projection.loadUri("about:blank")
            player = projection
        } catch (e: RuntimeException) {
            if (projection.isOpen) projection.close()
            Log.w("FoxSway", "Could not open the video surface", e)
        }
    }

    override fun onExitPictureInPicture(session: GeckoSession) {
        if (session === source) closePlayer()
    }

    private fun closePlayer() {
        val old = player ?: return
        player = null
        // An attached projection is closed by onRelease after the display detaches.
        if (old.isOpen && old.textInput.view == null) old.close()
    }

    // Keep the source viewport stable while projecting inline video. Shrinking
    // the watch page to the size of the PiP window can pause its player.
    private var viewport: Constraints? = null
    val viewportModifier = Modifier.layout { measurable, bounds ->
        if (!inPip) viewport = bounds
        val sourceBounds = if (inPip && !tab.fullscreen) viewport ?: bounds else bounds
        val source = measurable.measure(sourceBounds)
        layout(bounds.maxWidth, bounds.maxHeight) { source.place(0, 0) }
    }

    @Composable
    fun Video() {
        val projection = player ?: return
        key(projection) {
            AndroidView(
                factory = { context ->
                    GeckoView(context).apply {
                        // Composite over the original surface without detaching the source.
                        setViewBackend(GeckoView.BACKEND_TEXTURE_VIEW)
                        setSession(projection)
                    }
                },
                modifier = Modifier.fillMaxSize(),
                onRelease = {
                    it.releaseSession()
                    if (projection.isOpen) projection.close()
                },
            )
        }
    }
}
