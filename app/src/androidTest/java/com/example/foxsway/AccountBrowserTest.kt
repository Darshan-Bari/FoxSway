package com.example.foxsway

import android.content.Intent
import android.os.Build
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.example.foxsway.data.LibraryStore
import com.example.foxsway.engine.AccountBrowser
import com.example.foxsway.engine.accountBrowsers
import com.example.foxsway.engine.accountTabIntent
import com.example.foxsway.engine.openAccountTab
import com.example.foxsway.model.BrowserDestination
import com.example.foxsway.model.MusicService
import com.example.foxsway.model.MusicService.*
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test

class AccountBrowserTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test fun installedFirefoxCanBeChosenEvenWhenItIsNotTheDefault() {
        val context = compose.activity
        val firefox = "org.mozilla.firefox"
        val probe = Intent(androidx.browser.customtabs.CustomTabsService.ACTION_CUSTOM_TABS_CONNECTION)
            .setPackage(firefox)
        @Suppress("DEPRECATION")
        val installed = context.packageManager.resolveService(probe, 0) != null
        if (installed) assertTrue(context.accountBrowsers().any { it.packageName == firefox })
    }

    @Test fun signInIsPinnedAndUnavailablePackagesNeverFallBack() {
        val browser = AccountBrowser("invalid.missing.browser", "Missing")
        for (service in MusicService.entries) {
            val destination = BrowserDestination(service)
            val intent = requireNotNull(accountTabIntent(destination, browser, signIn = true))
            assertEquals(Intent.ACTION_VIEW, intent.action)
            assertEquals(browser.packageName, intent.`package`)
            assertTrue(intent.hasCategory(Intent.CATEGORY_BROWSABLE))
            assertTrue(intent.hasExtra(CustomTabsIntent.EXTRA_SESSION))
            assertEquals(destination.accountUrl(signIn = true), intent.dataString)
            assertFalse(compose.activity.openAccountTab(destination, browser.packageName, signIn = true))
        }
    }

    @Test fun accountPickerSwitchesServicesWithoutChangingPreferences() {
        val store = (compose.activity.application as FoxSwayApplication).libraryStore
        val original = store.library.value.accounts
        compose.onNodeWithText("Accounts").performClick()
        compose.onNodeWithText("Sign in to YouTube").assertIsDisplayed()
        compose.onNodeWithText("Music").performClick()
        compose.onNodeWithText("Sign in to YouTube Music").assertIsDisplayed()
        compose.onNode(hasText("Spotify") and hasAnyAncestor(isDialog())).performClick()
        compose.onNodeWithText("Continue with Google", substring = true).performScrollTo().assertIsDisplayed()
        val signIn = compose.onNodeWithText("Sign in to Spotify")
        if (compose.activity.accountBrowsers().isEmpty()) {
            signIn.assertIsNotEnabled()
            compose.onNodeWithText("Install or enable", substring = true).performScrollTo().assertIsDisplayed()
        } else if (original[SPOTIFY] == null) {
            signIn.assertIsEnabled()
        }
        compose.onNodeWithText("Close").performClick()
        assertEquals(original, store.library.value.accounts)
    }

    @Test fun missingBrowserReopensSettingsAndRestoresBothYouTubeDefaults() {
        assumeTrue(Build.HARDWARE in setOf("ranchu", "goldfish"))
        val app = compose.activity.application as FoxSwayApplication
        val store = app.libraryStore
        val before = store.library.value
        try {
            store.useAccountBrowser(YOUTUBE_MUSIC, "invalid.missing.browser")
            store.useAccountBrowser(SPOTIFY, "another.missing.browser")
            val saved = LibraryStore(app).library.value.accounts
            assertEquals("invalid.missing.browser", saved[YOUTUBE])
            assertEquals("another.missing.browser", saved[SPOTIFY])
            compose.onNodeWithText("YouTube").performScrollTo().performClick()
            compose.onNodeWithText("Sign in to YouTube").assertIsNotEnabled()
            compose.onNodeWithText("Restore both YouTube defaults").performScrollTo().performClick()
            val restored = LibraryStore(app).library.value
            assertNull(restored.accounts[YOUTUBE])
            assertNull(restored.accounts[YOUTUBE_MUSIC])
            assertEquals("another.missing.browser", restored.accounts[SPOTIFY])
            assertEquals(before.defaults, restored.defaults)
        } finally {
            store.useAccountBrowser(YOUTUBE, before.accounts[YOUTUBE])
            store.useAccountBrowser(SPOTIFY, before.accounts[SPOTIFY])
        }
    }
}
