package com.example.foxtune.engine

import android.content.Context
import android.webkit.WebResourceResponse
import com.example.foxtune.data.AppPreferences
import java.io.ByteArrayInputStream

class AdBlocker(context: Context, preferences: AppPreferences) {
    val counter = BlockedRequestCounter(preferences.totalBlockedRequests) {
        preferences.totalBlockedRequests = it
    }

    private val bundled = context.assets.open("adblock_hosts.txt").bufferedReader().useLines { lines ->
        lines.map { it.trim().lowercase() }.filter { it.isNotEmpty() && !it.startsWith('#') }.toSet()
    }

    // Request callbacks run concurrently. Publish complete, immutable snapshots only.
    @Volatile
    private var rules = DomainRules(bundled)

    fun activate(lists: Collection<DomainRules>) {
        rules = DomainRules(
            lists.flatMapTo(bundled.toMutableSet()) { it.blocked },
            lists.flatMapTo(mutableSetOf()) { it.allowed },
        )
    }

    fun checkHost(host: String?): WebResourceResponse? {
        if (host == null || !rules.blocks(host)) return null
        counter.record()
        return WebResourceResponse("text/plain", "utf-8", ByteArrayInputStream(byteArrayOf()))
    }
}
