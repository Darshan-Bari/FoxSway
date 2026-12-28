package com.example.foxsway.model

import java.net.URI
import java.net.URISyntaxException

enum class MusicService(
    val id: String,
    val displayName: String,
    val appPackage: String,
    val host: String,
    val accentColor: Long,
    private vararg val alternateHosts: String,
) {
    SPOTIFY("spotify", "Spotify", "com.spotify.music", "open.spotify.com", 0xFF1DB954),
    YOUTUBE_MUSIC("youtube_music", "YouTube Music", "com.google.android.apps.youtube.music", "music.youtube.com", 0xFFFF0000),
    YOUTUBE("youtube", "YouTube", "com.google.android.youtube", "www.youtube.com", 0xFFFF0000, "youtube.com", "m.youtube.com");

    val usesGecko: Boolean get() = this == YOUTUBE || this == YOUTUBE_MUSIC
    val initialMode: OpenMode get() = if (usesGecko) OpenMode.EMBEDDED else OpenMode.APP

    val url: String get() = "https://$host/"

    // Main-frame navigation in GeckoView and Android WebView. Never forward an arbitrary redirect to another app.
    fun allowsPage(url: String): Boolean {
        val uri = try {
            URI(url)
        } catch (_: URISyntaxException) {
            return false
        }
        val destination = uri.host?.lowercase() ?: return false
        if (!uri.scheme.equals("https", ignoreCase = true) || uri.rawUserInfo != null ||
            (uri.port != -1 && uri.port != 443)
        ) return false
        if (destination != host && destination !in alternateHosts) return false
        return uri.path.split('/').none { it.lowercase() in authPaths }
    }

    companion object {
        private val authPaths = setOf("login", "signin", "accounts", "authorize", "oauth", "signup")
        fun findById(id: String): MusicService? = entries.find { it.id == id }
    }
}
