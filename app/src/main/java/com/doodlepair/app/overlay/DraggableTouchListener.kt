package com.doodlepair.app.overlay

import android.annotation.SuppressLint
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowManager
import kotlin.math.hypot

/** Lets a floating window be dragged; a touch that doesn't move counts as a click. */
class DraggableTouchListener(
    private val windowManager: WindowManager,
    private val layoutParams: WindowManager.LayoutParams,
) : View.OnTouchListener {

    private var startWindowX = 0
    private var startWindowY = 0
    private var startTouchX = 0f
    private var startTouchY = 0f
    private var isDragging = false

    @SuppressLint("ClickableViewAccessibility") // Clicks are forwarded through performClick().
    override fun onTouch(view: View, event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> startTouch(event)
            MotionEvent.ACTION_MOVE -> moveWindow(view, event)
            MotionEvent.ACTION_UP -> if (!isDragging) view.performClick()
        }
        return true
    }

    private fun startTouch(event: MotionEvent) {
        startWindowX = layoutParams.x
        startWindowY = layoutParams.y
        startTouchX = event.rawX
        startTouchY = event.rawY
        isDragging = false
    }

    private fun moveWindow(view: View, event: MotionEvent) {
        val deltaX = event.rawX - startTouchX
        val deltaY = event.rawY - startTouchY
        if (!isDragging) {
            val touchSlop = ViewConfiguration.get(view.context).scaledTouchSlop
            isDragging = hypot(deltaX, deltaY) > touchSlop
        }
        if (isDragging) {
            layoutParams.x = startWindowX + deltaX.toInt()
            layoutParams.y = startWindowY + deltaY.toInt()
            windowManager.updateViewLayout(view, layoutParams)
        }
    }
}
