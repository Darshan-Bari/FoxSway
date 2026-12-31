package com.example.foxsway.engine

import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.foxsway.service.BrowserPlaybackService
import androidx.annotation.MainThread
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.foxsway.model.MusicService
import org.mozilla.geckoview.AllowOrDeny
import org.mozilla.geckoview.GeckoResult
import org.mozilla.geckoview.GeckoRuntime
import org.mozilla.geckoview.GeckoRuntimeSettings
import org.mozilla.geckoview.GeckoSession
import org.mozilla.geckoview.GeckoSessionSettings
import org.mozilla.geckoview.MediaSession
import org.mozilla.geckoview.StorageController
import org.json.JSONObject
import org.mozilla.geckoview.WebExtension
import org.mozilla.geckoview.WebRequestError

/** Process scoped. Neither the runtime nor a retained tab may hold an Activity or a View. */
@MainThread
class GeckoViewManager(context: Context) {
    val runtime: GeckoRuntime = GeckoRuntime.getDefault(context.applicationContext).apply {
        settings.setPreferredColorScheme(GeckoRuntimeSettings.COLOR_SCHEME_DARK)
    }
    val blocker = UBlockManager(runtime.webExtensionController)
    private val tabs = mutableMapOf<MusicService, SiteTab>()
    private val app = context.applicationContext
    private var active: SiteTab? = null
    private var backgrounded = false
    internal val playbackTab: SiteTab?
        get() = active?.takeIf { it.session.isOpen && it.failure == null && it.media?.isActive == true }
    internal var onPlaybackChanged: (() -> Unit)? = null
    internal var onPositionChanged: (() -> Unit)? = null

    private fun positionChanged(tab: SiteTab) {
        if (tab === active) onPositionChanged?.invoke()
    }

    private fun mediaChanged(tab: SiteTab) {
        if (active !== tab) {
            if (tab.playing) tab.pause()
            return
        }
        tab.retainPlayback(tab.playing, backgrounded)
        val listener = onPlaybackChanged
        if (listener != null) {
            listener()
        } else if (tab.playing) {
            // Start while the user is playing media in the visible browser, before Home.
            try {
                app.startForegroundService(Intent(app, BrowserPlaybackService::class.java))
            } catch (error: IllegalStateException) {
                Log.w("FoxSway", "Android declined background media service startup", error)
            }
        }
    }
    val canEnterPictureInPicture: Boolean
        get() = active?.canEnterPictureInPicture == true

    private var videoObserver: WebExtension? = null

    // Only the YouTube player receives the one-bit signal. An account dialog,
    // the Music tab and the PiP display never get a native message delegate.
    private fun watchVideo(tab: SiteTab) {
        if (tab.service != MusicService.YOUTUBE) return
        val observer = videoObserver
        if (observer != null) {
            tab.observeVideo(observer)
            return
        }
        runtime.webExtensionController.ensureBuiltIn(
            "resource://android/assets/video-state/", "video-state@foxsway.invalid",
        ).accept({ extension ->
            if (extension != null) {
                videoObserver = extension
                tabs[MusicService.YOUTUBE]?.observeVideo(extension)
            }
        }, { Log.w("FoxSway", "Silent video detection unavailable", it) })
    }

    fun tab(service: MusicService): SiteTab {
        return tabs.getOrPut(service) { SiteTab(service, ::positionChanged, ::mediaChanged).also(::watchVideo) }
    }

    fun activate(tab: SiteTab) {
        if (active !== tab) active?.let(::deactivate)
        tabs[tab.service] = tab
        tab.open(runtime)
        active = tab
        backgrounded = false
        // Gecko may hide the compositor before the activity's onStop callback.
        tab.session.settings.setSuspendMediaWhenInactive(false)
        tab.session.setActive(true)
        runtime.webExtensionController.setTabActive(tab.session, true)
    }

    /** A web player may ignore Play while its document is inactive. Activate the
     * selected page before the command, since onPlay only arrives after it succeeds. */
    internal fun requestPlay() {
        val tab = playbackTab ?: return
        if (backgrounded && !tab.playing) tab.retainPlayback(true)
        tab.media?.play()
    }

