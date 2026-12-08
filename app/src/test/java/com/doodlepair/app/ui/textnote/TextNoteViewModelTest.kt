package com.doodlepair.app.ui.textnote

import androidx.lifecycle.SavedStateHandle
import com.doodlepair.app.R
import com.doodlepair.app.analytics.AnalyticsEvent
import com.doodlepair.app.data.model.NormalizedPoint
import com.doodlepair.app.data.model.PenStyle
import com.doodlepair.app.data.model.QuickReactions
import com.doodlepair.app.data.model.TextNote
import com.doodlepair.app.testing.FakeAnalyticsTracker
import com.doodlepair.app.testing.FakeCanvasRepository
import com.doodlepair.app.testing.FakeCrashReporter
import com.doodlepair.app.testing.MainDispatcherRule
import com.doodlepair.app.testing.createTestPreferences
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class TextNoteViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @get:Rule
    val tmpFolder: TemporaryFolder = TemporaryFolder.builder().assureDeletion().build()

    private val canvasRepository = FakeCanvasRepository()
    private val analytics = FakeAnalyticsTracker()
    private val crashReporter = FakeCrashReporter()

    private suspend fun TestScope.createViewModel(
        extras: Map<String, Any> = mapOf(TextNoteActivity.EXTRA_X to 0.25f, TextNoteActivity.EXTRA_Y to 0.75f),
        penColor: Int = PenStyle.colors[3],
    ): TextNoteViewModel {
        val preferences = createTestPreferences(tmpFolder, backgroundScope)
        preferences.savePenColor(penColor)
        return TextNoteViewModel(SavedStateHandle(extras), canvasRepository, preferences, analytics, crashReporter)
    }

    @Test
    fun `blank text can't be sent`() = runTest {
        val viewModel = createViewModel()

        viewModel.onTextChange("   ")

        assertFalse(viewModel.uiState.value.canSend)
    }

    @Test
    fun `text is capped at the maximum length`() = runTest {
        val viewModel = createViewModel()

        viewModel.onTextChange("a".repeat(TextNote.MAX_LENGTH + 10))

        assertEquals(TextNote.MAX_LENGTH, viewModel.uiState.value.text.length)
    }

    @Test
    fun `sending adds the trimmed text where you tapped, in your pen colour`() = runTest {
        val viewModel = createViewModel()
        viewModel.onTextChange("  Miss you  ")

        viewModel.onSend()
        advanceUntilIdle()

        val note = canvasRepository.addedNotes.single()
        assertEquals("Miss you", note.text)
        assertEquals(PenStyle.colors[3], note.color)
        assertEquals(NormalizedPoint(0.25f, 0.75f), note.position)
        assertTrue(viewModel.uiState.value.isSent)
        assertEquals(AnalyticsEvent.TextNoteAdded(length = 8), analytics.events.single())
    }

    @Test
    fun `a quick reaction is sent in one tap`() = runTest {
        val viewModel = createViewModel()

        viewModel.onSendQuick(reactionIndex = 3)
        advanceUntilIdle()

        assertEquals(QuickReactions.all[3], canvasRepository.addedNotes.single().text)
        assertTrue(viewModel.uiState.value.isSent)
        assertEquals(AnalyticsEvent.QuickReactionSent(reactionIndex = 3), analytics.events.single())
    }

    @Test
    fun `an unknown quick reaction is ignored`() = runTest {
        val viewModel = createViewModel()

        viewModel.onSendQuick(reactionIndex = QuickReactions.all.size)
        advanceUntilIdle()

        assertTrue(canvasRepository.addedNotes.isEmpty())
    }

    @Test
    fun `without a tap position the text goes in the centre`() = runTest {
        val viewModel = createViewModel(extras = emptyMap())
        viewModel.onTextChange("Hi")

        viewModel.onSend()
        advanceUntilIdle()

        assertEquals(NormalizedPoint(0.5f, 0.5f), canvasRepository.addedNotes.single().position)
    }

    @Test
    fun `a failed send keeps the text, shows an error and is reported`() = runTest {
        canvasRepository.error = IOException("offline")
        val viewModel = createViewModel()
        viewModel.onTextChange("Hi")

        viewModel.onSend()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(R.string.error_text_note_failed, state.errorMessage)
        assertEquals("Hi", state.text)
        assertFalse(state.isSent)
        assertFalse(state.isSending)
        assertEquals(1, crashReporter.nonFatals.size)
    }

    @Test
    fun `typing again clears the error`() = runTest {
        canvasRepository.error = IOException("offline")
        val viewModel = createViewModel()
        viewModel.onTextChange("Hi")
        viewModel.onSend()
        advanceUntilIdle()

        viewModel.onTextChange("Hi!")

        assertNull(viewModel.uiState.value.errorMessage)
    }
}
