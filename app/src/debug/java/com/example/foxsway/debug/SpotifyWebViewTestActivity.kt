package com.example.foxsway.debug

import android.app.Activity
import android.os.Bundle
import android.webkit.WebView
import com.example.foxsway.engine.ServiceWebClient
import com.example.foxsway.engine.configureForBrowsing
import com.example.foxsway.model.MusicService

/** Manual comparison with Android's default chrome client and viewport. */
class SpotifyWebViewTestActivity : Activity() {
    private lateinit var webView: WebView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        webView = WebView(this).apply {
            configureForBrowsing()
            settings.useWideViewPort = false
            settings.loadWithOverviewMode = false
            webViewClient = ServiceWebClient(MusicService.SPOTIFY)
        }
        setContentView(webView)
        webView.loadUrl(MusicService.SPOTIFY.url)
    }

    override fun onDestroy() {
        (webView.parent as? android.view.ViewGroup)?.removeView(webView)
        webView.destroy()
        super.onDestroy()
    }
}
