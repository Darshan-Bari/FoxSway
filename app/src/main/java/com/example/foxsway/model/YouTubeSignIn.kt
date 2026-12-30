package com.example.foxsway.model

import java.net.URI
import java.net.URISyntaxException

/** Only the first-party YouTube website flow. No app OAuth requests or incoming redirect URLs. */
internal class YouTubeSignIn(val service: MusicService) {
    init { require(service.usesGecko) }

    val startUrl = requireNotNull(BrowserDestination(service).accountUrl(signIn = true))

    enum class Page { GOOGLE, YOUTUBE, RETURN }
    data class Location(val host: String, val page: Page)

    fun location(url: String): Location? {
        val uri = try { URI(url) } catch (_: URISyntaxException) { return null }
        val host = uri.host?.lowercase() ?: return null
        if (!uri.scheme.equals("https", true) || uri.rawUserInfo != null ||
            (uri.port != -1 && uri.port != 443)
        ) return null

        val path = uri.rawPath.trimEnd('/').lowercase()
        if ('%' in path || path.split('/').any { it in setOf(".", "..", "oauth", "oauth2", "authorize", "consent") }) {
            return null
        }
        val page = when (host) {
            "accounts.google.com" -> {
                if (googlePaths.none { path == it || path.startsWith("$it/") }) return null
                Page.GOOGLE
            }
            "accounts.youtube.com" -> if (path.startsWith("/accounts/")) Page.YOUTUBE else return null
            "youtube.com", "www.youtube.com", "m.youtube.com", "music.youtube.com" -> when {
                path.isEmpty() -> Page.RETURN
                path == "/signin" || path.startsWith("/accounts/") -> Page.YOUTUBE
                else -> return null
            }
            else -> return null
        }
        // Never keep or display a login URL, its query, or its fragment.
        return Location(host, page)
    }

    private companion object {
        val googlePaths = setOf(
            "/servicelogin", "/accountchooser", "/interactivelogin", "/signin",
            "/v3/signin", "/v2/signin", "/checkcookie", "/setsid", "/speedbump",
        )
    }
}
