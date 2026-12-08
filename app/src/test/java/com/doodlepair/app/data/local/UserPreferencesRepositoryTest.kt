package com.doodlepair.app.data.local

import com.doodlepair.app.data.model.PenStyle
import com.doodlepair.app.testing.createTestPreferences
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class UserPreferencesRepositoryTest {

    @get:Rule
    val tmpFolder: TemporaryFolder = TemporaryFolder.builder().assureDeletion().build()

    @Test
    fun `a fresh install has no pair and the default pen`() = runTest {
        val preferences = createTestPreferences(tmpFolder, backgroundScope)

        assertNull(preferences.pairCode.first())
        assertEquals(PenStyle.defaultColor, preferences.penColor.first())
        assertEquals(PenStyle.defaultWidth, preferences.penWidth.first())
    }

    @Test
    fun `the pair code is saved and cleared`() = runTest {
        val preferences = createTestPreferences(tmpFolder, backgroundScope)

        preferences.savePairCode("K7QH2M")
        assertEquals("K7QH2M", preferences.pairCode.first())

        preferences.clearPairCode()
        assertNull(preferences.pairCode.first())
    }

    @Test
    fun `pen colour and width are saved`() = runTest {
        val preferences = createTestPreferences(tmpFolder, backgroundScope)

        preferences.savePenColor(PenStyle.colors[2])
        preferences.savePenWidth(PenStyle.widths[0])

        assertEquals(PenStyle.colors[2], preferences.penColor.first())
        assertEquals(PenStyle.widths[0], preferences.penWidth.first())
    }

    @Test
    fun `an unknown saved width falls back to the default`() = runTest {
        val preferences = createTestPreferences(tmpFolder, backgroundScope)

        preferences.savePenWidth(0.5f)

        assertEquals(PenStyle.defaultWidth, preferences.penWidth.first())
    }
}
