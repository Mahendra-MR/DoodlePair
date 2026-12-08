package com.doodlepair.app.wallpaper

import kotlin.math.hypot

/** Recognises two taps close together in time and place; plain Kotlin so it can be unit tested. */
class DoubleTapDetector(
    private val timeoutMillis: Long,
    private val slopPx: Float,
) {

    private var lastTapTime = NO_TAP
    private var lastX = 0f
    private var lastY = 0f

    /** Returns true when this tap completes a double tap. */
    fun onTap(x: Float, y: Float, timeMillis: Long): Boolean {
        val isDoubleTap = lastTapTime != NO_TAP &&
            timeMillis - lastTapTime <= timeoutMillis &&
            hypot(x - lastX, y - lastY) <= slopPx
        // A completed double tap resets, so a third quick tap starts a new pair.
        lastTapTime = if (isDoubleTap) NO_TAP else timeMillis
        lastX = x
        lastY = y
        return isDoubleTap
    }

    private companion object {
        const val NO_TAP = -1L
    }
}
