package com.example.foxsway

import com.example.foxsway.model.BrowserDestination
import com.example.foxsway.model.MusicService
import org.junit.Assert.*
import org.junit.Test

class BrowserDestinationTest {
    @Test fun sharedUrlsCannotStartSignInOrRedirectToOtherApps() {
        for (url in listOf(
            "https://www.youtube.com/signin?next=%2F",
            "https://accounts.google.com/ServiceLogin",
            "https://music.youtube.com/signin?next=https%3A%2F%2Fexample.com",
            "https://www.youtube.com@evil.example/watch?v=abcdefghijk",
            "intent://www.youtube.com/watch?v=abcdefghijk",
        )) assertNull(BrowserDestination.shared(url))
    }

    @Test fun normalizesPublicLinksAndRemovesTrackingData() {
        val id = "abcde-12_34"
        assertEquals(BrowserDestination(MusicService.YOUTUBE, "https://www.youtube.com/watch?v=$id"),
            BrowserDestination.shared("Listen now https://youtu.be/$id?si=share"))
        assertEquals(BrowserDestination(MusicService.YOUTUBE_MUSIC, "https://music.youtube.com/watch?v=$id"),
            BrowserDestination.shared("https://music.youtube.com/watch?feature=share&v=$id#ignored"))
        assertEquals("https://www.youtube.com/playlist?list=PL_0",
            BrowserDestination.shared("https://m.youtube.com/playlist?list=PL_0&si=123")?.url)
        assertEquals("https://www.youtube.com/shorts/$id",
            BrowserDestination.shared("https://youtube.com/shorts/$id?param=ignored")?.url)
    }

    @Test fun unsupportedSharesAreNeverLoaded() {
        for (input in listOf(
            "https://youtu.be.evil.test/abcde-12_34", "https://user@youtu.be/abcde-12_34",
            "https://youtu.be:444/abcde-12_34", "http://youtu.be/abcde-12_34",
            "https://www.youtube.com/redirect?q=https://example.org",
            "https://www.youtube.com/login", "https://www.youtube.com/watch?v=...",
            "https://www.youtube.com/playlist?list=x%2Fy", "https://open.spotify.com/",
            "https://www.youtube.com/watch?v=not-valid", "hello", "a".repeat(4097),
        )) assertNull(input, BrowserDestination.shared(input))
    }
}
