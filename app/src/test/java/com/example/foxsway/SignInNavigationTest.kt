package com.example.foxsway

import com.example.foxsway.model.MusicService.*
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SignInNavigationTest {
    @Test fun providerSignInPagesCanOnlyOfferAnAccountTab() {
        for ((service, url) in listOf(
            YOUTUBE to "https://m.youtube.com/signin?next=untrusted",
            YOUTUBE_MUSIC to "https://music.youtube.com/signin",
            YOUTUBE_MUSIC to "https://www.youtube.com/signin?next=music",
            YOUTUBE to "https://accounts.google.com/ServiceLogin",
            SPOTIFY to "https://accounts.spotify.com/en/login",
            SPOTIFY to "https://open.spotify.com/login",
        )) {
            assertTrue(service.isAccountPage(url))
            assertFalse(service.allowsPage(url))
        }
    }

    @Test fun rejectUntrustedAndUnrelatedUrls() {
        for (url in listOf(
            "https://accounts.google.com.evil.example/login", "https://accounts.google.com:81/",
            "http://accounts.google.com/", "https://www.youtube.com@evil.example/signin",
            "https://evil.example@accounts.google.com/", "https://www.youtube.com/watch?v=abcdef",
            "https://accounts.spotify.com/", "https://www.youtube.com/redirect?q=signin",
            "invalid url", "javascript:alert(1)",
        )) assertFalse(url, YOUTUBE.isAccountPage(url))
    }
}
