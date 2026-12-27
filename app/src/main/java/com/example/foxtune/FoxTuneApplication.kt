package com.example.foxtune

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.foxtune.data.AppPreferences
import com.example.foxtune.data.LibraryStore
import com.example.foxtune.engine.GeckoViewManager
import com.example.foxtune.engine.AdBlocker
import com.example.foxtune.engine.FilterUpdateManager
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class FoxTuneApplication : Application() {
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    var runningEngine by mutableStateOf<GeckoViewManager?>(null)
        private set
    val gecko by lazy { GeckoViewManager(this).also { runningEngine = it } }
    val libraryStore by lazy { LibraryStore(this) }
    val adBlocker by lazy { AdBlocker(this, AppPreferences(this)) }
    val filters by lazy {
        FilterUpdateManager(File(filesDir, "filters"), adBlocker::activate).also { manager ->
            ioScope.launch { manager.restore() }
        }
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        @Suppress("DEPRECATION")
        if (level in TRIM_MEMORY_RUNNING_LOW..TRIM_MEMORY_RUNNING_CRITICAL || level >= TRIM_MEMORY_BACKGROUND) {
            runningEngine?.closeInactive()
        }
    }

    fun updateFilters() {
        if (!filters.status.value.updating) ioScope.launch { filters.updateFilters() }
    }
}
