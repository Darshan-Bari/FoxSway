package com.example.foxtune.engine

import java.io.File
import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

data class FilterStatus(
    val lastUpdate: Long = 0L,
    val updating: Boolean = false,
    val failed: List<String>? = null,
)

class FilterUpdateManager(
    private val directory: File,
    private val activate: (Collection<DomainRules>) -> Unit,
    private val fetch: (String, File) -> DomainRules = ::download,
) {
    private val sources = listOf(
        Source("EasyList", "easylist.txt", "https://easylist.to/easylist/easylist.txt"),
        Source("EasyPrivacy", "easyprivacy.txt", "https://easylist.to/easylist/easyprivacy.txt"),
        Source("uBlock", "ublock-filters.txt", "https://raw.githubusercontent.com/uBlockOrigin/uAssets/master/filters/filters.txt"),
    )
    private data class Source(val name: String, val file: String, val url: String)

    private val lock = Mutex()
    private val current = MutableStateFlow(FilterStatus())
    val status = current.asStateFlow()
    private val active = mutableMapOf<Source, DomainRules>()

    // Run on the application IO scope. Startup and manual refresh must never overwrite one another.
    suspend fun restore() = lock.withLock {
        var latest = current.value.lastUpdate
        for (source in sources) {
            val file = File(directory, source.file)
            if (!file.isFile) continue
            try {
                active[source] = FilterFile.read(file)
                latest = maxOf(latest, file.lastModified())
            } catch (_: IOException) {
                // A corrupt cache must not prevent other lists or bundled rules from loading.
            }
        }
        activate(active.values)
        current.value = current.value.copy(lastUpdate = latest)
    }

    suspend fun updateFilters() = lock.withLock {
        val failures = mutableListOf<String>()
        var latest = current.value.lastUpdate
        current.value = FilterStatus(latest, updating = true)
        try {
            for (source in sources) {
                try {
                    val file = File(directory, source.file)
                    active[source] = fetch(source.url, file)
                    latest = maxOf(latest, file.lastModified())
                } catch (_: IOException) {
                    failures.add(source.name)
                }
            }
            activate(active.values)
        } finally {
            current.value = FilterStatus(latest, failed = failures)
        }
    }
}

private fun download(url: String, file: File): DomainRules {
    val connection = URL(url).openConnection() as HttpURLConnection
    return try {
        connection.connectTimeout = 15_000
        connection.readTimeout = 30_000
        connection.instanceFollowRedirects = false
        if (connection.responseCode != HttpURLConnection.HTTP_OK) throw IOException("Download failed")
        connection.inputStream.use { FilterFile.install(file, it) }
    } finally {
        connection.disconnect()
    }
}

internal object FilterFile {
    private const val MAX_BYTES = 8L * 1024 * 1024

    fun read(file: File): DomainRules {
        if (file.length() !in 1..MAX_BYTES) throw IOException("Invalid filter list size")
        val rules = file.bufferedReader().useLines { DomainRules.parse(it) }
        if (rules.blocked.isEmpty()) throw IOException("No supported host rules")
        return rules
    }

    fun install(file: File, input: InputStream): DomainRules {
        val directory = requireNotNull(file.parentFile)
        directory.mkdirs()
        val temp = File.createTempFile("filters-", ".tmp", directory)
        try {
            temp.outputStream().use { output ->
                val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                var total = 0L
                while (true) {
                    val n = input.read(buffer)
                    if (n == -1) break
                    total += n
                    if (total > MAX_BYTES) throw IOException("Filter list too large")
                    output.write(buffer, 0, n)
                }
            }
            val rules = read(temp)
            Files.move(temp.toPath(), file.toPath(), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
            return rules
        } finally {
            temp.delete()
        }
    }
}
