package com.example.foxtune

import android.os.Build
import android.util.Log
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import com.example.foxtune.model.MusicService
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
        <button style="position:fixed;inset:0" onclick="player.play(); document.documentElement.requestFullscreen()">Play</button>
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
          player.oncanplay = () => document.title = 'ready';
          if ('mediaSession' in navigator) {
            navigator.mediaSession.metadata = new MediaMetadata({title: 'FoxTune playback test'});
            player.onplaying = () => navigator.mediaSession.playbackState = 'playing';
            player.onpause = () => navigator.mediaSession.playbackState = 'paused';
          }
          player.src = URL.createObjectURL(new Blob([wav], {type:'audio/wav'}));
        </script>
    """.trimIndent()

    @Test fun backExitsFullscreenThenHomePausesThePage() {
        assumeTrue(Build.HARDWARE in setOf("ranchu", "goldfish"))
        val app = compose.activity.application as FoxTuneApplication
        assumeTrue(app.libraryStore.library.value.recent.isEmpty())
        val device = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())
        val service = MusicService.YOUTUBE
        val ready = AtomicBoolean()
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
                        session.load(GeckoSession.Loader().data(fixture, "text/html")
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
            compose.waitUntil(90_000) { ready.get() || tab.failure != null }
            assertTrue(tab.failure, ready.get())
            // Restore production delegates before interacting. Kotlin interface delegation
            // does not forward Gecko's default Java callbacks, including onFullScreen.
            compose.runOnUiThread {
                tab.session.contentDelegate = tab
                tab.session.navigationDelegate = tab
            }
            // A freshly booted emulator can still have a system dialog in front of
            // FoxTune. Only send the tap when this activity owns the focused window.
            device.waitForIdle()
            if (!compose.runOnUiThread { root.hasWindowFocus() }) {
                val windows = device.executeShellCommand("dumpsys window displays")
                if (windows.lineSequence().any {
                    "mCurrentFocus=" in it && "Application Not Responding: com.android.systemui}" in it
                }) {
                    // A slow AOSP boot can leave this specific emulator dialog open.
                    // Wait for System UI. Never dismiss an error belonging to FoxTune.
                    device.findObject(By.res("android", "aerr_wait"))?.click()
                }
            }
            compose.waitUntil(45_000) { compose.runOnUiThread { root.hasWindowFocus() } }
            assertTrue(device.click(device.displayWidth / 2, device.displayHeight / 2))
            compose.waitUntil(30_000) { tab.fullscreen }
            Log.i("FoxTuneQA", "Gecko entered fullscreen, playing=${tab.playing}")
            compose.waitUntil(30_000) { tab.playing }
            assertTrue(compose.runOnUiThread { app.gecko.canEnterPictureInPicture })
            // Exercise the Android back dispatcher even on the emulator's first
            // immersive session, when System UI may show its own tutorial.
            compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
            compose.waitUntil(15_000) { !tab.fullscreen }
            assertFalse(compose.runOnUiThread { app.gecko.canEnterPictureInPicture })
            assertTrue(tab.playing)
            compose.onNodeWithContentDescription("Open menu").performClick()
            compose.onNodeWithText("Home").performClick()
            compose.waitUntil(15_000) { !tab.playing }
            Log.i("FoxTuneQA", "Gecko playback, fullscreen, Back and pause on Home passed")
        } finally {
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
}
