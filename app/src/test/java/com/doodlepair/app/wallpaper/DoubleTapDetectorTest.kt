package com.doodlepair.app.wallpaper

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DoubleTapDetectorTest {

    private val detector = DoubleTapDetector(timeoutMillis = 300, slopPx = 50f)

    @Test
    fun `two quick taps in the same spot are a double tap`() {
        assertFalse(detector.onTap(100f, 100f, timeMillis = 1_000))
        assertTrue(detector.onTap(110f, 105f, timeMillis = 1_200))
    }

    @Test
    fun `taps too far apart in time are not a double tap`() {
        detector.onTap(100f, 100f, timeMillis = 1_000)

        assertFalse(detector.onTap(100f, 100f, timeMillis = 1_400))
    }

    @Test
    fun `taps too far apart on screen are not a double tap`() {
        detector.onTap(100f, 100f, timeMillis = 1_000)

        assertFalse(detector.onTap(400f, 100f, timeMillis = 1_100))
    }

    @Test
    fun `a third quick tap starts a new double tap instead of firing again`() {
        detector.onTap(100f, 100f, timeMillis = 1_000)
        assertTrue(detector.onTap(100f, 100f, timeMillis = 1_100))

        assertFalse(detector.onTap(100f, 100f, timeMillis = 1_200))
        assertTrue(detector.onTap(100f, 100f, timeMillis = 1_300))
    }

    @Test
    fun `a single tap never fires`() {
        assertFalse(detector.onTap(100f, 100f, timeMillis = 0))
    }
}