    internal fun releaseIdlePlayback() {
        active?.takeUnless { it.playing }?.retainPlayback(false, backgrounded)
    }

    /** GeckoView already deactivates its compositor when Android destroys the surface. */
    fun background(tab: SiteTab) {
        if (active !== tab) return
        backgrounded = true
        // A second setActive(false) would flush page state and post another memory-pressure
        // event. Preserve the selected player and let GeckoView handle surface visibility.
        if (playbackTab !== tab) deactivate(tab)
    }

    /** Leaving this destination inside FoxSway must silence it, even during a tab switch. */
    fun deactivate(tab: SiteTab) {
        if (active !== tab) return
        tab.accountRequested = false
        active = null
        onPlaybackChanged?.invoke()
        if (tab.session.isOpen) {
            tab.session.settings.setSuspendMediaWhenInactive(true)
            tab.retainPlayback(false, leaving = true)
            tab.pause()
            if (tab.fullscreen) tab.session.exitFullScreen()
            runtime.webExtensionController.setTabActive(tab.session, false)
            tab.session.setActive(false)
        }
    }

    fun closeInactive() {
        tabs.entries.removeAll { (_, tab) ->
            // An outgoing Compose screen can still own the native display during a transition.
            // Never tear down its window until GeckoView.releaseSession() has detached it.
            if (tab === active || tab.session.textInput.view != null) false else {
                if (tab.session.isOpen) tab.session.close()
                true
            }
        }
    }

    /** Refresh the visible site. Discard detached pages so they cannot show stale account data. */
    internal fun accountChanged() {
        closeInactive()
        active?.let { tab ->
            if (tab.session.isOpen && tab.failure == null) tab.session.reload()
        }
    }

    internal fun clearPlayerCookies(): GeckoResult<Void> =
        runtime.storageController.clearData(StorageController.ClearFlags.COOKIES)

    fun clearCache(): GeckoResult<Void> =
        runtime.storageController.clearData(StorageController.ClearFlags.ALL_CACHES)
}

