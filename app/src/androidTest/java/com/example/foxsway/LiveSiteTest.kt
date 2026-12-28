package com.example.foxsway

import android.os.Build
import android.os.SystemClock
import android.util.Log
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.platform.app.InstrumentationRegistry
import com.example.foxsway.engine.UBlockManager
import com.example.foxsway.model.MusicService
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.mozilla.geckoview.GeckoResult
import org.mozilla.geckoview.GeckoSession
import org.mozilla.geckoview.WebExtension

/** Optional live diagnostics on a disposable emulator. No accounts or media playback required. */
class LiveSiteTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    private val counts = mutableMapOf<String, Int>()
    private var badge = ""
    private val observer = object : WebExtension.MessageDelegate {
        override fun onMessage(nativeApp: String, message: Any, sender: WebExtension.MessageSender): GeckoResult<Any>? {
            val record = message as? JSONObject ?: return null
            val key = listOf("site", "kind", "event").joinToString(".") { record.getString(it) }
            counts[key] = (counts[key] ?: 0) + 1
            return null
        }
    }
    private val actions = object : WebExtension.ActionDelegate {
        override fun onBrowserAction(extension: WebExtension, session: GeckoSession?, action: WebExtension.Action) {
            if (session != null && !action.badgeText.isNullOrBlank()) badge = action.badgeText.orEmpty()
        }
    }

    /** Run after compareSignedOutPages with keepUbo=true, in a new process. */
    @Test fun installedExtensionSurvivesRestartAndCacheClear() {
        val args = InstrumentationRegistry.getArguments()
        assumeTrue(args.getString("siteProbe") == "true" && args.getString("verifyRestart") == "true")
        assumeTrue(Build.HARDWARE in setOf("ranchu", "goldfish"))
        val app = compose.activity.application as FoxSwayApplication
        val engine = compose.runOnUiThread { app.gecko }
        val manager = engine.blocker
        compose.waitUntil(90_000) { manager.busy == null }
        val version = checkNotNull(manager.version)
        assertTrue(manager.enabled)
        compose.runOnUiThread { engine.clearCache() }.poll(90_000)
        compose.runOnUiThread { manager.refresh() }
        compose.waitUntil(60_000) { manager.busy == null }
        assertTrue(manager.enabled && manager.version == version)
        Log.i("FoxSwayQA", "uBO $version still enabled after process restart and cache clear")
        if (args.getString("removeTestInstall") == "true") {
            compose.runOnUiThread { manager.remove() }
            compose.waitUntil(90_000) { manager.busy == null }
            assertTrue(manager.version == null)
        }
    }

    @Test fun compareSignedOutPages() {
        val args = InstrumentationRegistry.getArguments()
        assumeTrue(args.getString("siteProbe") == "true")
        assumeTrue(Build.HARDWARE in setOf("ranchu", "goldfish"))
        val app = compose.activity.application as FoxSwayApplication
        val engine = compose.runOnUiThread { app.gecko }
        val manager = engine.blocker
        val controller = engine.runtime.webExtensionController
        fun ready() {
            compose.waitUntil(150_000) { manager.busy == null }
            assertTrue(manager.message, manager.checked)
        }
        ready()
        assumeTrue(manager.version == null && app.libraryStore.library.value.recent.isEmpty())
        val probe = checkNotNull(compose.runOnUiThread {
            controller.installBuiltIn("resource://android/assets/foxsway-probe/")
        }.poll(90_000))
        val invalid = mutableListOf<String>()
        try {
            compose.runOnUiThread {
                compose.activity.window.decorView.keepScreenOn = true
                probe.setMessageDelegate(observer, "foxqa")
            }
            for (enabled in listOf(false, true)) {
                if (enabled) {
                    compose.onNodeWithText("Settings").performClick()
                    compose.onNodeWithText("Get uBlock Origin").performScrollTo().performClick()
                    compose.waitUntil(120_000) { manager.request != null || manager.busy == null }
                    assertTrue(manager.message, manager.request != null)
                    compose.onNodeWithText("Allow and install").performClick()
                    ready()
                    compose.onNodeWithContentDescription("Back").performClick()
                }
                assertEquals(manager.message, enabled, manager.enabled)
                val addon = compose.runOnUiThread { controller.list() }.poll(60_000)
                    ?.singleOrNull { it.id == UBlockManager.ID }
                assertEquals(enabled, addon?.metaData?.enabled == true)
                for (site in listOf(MusicService.YOUTUBE, MusicService.YOUTUBE_MUSIC)) {
                    compose.runOnUiThread { engine.closeInactive() }
                    compose.runOnUiThread { engine.clearCache() }.poll(60_000)
                    val tab = compose.runOnUiThread {
                        counts.clear()
                        badge = ""
                        engine.tab(site).also {
                            if (addon != null) it.session.webExtensionController.setActionDelegate(addon, actions)
                        }
                    }
                    Log.i("FoxSwayQA", "Opening ${site.id} uBO=${manager.version ?: "off"}")
                    compose.onNodeWithText(site.displayName).performScrollTo().performClick()
                    compose.waitUntil(180_000) { tab.failure != null || (!tab.loading && tab.loadedUrl != null) }
                    assertTrue(tab.failure, tab.failure == null && site.allowsPage(checkNotNull(tab.loadedUrl)))
                    SystemClock.sleep(15_000)
                    // Late events from a previous tab must not count towards this site.
                    val prefix = if (site == MusicService.YOUTUBE) "video." else "music."
                    val results = compose.runOnUiThread {
                        counts.filterKeys { it.startsWith(prefix) }.mapKeys { it.key.removePrefix(prefix) }.toSortedMap()
                    }
                    Log.i("FoxSwayQA", "site=${site.id} uBO=${manager.version ?: "off"} badge=${badge.ifBlank { "none" }} counts=$results")
                    // A deliberately missing GIF can fail decoding after receiving an HTTP
                    // response. Headers prove network access independently of decoding.
                    val reachedSite = "document.complete" in results && "control.headers" in results
                    val filtered = "fixture.NS_ERROR_ABORT" in results && "fixture.headers" !in results
                    val expected = if (enabled) filtered else "fixture.headers" in results
                    if (!reachedSite || !expected) invalid.add("${site.id} enabled=$enabled")
                    compose.onNodeWithContentDescription("Open menu").performClick()
                    compose.onNodeWithText("Home").performClick()
                    compose.onNodeWithText("Settings").assertExists()
                }
            }
            assertTrue("Inconclusive site checks: $invalid", invalid.isEmpty())
        } finally {
            compose.runOnUiThread {
                engine.closeInactive()
                probe.setMessageDelegate(null, "foxqa")
                manager.request?.respond(false)
                if (manager.version != null && args.getString("keepUbo") != "true") manager.remove()
                app.libraryStore.clearRecent()
            }
            compose.runOnUiThread { controller.uninstall(probe) }.poll(60_000)
            ready()
        }
    }
}
