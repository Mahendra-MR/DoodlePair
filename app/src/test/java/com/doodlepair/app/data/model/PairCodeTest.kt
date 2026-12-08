package com.doodlepair.app.data.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class PairCodeTest {

    @Test
    fun `generated codes are always valid`() {
        val random = Random(seed = 42)
        repeat(1_000) {
            assertTrue(PairCode.isValid(PairCode.generate(random)))
        }
    }

    @Test
    fun `normalize uppercases typed input and limits length`() {
        assertEquals("ABC2", PairCode.normalize("abc2"))
        assertEquals("ABC234", PairCode.normalize("abc2345"))
    }

    @Test
    fun `normalize drops characters a code never contains`() {
        assertEquals("K7QH", PairCode.normalize("K7Q0H1"))
        assertEquals("AB", PairCode.normalize("A-B "))
    }

    @Test
    fun `normalize picks the code out of a pasted share message`() {
        val message = "Let's doodle together! Open Doodle Pair, tap \"I have a code\" and enter K7QH2M"
        assertEquals("K7QH2M", PairCode.normalize(message))
    }

    @Test
    fun `isValid rejects wrong length and ambiguous characters`() {
        assertFalse(PairCode.isValid("ABC23"))
        assertFalse(PairCode.isValid("ABC2345"))
        assertFalse(PairCode.isValid("ABCD0O"))
        assertFalse(PairCode.isValid("ABCD1I"))
        assertTrue(PairCode.isValid("K7QH2M"))
    }
}
