package com.doodlepair.app.data.repository

import com.doodlepair.app.data.model.CanvasSnapshot
import com.doodlepair.app.data.model.NormalizedPoint
import com.doodlepair.app.data.model.Stroke
import com.doodlepair.app.data.model.TextNote
import com.doodlepair.app.testing.FakeAuthDataSource
import com.doodlepair.app.testing.FakeAuthDataSource.Companion.ME
import com.doodlepair.app.testing.FakeAuthDataSource.Companion.PARTNER
import com.doodlepair.app.testing.FakeCanvasDataSource
import com.doodlepair.app.testing.FakeCanvasDataSource.Removal
import com.doodlepair.app.testing.FakeCrashReporter
import com.doodlepair.app.testing.FakePairingRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DefaultCanvasRepositoryTest {

    private val canvasDataSource = FakeCanvasDataSource()
    private val pairingRepository = FakePairingRepository(initialCode = CODE)
    private val crashReporter = FakeCrashReporter()

    private val repository = DefaultCanvasRepository(
        authDataSource = FakeAuthDataSource(),
        canvasDataSource = canvasDataSource,
        pairingRepository = pairingRepository,
        crashReporter = crashReporter,
    )

    @Test
    fun `the canvas is empty while unpaired`() = runTest {
        pairingRepository.pairCode.value = null

        assertEquals(CanvasSnapshot.EMPTY, repository.observeCanvas().first())
    }

    @Test
    fun `the canvas combines strokes, notes and only the partner's live stroke`() = runTest {
        val stroke = stroke("s1", ME)
        val note = note("n1", PARTNER)
        canvasDataSource.strokes.value = listOf(stroke)
        canvasDataSource.notes.value = listOf(note)
        canvasDataSource.liveStrokes.value = listOf(stroke(ME, ME), stroke(PARTNER, PARTNER))

        val snapshot = repository.observeCanvas().first()

        assertEquals(listOf(stroke), snapshot.strokes)
        assertEquals(listOf(note), snapshot.notes)
        assertEquals(listOf(PARTNER), snapshot.liveStrokes.map { it.authorId })
    }

    @Test
    fun `a failed listener is retried and leaves a breadcrumb`() = runTest {
        canvasDataSource.strokeListenerFailures = 1
        canvasDataSource.strokes.value = listOf(stroke("s1", ME))

        val snapshot = repository.observeCanvas().first()

        assertEquals(1, snapshot.strokes.size)
        assertEquals(1, crashReporter.breadcrumbs.size)
    }

    @Test
    fun `a new stroke is saved under the current user`() = runTest {
        repository.addStroke(COLOR, WIDTH, POINTS)

        val (code, stroke) = canvasDataSource.addedStrokes.single()
        assertEquals(CODE, code)
        assertEquals(ME, stroke.authorId)
        assertEquals(POINTS, stroke.points)
        assertEquals(WIDTH, stroke.widthRatio)
    }

    @Test
    fun `nothing is saved while unpaired`() = runTest {
        pairingRepository.pairCode.value = null

        repository.addStroke(COLOR, WIDTH, POINTS)
        repository.addTextNote("hi", COLOR, POINTS.first())
        repository.clearCanvas()

        assertTrue(canvasDataSource.addedStrokes.isEmpty())
        assertTrue(canvasDataSource.addedNotes.isEmpty())
        assertTrue(canvasDataSource.clearedCodes.isEmpty())
    }

    @Test
    fun `text notes are trimmed and capped at the maximum length`() = runTest {
        val longText = "  " + "a".repeat(TextNote.MAX_LENGTH + 20) + "  "

        repository.addTextNote(longText, COLOR, NormalizedPoint(0.3f, 0.4f))

        val note = canvasDataSource.addedNotes.single().second
        assertEquals(TextNote.MAX_LENGTH, note.text.length)
        assertEquals(ME, note.authorId)
        assertEquals(NormalizedPoint(0.3f, 0.4f), note.position)
    }

    @Test
    fun `the live stroke is written under the user's own id and cleared afterwards`() = runTest {
        repository.updateLiveStroke(COLOR, WIDTH, POINTS)
        repository.clearLiveStroke()

        val (code, live) = canvasDataSource.liveUpdates.single()
        assertEquals(CODE, code)
        assertEquals(ME, live.id)
        assertEquals(ME, live.authorId)
        assertEquals(listOf(CODE to ME), canvasDataSource.liveClears)
    }

    @Test
    fun `undo removes your newest stroke when it is newer than your newest note`() = runTest {
        canvasDataSource.strokes.value = listOf(stroke("-K001", ME), stroke("-K003", ME))
        canvasDataSource.notes.value = listOf(note("-K002", ME))

        assertTrue(repository.undoLastItem())

        assertEquals(Removal(CODE, setOf("-K003"), emptySet()), canvasDataSource.removals.single())
    }

    @Test
    fun `undo removes your newest note when it is newer than your strokes`() = runTest {
        canvasDataSource.strokes.value = listOf(stroke("-K001", ME))
        canvasDataSource.notes.value = listOf(note("-K002", ME))

        assertTrue(repository.undoLastItem())

        assertEquals(Removal(CODE, emptySet(), setOf("-K002")), canvasDataSource.removals.single())
    }

    @Test
    fun `undo never removes the partner's items`() = runTest {
        canvasDataSource.strokes.value = listOf(stroke("-K001", ME), stroke("-K009", PARTNER))

        repository.undoLastItem()

        assertEquals(setOf("-K001"), canvasDataSource.removals.single().strokeIds)
    }

    @Test
    fun `undo with nothing of yours on the canvas does nothing`() = runTest {
        canvasDataSource.strokes.value = listOf(stroke("-K001", PARTNER))

        assertFalse(repository.undoLastItem())
        assertTrue(canvasDataSource.removals.isEmpty())
    }

    @Test
    fun `erasing removes the given strokes and notes together`() = runTest {
        repository.eraseItems(setOf("s1", "s2"), setOf("n1"))

        assertEquals(Removal(CODE, setOf("s1", "s2"), setOf("n1")), canvasDataSource.removals.single())
    }

    @Test
    fun `clearing empties the current pair's canvas`() = runTest {
        repository.clearCanvas()

        assertEquals(listOf(CODE), canvasDataSource.clearedCodes)
    }

    private fun stroke(id: String, authorId: String) = Stroke(id, authorId, COLOR, WIDTH, POINTS)

    private fun note(id: String, authorId: String) =
        TextNote(id, authorId, COLOR, "hi", NormalizedPoint(0.5f, 0.5f), TextNote.DEFAULT_SIZE_RATIO)

    private companion object {
        const val CODE = "K7QH2M"
        const val COLOR = 0xFFFF6B57.toInt()
        const val WIDTH = 0.012f
        val POINTS = listOf(NormalizedPoint(0.1f, 0.2f), NormalizedPoint(0.3f, 0.4f))
    }
}
