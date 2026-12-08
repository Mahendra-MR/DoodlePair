package com.doodlepair.app.testing

import com.doodlepair.app.data.model.Stroke
import com.doodlepair.app.data.model.TextNote
import com.doodlepair.app.data.remote.AuthorItemIds
import com.doodlepair.app.data.remote.CanvasDataSource
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import java.io.IOException

/** In-memory canvas for one pair; records every write so tests can assert on them. */
class FakeCanvasDataSource : CanvasDataSource {

    val strokes = MutableStateFlow<List<Stroke>>(emptyList())
    val notes = MutableStateFlow<List<TextNote>>(emptyList())
    val liveStrokes = MutableStateFlow<List<Stroke>>(emptyList())

    val addedStrokes = mutableListOf<Pair<String, Stroke>>()
    val addedNotes = mutableListOf<Pair<String, TextNote>>()
    val removals = mutableListOf<Removal>()
    val liveUpdates = mutableListOf<Pair<String, Stroke>>()
    val liveClears = mutableListOf<Pair<String, String>>()
    val clearedCodes = mutableListOf<String>()

    /** How many times observeStrokes fails before it starts working, to test retries. */
    var strokeListenerFailures = 0

    data class Removal(val pairCode: String, val strokeIds: Set<String>, val noteIds: Set<String>)

    override fun observeStrokes(pairCode: String): Flow<List<Stroke>> = flow {
        if (strokeListenerFailures > 0) {
            strokeListenerFailures--
            throw IOException("Listener cancelled")
        }
        emitAll(strokes)
    }

    override fun observeNotes(pairCode: String): Flow<List<TextNote>> = notes

    override fun observeLiveStrokes(pairCode: String): Flow<List<Stroke>> = liveStrokes

    override suspend fun addStroke(pairCode: String, stroke: Stroke) {
        addedStrokes += pairCode to stroke
    }

    override suspend fun addNote(pairCode: String, note: TextNote) {
        addedNotes += pairCode to note
    }

    override suspend fun getItemIdsByAuthor(pairCode: String, authorId: String) = AuthorItemIds(
        strokeIds = strokes.value.filter { it.authorId == authorId }.map { it.id },
        noteIds = notes.value.filter { it.authorId == authorId }.map { it.id },
    )

    override suspend fun removeItems(pairCode: String, strokeIds: Collection<String>, noteIds: Collection<String>) {
        removals += Removal(pairCode, strokeIds.toSet(), noteIds.toSet())
    }

    override suspend fun clearCanvas(pairCode: String) {
        clearedCodes += pairCode
    }

    override fun setLiveStroke(pairCode: String, stroke: Stroke) {
        liveUpdates += pairCode to stroke
    }

    override fun clearLiveStroke(pairCode: String, authorId: String) {
        liveClears += pairCode to authorId
    }
}
