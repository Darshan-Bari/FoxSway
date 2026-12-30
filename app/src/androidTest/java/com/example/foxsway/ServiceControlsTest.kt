package com.example.foxsway

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.example.foxsway.model.MusicService
import com.example.foxsway.ui.components.ServiceSurface
import com.example.foxsway.ui.theme.FoxSwayTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

internal fun ComposeTestRule.openServiceControls() {
    onNodeWithContentDescription("Open menu").assertDoesNotExist()
    onNodeWithTag("service_surface").performTouchInput {
        down(0, center - Offset(48f, 0f))
        down(1, center + Offset(48f, 0f))
        advanceEventTime(80)
        up(1)
        up(0)
    }
    onNodeWithText("Refresh").assertIsDisplayed()
}

class ServiceControlsTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test fun onlyTwoFingerTapsOpenControlsAndActionsDismissTheSheet() {
        var action = ""
        compose.setContent {
            FoxSwayTheme {
                ServiceSurface(
                    service = MusicService.YOUTUBE_MUSIC, fullscreen = false, loading = false, failure = null,
                    onRetry = {}, onRefresh = { action = "Refresh" },
                    onHome = { action = "Home" }, onAccounts = { action = "Accounts" },
                ) { Box(Modifier.fillMaxSize()) }
            }
        }
        compose.onNodeWithTag("service_surface").performTouchInput {
            click(center)
            // A second contact midway through a scroll must not re-arm the tap detector.
            down(0, center)
            moveTo(0, center - Offset(0f, 120f))
            down(1, center + Offset(48f, 0f))
            up(1)
            up(0)
            down(0, center)
            down(1, center + Offset(48f, 0f))
            advanceEventTime(400)
            up(0)
            up(1)
            down(0, center - Offset(48f, 0f))
            down(1, center + Offset(48f, 0f))
            moveTo(1, center + Offset(148f, 0f))
            up(0)
            up(1)
        }
        compose.onNodeWithText("Refresh").assertDoesNotExist()
        for (label in listOf("Refresh", "Accounts", "Home")) {
            compose.openServiceControls()
            compose.onNodeWithText(label).performClick()
            compose.onNodeWithText("Refresh").assertDoesNotExist()
            assertEquals(label, action)
        }
    }

    @Test fun firstPaintRevealsTheSameServiceSurface() {
        val opening = androidx.compose.runtime.mutableStateOf(true)
        compose.setContent {
            ServiceSurface(
                service = MusicService.YOUTUBE_MUSIC, fullscreen = false, loading = opening.value, failure = null,
                onRetry = {}, onRefresh = {}, onHome = {}, onAccounts = {},
            ) { Box(Modifier.fillMaxSize()) }
        }
        compose.onNodeWithTag("service_launch").assertIsDisplayed()
        compose.runOnUiThread { opening.value = false }
        compose.onNodeWithTag("service_launch").assertDoesNotExist()
        compose.onNodeWithTag("service_surface").assertIsDisplayed()
    }

    @Test fun fullscreenHasNoMenuGestureOrOverlay() {
        compose.setContent {
            ServiceSurface(
                service = MusicService.YOUTUBE, fullscreen = true, loading = false, failure = null,
                onRetry = {}, onRefresh = {}, onHome = {}, onAccounts = {},
            ) { Box(Modifier.fillMaxSize()) }
        }
        compose.onNodeWithTag("service_surface").assertDoesNotExist()
        compose.onNodeWithContentDescription("Open menu").assertDoesNotExist()
    }
}
