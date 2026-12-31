package com.example.foxsway

import android.os.Build
import android.os.SystemClock
import android.view.InputDevice
import android.view.MotionEvent
import android.view.View
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.foxsway.ui.components.PlayerDragDispatcher
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class PlayerDragDispatcherTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test fun onlyOwnedMovesBypassComposeAndKeepTheirCoordinatesAndHistory() {
        val router = PlayerDragDispatcher()
        var calls = 0
        val player = object : View(compose.activity) {
            override fun dispatchTouchEvent(event: MotionEvent): Boolean {
                calls++
                assertEquals(1, event.historySize)
                assertEquals(54f, event.getHistoricalY(0), 0.01f)
                assertEquals(40f, event.x, 0.01f)
                assertEquals(60f, event.y, 0.01f)
                return true
            }
        }
        compose.setContent {
            AndroidView(factory = { player }, modifier = Modifier.fillMaxSize().padding(16.dp))
        }
        compose.waitUntil(10_000) { compose.runOnUiThread { player.hasWindowFocus() && player.width > 0 } }
        compose.runOnUiThread {
            if (Build.VERSION.SDK_INT >= 35) player.requestedFrameRate = 30f
            fun checkRate(dragging: Boolean) {
                if (Build.VERSION.SDK_INT >= 35) {
                    val expected = if (dragging) View.REQUESTED_FRAME_RATE_CATEGORY_HIGH else 30f
                    assertEquals(expected, player.requestedFrameRate, 0f)
                }
            }
            val origin = IntArray(2)
            player.getLocationInWindow(origin)
            val time = SystemClock.uptimeMillis()
            val finger = MotionEvent.PointerProperties().apply { id = 0; toolType = MotionEvent.TOOL_TYPE_FINGER }
            val point = MotionEvent.PointerCoords().apply { x = 40f; y = 180f }
            val down = MotionEvent.obtain(time, time, MotionEvent.ACTION_DOWN, 1, arrayOf(finger),
                arrayOf(point), 0, 0, 1f, 1f, 0, 0, InputDevice.SOURCE_TOUCHSCREEN, 0)
            val crossing = MotionEvent.obtain(down).apply {
                action = MotionEvent.ACTION_MOVE
                setLocation(40f, 80f)
            }
            val move = MotionEvent.obtain(crossing).apply {
                setLocation(40f, 54f)
                addBatch(time + 8, 40f, 60f, 1f, 1f, 0)
                offsetLocation(origin[0].toFloat(), origin[1].toFloat())
            }
            val end = MotionEvent.obtain(down)
            try {
                assertFalse(router.dispatchMove(move))
                router.accepted(player, down)
                assertFalse(router.dispatchMove(crossing))
                checkRate(false)
                router.accepted(player, crossing)
                assertTrue(router.dispatchMove(move))
                checkRate(true)
                assertEquals(origin[0] + 40f, move.x, 0.01f)
                assertEquals(origin[1] + 60f, move.y, 0.01f)
                assertEquals(origin[1] + 54f, move.getHistoricalY(0), 0.01f)

                for (action in listOf(MotionEvent.ACTION_POINTER_DOWN, MotionEvent.ACTION_CANCEL, MotionEvent.ACTION_UP)) {
                    router.accepted(player, down)
                    router.accepted(player, crossing)
                    end.action = action
                    assertFalse(router.dispatchMove(end))
                    checkRate(false)
                    assertFalse(router.dispatchMove(move))
                }
                router.accepted(player, down)
                router.accepted(player, crossing)
                router.release(player)
                checkRate(false)
                assertFalse(router.dispatchMove(move))
                assertEquals(1, calls)
            } finally {
                down.recycle()
                crossing.recycle()
                move.recycle()
                end.recycle()
            }
        }
    }
}
