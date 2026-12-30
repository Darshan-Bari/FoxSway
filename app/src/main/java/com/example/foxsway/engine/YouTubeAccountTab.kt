package com.example.foxsway.engine

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.foxsway.model.YouTubeSignIn
import org.mozilla.geckoview.AllowOrDeny
import org.mozilla.geckoview.GeckoResult
import org.mozilla.geckoview.GeckoSession
import org.mozilla.geckoview.GeckoView
import org.mozilla.geckoview.WebRequestError

/**
 * Short-lived, ordinary Gecko session in the player's runtime. Gecko alone manages the site's
 * cookies. The player never navigates to an account page and its history stays unchanged.
 */
internal class YouTubeAccountTab(private val flow: YouTubeSignIn) :
    GeckoSession.NavigationDelegate, GeckoSession.ProgressDelegate, GeckoSession.ContentDelegate {
    var origin by mutableStateOf<String?>(null)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    var returned by mutableStateOf(false)
        private set
    var loading by mutableStateOf(true)
        private set
    private var closed = false
    private val session = GeckoSession()

    fun attach(view: GeckoView, engine: GeckoViewManager) {
        try {
            session.navigationDelegate = this
            session.contentDelegate = this
            session.progressDelegate = this
            session.open(engine.runtime)
            view.setViewBackend(GeckoView.BACKEND_TEXTURE_VIEW)
            view.setSession(session)
            session.loadUri(flow.startUrl)
        } catch (_: RuntimeException) {
            error = "Couldn’t start the sign-in screen."
        }
    }

    fun release(view: GeckoView) {
        closed = true
        view.releaseSession()
        if (session.isOpen) session.close()
    }

    override fun onLoadRequest(
        session: GeckoSession, request: GeckoSession.NavigationDelegate.LoadRequest,
    ): GeckoResult<AllowOrDeny> {
        if (closed || error != null || returned) return GeckoResult.deny()
        if (request.target == GeckoSession.NavigationDelegate.TARGET_WINDOW_NEW ||
            flow.location(request.uri) == null
        ) {
            error = "This step isn’t supported inside FoxSway. You can close sign-in and keep using the player."
            return GeckoResult.deny()
        }
        return GeckoResult.allow()
    }

    override fun onLocationChange(
        session: GeckoSession, url: String?,
        perms: List<GeckoSession.PermissionDelegate.ContentPermission>, hasUserGesture: Boolean,
    ) {
        if (closed || url == null || url == "about:blank") return
        val current = flow.location(url)
        if (current == null) {
            origin = null
            error = "This page is outside the YouTube sign-in flow."
            return
        }
        origin = current.host
        // A return to the site is not proof of login. Let YouTube show the account state.
        if (current.page == YouTubeSignIn.Page.RETURN) returned = true
    }

    override fun onPageStart(session: GeckoSession, url: String) { loading = true }
    override fun onPageStop(session: GeckoSession, success: Boolean) { loading = false }
    override fun onFirstContentfulPaint(session: GeckoSession) { loading = false }

    override fun onLoadError(session: GeckoSession, uri: String?, error: WebRequestError): GeckoResult<String>? {
        this.error = "Couldn’t load sign-in securely. Check your connection and try again."
        return null
    }

    override fun onCrash(session: GeckoSession) { error = "The sign-in page stopped. Try again." }
    override fun onKill(session: GeckoSession) { error = "Android closed the sign-in page. Try again." }
    override fun onCloseRequest(session: GeckoSession) { error = "The sign-in page closed." }
}
