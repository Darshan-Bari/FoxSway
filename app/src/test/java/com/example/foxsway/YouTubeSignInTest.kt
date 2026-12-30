package com.example.foxsway

import com.example.foxsway.model.MusicService.*
import com.example.foxsway.model.YouTubeSignIn
import com.example.foxsway.model.YouTubeSignIn.Page
import org.junit.Assert.*
import org.junit.Test

class YouTubeSignInTest {
    private val flow = YouTubeSignIn(YOUTUBE_MUSIC)

    @Test fun fixedFirstPartyEntryPoints() {
        assertEquals("https://music.youtube.com/signin?next=%2F", flow.startUrl)
        assertEquals("https://www.youtube.com/signin?next=%2F", YouTubeSignIn(YOUTUBE).startUrl)
        assertThrows(IllegalArgumentException::class.java) { YouTubeSignIn(SPOTIFY) }
    }

    @Test fun firstPartyPagesOnlyExposeTheOriginAndReturnToTheSite() {
        listOf("ServiceLogin?service=youtube", "v3/signin/identifier?flowName=GlifWebSignIn",
            "v3/signin/challenge/pwd", "signin/v2/challenge/selection", "AccountChooser").forEach {
            assertEquals(YouTubeSignIn.Location("accounts.google.com", Page.GOOGLE),
                flow.location("https://accounts.google.com/$it"))
        }
        assertEquals(Page.YOUTUBE, flow.location(flow.startUrl)?.page)
        assertEquals(Page.YOUTUBE, flow.location("https://accounts.youtube.com/accounts/SetSID")?.page)
        assertEquals(Page.RETURN, flow.location("https://music.youtube.com/")?.page)
        assertEquals(Page.RETURN, flow.location("https://m.youtube.com/?app=m")?.page)
    }

    @Test fun refuseAppAuthorizationLookalikesAndNonLoginPages() {
        listOf(
            "https://accounts.google.com/o/oauth2/v2/auth", "https://accounts.google.com/signin/oauth/consent",
            "https://accounts.google.com/signin/../o/oauth2/auth", "https://accounts.google.com/signin/%2e%2e/o",
            "https://accounts.google.com.evil.example/ServiceLogin", "https://evil.example@accounts.google.com/signin",
            "https://accounts.google.com@evil.example/signin", "http://accounts.google.com/ServiceLogin",
            "https://accounts.google.com:8443/signin", "javascript:alert(1)", "about:blank", "bad url",
            "https://accounts.spotify.com/login", "https://www.youtube.com/redirect?q=bad",
            "https://music.youtube.com/watch?v=abc", "https://accounts.google.com/",
        ).forEach { assertNull(it, flow.location(it)) }
    }
}
