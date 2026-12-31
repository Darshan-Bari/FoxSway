package com.example.foxsway

import android.graphics.Point
import android.os.Build
import android.os.SystemClock
import android.util.Log
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.core.view.allViews
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.UiSelector
import com.example.foxsway.model.MusicService
import java.util.concurrent.atomic.AtomicReference
import org.json.JSONObject
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.mozilla.geckoview.AllowOrDeny
import org.mozilla.geckoview.GeckoResult
import org.mozilla.geckoview.GeckoSession
import org.mozilla.geckoview.GeckoView

class WatchGesturesTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    // Exercise the packaged assets with actual Android input, without a network
    // request. Record a looping clip for speed tests and spy on timeline writes.
    private fun watchPage(): String {
        fun asset(name: String) = compose.activity.assets.open("video-state/$name").bufferedReader().use { it.readText() }
        val script = asset("gestures.js").replace("location.pathname", "window.testRoute")
        return """
            <!doctype html><meta name="viewport" content="width=device-width,initial-scale=1">
            <style>
            body {margin:0;height:400vh;background:linear-gradient(#111,#535)}
            #player-container-id {position:fixed;inset:0 0 auto;height:36vh;background:#111}
            #player-container-id:fullscreen {height:100vh}
            video {width:100%;height:100%;display:block}
            #start {position:fixed;top:42vh;left:25vw;width:50vw;height:15vh}
            ${asset("gestures.css")}
            </style>
            <script>window.testRoute="/watch"; $script</script>
            <div id="player-container-id"><video class="html5-main-video" muted playsinline></video></div>
            <button id="start">Start</button>
            <script>
            const v=document.querySelector("video"), c=document.createElement("canvas");
            const ctx=c.getContext("2d");
            const stream=c.captureStream(12);
            const recorder=new MediaRecorder(stream,{mimeType:"video/webm;codecs=vp8"});
            recorder.ondataavailable=e=>{
                stream.getTracks().forEach(t=>t.stop());
                v.loop=true;
                v.src=URL.createObjectURL(e.data);
            };
            recorder.start();
            setTimeout(()=>recorder.stop(),1700);
            let seeks=0, time=120, held=false, fine=false, frames=0, touching=false;
            // A site long-press recognizer must see the release after our drag.
            v.addEventListener("touchstart",()=>{touching=true},{passive:true});
            for (const type of ["touchend","touchcancel"]) {
                v.addEventListener(type,()=>{touching=false},{passive:true});
            }
            Object.defineProperty(v,"duration",{get:()=>300});
            Object.defineProperty(v,"currentTime",{get:()=>time,set:t=>{time=t;seeks++}});
            document.querySelector("#start").onclick=e=>{v.play();e.target.remove()};
            function paint(){
                ctx.fillStyle=frames++%40<20?"#01758a":"#203774";
                ctx.fillRect(0,0,c.width,c.height);
                if(v.playbackRate===2) held=true;
                if(document.querySelector("#foxsway-hint")?.textContent.includes("Fine")) fine=true;
                requestAnimationFrame(paint);
            }
            paint();
            let last="", lastScroll=0;
            window.addEventListener("scroll",()=>{lastScroll=performance.now()},{passive:true});
            setInterval(()=>{
                const grip=document.querySelector("#foxsway-grip")?.getBoundingClientRect();
                const box=v.getBoundingClientRect();
                const status=JSON.stringify({playing:!v.paused&&!!v.videoWidth,touching,seeks,time:Math.round(time),
                    held,fine,speed:v.playbackRate,full:!!document.fullscreenElement,scroll:scrollY>0 && performance.now()-lastScroll>350,
                    zoom:box.width>innerWidth*1.35,pan:box.left+box.width/2>innerWidth*0.58,
                    resized:!!grip && grip.width>innerWidth*0.65,
                    mini:!!grip && v.matches(":popover-open") && Math.abs(grip.x-box.x)<3 &&
                        Math.abs(grip.width-box.width)<3 && grip.width<innerWidth*0.7,
                    left:!!grip&&grip.left<innerWidth*0.25,expanded:!grip&&!v.hasAttribute("popover")});
                if(v.videoWidth && last!==status){last=status;document.title=status}
            },100);
            </script>
        """.trimIndent()
    }

    @Test fun seekFloatMoveRestoreAndFullscreen() {
        assumeTrue(Build.HARDWARE in setOf("ranchu", "goldfish"))
        val app = compose.activity.application as FoxSwayApplication
        assumeTrue(app.libraryStore.library.value.recent.isEmpty())
        val device = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())
        val state = AtomicReference(JSONObject())
        val service = MusicService.YOUTUBE
        val page = watchPage().toByteArray()
        val tab = compose.runOnUiThread {
            app.gecko.closeInactive()
            app.gecko.tab(service).also { tab ->
                tab.session.navigationDelegate = object : GeckoSession.NavigationDelegate {
                    override fun onLoadRequest(
                        session: GeckoSession, request: GeckoSession.NavigationDelegate.LoadRequest,
                    ): GeckoResult<AllowOrDeny> {
                        if (request.uri == service.url && request.isDirectNavigation) {
                            session.load(GeckoSession.Loader().data(page, "text/html")
                                .flags(GeckoSession.LOAD_FLAGS_BYPASS_LOAD_URI_DELEGATE))
                        }
                        return GeckoResult.deny()
                    }
                }
                tab.session.contentDelegate = object : GeckoSession.ContentDelegate {
                    override fun onTitleChange(session: GeckoSession, title: String?) {
                        if (title?.startsWith("{") == true) state.set(JSONObject(title))
                    }
                }
            }
        }
        fun expect(name: String, check: (JSONObject) -> Boolean) {
            val end = SystemClock.elapsedRealtime() + 10_000
            while (!check(state.get()) && SystemClock.elapsedRealtime() < end) SystemClock.sleep(100)
            Log.i("FoxSwayGestures", "$name ${state.get()}")
            assertTrue("$name ${state.get()}", check(state.get()))
        }
        try {
            compose.onNodeWithText(service.displayName).performScrollTo().performClick()
            compose.waitUntil(90_000) { state.get().has("playing") && !tab.awaitingContent }
            compose.waitForIdle()
            val origin = IntArray(2)
            val (width, height) = compose.runOnUiThread {
                val view = compose.activity.window.decorView.allViews.filterIsInstance<GeckoView>().single()
                view.getLocationOnScreen(origin)
                view.width to view.height
            }
            fun x(p: Int) = origin[0] + width * p / 100
            fun y(p: Int) = origin[1] + height * p / 100
            fun drag(a: Int, b: Int, c: Int, d: Int, steps: Int = 45) {
                assertTrue(device.swipe(x(a), y(b), x(c), y(d), steps))
            }
            fun spread(left: Int, right: Int, endLeft: Int, endRight: Int, row: Int) {
                val view = device.findObject(UiSelector().packageName(compose.activity.packageName))
                assertTrue(view.performTwoPointerGesture(
                    Point(x(left), y(row)), Point(x(right), y(row)),
                    Point(x(endLeft), y(row)), Point(x(endRight), y(row)), 32,
                ))
            }
            SystemClock.sleep(700)
            assertTrue(device.click(x(50), y(49)))
            expect("play") { it.optBoolean("playing") }
            drag(20, 16, 63, 16)
            expect("one forward seek and release") {
                it.optInt("seeks") == 1 && it.optInt("time") in 180..210 && !it.optBoolean("touching")
            }
            drag(80, 28, 20, 9)
            expect("one fine backward seek") { it.optInt("seeks") == 2 && it.optBoolean("fine") && it.optInt("time") < 180 }
            drag(45, 12, 45, 65)
            expect("dock") { it.optBoolean("mini") && !it.optBoolean("left") && it.optBoolean("playing") }
            SystemClock.sleep(350)
            drag(69, 89, 21, 15)
            expect("move") { it.optBoolean("mini") && it.optBoolean("left") }
            SystemClock.sleep(350)
            drag(70, 85, 70, 48)
            expect("feed scroll") { it.optBoolean("scroll") && it.optBoolean("mini") }
            spread(19, 34, 11, 42, 14)
            expect("resize") { it.optBoolean("resized") && it.optBoolean("playing") }
            SystemClock.sleep(350)
            assertTrue(device.click(x(45), y(15)))
            expect("expand") { it.optBoolean("expanded") && it.optBoolean("playing") }
            drag(50, 27, 50, 5)
            expect("fullscreen") { it.optBoolean("full") }
            SystemClock.sleep(600)
            spread(34, 66, 13, 87, 43)
            expect("zoom") { it.optBoolean("zoom") }
            drag(36, 45, 66, 45)
            expect("pan") { it.optBoolean("pan") }
            spread(10, 90, 42, 58, 45)
            expect("reset zoom") { !it.optBoolean("zoom") && !it.optBoolean("pan") }
            drag(50, 23, 50, 76)
            expect("inline") { !it.optBoolean("full") && it.optBoolean("playing") && it.optInt("seeks") == 2 }
            SystemClock.sleep(500)
            // Give Gecko time to dispatch contextmenu, then render the speed feedback.
            drag(50, 17, 50, 17, 170)
            expect("hold restored") {
                it.optBoolean("held") && it.optDouble("speed") == 1.0 && !it.optBoolean("touching")
            }
        } finally {
            compose.runOnUiThread {
                tab.session.navigationDelegate = tab
                tab.session.contentDelegate = tab
                app.gecko.deactivate(tab)
                app.gecko.closeInactive()
            }
            app.libraryStore.clearRecent()
        }
    }
}
