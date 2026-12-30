package com.example.foxsway.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.view.View
import android.webkit.PermissionRequest
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.widget.FrameLayout
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import com.example.foxsway.engine.AdBlocker
import com.example.foxsway.engine.ServiceWebClient
import com.example.foxsway.engine.configureForBrowsing
import com.example.foxsway.model.MusicService

/** One screen owns one browser, including the custom view used by fullscreen video. */
internal class BrowserPane(
    context: Context,
    private val owner: LifecycleOwner,
    private val service: MusicService,
    private val blocker: AdBlocker,
    private val onAccounts: () -> Unit,
    private val onLoading: (Boolean) -> Unit,
    private val onFailure: (String) -> Unit,
    private val onFullscreenChanged: (Boolean) -> Unit,
) : FrameLayout(context), DefaultLifecycleObserver {
    private var web: WebView? = null
    private var video: View? = null
    private var videoCallback: WebChromeClient.CustomViewCallback? = null

    fun start() {
        val page = try {
            WebView(context)
        } catch (_: RuntimeException) {
            onFailure("Android System WebView is unavailable. Update it or use your browser.")
            return
        }
        web = page
        page.configureForBrowsing()
        page.webViewClient = object : ServiceWebClient(service, blocker, {
            if (service.isAccountPage(it)) onAccounts()
            else fail("This link opens outside ${service.displayName}.")
        }) {
            override fun onPageStarted(view: WebView, url: String, favicon: Bitmap?) {
                super.onPageStarted(view, url, favicon)
                if (web === view) onLoading(true)
            }

            override fun onPageFinished(view: WebView, url: String) {
                if (web === view) onLoading(false)
            }

            override fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceError) {
                if (request.isForMainFrame) fail("The page couldn’t load. Check your connection and try again.")
            }

            override fun onReceivedHttpError(view: WebView, request: WebResourceRequest, response: WebResourceResponse) {
                if (request.isForMainFrame) fail("The service returned an error (${response.statusCode}).")
            }

            override fun onRenderProcessGone(view: WebView, detail: RenderProcessGoneDetail): Boolean {
                if (web === view) {
                    release(rendererGone = true)
                    onFailure("The browser stopped. Retry to open a fresh page.")
                }
                return true
            }
        }
        page.webChromeClient = object : WebChromeClient() {
            override fun onPermissionRequest(request: PermissionRequest) = request.deny()

            override fun onShowCustomView(view: View, callback: CustomViewCallback) {
                if (video != null || web == null) {
                    callback.onCustomViewHidden()
                    return
                }
                video = view
                videoCallback = callback
                addView(view, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
                // The Compose menu is outside this frame.
                onFullscreenChanged(true)
            }

            override fun onHideCustomView() = exitFullscreen()
        }
        addView(page, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
        owner.lifecycle.addObserver(this)
        page.loadUrl(service.url)
    }

    private fun fail(message: String) {
        if (web != null) onFailure(message)
    }

    private fun exitFullscreen(notifyPage: Boolean = true) {
        val current = video ?: return
        val callback = videoCallback
        video = null
        videoCallback = null
        removeView(current)
        onFullscreenChanged(false)
        if (notifyPage) callback?.onCustomViewHidden()
    }

    fun goBack(): Boolean {
        val page = web ?: return false
        when {
            video != null -> exitFullscreen()
            page.canGoBack() -> page.goBack()
            else -> return false
        }
        return true
    }

    fun refresh() {
        web?.reload()
    }

    override fun onResume(owner: LifecycleOwner) {
        web?.onResume()
    }

    override fun onPause(owner: LifecycleOwner) {
        web?.onPause()
        blocker.counter.flush()
    }

    fun release(rendererGone: Boolean = false) {
        val page = web ?: return
        web = null
        owner.lifecycle.removeObserver(this)
        exitFullscreen(notifyPage = !rendererGone)
        removeView(page)
        if (!rendererGone) {
            page.stopLoading()
            page.webChromeClient = null
        }
        page.destroy()
        blocker.counter.flush()
    }
}
