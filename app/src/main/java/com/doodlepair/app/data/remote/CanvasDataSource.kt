package com.doodlepair.app.data.remote

import com.doodlepair.app.data.model.Stroke
import com.doodlepair.app.data.model.TextNote
import kotlinx.coroutines.flow.Flow

interface CanvasDataSource {

    fun observeStrokes(pairCode: String): Flow<List<Stroke>>

    fun observeNotes(pairCode: String): Flow<List<TextNote>>

    /** Strokes that are still being drawn, one per author. */
    fun observeLiveStrokes(pairCode: String): Flow<List<Stroke>>

    suspend fun addStroke(pairCode: String, stroke: Stroke)

    suspend fun addNote(pairCode: String, note: TextNote)

    /** Ids of every stroke and note the given user made, for undo. */
    suspend fun getItemIdsByAuthor(pairCode: String, authorId: String): AuthorItemIds

    suspend fun removeItems(pairCode: String, strokeIds: Collection<String>, noteIds: Collection<String>)

    suspend fun clearCanvas(pairCode: String)

    /** Fire-and-forget: called many times a second while drawing. */
    fun setLiveStroke(pairCode: String, stroke: Stroke)

    fun clearLiveStroke(pairCode: String, authorId: String)
}

data class AuthorItemIds(val strokeIds: List<String>, val noteIds: List<String>)
