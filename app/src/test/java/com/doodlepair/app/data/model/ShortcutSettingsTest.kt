package com.doodlepair.app.data.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ShortcutSettingsTest {

    @Test
    fun `unset options use their defaults`() {
        val settings = ShortcutSettings()

        ShortcutOption.entries.forEach { assertEquals(it.enabledByDefault, settings.isEnabled(it)) }
    }

    @Test
    fun `screens stay clean by default`() {
        val settings = ShortcutSettings()

        assertFalse(settings.isEnabled(ShortcutOption.FloatingPen))
        assertTrue(settings.isEnabled(ShortcutOption.DoubleTapHome))
        assertTrue(settings.isEnabled(ShortcutOption.BackToFinish))
    }

    @Test
    fun `saved choices override the defaults`() {
        val settings = ShortcutSettings(mapOf(ShortcutOption.FloatingPen to true, ShortcutOption.DoubleTapHome to false))

        assertTrue(settings.isEnabled(ShortcutOption.FloatingPen))
        assertFalse(settings.isEnabled(ShortcutOption.DoubleTapHome))
    }

    @Test
    fun `storage keys are unique`() {
        assertEquals(ShortcutOption.entries.size, ShortcutOption.entries.map { it.key }.toSet().size)
    }
}
