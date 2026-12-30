package com.example.foxsway.data

import android.content.Context
import androidx.core.content.edit

class AppPreferences(context: Context) {
    private val prefs = context.getSharedPreferences("foxsway_prefs", Context.MODE_PRIVATE)

    var menuHintSeen: Boolean
        get() = prefs.getBoolean("service_menu_hint", false)
        set(value) = prefs.edit { putBoolean("service_menu_hint", value) }
}
