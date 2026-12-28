package com.example.foxsway.model

enum class OpenMode { APP, BROWSER, EMBEDDED }

data class Track(val uri: String, val title: String)

data class Bookmark(val uri: String, val positionMs: Long)

/** Only browser package names are saved. The two YouTube sites use one browser profile. */
data class AccountBrowsers(val youtube: String? = null, val spotify: String? = null) {
    operator fun get(service: MusicService) = when (service) {
        MusicService.YOUTUBE, MusicService.YOUTUBE_MUSIC -> youtube
        MusicService.SPOTIFY -> spotify
    }

    fun select(service: MusicService, browser: String?) = when (service) {
        MusicService.YOUTUBE, MusicService.YOUTUBE_MUSIC -> copy(youtube = browser)
        MusicService.SPOTIFY -> copy(spotify = browser)
    }
}

data class Library(
    val tracks: List<Track> = emptyList(),
    val favorites: Set<String> = emptySet(),
    val recent: List<String> = emptyList(),
    val defaults: Map<String, OpenMode> = emptyMap(),
    val accounts: AccountBrowsers = AccountBrowsers(),
) {
    fun preferred(service: MusicService) = defaults[service.id] ?: service.initialMode

    fun prefer(service: MusicService, mode: OpenMode) =
        copy(defaults = defaults + (service.id to mode))

    fun add(selected: List<Track>): Library {
        val byUri = tracks.associateByTo(linkedMapOf()) { it.uri }
        selected.filter { it.uri.startsWith("content://") && it.title.isNotBlank() }
            .forEach { byUri[it.uri] = it }
        return copy(tracks = byUri.values.toList())
    }

    fun remove(uri: String) = copy(
        tracks = tracks.filterNot { it.uri == uri },
        favorites = favorites - uri,
        recent = recent - uri,
    )

    fun knows(id: String) = MusicService.findById(id) != null || tracks.any { it.uri == id }

    fun toggleFavorite(id: String): Library {
        if (!knows(id)) return this
        return copy(favorites = if (id in favorites) favorites - id else favorites + id)
    }

    fun opened(id: String): Library {
        if (!knows(id) || recent.firstOrNull() == id) return this
        return copy(recent = (listOf(id) + (recent - id)).take(20))
    }

    fun resumePosition(id: String, bookmark: Bookmark?): Long =
        if (bookmark?.uri == id && tracks.any { it.uri == id }) bookmark.positionMs.coerceAtLeast(0L) else 0L
}

fun playbackTime(milliseconds: Long): String {
    val seconds = milliseconds.coerceAtLeast(0L) / 1000
    val minutes = seconds / 60
    val hours = minutes / 60
    val prefix = if (hours > 0) "$hours:${(minutes % 60).toString().padStart(2, '0')}" else minutes.toString()
    return "$prefix:${(seconds % 60).toString().padStart(2, '0')}"
}
