package com.doodlepair.app.data.model

import org.junit.Assert.assertEquals
import org.junit.Test

class FadeTest {

    private val lifetime = 1_000L
    private val created = 10_000L

    @Test
    fun `never fading keeps everything fully visible`() {
        assertEquals(1f, Fade.alpha(createdAt = created, now = created + 1_000_000, lifetimeMillis = null))
    }

    @Test
    fun `an item without a server time yet is fully visible`() {
        assertEquals(1f, Fade.alpha(createdAt = null, now = created, lifetimeMillis = lifetime))
    }

    @Test
    fun `fully visible for the first three quarters of its life`() {
        assertEquals(1f, Fade.alpha(created, now = created + 750, lifetimeMillis = lifetime))
    }

    @Test
    fun `fades through the last quarter`() {
        assertEquals(0.5f, Fade.alpha(created, now = created + 875, lifetimeMillis = lifetime), 0.001f)
    }

    @Test
    fun `gone once its lifetime is over`() {
        assertEquals(0f, Fade.alpha(created, now = created + 1_000, lifetimeMillis = lifetime))
        assertEquals(0f, Fade.alpha(created, now = created + 5_000, lifetimeMillis = lifetime))
    }

    @Test
    fun `a server time slightly ahead of this phone's clock counts as brand new`() {
        assertEquals(1f, Fade.alpha(created, now = created - 500, lifetimeMillis = lifetime))
    }

    @Test
    fun `stored keys map back to options, unknown ones to the default`() {
        FadeOption.entries.forEach { assertEquals(it, FadeOption.fromKey(it.key)) }
        WallpaperBackground.entries.forEach { assertEquals(it, WallpaperBackground.fromKey(it.key)) }
        assertEquals(FadeOption.default, FadeOption.fromKey("bogus"))
        assertEquals(WallpaperBackground.default, WallpaperBackground.fromKey(null))
    }
}
