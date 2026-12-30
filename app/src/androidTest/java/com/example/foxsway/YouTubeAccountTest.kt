package com.example.foxsway

import android.os.Build
import android.util.Log
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import android.os.SystemClock
import com.example.foxsway.model.MusicService.*
import androidx.core.view.allViews
import java.util.concurrent.atomic.AtomicBoolean
import org.mozilla.geckoview.AllowOrDeny
import org.mozilla.geckoview.GeckoResult
import org.mozilla.geckoview.GeckoSession
import org.mozilla.geckoview.GeckoView
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test

class YouTubeAccountTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test fun signInNavigationKeepsTheMusicPageAndDoesNotForwardItsRedirect() {
        assumeTrue(Build.HARDWARE in setOf("ranchu", "goldfish"))
        val app = compose.activity.application as FoxSwayApplication
        val initial = app.libraryStore.library.value
        assumeTrue(initial.recent.isEmpty())
        val ready = AtomicBoolean()
        val tab = compose.runOnUiThread {
            app.gecko.closeInactive()
            app.gecko.tab(YOUTUBE_MUSIC).also { tab ->
                tab.session.navigationDelegate = object : GeckoSession.NavigationDelegate {
                    override fun onLoadRequest(
                        session: GeckoSession, request: GeckoSession.NavigationDelegate.LoadRequest,
                    ): GeckoResult<AllowOrDeny> {
                        if (request.uri != YOUTUBE_MUSIC.url) return tab.onLoadRequest(session, request)
                        session.load(GeckoSession.Loader().data("<title>music-ready</title>", "text/html")
                            .flags(GeckoSession.LOAD_FLAGS_BYPASS_LOAD_URI_DELEGATE))
                        return GeckoResult.deny()
                    }
                }
                tab.session.contentDelegate = object : GeckoSession.ContentDelegate {
                    override fun onTitleChange(session: GeckoSession, title: String?) {
                        if (title == "music-ready") ready.set(true)
                    }
                }
            }
        }
        try {
            compose.onNodeWithText("YouTube Music").performScrollTo().performClick()
            compose.waitUntil(90_000) { ready.get() }
            compose.runOnUiThread {
                tab.session.navigationDelegate = tab
                tab.session.contentDelegate = tab
                tab.session.loadUri("https://music.youtube.com/signin?next=https%3A%2F%2Fexample.invalid")
            }
            compose.waitUntil(20_000) {
                compose.onAllNodesWithText("Sign in to YouTube Music").fetchSemanticsNodes().isNotEmpty()
            }
            compose.onNodeWithText("Close").performClick()
            compose.onNodeWithTag("service_surface").assertIsDisplayed()
            assertNull(tab.failure)
            assertTrue(app.libraryStore.library.value.recent.contains(YOUTUBE_MUSIC.id))
            compose.openServiceControls()
            compose.onNodeWithText("Home").performClick()
            // closeInactive intentionally keeps an attached GeckoView alive. Wait until
            // the player has released this generated document before cleaning it up.
            compose.waitForIdle()
            compose.waitUntil(10_000) { compose.runOnUiThread { tab.session.textInput.view == null } }
        } finally {
            compose.runOnUiThread {
                tab.session.navigationDelegate = tab
                tab.session.contentDelegate = tab
                app.gecko.deactivate(tab)
                app.gecko.closeInactive()
                app.libraryStore.clearRecent()
            }
        }
    }

    /** Only on a fresh English-language emulator. Never enter, capture or store credentials. */
    @androidx.test.filters.SdkSuppress(minSdkVersion = 29)
    @Test fun bothWebsitesReachGoogleInFoxSwayAndCancelCleanly() {
        assumeTrue(Build.HARDWARE in setOf("ranchu", "goldfish"))
        assumeTrue(InstrumentationRegistry.getArguments().getString("liveAccounts") == "true")
        val device = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())
        val app = compose.activity.application as FoxSwayApplication
        val before = app.libraryStore.library.value
        assumeTrue(before.recent.isEmpty())
        // Gecko only enables its web accessibility tree automatically for some Android services.
        // Enable it in this opt-in test only. Look for public labels, never inspect field values.
        val settings = compose.runOnUiThread { app.gecko.runtime.settings }
        val previous = compose.runOnUiThread { settings.getForceEnableAccessibility() }
        val prompts = mutableListOf<Boolean>()
        try {
            compose.runOnUiThread { settings.setForceEnableAccessibility(true) }
            for (service in listOf(YOUTUBE, YOUTUBE_MUSIC)) {
                compose.onNodeWithText("Accounts").performClick()
                if (service == YOUTUBE_MUSIC) compose.onNodeWithText("Music").performClick()
                compose.onNodeWithText("Sign in to ${service.displayName}").performClick()
                compose.waitUntil(90_000) {
                    compose.onAllNodesWithText("accounts.google.com").fetchSemanticsNodes().isNotEmpty() ||
                        compose.onAllNodesWithText("Back to FoxSway").fetchSemanticsNodes().isNotEmpty()
                }
                compose.onNodeWithText("accounts.google.com").assertIsDisplayed()
                fun hasLabel(label: String) = device.hasObject(By.textContains(label)) ||
                    device.hasObject(By.descContains(label))
                val deadline = SystemClock.elapsedRealtime() + 60_000
                var prompt: Boolean
                do {
                    val emailLabel = hasLabel("Email or phone")
                    val loginForm = device.hasObject(By.clazz("android.widget.EditText")) &&
                        hasLabel("Forgot email") && hasLabel("Next")
                    prompt = emailLabel || loginForm
                    if (prompt || hasLabel("browser or app may not be secure")) break
                    SystemClock.sleep(750)
                } while (SystemClock.elapsedRealtime() < deadline)
                Log.i("FoxSwayQA", "service=${service.id} googleOrigin=true emailPrompt=$prompt ubo=${app.gecko.blocker.enabled}")
                prompts += prompt
                compose.onNodeWithText("Browser options").assertDoesNotExist()
                compose.runOnUiThread {
                    val windows = android.view.inspector.WindowInspector.getGlobalWindowViews()
                    val view = windows.flatMap { it.allViews.toList() }.filterIsInstance<GeckoView>().single()
                    val session = requireNotNull(view.session)
                    assertFalse(session.settings.usePrivateMode)
                    assertEquals(app.gecko.tab(service).session.settings.contextId, session.settings.contextId)
                    assertEquals(app.packageName, view.context.packageName)
                }
                compose.onNodeWithContentDescription("Close sign-in").performClick()
                compose.onNodeWithText("Accounts").assertIsDisplayed()
                assertEquals(before.recent, app.libraryStore.library.value.recent)
            }
        } finally {
            compose.runOnUiThread { settings.setForceEnableAccessibility(previous) }
        }
        assertTrue("Could not verify both empty identifier prompts", prompts.all { it })
    }
}
