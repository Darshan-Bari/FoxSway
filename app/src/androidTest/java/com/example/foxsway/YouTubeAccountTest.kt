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
import com.example.foxsway.model.OpenMode
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test

class YouTubeAccountTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test fun switchBothPlayersBackToFoxSwayWithoutChangingSpotify() {
        assumeTrue(Build.HARDWARE in setOf("ranchu", "goldfish"))
        val store = (compose.activity.application as FoxSwayApplication).libraryStore
        val before = store.library.value
        try {
            store.useAccountBrowser(YOUTUBE, "invalid.browser")
            store.prefer(YOUTUBE_MUSIC, OpenMode.APP)
            store.useBuiltInYouTube()
            val result = store.library.value
            assertNull(result.accounts[YOUTUBE])
            assertNull(result.accounts[YOUTUBE_MUSIC])
            assertEquals(OpenMode.EMBEDDED, result.preferred(YOUTUBE_MUSIC))
            assertEquals(OpenMode.EMBEDDED, result.preferred(YOUTUBE))
            assertEquals(before.accounts[SPOTIFY], result.accounts[SPOTIFY])
            assertEquals(before.preferred(SPOTIFY), result.preferred(SPOTIFY))
        } finally {
            store.useAccountBrowser(YOUTUBE, before.accounts[YOUTUBE])
            store.prefer(YOUTUBE, before.preferred(YOUTUBE))
            store.prefer(YOUTUBE_MUSIC, before.preferred(YOUTUBE_MUSIC))
        }
    }

    /** Only on a fresh English-language emulator. Never enter, capture or store credentials. */
    @Test fun bothWebsitesReachGoogleInFoxSwayAndCancelCleanly() {
        assumeTrue(Build.HARDWARE in setOf("ranchu", "goldfish"))
        assumeTrue(InstrumentationRegistry.getArguments().getString("liveAccounts") == "true")
        val device = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())
        val app = compose.activity.application as FoxSwayApplication
        val before = app.libraryStore.library.value
        assumeTrue(before.recent.isEmpty() && before.accounts[YOUTUBE] == null)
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
                compose.onNodeWithText("In FoxSway").performClick()
                compose.onNodeWithText("Sign in to ${service.displayName}").performClick()
                compose.waitUntil(90_000) {
                    compose.onAllNodesWithText("accounts.google.com").fetchSemanticsNodes().isNotEmpty() ||
                        compose.onAllNodesWithText("Choose a browser").fetchSemanticsNodes().isNotEmpty()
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
                if (service == YOUTUBE) {
                    compose.onNodeWithText("Browser options").performClick()
                    compose.onNodeWithText("Secure account tab").performScrollTo().assertIsDisplayed()
                    compose.onNodeWithText("Close").performClick()
                } else {
                    compose.onNodeWithContentDescription("Close sign-in").performClick()
                }
                compose.onNodeWithText("Accounts").assertIsDisplayed()
                assertEquals(before.accounts, app.libraryStore.library.value.accounts)
                assertEquals(before.recent, app.libraryStore.library.value.recent)
            }
        } finally {
            compose.runOnUiThread { settings.setForceEnableAccessibility(previous) }
        }
        assertTrue("Could not verify both empty identifier prompts", prompts.all { it })
    }
}
