package com.example.foxsway.engine

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.webkit.CookieManager
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import com.example.foxsway.model.MusicService
import java.io.ByteArrayInputStream

/** Embedded browsing needs scripts and storage. Sign-in belongs in the external browser. */
@SuppressLint("SetJavaScriptEnabled")
fun WebView.configureForBrowsing() {
    settings.apply {
        javaScriptEnabled = true
        domStorageEnabled = true
        mediaPlaybackRequiresUserGesture = true
        useWideViewPort = true
        loadWithOverviewMode = true
        builtInZoomControls = true
        displayZoomControls = false
        mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
        allowFileAccess = false
        allowContentAccess = false
        javaScriptCanOpenWindowsAutomatically = false
    }
    CookieManager.getInstance().setAcceptThirdPartyCookies(this, false)
}

open class ServiceWebClient(
    private val service: MusicService,
    private val blocker: AdBlocker? = null,
    private val onRestrictedPage: (String) -> Unit = {},
) : WebViewClient() {
    override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
        if (!request.isForMainFrame) return request.url.scheme != "https"
        if (service.allowsPage(request.url.toString())) return false
        onRestrictedPage(request.url.toString())
        return true
    }

    override fun onPageStarted(view: WebView, url: String, favicon: Bitmap?) {
        if (!service.allowsPage(url)) {
            view.stopLoading()
            onRestrictedPage(url)
        }
    }

    override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? {
        // POSTs do not go through shouldOverrideUrlLoading. Never filter the service document.
        if (request.isForMainFrame) {
            if (service.allowsPage(request.url.toString())) return null
            return WebResourceResponse("text/plain", "utf-8", 403, "Forbidden", emptyMap(), ByteArrayInputStream(byteArrayOf()))
        }
        return blocker?.checkHost(request.url.host)
    }
}
