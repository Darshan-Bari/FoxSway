package com.example.foxsway

import android.app.Notification
import android.app.NotificationManager
import android.content.Intent
import android.media.session.MediaController
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.Build
import android.os.SystemClock
import java.util.concurrent.atomic.AtomicLong
import android.util.Log
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.lifecycle.Lifecycle
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import com.example.foxsway.model.MusicService
import java.util.concurrent.atomic.AtomicBoolean
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.mozilla.geckoview.AllowOrDeny
import org.mozilla.geckoview.GeckoResult
import org.mozilla.geckoview.GeckoSession

class GeckoPlaybackTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    // Use the real Gecko compositor, fullscreen API and media callbacks, without external media.
    // Gecko can ignore silent streams. Use a quiet 100 Hz PCM test signal on the emulator.
    private val fixture = """
        <!doctype html>
        <meta name="viewport" content="width=device-width,initial-scale=1">
        <audio id="player" loop></audio>
        <button style="position:fixed;inset:0" onclick="document.title='tapped'; player.play(); document.documentElement.requestFullscreen()">Play</button>
        <script>
          const samples = 60 * 8000;
          const wav = new Uint8Array(44 + samples);
          for (let i = 0; i < samples; i++) {
            wav[44 + i] = 128 + Math.round(3 * Math.sin(i * 2 * Math.PI / 80));
          }
          const view = new DataView(wav.buffer);
          const ascii = (offset, s) => wav.set(new TextEncoder().encode(s), offset);
          const int = (offset, n) => view.setUint32(offset, n, true);
          ascii(0, 'RIFF'); int(4, 36 + samples); ascii(8, 'WAVEfmt ');
          int(16, 16); int(20, 65537); int(24, 8000); int(28, 8000);
          int(32, 1 + (8 << 16)); ascii(36, 'data'); int(40, samples);
          player.oncanplay = () => { if (player.paused) document.title = 'ready'; };
          player.ontimeupdate = () => document.title = 'position-' + Math.floor(player.currentTime * 1000);
          if ('mediaSession' in navigator) {
            navigator.mediaSession.metadata = new MediaMetadata({title: 'FoxSway playback test'});
            player.onplaying = () => navigator.mediaSession.playbackState = 'playing';
            player.onpause = () => navigator.mediaSession.playbackState = 'paused';
          }
          player.src = URL.createObjectURL(new Blob([wav], {type:'audio/wav'}));
        </script>
    """.trimIndent()

    @Test fun backExitsFullscreenThenHomePausesThePage() = exercise(MusicService.YOUTUBE)

    @Test fun musicAdvancesWhileMinimizedAndRespondsToLockScreenControls() =
        exercise(MusicService.YOUTUBE_MUSIC)

    private fun exercise(service: MusicService) {
        assumeTrue(Build.HARDWARE in setOf("ranchu", "goldfish"))
        val app = compose.activity.application as FoxSwayApplication
        assumeTrue(app.libraryStore.library.value.recent.isEmpty())
        val device = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())
        val position = AtomicLong()
        val ready = AtomicBoolean()
        val tapped = AtomicBoolean()
        val root = compose.activity.window.decorView
        val tab = compose.runOnUiThread {
            root.keepScreenOn = true
            app.gecko.closeInactive()
            app.gecko.tab(service).also { tab ->
                // Substitute only the initial direct load, in the instrumentation process.
                tab.session.navigationDelegate = object : GeckoSession.NavigationDelegate {
                    override fun onLoadRequest(
                        session: GeckoSession, request: GeckoSession.NavigationDelegate.LoadRequest,
                    ): GeckoResult<AllowOrDeny> {
                        if (!request.isDirectNavigation || request.uri != service.url) {
                            return tab.onLoadRequest(session, request)
                        }
                        val page = if (service == MusicService.YOUTUBE_MUSIC) {
                            fixture.replace("document.documentElement.requestFullscreen()", "")
                        } else fixture
                        session.load(GeckoSession.Loader().data(page, "text/html")
                            .flags(GeckoSession.LOAD_FLAGS_BYPASS_LOAD_URI_DELEGATE))
                        return GeckoResult.deny()
                    }
                }
                tab.session.contentDelegate = object : GeckoSession.ContentDelegate {
                    override fun onTitleChange(session: GeckoSession, title: String?) {
                        if (title == "ready") ready.set(true)
                    }
                }
            }
        }
        try {
            compose.onNodeWithText(service.displayName).performScrollTo().performClick()
            compose.waitUntil(90_000) { (ready.get() && !tab.awaitingContent) || tab.failure != null }
            assertTrue(tab.failure, ready.get())
            // Gecko can be ready before the Compose test clock removes the touch-blocking overlay.
            compose.waitForIdle()
            compose.onNodeWithTag("service_launch").assertDoesNotExist()
            // Restore production delegates before interacting. Kotlin interface delegation
            // does not forward Gecko's default Java callbacks, including onFullScreen.
            compose.runOnUiThread {
                tab.session.contentDelegate = object : GeckoSession.ContentDelegate {
                    override fun onFullScreen(session: GeckoSession, fullScreen: Boolean) {
                        tab.onFullScreen(session, fullScreen)
                    }
                    override fun onTitleChange(session: GeckoSession, title: String?) {
                        if (title == "tapped") tapped.set(true)
                        title?.removePrefix("position-")?.toLongOrNull()?.let(position::set)
                    }
                }
                tab.session.navigationDelegate = tab
            }
            // A freshly booted emulator can still have a system dialog in front of
            // FoxSway. Only send the tap when this activity owns the focused window.
            device.waitForIdle()
            if (!compose.runOnUiThread { root.hasWindowFocus() }) {
                val windows = device.executeShellCommand("dumpsys window displays")
                if (windows.lineSequence().any {
                    "mCurrentFocus=" in it && "Application Not Responding: com.android.systemui}" in it
                }) {
                    // A slow AOSP boot can leave this specific emulator dialog open.
                    // Wait for System UI. Never dismiss an error belonging to FoxSway.
                    device.findObject(By.res("android", "aerr_wait"))?.click()
                }
            }
            compose.waitUntil(45_000) { compose.runOnUiThread { root.hasWindowFocus() } }
            // A cold compositor may accept Android input before the document has a hit target.
            // Retry only undelivered taps. Never restart a player to pass the background checks.
            for (attempt in 1..3) {
                assertTrue(compose.runOnUiThread { root.hasWindowFocus() })
                assertTrue(device.click(device.displayWidth / 2, device.displayHeight / 2))
                val deadline = SystemClock.elapsedRealtime() + 4_000
                while (!tapped.get() && position.get() == 0L && SystemClock.elapsedRealtime() < deadline) {
                    SystemClock.sleep(100)
                }
                if (tapped.get() || position.get() > 0) break
            }
            assertTrue("Play tap never reached the page", tapped.get() || position.get() > 0)
            compose.waitUntil(45_000) { tab.playing }
            if (service == MusicService.YOUTUBE) {
                compose.waitUntil(30_000) { tab.fullscreen }
                assertTrue(compose.runOnUiThread { app.gecko.canEnterPictureInPicture })
                compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
                compose.waitUntil(15_000) { !tab.fullscreen }
            } else {
                compose.waitUntil(30_000) { position.get() > 0 }
                verifyBackground(app, device, position)
            }
            assertFalse(compose.runOnUiThread { app.gecko.canEnterPictureInPicture })
            assertTrue(tab.playing)
            compose.openServiceControls()
            compose.onNodeWithText("Home").performClick()
            compose.waitUntil(15_000) { !tab.playing }
            compose.waitUntil(15_000) { browserController(app) == null }
            Log.i("FoxSwayQA", "Gecko ${service.id} playback and pause on in-app Home passed")
        } finally {
            if (!device.isScreenOn) device.wakeUp()
            compose.runOnUiThread {
                root.keepScreenOn = false
                tab.session.navigationDelegate = tab
                tab.session.contentDelegate = tab
                app.gecko.deactivate(tab)
                app.gecko.closeInactive()
                app.libraryStore.clearRecent()
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun browserController(app: FoxSwayApplication): MediaController? =
        app.getSystemService(NotificationManager::class.java).activeNotifications
            .firstOrNull { it.notification.channelId == "browser_playback" }
            ?.notification?.extras?.getParcelable<MediaSession.Token>(Notification.EXTRA_MEDIA_SESSION)
            ?.let { MediaController(app, it) }

    private fun verifyBackground(app: FoxSwayApplication, device: UiDevice, position: AtomicLong) {
        fun await(description: String, condition: () -> Boolean) {
            val until = SystemClock.elapsedRealtime() + 30_000
            while (!condition()) {
                check(SystemClock.elapsedRealtime() < until) { "Timeout waiting for $description at ${position.get()}ms" }
                SystemClock.sleep(250)
            }
        }
        await("browser notification") { browserController(app) != null }
        val remote = checkNotNull(browserController(app))
        // Check Android Home separately, before turning the display off. A single
        // combined wait could otherwise hide a pause during the transition.
        // The Home key acknowledgement and accessibility package can be stale on an
        // emulator. Require this very activity to stop before measuring background audio.
        val activity = compose.activity
        fun foreground() = compose.runOnUiThread {
            activity.lifecycle.currentState == Lifecycle.State.RESUMED && activity.hasWindowFocus()
        }
        device.pressHome()
        await("minimized activity") {
            compose.runOnUiThread {
                activity.lifecycle.currentState == Lifecycle.State.CREATED && !activity.hasWindowFocus()
            }
        }
        val minimized = position.get()
        await("minimized page playback") { position.get() >= minimized + 5_000 }
        assertTrue(device.isScreenOn)
        val afterHome = position.get()
        Log.i("FoxSwayQA", "Gecko minimized positionMs=$minimized..$afterHome")
        device.sleep()
        assertFalse(device.isScreenOn)
        val before = position.get()
        // Read real HTMLMediaElement.currentTime, independent of Android's extrapolated clock.
        await("screen-off page playback") { position.get() >= before + 10_000 }
        assertFalse(device.isScreenOn)
        val after = position.get()
        remote.transportControls.pause()
        await("pause callback") { remote.playbackState?.state == PlaybackState.STATE_PAUSED }
        val paused = position.get()
        SystemClock.sleep(1_500)
        assertTrue("Page kept playing after pause", position.get() <= paused + 1_000)
        remote.transportControls.play()
        await("resume on the same page") {
            remote.playbackState?.state == PlaybackState.STATE_PLAYING && position.get() >= paused + 2_000
        }
        Log.i("FoxSwayQA", "Gecko screen-off positionMs=$before..$after resumedMs=${position.get()}")
        device.wakeUp()
        device.executeShellCommand("wm dismiss-keyguard")
        app.startActivity(Intent(app, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP))
        await("return from lock screen") { foreground() }
        val foreground = position.get()
        await("resumed foreground playback") { position.get() >= foreground + 1_000 }

        // Lock directly from the playing tab as well, without pressing Home first.
        device.sleep()
        val direct = position.get()
        await("direct screen lock") { position.get() >= direct + 5_000 }
        assertFalse(device.isScreenOn)
        Log.i("FoxSwayQA", "Gecko direct lock positionMs=$direct..${position.get()}")
        device.wakeUp()
        device.executeShellCommand("wm dismiss-keyguard")
        await("unlock into the same tab") { foreground() }
        compose.waitForIdle()
    }
}
