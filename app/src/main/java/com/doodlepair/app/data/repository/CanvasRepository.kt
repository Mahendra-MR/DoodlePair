package com.doodlepair.app.data.repository

import com.doodlepair.app.data.model.CanvasSnapshot
import com.doodlepair.app.data.model.NormalizedPoint
import kotlinx.coroutines.flow.Flow

interface CanvasRepository {

    /** The shared canvas, without this user's own in-progress stroke; empty while unpaired. */
    fun observeCanvas(): Flow<CanvasSnapshot>

    suspend fun addStroke(color: Int, widthRatio: Float, points: List<NormalizedPoint>)

    /** Shows the stroke being drawn on the partner's screen; cheap, call it often. */
    suspend fun updateLiveStroke(color: Int, widthRatio: Float, points: List<NormalizedPoint>)

    suspend fun clearLiveStroke()

    suspend fun addTextNote(text: String, color: Int, position: NormalizedPoint)

    suspend fun eraseItems(strokeIds: Set<String>, noteIds: Set<String>)

    /** Removes this user's most recent stroke or note. Returns false when there was nothing to undo. */
    suspend fun undoLastItem(): Boolean

    suspend fun clearCanvas()
}
