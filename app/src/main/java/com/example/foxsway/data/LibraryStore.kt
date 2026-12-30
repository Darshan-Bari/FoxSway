package com.example.foxsway.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.content.edit
import com.example.foxsway.model.AccountBrowsers
import com.example.foxsway.model.Bookmark
import com.example.foxsway.model.Library
import com.example.foxsway.model.MusicService
import com.example.foxsway.model.OpenMode
import com.example.foxsway.model.Track
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray

class LibraryStore(context: Context) {
    private val preferences = context.getSharedPreferences("local_library", Context.MODE_PRIVATE)
    private val resolver = context.contentResolver
    private val current = MutableStateFlow(readLibrary())
    val library = current.asStateFlow()

    private val last = MutableStateFlow(
        preferences.getString("last_uri", null)?.takeIf { current.value.knows(it) }?.let {
            Bookmark(it, preferences.getLong("last_position", 0L))
        },
    )
    val bookmark = last.asStateFlow()

    private fun readLibrary(): Library {
        fun array(key: String) = runCatching { JSONArray(preferences.getString(key, "[]")) }.getOrDefault(JSONArray())
        val entries = array("tracks")
        val tracks = buildList {
            for (i in 0 until entries.length()) {
                val row = entries.optJSONArray(i) ?: continue
                add(Track(row.optString(0), row.optString(1)))
            }
        }
        val library = Library().add(tracks)
        val recent = array("recent")
        return library.copy(
            favorites = preferences.getStringSet("favorites", null).orEmpty().filterTo(mutableSetOf(), library::knows),
            recent = List(recent.length()) { recent.optString(it) }.filter(library::knows).distinct().take(20),
            accounts = AccountBrowsers(
                youtube = preferences.getString("youtube_browser", null),
                spotify = preferences.getString("spotify_browser", null),
            ),
            defaults = MusicService.entries.associate { service ->
                val stored = preferences.getString(service.id, null)
                service.id to (OpenMode.entries.find { it.name == stored } ?: service.initialMode)
            },
        )
    }

    @Synchronized
    private fun update(change: (Library) -> Library) {
        val before = current.value
        val after = change(before)
        if (before == after) return
        preferences.edit {
            if (before.tracks != after.tracks) {
                val tracks = JSONArray()
                after.tracks.forEach { tracks.put(JSONArray().put(it.uri).put(it.title)) }
                putString("tracks", tracks.toString())
            }
            if (before.favorites != after.favorites) putStringSet("favorites", after.favorites)
            if (before.recent != after.recent) putString("recent", JSONArray(after.recent).toString())
            if (before.accounts != after.accounts) {
                putString("youtube_browser", after.accounts.youtube)
                putString("spotify_browser", after.accounts.spotify)
            }
            if (before.defaults != after.defaults) after.defaults.forEach { (id, mode) -> putString(id, mode.name) }
        }
        current.value = after
    }

    fun toggleFavorite(id: String) = update { it.toggleFavorite(id) }
    fun opened(id: String) = update { it.opened(id) }
    fun useAccountBrowser(service: MusicService, browser: String?) = update {
        it.copy(accounts = it.accounts.select(service, browser))
    }
    fun useBuiltInYouTube() = update {
        it.copy(accounts = it.accounts.copy(youtube = null))
            .prefer(MusicService.YOUTUBE, OpenMode.EMBEDDED)
            .prefer(MusicService.YOUTUBE_MUSIC, OpenMode.EMBEDDED)
    }
    fun clearRecent() = update { it.copy(recent = emptyList()) }
    fun prefer(service: MusicService, mode: OpenMode) = update { it.prefer(service, mode) }

    @Synchronized
    fun saveBookmark(bookmark: Bookmark?) {
        if (bookmark == last.value) return
        if (bookmark != null && current.value.tracks.none { it.uri == bookmark.uri }) return
        preferences.edit {
            putString("last_uri", bookmark?.uri)
            putLong("last_position", bookmark?.positionMs ?: 0L)
        }
        last.value = bookmark
    }

    /** Called on IO. Keep only documents for which Android grants durable read access. */
    fun importAudio(uris: List<Uri>): Int {
        val selected = uris.distinct()
        val tracks = selected.mapNotNull { uri ->
            runCatching {
                require(uri.scheme == "content" && !uri.authority.isNullOrEmpty())
                val type = resolver.getType(uri)
                require(type == null || type.startsWith("audio/"))
                val name = resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                    ?.use { if (it.moveToFirst()) it.getString(0) else null }
                resolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                Track(uri.toString(), name?.takeIf { it.isNotBlank() } ?: "Audio file")
            }.getOrNull()
        }
        update { it.add(tracks) }
        return selected.size - tracks.size
    }

    fun remove(track: Track) {
        update { it.remove(track.uri) }
        if (last.value?.uri == track.uri) saveBookmark(null)
        runCatching {
            resolver.releasePersistableUriPermission(Uri.parse(track.uri), Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }
}
