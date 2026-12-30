package com.example.foxsway

import com.example.foxsway.model.MusicService
import org.junit.Assert.*
import org.junit.Test

class ServiceRoutingTest {
    @Test fun allCardsResolveToTrustedServicePages() {
        assertEquals(listOf("youtube", "youtube_music"), MusicService.entries.map { it.id })
        for (service in MusicService.entries) {
            assertSame(service, MusicService.findById(service.id))
            assertTrue(service.allowsPage(service.url))
        }
        assertNull(MusicService.findById("missing"))
    }

    @Test fun onlyServiceHostsAndHttpsAreAccepted() {
        val youtube = MusicService.YOUTUBE
        assertTrue(youtube.allowsPage("https://m.youtube.com/watch?v=1"))
        assertTrue(youtube.allowsPage("https://WWW.YOUTUBE.COM:443/feed"))
        for (url in listOf(
            "http://www.youtube.com/", "https://www.youtube.com.evil.test/",
            "https://evil.test@www.youtube.com/", "https://www.youtube.com@evil.test/",
            "https://www.youtube.com:444/", "https://accounts.google.com/",
            "https://www.youtube.com/%73ignin", "https://music.youtube.com/",
            "intent://www.youtube.com/", "javascript:void(0)", "file:///x", "not a URL",
        )) assertFalse(url, youtube.allowsPage(url))
    }

    @Test fun servicesRejectTheOtherPlayersPages() {
        assertFalse(MusicService.YOUTUBE.allowsPage(MusicService.YOUTUBE_MUSIC.url))
        assertFalse(MusicService.YOUTUBE_MUSIC.allowsPage(MusicService.YOUTUBE.url))
        assertNull(MusicService.findById("spotify"))
    }
}
