package com.example.foxtune

import com.example.foxtune.engine.LaunchTarget
import com.example.foxtune.engine.launchWithFallback
import com.example.foxtune.model.MusicService
import org.junit.Assert.*
import org.junit.Test

class ServiceRoutingTest {
    @Test fun allCardsResolveToTrustedServicePages() {
        assertEquals(3, MusicService.entries.size)
        for (service in MusicService.entries) {
            assertSame(service, MusicService.findById(service.id))
            assertTrue(service.allowsPage(service.url))
            assertTrue(service.appPackage.isNotBlank())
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
        assertFalse(MusicService.SPOTIFY.allowsPage("https://open.spotify.com/login"))
    }

    @Test fun stopsAfterFirstCompatibleHandler() {
        for (target in LaunchTarget.entries) {
            val attempts = mutableListOf<LaunchTarget>()
            assertTrue(launchWithFallback(false) { attempts.add(it); it == target })
            assertEquals(LaunchTarget.entries.take(target.ordinal + 1), attempts)
        }
    }

    @Test fun browserChoiceSkipsProviderAndReportsFailure() {
        val attempts = mutableListOf<LaunchTarget>()
        assertFalse(launchWithFallback(true) { attempts.add(it); false })
        assertEquals(listOf(LaunchTarget.CUSTOM_TAB, LaunchTarget.SYSTEM), attempts)
    }
}
