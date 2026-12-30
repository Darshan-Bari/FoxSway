package com.example.foxsway

import android.os.Build
import android.os.SystemClock
import android.util.Log
import android.view.MotionEvent
import android.view.SurfaceView
import android.view.Window
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.core.view.allViews
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.UiDevice
import com.example.foxsway.model.MusicService
import com.example.foxsway.ui.components.PlayerDragDispatcher
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.mozilla.geckoview.AllowOrDeny
import org.mozilla.geckoview.GeckoResult
import org.mozilla.geckoview.GeckoSession
import org.mozilla.geckoview.GeckoView
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference

/**
 * Opt-in test with real Android swipes through the production player. All instrumentation
 * runs on a generated document. No JavaScript is injected into a live YouTube page.
 */
class PlayerMotionTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test fun scrollAndDragInBothPlayers() {
        assumeTrue(Build.HARDWARE in setOf("ranchu", "goldfish"))
        assumeTrue(InstrumentationRegistry.getArguments().getString("playerMotion") == "true")
        val app = compose.activity.application as FoxSwayApplication
        assumeTrue(app.libraryStore.library.value.recent.isEmpty())
        val device = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())
        val compare = InstrumentationRegistry.getArguments().getString("playerMotionCompare") == "true"
        val activity = compose.activity
        val window = activity.window
        val root = window.decorView
        val timer = compose.runOnUiThread {
            root.keepScreenOn = true
            DispatchTimer(checkNotNull(window.callback), activity.playerDrags).also { window.callback = it }
        }
        try {
            for (service in MusicService.entries) {
                val ready = AtomicBoolean()
                val playing = AtomicBoolean()
                val report = AtomicReference<JSONObject>()
                val tab = compose.runOnUiThread {
                    app.gecko.closeInactive()
                    app.gecko.tab(service).also { tab ->
                        tab.session.navigationDelegate = object : GeckoSession.NavigationDelegate {
                            override fun onLoadRequest(
                                session: GeckoSession, request: GeckoSession.NavigationDelegate.LoadRequest,
                            ): GeckoResult<AllowOrDeny> {
                                if (request.uri == service.url && request.isDirectNavigation) {
                                    session.load(GeckoSession.Loader().data(page.toByteArray(), "text/html")
                                        .flags(GeckoSession.LOAD_FLAGS_BYPASS_LOAD_URI_DELEGATE))
                                }
                                return GeckoResult.deny()
                            }
                        }
                        tab.session.contentDelegate = object : GeckoSession.ContentDelegate {
                            override fun onTitleChange(session: GeckoSession, title: String?) {
                                if (title == "ready") ready.set(true)
                                if (title == "playing") playing.set(true)
                                if (title?.startsWith("metrics:") == true) {
                                    report.set(JSONObject(title.removePrefix("metrics:")))
                                }
                            }
                        }
                    }
                }
                try {
                    compose.onNodeWithText(service.displayName).performScrollTo().performClick()
                    compose.waitUntil(90_000) { ready.get() && !tab.awaitingContent }
                    compose.waitForIdle()
                    compose.onNodeWithTag("service_launch").assertDoesNotExist()
                    compose.onNodeWithTag("service_surface").assertIsDisplayed()
                    compose.waitUntil(30_000) { compose.runOnUiThread { root.hasWindowFocus() } }
                    val origin = IntArray(2)
                    val (width, height, backend) = compose.runOnUiThread {
                        val view = root.allViews.filterIsInstance<GeckoView>().single()
                        view.getLocationOnScreen(origin)
                        Triple(view.width, view.height,
                            if (view.allViews.any { it is SurfaceView }) "surface" else "texture")
                    }
                    fun x(percent: Int) = origin[0] + width * percent / 100
                    fun y(percent: Int) = origin[1] + height * percent / 100
                    fun drag(x1: Int, y1: Int, x2: Int, y2: Int) {
                        assertTrue(device.swipe(x(x1), y(y1), x(x2), y(y2), 50))
                        SystemClock.sleep(180)
                    }
                    // Use an explicit user gesture. Some Gecko builds block muted autoplay.
                    SystemClock.sleep(1_000)
                    for (attempt in 1..3) {
                        assertTrue(compose.runOnUiThread { root.hasWindowFocus() })
                        assertTrue(device.click(x(91), y(10)))
                        val deadline = SystemClock.elapsedRealtime() + 5_000
                        while (!playing.get() && SystemClock.elapsedRealtime() < deadline) {
                            SystemClock.sleep(100)
                        }
                        if (playing.get()) break
                    }
                    assertTrue("Start did not reach the player", playing.get())
                    SystemClock.sleep(500)
                    // In comparison mode run both paths on the same page, reversing the
                    // order for Music. Only the instrumentation callback can opt out.
                    val modes = when {
                        !compare -> listOf(true, true)
                        service == MusicService.YOUTUBE -> listOf(false, true, true, false)
                        else -> listOf(true, false, false, true)
                    }
                    modes.forEachIndexed { round, direct ->
                        compose.runOnUiThread { timer.direct = direct }
                        report.set(null)
                        drag(50, 86, 50, 46)
                        drag(50, 86, 50, 46)
                        drag(50, 48, 50, 87)
                        drag(34, 13, 34, 65)
                        drag(18, 31, 81, 31)
                        assertTrue(device.click(x(91), y(10)))
                        compose.waitUntil(15_000) { report.get() != null }
                        val metrics = requireNotNull(report.get())
                        compose.runOnUiThread { timer.reportTo(metrics) }
                        Log.i("FoxSwayMotion", "${service.id} $backend run=${round + 1} $metrics")
                        val routed = metrics.getInt("directMoves")
                        if (direct) assertTrue("Drag shortcut never active", routed > 0)
                        else assertEquals("Comparison used drag shortcut", 0, routed)
                        assertTrue("Feed did not scroll", metrics.getInt("scroll") > 0)
                        assertTrue("Video drag stopped early", metrics.getInt("drag") > 35)
                        assertTrue("Timeline did not seek", metrics.getInt("seek") > 65)
                        assertEquals("Interrupted gestures", 0, metrics.getInt("cancels"))
                        assertTrue("No animation frames", metrics.getInt("frames") > 0)
                        assertTrue("Video stalled", metrics.getBoolean("playing"))
                        compose.onNodeWithText("Refresh").assertDoesNotExist()
                    }
                    compose.openServiceControls()
                    compose.onNodeWithText("Home").performClick()
                    compose.waitForIdle()
                    compose.waitUntil(10_000) { compose.runOnUiThread { root.allViews.none { it is GeckoView } } }
                } finally {
                    compose.runOnUiThread {
                        tab.session.navigationDelegate = tab
                        tab.session.contentDelegate = tab
                        app.gecko.deactivate(tab)
                        app.gecko.closeInactive()
                    }
                }
            }
        } finally {
            app.libraryStore.clearRecent()
            compose.runOnUiThread {
                window.callback = timer.original
                root.keepScreenOn = false
            }
        }
    }

    // Measure only the synchronous route from the Android window into the view hierarchy.
    // Record no coordinates. Collect samples in a fixed buffer and sort after each round.
    private class DispatchTimer(
        val original: Window.Callback,
        private val drags: PlayerDragDispatcher,
    ) : Window.Callback by original {
        var direct = true
        private var routed = 0
        private val samples = LongArray(512)
        private var count = 0

        override fun dispatchTouchEvent(event: MotionEvent): Boolean {
            if (event.actionMasked != MotionEvent.ACTION_MOVE || count == samples.size) {
                val handled = original.dispatchTouchEvent(event)
                if (!direct && event.actionMasked == MotionEvent.ACTION_DOWN) drags.reset()
                return handled
            }
            val wasDragging = drags.dragging
            val start = System.nanoTime()
            val handled = original.dispatchTouchEvent(event)
            samples[count++] = System.nanoTime() - start
            if (wasDragging && drags.dragging) routed++
            return handled
        }

        fun reportTo(metrics: JSONObject) {
            check(count > 0) { "No Android motion events" }
            samples.sort(0, count)
            fun percentile(p: Int) = samples[(count - 1) * p / 100] / 1_000
            metrics.put("moves", count)
            metrics.put("directMoves", routed)
            routed = 0
            metrics.put("dispatchP50us", percentile(50))
            metrics.put("dispatchP95us", percentile(95))
            count = 0
        }
    }

    // Frame intervals are page requestAnimationFrame samples, not display frame times.
    private val page = """
        <!doctype html><meta name="viewport" content="width=device-width,initial-scale=1">
        <style>
        body{margin:0;background:#111;color:white;font:18px sans-serif}
        article{height:21vh;margin:1vh 2vw;padding:1em;background:linear-gradient(130deg,#282738,#342215)}
        header{position:fixed;inset:0 0 auto;height:36vh;background:#19191c}
        #handle{width:76vw;height:25vh;touch-action:none}
        video{display:block;width:100%;height:100%;object-fit:cover}
        #seek{height:10vh;background:#424242;touch-action:none}
        #thumb{height:100%;width:1%;background:orange}
        button{position:fixed;right:0;top:0;width:20vw;height:20vh}
        </style>
        <main></main>
        <header><div id="handle"><video muted playsinline></video></div>
        <div id="seek"><div id="thumb"></div></div></header>
        <button>Start</button>
        <script>
        const main = document.querySelector('main'), handle = document.querySelector('#handle');
        const video = document.querySelector('video'), seek = document.querySelector('#seek');
        for(let i=0;i<120;i++){
            const row=document.createElement('article'); row.textContent='Clip '+i; main.append(row);
        }
        const c=document.createElement('canvas'); c.width=480; c.height=270;
        const ctx=c.getContext('2d');
        video.srcObject=c.captureStream(24);
        let frames=[], last=0, running=false, scroll=0, drag=0, value=0, cancels=0, run=0;
        function frame(t){
            ctx.fillStyle='#532718'; ctx.fillRect(0,0,c.width,c.height);
            ctx.fillStyle='#ff7c21'; ctx.fillRect((t/8)%530-50,0,50,c.height);
            if(running && last) frames.push(t-last);
            last=running?t:0; requestAnimationFrame(frame);
        }
        requestAnimationFrame(frame);
        document.addEventListener('touchstart',()=>{if(!video.paused) running=true},{passive:true});
        window.addEventListener('scroll',()=>{scroll=Math.max(scroll,Math.round(scrollY))},{passive:true});
        for(const el of [handle,seek]){
            el.onpointerdown=e=>{el.setPointerCapture(e.pointerId); el.start=e.clientY};
            el.onpointermove=e=>{
                if(!el.hasPointerCapture(e.pointerId)) return;
                if(el===handle){
                    const dy=e.clientY-el.start;
                    drag=Math.max(drag,Math.round(100*dy/innerHeight));
                    video.style.transform='translateY('+dy+'px) scale('+(1-Math.min(.65,Math.abs(dy)/innerHeight))+')';
                }else{
                    value=Math.round(100*e.clientX/innerWidth);
                    document.querySelector('#thumb').style.width=value+'%';
                }
            };
            el.onpointercancel=()=>{cancels++};
            el.onpointerup=()=>{video.style.transform=''};
        }
        const button=document.querySelector('button');
        button.onclick=()=>{
            if (video.paused) { video.play(); return; }
            const sorted=frames.sort((a,b)=>a-b);
            const q=p=>Math.round(sorted[Math.floor((sorted.length-1)*p)]||0);
            document.title='metrics:'+JSON.stringify({run:++run,scroll,drag,seek:value,cancels,frames:frames.length,
                p50ms:q(.5),p95ms:q(.95),long50:frames.filter(d=>d>50).length,playing:!video.paused && video.currentTime>0 && video.readyState>=2});
            running=false; frames=[]; last=scroll=drag=value=cancels=0;
        };
        video.onplaying=()=>{button.textContent='Report'; document.title='playing'};
        document.title='ready';
        </script>
    """.trimIndent()
}
