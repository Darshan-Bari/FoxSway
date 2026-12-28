package com.example.foxsway

import com.example.foxsway.model.AccountBrowsers
import com.example.foxsway.model.BrowserDestination
import com.example.foxsway.model.MusicService
import com.example.foxsway.model.MusicService.SPOTIFY
import com.example.foxsway.model.MusicService.YOUTUBE
import com.example.foxsway.model.MusicService.YOUTUBE_MUSIC
import org.junit.Assert.*
import org.junit.Test

class AccountRoutingTest {
    @Test fun youtubeSitesShareOneChoiceAndSpotifyIsIndependent() {
        val initial = AccountBrowsers()
        MusicService.entries.forEach { assertNull(initial[it]) }
        val selected = initial.select(YOUTUBE_MUSIC, "browser.one").select(SPOTIFY, "browser.two")
        assertEquals("browser.one", selected[YOUTUBE])
        assertEquals("browser.one", selected[YOUTUBE_MUSIC])
        assertEquals("browser.two", selected[SPOTIFY])
        val switched = selected.select(YOUTUBE, "browser.three")
        assertEquals("browser.three", switched[YOUTUBE_MUSIC])
        val restored = switched.select(YOUTUBE_MUSIC, null)
        assertNull(restored[YOUTUBE])
        assertNull(restored[YOUTUBE_MUSIC])
        assertEquals("browser.two", restored[SPOTIFY])
    }

    @Test fun accountSignInUsesFixedProviderPagesOutsideEmbeddedViews() {
        val targets = mapOf(
            YOUTUBE to "https://www.youtube.com/signin?next=%2F",
            YOUTUBE_MUSIC to "https://music.youtube.com/signin?next=%2F",
            SPOTIFY to "https://accounts.spotify.com/en/login?continue=https%3A%2F%2Fopen.spotify.com%2F",
        )
        for ((service, login) in targets) {
            val destination = BrowserDestination(service)
            assertEquals(login, destination.accountUrl(signIn = true))
            assertFalse(service.allowsPage(login))
            assertEquals(service.url, destination.accountUrl())
        }
    }

    @Test fun sharesCanOnlyOpenPublicLinksForTheRightService() {
        val video = "https://music.youtube.com/watch?v=abcdefghijk"
        val song = BrowserDestination(YOUTUBE_MUSIC, "$video&si=secret#fragment")
        assertEquals(video, song.accountUrl())
        assertNull(song.accountUrl(signIn = true))
        assertNull(BrowserDestination(YOUTUBE, video).accountUrl())
        assertNull(BrowserDestination(SPOTIFY, video).accountUrl())
        for (link in listOf(
            "https://www.youtube.com/signin?next=%2F",
            "https://accounts.google.com/ServiceLogin",
            "https://www.youtube.com/redirect?q=https%3A%2F%2Fexample.com",
            "https://www.youtube.com@evil.example/watch?v=abcdefghijk",
            "javascript:alert(1)",
        )) {
            val destination = BrowserDestination(YOUTUBE, link)
            assertNull(destination.accountUrl())
            assertNull(destination.accountUrl(signIn = true))
        }
    }
}
