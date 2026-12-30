package com.example.foxsway

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.foxsway.data.LibraryStore
import com.example.foxsway.engine.GeckoViewManager

class FoxSwayApplication : Application() {
    var runningEngine by mutableStateOf<GeckoViewManager?>(null)
        private set
    val gecko by lazy { GeckoViewManager(this).also { runningEngine = it } }
    val libraryStore by lazy { LibraryStore(this) }
    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        @Suppress("DEPRECATION")
        if (level in TRIM_MEMORY_RUNNING_LOW..TRIM_MEMORY_RUNNING_CRITICAL || level >= TRIM_MEMORY_BACKGROUND) {
            runningEngine?.closeInactive()
        }
    }
}
