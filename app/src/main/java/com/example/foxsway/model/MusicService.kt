package com.example.foxsway.model

import java.net.URI
import java.net.URISyntaxException

enum class MusicService(
    val id: String,
    val displayName: String,
    val host: String,
    private vararg val alternateHosts: String,
) {
    YOUTUBE("youtube", "YouTube", "www.youtube.com", "youtube.com", "m.youtube.com"),
    YOUTUBE_MUSIC("youtube_music", "YouTube Music", "music.youtube.com");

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

    // Account pages are handled in the protected sign-in window.
    fun allowsPage(url: String): Boolean {
        val uri = trustedHttps(url) ?: return false
        return acceptsHost(uri.host.lowercase()) && uri.path.split('/').none { it.lowercase() in authPaths }
    }

    /** Recognize a provider only to offer the chooser. Never forward a site's redirect or query. */
    fun isAccountPage(url: String): Boolean {
        val uri = trustedHttps(url) ?: return false
        val destination = uri.host.lowercase()
        if (destination == "accounts.google.com") return true
        val knownSite = entries.any { it.acceptsHost(destination) }
        return knownSite && uri.path.trimStart('/').substringBefore('/').lowercase() in authPaths
    }

    companion object {
        private val authPaths = setOf("login", "signin", "accounts", "authorize", "oauth", "signup")
        fun findById(id: String): MusicService? = entries.find { it.id == id }
    }
}
