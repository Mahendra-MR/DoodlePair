package com.doodlepair.app.data.remote

import com.doodlepair.app.data.model.Stroke
import com.doodlepair.app.data.model.TextNote
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.Query
import com.google.firebase.database.ValueEventListener
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class FirebaseCanvasDataSource(private val database: FirebaseDatabase) : CanvasDataSource {

    // Push keys sort by creation time, so this keeps the newest strokes, oldest first.
    override fun observeStrokes(pairCode: String): Flow<List<Stroke>> =
        observeList(childRef(pairCode, FirebasePaths.STROKES).orderByKey().limitToLast(MAX_ITEMS)) {
            StrokeMapper.fromSnapshot(it)
        }

    override fun observeNotes(pairCode: String): Flow<List<TextNote>> =
        observeList(childRef(pairCode, FirebasePaths.NOTES).orderByKey().limitToLast(MAX_ITEMS)) {
            TextNoteMapper.fromSnapshot(it)
        }

    override fun observeLiveStrokes(pairCode: String): Flow<List<Stroke>> =
        observeList(childRef(pairCode, FirebasePaths.LIVE)) { StrokeMapper.fromSnapshot(it) }

    override suspend fun addStroke(pairCode: String, stroke: Stroke) {
        childRef(pairCode, FirebasePaths.STROKES).push().setValue(StrokeMapper.toMap(stroke)).await()
    }

    override suspend fun addNote(pairCode: String, note: TextNote) {
        childRef(pairCode, FirebasePaths.NOTES).push().setValue(TextNoteMapper.toMap(note)).await()
    }

    override suspend fun getItemIdsByAuthor(pairCode: String, authorId: String): AuthorItemIds {
        val strokeIds = childRef(pairCode, FirebasePaths.STROKES).get().await().keysByAuthor(authorId)
        val noteIds = childRef(pairCode, FirebasePaths.NOTES).get().await().keysByAuthor(authorId)
        return AuthorItemIds(strokeIds, noteIds)
    }

    override suspend fun removeItems(pairCode: String, strokeIds: Collection<String>, noteIds: Collection<String>) {
        val updates = strokeIds.associate { "${FirebasePaths.STROKES}/$it" to null } +
            noteIds.associate { "${FirebasePaths.NOTES}/$it" to null }
        if (updates.isNotEmpty()) pairRef(pairCode).updateChildren(updates).await()
    }

    override suspend fun clearCanvas(pairCode: String) {
        pairRef(pairCode).updateChildren(mapOf(FirebasePaths.STROKES to null, FirebasePaths.NOTES to null)).await()
    }

    /**
     * Writes the in-progress stroke without waiting for the server: updates are frequent and
     * Firebase sends queued writes in order. The node is also removed if the app disconnects.
     */
    override fun setLiveStroke(pairCode: String, stroke: Stroke) {
        val ref = liveRef(pairCode, stroke.authorId)
        ref.onDisconnect().removeValue()
        ref.setValue(StrokeMapper.toMap(stroke))
    }

    override fun clearLiveStroke(pairCode: String, authorId: String) {
        liveRef(pairCode, authorId).removeValue()
    }

    private fun <T : Any> observeList(query: Query, map: (DataSnapshot) -> T?): Flow<List<T>> = callbackFlow {
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                trySend(snapshot.children.mapNotNull(map))
            }

            override fun onCancelled(error: DatabaseError) {
                close(error.toException())
            }
        }
        query.addValueEventListener(listener)
        awaitClose { query.removeEventListener(listener) }
    }

    private fun DataSnapshot.keysByAuthor(authorId: String): List<String> =
        children.filter { it.child(AUTHOR_ID).getValue(String::class.java) == authorId }.mapNotNull { it.key }

    private fun pairRef(pairCode: String): DatabaseReference =
        database.getReference(FirebasePaths.PAIRS).child(pairCode)

    private fun childRef(pairCode: String, child: String): DatabaseReference = pairRef(pairCode).child(child)

    private fun liveRef(pairCode: String, authorId: String): DatabaseReference =
        childRef(pairCode, FirebasePaths.LIVE).child(authorId)

    private companion object {
        // Caps memory and redraw cost on long-lived canvases.
        const val MAX_ITEMS = 500
        const val AUTHOR_ID = "authorId"
    }
}
