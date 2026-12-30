package com.example.foxsway

import android.os.Build
import android.util.Log
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.platform.app.InstrumentationRegistry
import com.example.foxsway.engine.UBlockManager
import com.example.foxsway.model.MusicService
import java.net.InetAddress
import java.net.ServerSocket
import java.io.IOException
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference
import kotlin.concurrent.thread
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.mozilla.geckoview.GeckoSession
import org.mozilla.geckoview.GeckoView

class GeckoBrowserTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test fun emptyDocumentDoesNotDismissTheLaunchScreen() {
        compose.runOnUiThread {
            val service = MusicService.YOUTUBE_MUSIC
            val tab = com.example.foxsway.engine.SiteTab(service) {}
            val session = tab.session
            tab.onPageStart(session, "about:blank")
            tab.onFirstContentfulPaint(session)
            tab.onPageStop(session, true)
            assertTrue(tab.awaitingContent)

            tab.onPageStart(session, service.url)
            tab.onFirstContentfulPaint(session)
            assertTrue(tab.awaitingContent)
            tab.onLocationChange(session, service.url, emptyList(), false)
            tab.onFirstContentfulPaint(session)
            assertFalse(tab.awaitingContent)
        }
    }

    @Test fun memoryPressureWaitsForTheOutgoingGeckoViewToReleaseItsDisplay() {
        assumeTrue(Build.HARDWARE in setOf("ranchu", "goldfish"))
        compose.runOnUiThread {
            val engine = (compose.activity.application as FoxSwayApplication).gecko
            val tab = engine.tab(MusicService.YOUTUBE_MUSIC)
            engine.activate(tab)
            val view = GeckoView(compose.activity)
            view.setSession(tab.session)
            try {
                engine.deactivate(tab)
                engine.closeInactive()
                assertTrue(tab.session.isOpen)
                assertSame(tab, engine.tab(tab.service))
            } finally {
                view.releaseSession()
                engine.closeInactive()
            }
            assertFalse(tab.session.isOpen)
        }
    }

    @Test fun aLostRendererCanBeReopenedWithoutKeepingMediaOrFullscreen() {
        assumeTrue(Build.HARDWARE in setOf("ranchu", "goldfish"))
        compose.runOnUiThread {
            val engine = (compose.activity.application as FoxSwayApplication).gecko
            val tab = engine.tab(MusicService.YOUTUBE_MUSIC)
            engine.activate(tab)
            try {
                for (crash in listOf(true, false)) {
                    tab.onFullScreen(tab.session, true)
                    // Gecko closes its native window before delivering either callback.
                    tab.session.close()
                    if (crash) tab.onCrash(tab.session) else tab.onKill(tab.session)
                    assertNotNull(tab.failure)
                    assertFalse(tab.fullscreen)
                    assertFalse(tab.playing)
                    assertFalse(tab.goBack())
                    engine.deactivate(tab)
                    engine.activate(tab)
                    assertTrue(tab.session.isOpen)
                }
            } finally {
                engine.deactivate(tab)
                engine.closeInactive()
            }
        }
    }

    @Test fun tabsAreDistinctReusedAndClosedOnMemoryPressure() {
        assumeTrue(Build.HARDWARE in setOf("ranchu", "goldfish"))
        compose.runOnUiThread {
            val engine = (compose.activity.application as FoxSwayApplication).gecko
            val video = engine.tab(MusicService.YOUTUBE)
            val music = engine.tab(MusicService.YOUTUBE_MUSIC)
            assertNotSame(video.session, music.session)
            engine.activate(video)
            engine.activate(music)
            assertSame(video, engine.tab(MusicService.YOUTUBE))
            assertTrue(video.session.isOpen)
            engine.closeInactive()
            assertTrue(music.session.isOpen)
            assertFalse(video.session.isOpen)
            engine.deactivate(music)
            engine.closeInactive()
            assertFalse(music.session.isOpen)
        }
    }

    /** Explicit opt-in, fresh emulator only. Exercise the signed extension against a fake local ad. */
    @Test fun signedExtensionBlocksOnlyTheAdFixture() {
        assumeTrue(Build.HARDWARE in setOf("ranchu", "goldfish"))
        assumeTrue(InstrumentationRegistry.getArguments().getString("liveUbo") == "true")
        val app = compose.activity.application as FoxSwayApplication
        compose.onNodeWithText("Settings").performClick()
        val blocker = compose.runOnUiThread { app.gecko.blocker }
        fun waitReady() {
            compose.waitUntil(90_000) { blocker.busy == null }
            assertTrue(blocker.message, blocker.checked)
        }
        waitReady()
        assumeTrue(blocker.version == null)
        try {
            val baseline = probe(app)
            assertEquals("Both local scripts should load without the add-on", "control+ad", baseline)
            compose.onNodeWithText("Get uBlock Origin").performScrollTo().performClick()
            compose.waitUntil(90_000) { blocker.request != null || blocker.busy == null }
            assertNotNull(blocker.message, blocker.request)
            compose.onNodeWithText("Allow and install").performClick()
            waitReady()
            assertTrue(blocker.message, blocker.enabled)
            Log.i("FoxSwayQA", "Installed signed ${UBlockManager.ID} ${blocker.version}")
            compose.activityRule.scenario.recreate()
            compose.runOnUiThread { blocker.refresh() }
            waitReady()
            assertTrue(blocker.enabled)
            // Give the freshly installed extension time to initialize its default lists.
            var result = ""
            for (attempt in 1..6) {
                android.os.SystemClock.sleep(4_000)
                result = probe(app)
                if (result == "control") break
            }
            assertEquals("Ordinary script should run but the ad script should be filtered", "control", result)
            compose.runOnUiThread { blocker.setEnabled(false) }
            waitReady()
            assertFalse(blocker.enabled)
            assertEquals("control+ad", probe(app))
            compose.runOnUiThread { blocker.setEnabled(true) }
            waitReady()
            assertTrue(blocker.enabled)
            Log.i("FoxSwayQA", "Local ad fixture blocked only with uBlock Origin enabled")
        } finally {
            compose.runOnUiThread {
                blocker.request?.respond(false)
                if (blocker.version != null) blocker.remove()
            }
            compose.waitUntil(30_000) { blocker.busy == null }
            assertNull("Test profile should be clean", blocker.version)
        }
    }

    private fun probe(app: FoxSwayApplication): String {
        val result = AtomicReference<String>()
        val adRequested = AtomicBoolean()
        ServerSocket(0, 8, InetAddress.getByName("127.0.0.1")).use { server ->
            thread(isDaemon = true, name = "FoxSway-local-fixture") {
                while (!server.isClosed) {
                    try {
                        server.accept().use { socket ->
                            // Gecko may preconnect without sending a request. Do not let a spare
                            // socket hold up subsequent script requests or crash instrumentation.
                            socket.soTimeout = 750
                            val input = socket.getInputStream().bufferedReader()
                            val path = input.readLine()?.split(' ')?.getOrNull(1) ?: return@use
                            while (!input.readLine().isNullOrBlank()) { /* consume headers */ }
                            val type = if (path == "/") "text/html" else "text/javascript"
                            // EasyList includes /ads/cbr.js$script for first-party requests.
                            val body = when (path) {
                                "/" -> """<!doctype html><script>let statusText = ''</script>
                                    <script src="/ordinary.js"></script><script src="/ads/cbr.js"></script>
                                    <script>document.title = 'done-' + statusText</script>"""
                                "/ordinary.js" -> "statusText += 'control';"
                                "/ads/cbr.js" -> {
                                    adRequested.set(true)
                                    "statusText += '+ad';"
                                }
                                else -> ""
                            }
                            val header = "HTTP/1.1 200 OK\r\nContent-Type: $type\r\nCache-Control: no-store\r\n" +
                                "Connection: close\r\nContent-Length: ${body.toByteArray().size}\r\n\r\n"
                            socket.getOutputStream().write((header + body).toByteArray())
                        }
                    } catch (_: IOException) {
                        // Normal when Gecko abandons a request or the test closes this socket.
                    }
                }
            }
            val session = compose.runOnUiThread {
                GeckoSession().apply {
                    contentDelegate = object : GeckoSession.ContentDelegate {
                        override fun onTitleChange(session: GeckoSession, title: String?) {
                            if (title?.startsWith("done-") == true) result.set(title.removePrefix("done-"))
                        }
                    }
                    progressDelegate = object : GeckoSession.ProgressDelegate {}
                    open(app.gecko.runtime)
                    setActive(true)
                    app.gecko.runtime.webExtensionController.setTabActive(this, true)
                    loadUri("http://127.0.0.1:${server.localPort}/")
                }
            }
            try {
                // uBO can suspend the first request while building its filter database.
                compose.waitUntil(120_000) { result.get() != null }
                Log.i("FoxSwayQA", "Local script result: ${result.get()}")
                assertEquals("Ad execution must match requests received at the server",
                    result.get() == "control+ad", adRequested.get())
                return result.get()
            } finally {
                compose.runOnUiThread {
                    app.gecko.runtime.webExtensionController.setTabActive(session, false)
                    session.close()
                }
            }
        }
    }
}
