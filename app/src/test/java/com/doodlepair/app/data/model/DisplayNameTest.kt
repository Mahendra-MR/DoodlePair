package com.doodlepair.app.data.model

import org.junit.Assert.assertEquals
import org.junit.Test

class DisplayNameTest {

    @Test
    fun `names are trimmed and inner spaces collapsed`() {
        assertEquals("Priya Sharma", DisplayName.normalize("  Priya    Sharma "))
    }

    @Test
    fun `a blank name becomes empty`() {
        assertEquals("", DisplayName.normalize("   "))
    }

    @Test
    fun `long names are capped at the maximum length`() {
        val normalized = DisplayName.normalize("a".repeat(DisplayName.MAX_LENGTH + 5))

        assertEquals(DisplayName.MAX_LENGTH, normalized.length)
    }
}
