package com.doodlepair.app.data.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PenStyleTest {

    @Test
    fun `the default colour and width are among the choices`() {
        assertTrue(PenStyle.defaultColor in PenStyle.colors)
        assertTrue(PenStyle.defaultWidth in PenStyle.widths)
    }

    @Test
    fun `pen colours are all different`() {
        assertEquals(PenStyle.colors.size, PenStyle.colors.toSet().size)
    }

    @Test
    fun `widths go from thin to bold`() {
        assertEquals(PenStyle.widths.sorted(), PenStyle.widths)
    }

    @Test
    fun `the width button cycles thin, medium, bold and back to thin`() {
        val (thin, medium, bold) = PenStyle.widths

        assertEquals(medium, PenStyle.nextWidth(thin))
        assertEquals(bold, PenStyle.nextWidth(medium))
        assertEquals(thin, PenStyle.nextWidth(bold))
    }

    @Test
    fun `an unknown width moves to the first width`() {
        assertEquals(PenStyle.widths.first(), PenStyle.nextWidth(0.5f))
    }
}