@MainThread
class SiteTab internal constructor(
    val service: MusicService,
    private val positionChanged: (SiteTab) -> Unit = {},
    private val mediaChanged: (SiteTab) -> Unit,
) :
    GeckoSession.NavigationDelegate, GeckoSession.ProgressDelegate, GeckoSession.ContentDelegate,
    GeckoSession.PermissionDelegate, MediaSession.Delegate {

    val session = GeckoSession(GeckoSessionSettings.Builder().suspendMediaWhenInactive(true).build())
    var awaitingContent by mutableStateOf(true)
        private set
    var loading by mutableStateOf(true)
        private set
    internal var accountRequested by mutableStateOf(false)
    var failure by mutableStateOf<String?>(null)
        private set
    var fullscreen by mutableStateOf(false)
        private set
    var playing by mutableStateOf(false)
        private set
    var loadedUrl by mutableStateOf<String?>(null)
        private set
    private var canGoBack = false
    internal var media: MediaSession? = null
        private set
    internal var metadata: MediaSession.Metadata? = null
        private set
    internal var features = MediaSession.Feature.NONE
        private set
    internal var position: MediaSession.PositionState? = null
        private set
    private var started = false
    private var pageStarted = false
    private var retained = false

    private var videoPlaying by mutableStateOf(false)

    internal fun observeVideo(extension: WebExtension) {
        session.webExtensionController.setMessageDelegate(extension, object : WebExtension.MessageDelegate {
            override fun onMessage(
                nativeApp: String, message: Any, sender: WebExtension.MessageSender,
            ): GeckoResult<Any>? {
                if (sender.session === session && sender.isTopLevel && session.isOpen &&
                    service.allowsPage(sender.url) && message is JSONObject) {
                    videoPlaying = message.optBoolean("active")
                }
                return null
            }
        }, "foxswayVideo")
    }

    // Music must continue as audio on Home. Only the YouTube video route owns PiP.
    internal val canEnterPictureInPicture: Boolean
        get() = service == MusicService.YOUTUBE && (playing || videoPlaying) && failure == null && session.isOpen

    @androidx.annotation.OptIn(org.mozilla.geckoview.ExperimentalGeckoViewApi::class)
    internal fun retainPlayback(enabled: Boolean, backgrounded: Boolean = false, leaving: Boolean = false) {
        if (!session.isOpen || retained == enabled) return
        retained = enabled
        // Android can destroy the display before onStop. Keep only the playing source
        // active across that detach. Disabling Gecko's media suspension alone leaves
        // the document hidden, which can cause a visibility-driven player to pause.
        val deferred = session.sessionPictureInPicture.setKeepActive(enabled)
        if (enabled) {
            // Resume from a paused lock-screen session with no surface attached.
            session.setActive(true)
        } else if (!leaving && (deferred || backgrounded)) {
            // Also handle a second remote pause after a resume with no display.
            session.setActive(false)
        }
        session.setPriorityHint(if (enabled) GeckoSession.PRIORITY_HIGH else GeckoSession.PRIORITY_DEFAULT)
    }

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
            retained = false
            canGoBack = false
            started = false
        }
    }

    fun start(requested: String? = null) {
        if (requested == null && started && failure == null) return
        val url = requested?.takeIf(service::allowsPage) ?: service.url
        pageStarted = false
        awaitingContent = loadedUrl == null || failure != null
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
        videoPlaying = false
        media?.takeIf { it.isActive }?.pause()
        playing = false
    }

    override fun onLoadRequest(
        session: GeckoSession, request: GeckoSession.NavigationDelegate.LoadRequest,
    ): GeckoResult<AllowOrDeny> {
        if (service.allowsPage(request.uri)) return GeckoResult.allow()
        if (service.isAccountPage(request.uri)) {
            // Keep the current page alive and wait for the user to choose a trusted account tab.
            accountRequested = true
        } else {
            fail("This link opens outside ${service.displayName}.")
        }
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
        // A new Gecko session can paint its initial empty document before we reach the site.
        videoPlaying = false
        pageStarted = url.isNotBlank() && !url.startsWith("about:")
        if (pageStarted) loading = true
    }

    override fun onFirstContentfulPaint(session: GeckoSession) {
        if (pageStarted && loadedUrl != null) awaitingContent = false
    }

    override fun onPageStop(session: GeckoSession, success: Boolean) {
        if (!pageStarted) return
        if (success) awaitingContent = false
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
        if (session.isOpen) pause()
        clearMedia()
    }

    override fun onContentPermissionRequest(
        session: GeckoSession, perm: GeckoSession.PermissionDelegate.ContentPermission,
    ): GeckoResult<Int> = GeckoResult.fromValue(GeckoSession.PermissionDelegate.ContentPermission.VALUE_DENY)

    override fun onActivated(session: GeckoSession, mediaSession: MediaSession) {
        if (session.isOpen && failure == null) media = mediaSession
    }
    override fun onPlay(session: GeckoSession, mediaSession: MediaSession) {
        if (!session.isOpen || failure != null) return
        media = mediaSession
        playing = true
        mediaChanged(this)
    }
    override fun onPause(session: GeckoSession, mediaSession: MediaSession) {
        playing = false
        mediaChanged(this)
    }
    override fun onStop(session: GeckoSession, mediaSession: MediaSession) = clearMedia()
    override fun onDeactivated(session: GeckoSession, mediaSession: MediaSession) = clearMedia()

    override fun onMetadata(session: GeckoSession, mediaSession: MediaSession, meta: MediaSession.Metadata) {
        metadata = meta
        if (playing) mediaChanged(this)
    }

    override fun onFeatures(session: GeckoSession, mediaSession: MediaSession, features: Long) {
        this.features = features
        if (playing) mediaChanged(this)
    }

    override fun onPositionState(session: GeckoSession, mediaSession: MediaSession, state: MediaSession.PositionState) {
        position = state
        positionChanged(this)
    }

    private fun clearMedia() {
        playing = false
        media = null
        metadata = null
        position = null
        features = MediaSession.Feature.NONE
        mediaChanged(this)
    }
}
