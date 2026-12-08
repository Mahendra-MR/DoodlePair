package com.doodlepair.app.data.remote

import com.doodlepair.app.data.model.Presence
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ServerValue
import com.google.firebase.database.ValueEventListener
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

/**
 * Seats live at pairs/{code}/members/a and /b. Fixed seats let the database rules cap a pair
 * at two phones, since rules can't count children. Names and presence are keyed by user id.
 */
class FirebasePairDataSource(private val database: FirebaseDatabase) : PairDataSource {

    override suspend fun getSeats(pairCode: String): Map<String, String> =
        membersRef(pairCode).get().await().toStringMap()

    override fun observeSeats(pairCode: String): Flow<Map<String, String>> =
        observeStringMap(membersRef(pairCode))

    override suspend fun takeSeat(pairCode: String, seat: String, userId: String) {
        membersRef(pairCode).child(seat).setValue(userId).await()
    }

    override suspend fun leaveSeat(pairCode: String, seat: String) {
        membersRef(pairCode).child(seat).removeValue().await()
    }

    override fun observeNames(pairCode: String): Flow<Map<String, String>> =
        observeStringMap(namesRef(pairCode))

    override suspend fun setName(pairCode: String, userId: String, name: String?) {
        val ref = namesRef(pairCode).child(userId)
        if (name == null) ref.removeValue().await() else ref.setValue(name).await()
    }

    override fun observePresence(pairCode: String): Flow<Map<String, Presence>> =
        observeValue(presenceRef(pairCode)) { snapshot ->
            snapshot.children.mapNotNull { child ->
                val userId = child.key ?: return@mapNotNull null
                val isOnline = child.child(FirebasePaths.ONLINE).getValue(Boolean::class.java) ?: false
                userId to Presence(isOnline, child.child(FirebasePaths.LAST_SEEN).getValue(Long::class.java))
            }.toMap()
        }

    override suspend fun trackPresence(pairCode: String, userId: String) {
        val ref = presenceRef(pairCode).child(userId)
        observeValue(database.getReference(FirebasePaths.INFO_CONNECTED)) { it.getValue(Boolean::class.java) == true }
            .collect { isConnected ->
                if (!isConnected) return@collect
                // Register the offline write first, so a drop right after going online is still recorded.
                ref.onDisconnect().setValue(presenceValue(isOnline = false)).await()
                ref.setValue(presenceValue(isOnline = true)).await()
            }
    }

    override suspend fun removePresence(pairCode: String, userId: String) {
        val ref = presenceRef(pairCode).child(userId)
        ref.onDisconnect().cancel().await()
        ref.removeValue().await()
    }

    private fun presenceValue(isOnline: Boolean): Map<String, Any> =
        mapOf(FirebasePaths.ONLINE to isOnline, FirebasePaths.LAST_SEEN to ServerValue.TIMESTAMP)

    private fun observeStringMap(ref: DatabaseReference): Flow<Map<String, String>> =
        observeValue(ref) { it.toStringMap() }

    private fun <T> observeValue(ref: DatabaseReference, map: (DataSnapshot) -> T): Flow<T> = callbackFlow {
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                trySend(map(snapshot))
            }

            override fun onCancelled(error: DatabaseError) {
                close(error.toException())
            }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    private fun DataSnapshot.toStringMap(): Map<String, String> =
        children.mapNotNull { child ->
            val key = child.key ?: return@mapNotNull null
            child.getValue(String::class.java)?.let { key to it }
        }.toMap()

    private fun pairRef(pairCode: String): DatabaseReference =
        database.getReference(FirebasePaths.PAIRS).child(pairCode)

    private fun membersRef(pairCode: String): DatabaseReference = pairRef(pairCode).child(FirebasePaths.MEMBERS)

    private fun namesRef(pairCode: String): DatabaseReference = pairRef(pairCode).child(FirebasePaths.NAMES)

    private fun presenceRef(pairCode: String): DatabaseReference = pairRef(pairCode).child(FirebasePaths.PRESENCE)
}
