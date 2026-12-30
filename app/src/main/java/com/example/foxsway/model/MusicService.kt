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

    private fun acceptsHost(name: String) = name == host || name in alternateHosts

    private fun trustedHttps(url: String): URI? {
        val uri = try {
            URI(url)
        } catch (_: URISyntaxException) {
            return null
        }
        return uri.takeIf {
            it.scheme.equals("https", ignoreCase = true) && it.host != null && it.rawUserInfo == null &&
                (it.port == -1 || it.port == 443)
        }
    }

    // Main-frame navigation in GeckoView and Android WebView.
    fun allowsPage(url: String): Boolean {
        val uri = trustedHttps(url) ?: return false
        return acceptsHost(uri.host.lowercase()) && uri.path.split('/').none { it.lowercase() in authPaths }
    }

    /** Recognize a provider only to offer the chooser. Never forward a site's redirect or query. */
    fun isAccountPage(url: String): Boolean {
        val uri = trustedHttps(url) ?: return false
        val destination = uri.host.lowercase()
        if (destination == "accounts.google.com") return true
        if (this == SPOTIFY && destination == "accounts.spotify.com") return true
        val knownSite = if (usesGecko) YOUTUBE.acceptsHost(destination) || YOUTUBE_MUSIC.acceptsHost(destination)
            else acceptsHost(destination)
        return knownSite && uri.path.trimStart('/').substringBefore('/').lowercase() in authPaths
    }

    companion object {
        private val authPaths = setOf("login", "signin", "accounts", "authorize", "oauth", "signup")
        fun findById(id: String): MusicService? = entries.find { it.id == id }
    }
}
