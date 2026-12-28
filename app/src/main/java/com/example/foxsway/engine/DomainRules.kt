package com.example.foxsway.engine

data class DomainRules(val blocked: Set<String>, val allowed: Set<String> = emptySet()) {
    fun blocks(host: String): Boolean {
        var suffix = host.lowercase().trimEnd('.')
        if (suffix in mediaHosts) return false
        var matched = false
        while ('.' in suffix) {
            if (suffix in allowed) return false
            if (suffix in blocked) matched = true
            suffix = suffix.substringAfter('.')
        }
        return matched
    }

    companion object {
        private val mediaHosts = setOf("audio-fa.scdn.co", "gew1-accesspoint.spotify.com", "yt3.ggpht.com")
        private val label = Regex("[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?")

        // Never widen a path, resource type, conditional or site-specific rule to a whole domain.
        fun parse(lines: Sequence<String>): DomainRules {
            val blocked = hashSetOf<String>()
            val allowed = hashSetOf<String>()
            var conditionalDepth = 0
            for (raw in lines) {
                val line = raw.trim()
                if (line.startsWith("!#if ")) conditionalDepth++
                if (line == "!#endif") conditionalDepth = (conditionalDepth - 1).coerceAtLeast(0)
                if (conditionalDepth != 0 || !line.endsWith('^')) continue
                val isException = line.startsWith("@@||")
                if (!isException && !line.startsWith("||")) continue
                val host = line.substring(if (isException) 4 else 2, line.lastIndex).lowercase()
                if (host.length > 253 || '.' !in host || !host.split('.').all(label::matches)) continue
                if (isException) allowed.add(host) else blocked.add(host)
            }
            return DomainRules(blocked, allowed)
        }
    }
}
