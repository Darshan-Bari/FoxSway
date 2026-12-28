package com.example.foxsway

import android.content.ComponentName
import android.content.pm.ShortcutManager
import android.graphics.drawable.AdaptiveIconDrawable
import android.os.Build
import androidx.compose.ui.test.assertIsDisplayed
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.foxsway.service.MediaPlaybackService
import java.util.concurrent.TimeUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import org.junit.Rule
import org.junit.Test

class HomeNavigationTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test fun launcherAndHomeShowFoxSway() {
        val activity = compose.activity
        val info = activity.applicationInfo
        assertEquals("com.example.foxsway", info.packageName)
        assertEquals("FoxSway", info.loadLabel(activity.packageManager).toString())
        val icon = info.loadIcon(activity.packageManager) as AdaptiveIconDrawable
        assertNotNull(icon.foreground)
        if (Build.VERSION.SDK_INT >= 33) assertNotNull(icon.monochrome)
        compose.onNodeWithContentDescription("FoxSway").assertIsDisplayed()
    }

    @Test fun bothLauncherShortcutsTargetTheInstalledActivity() {
        val activity = compose.activity
        val shortcuts = activity.getSystemService(ShortcutManager::class.java)
            .manifestShortcuts.associateBy { it.id }
        val routes = mapOf("youtube" to "YOUTUBE", "youtube_music" to "MUSIC")
        for ((id, action) in routes) {
            val intent = requireNotNull(shortcuts.getValue(id).intent)
            assertEquals(activity.componentName, intent.component)
            assertEquals("${activity.packageName}.$action", intent.action)
        }
    }

    @Test fun controllerConnectsToThePlaybackService() {
        val context = compose.activity.applicationContext
        val token = SessionToken(context, ComponentName(context, MediaPlaybackService::class.java))
        val pending = compose.runOnUiThread { MediaController.Builder(context, token).buildAsync() }
        try {
            val controller = pending.get(15, TimeUnit.SECONDS)
            compose.runOnUiThread {
                assertTrue(controller.isConnected)
                assertTrue(controller.isCommandAvailable(Player.COMMAND_PLAY_PAUSE))
                assertTrue(controller.isCommandAvailable(Player.COMMAND_CHANGE_MEDIA_ITEMS))
            }
        } finally {
            compose.runOnUiThread { MediaController.releaseFuture(pending) }
        }
    }

    @Test fun serviceMenuOffersBrowserAndEmbeddedChoices() {
        compose.onNodeWithContentDescription("More ways to open Spotify")
            .performScrollTo().performClick()
        compose.onNodeWithText("Open in browser").assertIsDisplayed()
        compose.onNodeWithText("Browse in FoxSway").assertIsDisplayed()
    }

    @Test fun libraryHasPickerAndSeparateFavoritesAndRecentViews() {
        compose.onNodeWithText("Library").performClick()
        compose.onNodeWithText("Add audio").assertIsDisplayed()
        compose.onNodeWithText("Favorites").performClick()
        compose.onNodeWithText("Recent").performScrollTo().performClick()
        compose.onNodeWithText("Tracks").performScrollTo().performClick()
        compose.onNodeWithText("Home").performClick()
        compose.onNodeWithText("Spotify").performScrollTo().assertIsDisplayed()
    }

    @Test fun serviceDefaultsOfferAllThreeDestinations() {
        compose.onNodeWithContentDescription("More ways to open Spotify")
            .performScrollTo().performClick()
        compose.onNodeWithText("Set default").performScrollTo().performClick()
        compose.onNodeWithText("Open Spotify with").assertIsDisplayed()
        compose.onNodeWithText("Browser").assertIsDisplayed()
        compose.onNodeWithText("Cancel").performClick()
    }

    @Test fun filterControlsAreReachableAndBackReturnsHome() {
        compose.onNodeWithText("Settings").performClick()
        compose.onNodeWithText("uBlock Origin").assertIsDisplayed()
        compose.onNodeWithText("Clear browser cache").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Update filters").performScrollTo().assertIsDisplayed()
        compose.onNodeWithContentDescription("Back").performClick()
        compose.onNodeWithText("YouTube Music").performScrollTo().assertIsDisplayed()
    }
}
