package com.example.foxsway.ui.components

import android.view.InputDevice
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration

/**
 * A full-screen, untransformed player has no scrollable Compose parent. Once it owns a
 * drag, send subsequent single-finger moves straight to that view, including batched
 * samples. Android and Compose still see the down, slop crossing, pointer changes and
 * terminal events. They keep their original hit test and handle taps and pinch zoom.
 */
internal class PlayerDragDispatcher {
    private var target: View? = null
    private var downTime = 0L
    private var deviceId = 0
    private var startX = 0f
    private var startY = 0f
    private var slopSquared = 0f
    var dragging = false
        private set
    private val origin = IntArray(2)

    // Called only by the player after Gecko accepted the event through normal dispatch.
    fun accepted(view: View, event: MotionEvent) {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                if (!event.isFromSource(InputDevice.SOURCE_TOUCHSCREEN) ||
                    event.getToolType(0) != MotionEvent.TOOL_TYPE_FINGER
                ) return
                target = view
                downTime = event.downTime
                deviceId = event.deviceId
                startX = event.x
                startY = event.y
                val slop = ViewConfiguration.get(view.context).scaledTouchSlop.toFloat()
                slopSquared = slop * slop
                dragging = false
            }
            MotionEvent.ACTION_MOVE -> if (target === view && !dragging) {
                val dx = event.x - startX
                val dy = event.y - startY
                dragging = dx * dx + dy * dy > slopSquared
            }
            else -> release(view)
        }
    }

    fun release(view: View) {
        if (target === view) reset()
    }

    fun reset() {
        target = null
        dragging = false
    }

    fun dispatchMove(event: MotionEvent): Boolean {
        val view = target ?: return false
        if (event.actionMasked != MotionEvent.ACTION_MOVE || event.pointerCount != 1 ||
            !event.isFromSource(InputDevice.SOURCE_TOUCHSCREEN) ||
            event.downTime != downTime || event.deviceId != deviceId ||
            !view.isShown || !view.hasWindowFocus()
        ) {
            reset()
            return false
        }
        if (!dragging) return false

        // Insets, keyboard and fullscreen changes can move the view mid-gesture.
        view.getLocationInWindow(origin)
        val x = origin[0].toFloat()
        val y = origin[1].toFloat()
        event.offsetLocation(-x, -y)
        return try {
            // A refusal ends this route. Do not deliver the same move twice.
            if (!view.dispatchTouchEvent(event)) reset()
            true
        } finally {
            event.offsetLocation(x, y)
        }
    }
}
