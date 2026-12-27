package com.example.foxtune

import com.example.foxtune.model.BrowserDestination
import com.example.foxtune.model.Library
import com.example.foxtune.model.MusicService
import com.example.foxtune.model.OpenMode
import org.junit.Assert.*
import org.junit.Test

class BrowserDestinationTest {
    @Test fun onlyYouTubeServicesDefaultToGecko() {
        val initial = Library()
        assertEquals(OpenMode.EMBEDDED, initial.preferred(MusicService.YOUTUBE))
        assertEquals(OpenMode.EMBEDDED, initial.preferred(MusicService.YOUTUBE_MUSIC))
        assertEquals(OpenMode.APP, initial.preferred(MusicService.SPOTIFY))
        val custom = initial.prefer(MusicService.YOUTUBE, OpenMode.BROWSER)
        assertEquals(OpenMode.BROWSER, custom.preferred(MusicService.YOUTUBE))
        assertEquals(OpenMode.EMBEDDED, custom.preferred(MusicService.YOUTUBE_MUSIC))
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
