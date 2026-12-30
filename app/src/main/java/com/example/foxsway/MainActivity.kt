package com.example.foxsway

import android.content.Intent
import android.os.Bundle
import android.graphics.Color
import androidx.activity.SystemBarStyle
import android.widget.Toast
import android.view.MotionEvent
import com.example.foxsway.ui.components.PlayerDragDispatcher
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.foxsway.model.BrowserDestination
import com.example.foxsway.model.MusicService
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import com.example.foxsway.ui.navigation.FoxSwayNavHost
import com.example.foxsway.ui.theme.FoxSwayTheme

class MainActivity : ComponentActivity() {
    private var pending by mutableStateOf<BrowserDestination?>(null)
    internal val playerDrags = PlayerDragDispatcher()

    override fun dispatchTouchEvent(event: MotionEvent): Boolean =
        playerDrags.dispatchMove(event) || super.dispatchTouchEvent(event)

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        if (!hasFocus) playerDrags.reset()
        super.onWindowFocusChanged(hasFocus)
    }

    private fun receive(intent: Intent) {
        pending = when (intent.action) {
            "$packageName.YOUTUBE" -> BrowserDestination(MusicService.YOUTUBE)
            "$packageName.MUSIC" -> BrowserDestination(MusicService.YOUTUBE_MUSIC)
            Intent.ACTION_SEND -> BrowserDestination.shared(intent.getStringExtra(Intent.EXTRA_TEXT).orEmpty())
                .also {
                    if (it == null) Toast.makeText(this, "Share a public YouTube or YouTube Music link.", Toast.LENGTH_SHORT).show()
                }
            else -> null
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        receive(intent)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) receive(intent)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        setContent {
            FoxSwayTheme {
                FoxSwayNavHost(modifier = Modifier.fillMaxSize(), pending = pending, onHandled = { pending = null })
            }
        }
    }
}
