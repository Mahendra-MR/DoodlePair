package com.doodlepair.app.data.remote

import com.doodlepair.app.data.model.NormalizedPoint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class PointCodecTest {

    @Test
    fun `encode then decode returns the same points within precision`() {
        val points = listOf(NormalizedPoint(0.1234f, 0.9876f), NormalizedPoint(0f, 1f))

        val decoded = PointCodec.decode(PointCodec.encode(points))

        assertEquals(points.size, decoded.size)
        points.zip(decoded).forEach { (expected, actual) ->
            assertEquals(expected.x, actual.x, PRECISION)
            assertEquals(expected.y, actual.y, PRECISION)
        }
    }

    @Test
    fun `encode uses a dot decimal separator in any locale`() {
        val originalLocale = Locale.getDefault()
        try {
            Locale.setDefault(Locale.GERMANY)
            assertEquals("0.5000,0.2500", PointCodec.encode(listOf(NormalizedPoint(0.5f, 0.25f))))
        } finally {
            Locale.setDefault(originalLocale)
        }
    }

    @Test
    fun `decode of empty string returns no points`() {
        assertTrue(PointCodec.decode("").isEmpty())
    }

    @Test
    fun `decode skips malformed points and keeps valid ones`() {
        val decoded = PointCodec.decode("0.1,0.2;garbage;0.3;0.4,0.5")

        assertEquals(listOf(NormalizedPoint(0.1f, 0.2f), NormalizedPoint(0.4f, 0.5f)), decoded)
    }

    private companion object {
        const val PRECISION = 0.0001f
    }
}
