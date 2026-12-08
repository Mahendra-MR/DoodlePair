package com.doodlepair.app.data.remote

import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase
import kotlinx.coroutines.tasks.await

/**
 * Seats live at pairs/{code}/members/a and /b. Fixed seats let the database rules cap a pair
 * at two phones, since rules can't count children.
 */
class FirebasePairDataSource(private val database: FirebaseDatabase) : PairDataSource {

    override suspend fun getSeats(pairCode: String): Map<String, String> =
        membersRef(pairCode).get().await().children
            .mapNotNull { seat -> seat.getValue(String::class.java)?.let { seat.key!! to it } }
            .toMap()

    override suspend fun takeSeat(pairCode: String, seat: String, userId: String) {
        membersRef(pairCode).child(seat).setValue(userId).await()
    }

    override suspend fun leaveSeat(pairCode: String, seat: String) {
        membersRef(pairCode).child(seat).removeValue().await()
    }

    private fun membersRef(pairCode: String): DatabaseReference =
        database.getReference(FirebasePaths.PAIRS)
            .child(pairCode)
            .child(FirebasePaths.MEMBERS)
}
