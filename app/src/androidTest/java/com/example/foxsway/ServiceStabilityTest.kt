package com.example.foxsway

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.Debug
import android.util.Log
import android.webkit.CookieManager
import android.webkit.WebView
import org.mozilla.geckoview.GeckoView
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.core.view.allViews
import com.example.foxsway.data.LibraryStore
import com.example.foxsway.engine.openService
import com.example.foxsway.model.MusicService
import com.example.foxsway.model.OpenMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test

class ServiceStabilityTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    // Capture the Android intents without starting any installed app or opening an account.
    private class UnavailableHandlers(base: Context) : ContextWrapper(base) {
        val attempts = mutableListOf<Intent>()

        override fun startActivity(intent: Intent) = startActivity(intent, null)

        override fun startActivity(intent: Intent, options: Bundle?) {
            attempts.add(intent)
            throw ActivityNotFoundException()
        }
    }

    @Test fun missingAppsAndBrowsersFallBackToTheCorrectHttpsHomepages() {
        for (service in MusicService.entries) {
            val context = UnavailableHandlers(compose.activity)
            assertFalse(context.openService(service))
            val provider = context.attempts.first()
            assertEquals(service.appPackage, provider.component?.packageName ?: provider.`package`)
            val fallbacks = context.attempts.drop(1)
            assertTrue(fallbacks.isNotEmpty())
            assertTrue(fallbacks.all { it.action == Intent.ACTION_VIEW && it.dataString == service.url })
            assertTrue(fallbacks.last().hasCategory(Intent.CATEGORY_BROWSABLE))
            context.attempts.clear()
            assertFalse(context.openService(service, browserOnly = true))
            assertEquals(fallbacks.size, context.attempts.size)
            assertTrue(context.attempts.all { it.dataString == service.url })
        }
    }

    @Test fun favoriteAndDefaultSurviveActivityRecreation() {
        assumeTrue(Build.HARDWARE in setOf("ranchu", "goldfish"))
        val app = compose.activity.application as FoxSwayApplication
        val store = app.libraryStore
        val service = MusicService.SPOTIFY
        val original = store.library.value
        assumeTrue(service.id !in original.favorites && original.preferred(service) == OpenMode.APP)
        val menu = "More ways to open ${service.displayName}"
        try {
            compose.onNodeWithContentDescription(menu).performScrollTo().performClick()
            compose.onNodeWithText("Add to favorites").performScrollTo().performClick()
            compose.onNodeWithContentDescription(menu).performClick()
            compose.onNodeWithText("Set default").performScrollTo().performClick()
            compose.onNodeWithText("Browser").performClick()
            compose.activityRule.scenario.recreate()
            compose.onNodeWithText("★  Browser").performScrollTo().assertIsDisplayed()
            val saved = LibraryStore(app).library.value
            assertTrue(service.id in saved.favorites)
            assertEquals(OpenMode.BROWSER, saved.preferred(service))
        } finally {
            if (service.id in store.library.value.favorites) store.toggleFavorite(service.id)
            store.prefer(service, original.preferred(service))
        }
    }

    @Test fun servicePagesUseTheExpectedEngineAndDetachOnExit() {
        assumeTrue(Build.HARDWARE in setOf("ranchu", "goldfish"))
        val app = compose.activity.application as FoxSwayApplication
        val store = app.libraryStore
        assumeTrue(store.library.value.recent.isEmpty())
        val root = compose.activity.window.decorView
        fun page() = root.allViews.filterIsInstance<WebView>().singleOrNull()
        fun gecko() = root.allViews.filterIsInstance<GeckoView>().singleOrNull()
        fun recovery() = compose.onAllNodesWithText("Retry").fetchSemanticsNodes().isNotEmpty()

        try {
            for (service in MusicService.entries) {
                val menu = "More ways to open ${service.displayName}"
                if (service.usesGecko) {
                    compose.onNodeWithText(service.displayName).performScrollTo().performClick()
                } else {
                    compose.onNodeWithContentDescription(menu).performScrollTo().performClick()
                    compose.onNodeWithText("Browse in FoxSway").performClick()
                }
                // A cold emulator can spend over 30 seconds loading a site's scripts.
                compose.waitUntil(timeoutMillis = 90_000) {
                    recovery() || compose.runOnUiThread {
                        if (service.usesGecko) {
                            val tab = app.gecko.tab(service)
                            gecko()?.session === tab.session && !tab.loading && tab.loadedUrl != null
                        } else page()?.let { it.progress == 100 && !it.url.isNullOrBlank() } == true
                    }
                }
                val result = if (recovery()) {
                    compose.onNodeWithText("Retry").assertIsDisplayed()
                    compose.onNodeWithText("Open in browser").assertIsDisplayed()
                    "recovery"
                } else if (service.usesGecko) {
                    compose.runOnUiThread {
                        val tab = app.gecko.tab(service)
                        assertTrue(service.allowsPage(checkNotNull(tab.loadedUrl)))
                        assertTrue(tab.session.isOpen)
                        assertTrue(page() == null)
                    }
                    compose.onNodeWithContentDescription("Open menu").performClick()
                    "gecko"
                } else {
                    compose.runOnUiThread {
                        val view = checkNotNull(page())
                        assertTrue(service.allowsPage(checkNotNull(view.url)))
                        assertFalse(view.settings.allowFileAccess)
                        assertFalse(view.settings.allowContentAccess)
                        assertFalse(CookieManager.getInstance().acceptThirdPartyCookies(view))
                        assertTrue(view.settings.mediaPlaybackRequiresUserGesture)
                    }
                    compose.onNodeWithContentDescription("Open menu").performClick()
                    "page"
                }
                compose.onNodeWithText("Home").performClick()
                compose.onNodeWithContentDescription(menu).performScrollTo().assertIsDisplayed()
                compose.waitUntil(8_000) {
                    compose.runOnUiThread { root.allViews.none { it is WebView || it is GeckoView } }
                }
                Log.i("FoxSwayQA", "service=${service.id} result=$result afterClosePssKiB=${Debug.getPss()}")
            }
        } finally {
            store.clearRecent()
        }
    }
}
