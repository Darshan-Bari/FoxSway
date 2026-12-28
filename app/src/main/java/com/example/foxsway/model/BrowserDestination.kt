package com.example.foxsway.model

import java.net.URI

/** Navigation may only target one of our two known sites. Never forward arbitrary shared text. */
data class BrowserDestination(val service: MusicService, val url: String? = null) {
    /** Rebuild browser targets from service constants or the same public link allowlist as ACTION_SEND. */
    fun accountUrl(signIn: Boolean = false): String? = when {
        signIn && url != null -> null
        signIn && service == MusicService.SPOTIFY ->
            "https://accounts.spotify.com/en/login?continue=https%3A%2F%2Fopen.spotify.com%2F"
        signIn -> "${service.url}signin?next=%2F"
        url == null -> service.url
        else -> shared(url)?.takeIf { it.service == service }?.url
    }

    companion object {
        private val videoId = Regex("[a-zA-Z0-9_-]{11}")
        private val link = Regex("""https://[^\s]+""", RegexOption.IGNORE_CASE)

        fun shared(text: String): BrowserDestination? {
            if (text.length > 4096) return null
            val raw = link.find(text)?.value ?: return null
            val uri = runCatching { URI(raw) }.getOrNull() ?: return null
            if (uri.rawUserInfo != null || uri.port !in listOf(-1, 443)) return null
            if (uri.host.equals("youtu.be", ignoreCase = true)) {
                val id = uri.rawPath.removePrefix("/")
                if (!videoId.matches(id)) return null
                return BrowserDestination(MusicService.YOUTUBE, "https://www.youtube.com/watch?v=$id")
            }
            val service = MusicService.entries.firstOrNull { it.usesGecko && it.allowsPage(raw) } ?: return null
            // Share only canonical public destinations. Drop tracking parameters, fragments and redirects.
            val path = uri.rawPath
            val key = when (path) {
                "/watch" -> "v"
                "/playlist" -> "list"
                else -> null
            }
            val relative = if (key != null) {
                val id = uri.rawQuery?.split('&')?.firstOrNull { it.startsWith("$key=") }
                    ?.substringAfter('=') ?: return null
                if (!Regex("[A-Za-z0-9_-]{1,128}").matches(id) || (key == "v" && !videoId.matches(id))) return null
                "$path?$key=$id"
            } else {
                if (!Regex("/(shorts|live|channel|browse)/[A-Za-z0-9_-]{1,128}|/@[A-Za-z0-9._-]{1,100}").matches(path)) return null
                path
            }
            return BrowserDestination(service, "https://${service.host}$relative")
        }
    }
}
