package com.example.foxtune.engine

import android.content.Context
import androidx.annotation.MainThread
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.foxtune.model.MusicService
import org.mozilla.geckoview.AllowOrDeny
import org.mozilla.geckoview.GeckoResult
import org.mozilla.geckoview.GeckoRuntime
import org.mozilla.geckoview.GeckoSession
import org.mozilla.geckoview.GeckoSessionSettings
import org.mozilla.geckoview.MediaSession
import org.mozilla.geckoview.StorageController
import org.mozilla.geckoview.WebRequestError

/** Process scoped. Neither the runtime nor a retained tab may hold an Activity or a View. */
@MainThread
class GeckoViewManager(context: Context) {
    val runtime: GeckoRuntime = GeckoRuntime.getDefault(context.applicationContext)
    val blocker = UBlockManager(runtime.webExtensionController)
    private val tabs = mutableMapOf<MusicService, SiteTab>()
    private var active: SiteTab? = null
    val canEnterPictureInPicture: Boolean
        get() = active?.let { it.fullscreen && it.playing && it.failure == null } == true

    fun tab(service: MusicService): SiteTab {
        require(service.usesGecko)
        return tabs.getOrPut(service) { SiteTab(service) }
    }

    fun activate(tab: SiteTab) {
        if (active === tab) return
        active?.let(::deactivate)
        tabs[tab.service] = tab
        tab.open(runtime)
        active = tab
        tab.session.setActive(true)
        runtime.webExtensionController.setTabActive(tab.session, true)
    }

    fun deactivate(tab: SiteTab) {
        if (active !== tab) return
        active = null
        if (tab.session.isOpen) {
            tab.pause()
            if (tab.fullscreen) tab.session.exitFullScreen()
            runtime.webExtensionController.setTabActive(tab.session, false)
            tab.session.setActive(false)
        }
    }

    fun closeInactive() {
        tabs.entries.removeAll { (_, tab) ->
            if (tab === active) false else {
                if (tab.session.isOpen) tab.session.close()
                true
            }
        }
    }

    fun clearCache(): GeckoResult<Void> =
        runtime.storageController.clearData(StorageController.ClearFlags.ALL_CACHES)
}

@MainThread
class SiteTab internal constructor(val service: MusicService) :
    GeckoSession.NavigationDelegate, GeckoSession.ProgressDelegate, GeckoSession.ContentDelegate,
    GeckoSession.PermissionDelegate, MediaSession.Delegate {

    val session = GeckoSession(GeckoSessionSettings.Builder().suspendMediaWhenInactive(true).build())
    var loading by mutableStateOf(true)
        private set
    var failure by mutableStateOf<String?>(null)
        private set
    var fullscreen by mutableStateOf(false)
        private set
    var playing by mutableStateOf(false)
        private set
    var loadedUrl by mutableStateOf<String?>(null)
        private set
    private var canGoBack = false
    private var media: MediaSession? = null
    private var started = false

    init {
        session.navigationDelegate = this
        session.progressDelegate = this
        session.contentDelegate = this
        session.permissionDelegate = this
        session.mediaSessionDelegate = this
    }

    internal fun open(runtime: GeckoRuntime) {
        if (!session.isOpen) {
            session.open(runtime)
            canGoBack = false
            started = false
        }
    }

    fun start(requested: String? = null) {
        if (requested == null && started && failure == null) return
        val url = requested?.takeIf(service::allowsPage) ?: service.url
        failure = null
        loading = true
        started = true
        session.loadUri(url)
    }

    fun goBack(): Boolean {
        if (!session.isOpen || failure != null) return false
        when {
            fullscreen -> session.exitFullScreen()
            canGoBack -> session.goBack()
            else -> return false
        }
        return true
    }

    fun pause() {
        media?.takeIf { it.isActive }?.pause()
        playing = false
    }

    override fun onLoadRequest(
        session: GeckoSession, request: GeckoSession.NavigationDelegate.LoadRequest,
    ): GeckoResult<AllowOrDeny> {
        if (service.allowsPage(request.uri)) return GeckoResult.allow()
        fail("This page requires an external browser. Continue from the service homepage there.")
        return GeckoResult.deny()
    }

    override fun onCanGoBack(session: GeckoSession, canGoBack: Boolean) {
        this.canGoBack = canGoBack
    }

    override fun onLoadError(session: GeckoSession, uri: String?, error: WebRequestError): GeckoResult<String>? {
        fail("The site couldn’t load. Check your connection and try again.")
        return null
    }

    override fun onPageStart(session: GeckoSession, url: String) {
        loading = true
    }

    override fun onPageStop(session: GeckoSession, success: Boolean) {
        loading = false
        if (!success && failure == null) fail("The page didn’t finish loading. Try again.")
    }

    override fun onLocationChange(
        session: GeckoSession, url: String?,
        perms: List<GeckoSession.PermissionDelegate.ContentPermission>, hasUserGesture: Boolean,
    ) {
        if (url != null && service.allowsPage(url)) loadedUrl = url
    }

    override fun onFullScreen(session: GeckoSession, fullScreen: Boolean) { fullscreen = fullScreen }
    override fun onCrash(session: GeckoSession) = fail("The browser stopped. Retry to reopen this site.")
    override fun onKill(session: GeckoSession) = fail("Android closed this page to free memory. Tap Retry.")
    override fun onCloseRequest(session: GeckoSession) = fail("The site closed this page.")

    private fun fail(message: String) {
        failure = message
        fullscreen = false
        loading = false
        loadedUrl = null
        if (session.isOpen) pause() else media = null
    }

    override fun onContentPermissionRequest(
        session: GeckoSession, perm: GeckoSession.PermissionDelegate.ContentPermission,
    ): GeckoResult<Int> = GeckoResult.fromValue(GeckoSession.PermissionDelegate.ContentPermission.VALUE_DENY)

    override fun onActivated(session: GeckoSession, mediaSession: MediaSession) { media = mediaSession }
    override fun onPlay(session: GeckoSession, mediaSession: MediaSession) {
        media = mediaSession
        playing = true
    }
    override fun onPause(session: GeckoSession, mediaSession: MediaSession) { playing = false }
    override fun onStop(session: GeckoSession, mediaSession: MediaSession) { playing = false }
    override fun onDeactivated(session: GeckoSession, mediaSession: MediaSession) {
        playing = false
        media = null
    }
}
