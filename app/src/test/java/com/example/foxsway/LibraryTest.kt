package com.example.foxsway

import com.example.foxsway.engine.Playback
import com.example.foxsway.model.Bookmark
import com.example.foxsway.model.Library
import com.example.foxsway.model.MusicService
import com.example.foxsway.model.OpenMode
import com.example.foxsway.model.Track
import com.example.foxsway.model.playbackTime
import org.junit.Assert.*
import org.junit.Test

class LibraryTest {
    private val a = Track("content://picker/document/1", "One")
    private val b = Track("content://picker/document/2", "Two")
    private val spotify = MusicService.SPOTIFY
    private val library = Library().add(listOf(a, b))

    @Test fun repeatedImportUpdatesNamesWithoutDuplicatingOrReorderingTracks() {
        val renamed = a.copy(title = "Renamed")
        assertEquals(listOf(renamed, b), library.add(listOf(b, renamed, b)).tracks)
    }

    @Test fun externalAndFileUrlsCannotEnterTheAudioLibrary() {
        val imported = Library().add(listOf(
            Track("https://music.youtube.com/", "Site"),
            Track("file:///sdcard/audio.mp3", "File"),
            Track("content://picker/document/1", " "), b,
        ))
        assertEquals(listOf(b), imported.tracks)
    }

    @Test fun favoritesWorkForTracksAndServicesAndIgnoreUnknownIds() {
        val saved = library.toggleFavorite(spotify.id).toggleFavorite(b.uri).toggleFavorite("missing")
        assertEquals(setOf(spotify.id, b.uri), saved.favorites)
        assertEquals(setOf(spotify.id), saved.toggleFavorite(b.uri).favorites)
    }

    @Test fun removingOneTrackAlsoClearsItsHistoryAndFavorite() {
        val result = library.toggleFavorite(a.uri).toggleFavorite(spotify.id)
            .opened(a.uri).opened(b.uri).remove(a.uri)
        assertEquals(listOf(b), result.tracks)
        assertEquals(listOf(b.uri), result.recent)
        assertEquals(setOf(spotify.id), result.favorites)
    }

    @Test fun historyIsUniqueMostRecentFirstAndBounded() {
        val tracks = List(28) { Track("content://picker/file/$it", "Track $it") }
        var result = Library().add(tracks)
        tracks.forEach { result = result.opened(it.uri) }
        result = result.opened(spotify.id).opened(tracks.last().uri).opened("unknown")
        assertEquals(20, result.recent.size)
        assertEquals(result.recent.distinct(), result.recent)
        assertEquals(tracks.last().uri, result.recent[0])
        assertEquals(spotify.id, result.recent[1])
        assertFalse(result.recent.contains(tracks.first().uri))
    }

    @Test fun defaultDestinationsAreIndependentOfRecentVisits() {
        val selected = library.prefer(spotify, OpenMode.BROWSER)
            .prefer(MusicService.YOUTUBE_MUSIC, OpenMode.APP)
            .opened(spotify.id)
        assertEquals(OpenMode.BROWSER, selected.preferred(spotify))
        assertEquals(OpenMode.APP, selected.preferred(MusicService.YOUTUBE_MUSIC))
        assertEquals(OpenMode.EMBEDDED, selected.preferred(MusicService.YOUTUBE))
    }

    @Test fun resumeOnlyUsesTheMatchingTrackAndNonNegativePosition() {
        val saved = Bookmark(a.uri, 32_100)
        assertEquals(32_100L, library.resumePosition(a.uri, saved))
        assertEquals(0L, library.resumePosition(b.uri, saved))
        assertEquals(0L, library.remove(a.uri).resumePosition(a.uri, saved))
        assertEquals(0L, library.resumePosition(a.uri, saved.copy(positionMs = -1)))
        assertEquals(0L, library.resumePosition(a.uri, null))
    }

    @Test fun progressIsFiniteWhenStoppingOrSwitchingTracks() {
        val playing = Playback(track = a, position = 15_000L, duration = 60_000L)
        assertEquals(0.25f, playing.progress, 0f)
        assertEquals(0f, Playback().progress, 0f)
        assertEquals(0f, playing.copy(duration = 0L).progress, 0f)
        assertEquals(0f, playing.copy(duration = -1L).progress, 0f)
        assertEquals(0f, playing.copy(position = -1L).progress, 0f)
        assertEquals(1f, playing.copy(position = 65_000L).progress, 0f)
    }

    @Test fun progressLabelsHandleShortLongAndUnknownDurations() {
        assertEquals("0:00", playbackTime(-1))
        assertEquals("0:59", playbackTime(59_999))
        assertEquals("5:01", playbackTime(301_000))
        assertEquals("1:05:02", playbackTime(3_902_000))
    }
}
