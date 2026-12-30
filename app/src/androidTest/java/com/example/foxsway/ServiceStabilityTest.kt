package com.example.foxsway

import android.os.Build
import android.os.Debug
import android.util.Log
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
import com.example.foxsway.model.MusicService
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test

class ServiceStabilityTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test fun favoriteSurvivesActivityRecreation() {
        assumeTrue(Build.HARDWARE in setOf("ranchu", "goldfish"))
        val app = compose.activity.application as FoxSwayApplication
        val store = app.libraryStore
        val service = MusicService.YOUTUBE
        assumeTrue(service.id !in store.library.value.favorites)
        try {
            compose.onNodeWithContentDescription("YouTube options").performScrollTo().performClick()
            compose.onNodeWithText("Add to favorites").performScrollTo().performClick()
            compose.activityRule.scenario.recreate()
            compose.onNodeWithText("★  Favorite").performScrollTo().assertIsDisplayed()
            assertTrue(service.id in LibraryStore(app).library.value.favorites)
        } finally {
            if (service.id in store.library.value.favorites) store.toggleFavorite(service.id)
        }
    }

    @Test fun servicePagesUseTheExpectedEngineAndDetachOnExit() {
        assumeTrue(Build.HARDWARE in setOf("ranchu", "goldfish"))
        val app = compose.activity.application as FoxSwayApplication
        val store = app.libraryStore
        assumeTrue(store.library.value.recent.isEmpty())
        val root = compose.activity.window.decorView
        fun gecko() = root.allViews.filterIsInstance<GeckoView>().singleOrNull()
        fun recovery() = compose.onAllNodesWithText("Retry").fetchSemanticsNodes().isNotEmpty()

        try {
            // This check needs real site loads even if a previous test used local HTML.
            compose.runOnUiThread { app.gecko.closeInactive() }
            for (service in MusicService.entries) {
                compose.onNodeWithText(service.displayName).performScrollTo().performClick()
                // A cold emulator can spend over 30 seconds loading a site's scripts.
                compose.waitUntil(timeoutMillis = 90_000) {
                    recovery() || compose.runOnUiThread {
                        val tab = app.gecko.tab(service)
                        gecko()?.session === tab.session && !tab.awaitingContent && tab.loadedUrl != null
                    }
                }
                val result = if (recovery()) {
                    compose.onNodeWithText("Retry").assertIsDisplayed()
                    compose.onNodeWithText("Open in browser").assertDoesNotExist()
                    "recovery"
                } else {
                    compose.runOnUiThread {
                        val tab = app.gecko.tab(service)
                        assertTrue(service.allowsPage(checkNotNull(tab.loadedUrl)))
                        assertTrue(tab.session.isOpen)
                    }
                    compose.openServiceControls()
                    "gecko"
                }
                compose.onNodeWithText("Home").performClick()
                compose.onNodeWithContentDescription("${service.displayName} options").performScrollTo().assertIsDisplayed()
                compose.waitUntil(8_000) {
                    compose.runOnUiThread { root.allViews.none { it is GeckoView } }
                }
                Log.i("FoxSwayQA", "service=${service.id} result=$result afterClosePssKiB=${Debug.getPss()}")
            }
        } finally {
            store.clearRecent()
        }
    }
}
