package com.example.foxtune.data

import android.content.Context
import androidx.core.content.edit

class AppPreferences(context: Context) {
    private val prefs = context.getSharedPreferences("foxtune_prefs", Context.MODE_PRIVATE)

    // Preserve the existing key across upgrades.
    var totalBlockedRequests: Long
        get() = prefs.getLong("total_ads_blocked", 0L)
        set(value) = prefs.edit { putLong("total_ads_blocked", value) }
}
