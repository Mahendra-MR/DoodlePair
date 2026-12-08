package com.doodlepair.app.testing

import com.doodlepair.app.data.model.CanvasSnapshot
import com.doodlepair.app.data.model.NormalizedPoint
import com.doodlepair.app.data.repository.CanvasRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

/** Records calls; set [error] to make the next write fail. */
class FakeCanvasRepository : CanvasRepository {

    val snapshot = MutableStateFlow(CanvasSnapshot.EMPTY)
    var error: Exception? = null

    data class AddedNote(val text: String, val color: Int, val position: NormalizedPoint)

    val addedNotes = mutableListOf<AddedNote>()
    var clearCount = 0

    override fun observeCanvas(): Flow<CanvasSnapshot> = snapshot

    override suspend fun addStroke(color: Int, widthRatio: Float, points: List<NormalizedPoint>) = failIfSet()

    override suspend fun updateLiveStroke(color: Int, widthRatio: Float, points: List<NormalizedPoint>) = Unit

    override suspend fun clearLiveStroke() = Unit

    override suspend fun addTextNote(text: String, color: Int, position: NormalizedPoint) {
        failIfSet()
        addedNotes += AddedNote(text, color, position)
    }

    override suspend fun eraseItems(strokeIds: Set<String>, noteIds: Set<String>) = failIfSet()

    override suspend fun undoLastItem(): Boolean {
        failIfSet()
        return true
    }

    override suspend fun clearCanvas() {
        failIfSet()
        clearCount++
    }

    private fun failIfSet() {
        error?.let { throw it }
    }
}
