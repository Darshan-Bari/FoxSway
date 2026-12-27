package com.example.foxtune.debug

import android.app.Activity
import android.os.Bundle
import android.webkit.WebChromeClient
import android.webkit.WebView
import com.example.foxtune.engine.ServiceWebClient
import com.example.foxtune.engine.configureForBrowsing
import com.example.foxtune.model.MusicService

/** Manual diagnostic without the request blocker. */
class SpotifyCleanWebViewActivity : Activity() {
    private lateinit var webView: WebView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        webView = WebView(this).apply {
            configureForBrowsing()
            webViewClient = ServiceWebClient(MusicService.SPOTIFY)
            webChromeClient = WebChromeClient()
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
