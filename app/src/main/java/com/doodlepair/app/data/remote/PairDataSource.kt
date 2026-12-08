package com.doodlepair.app.data.remote

import com.doodlepair.app.data.model.Presence
import kotlinx.coroutines.flow.Flow

/** A pair has two seats, each holding the user id of the phone sitting in it, plus optional names. */
interface PairDataSource {

    /** Occupied seats as seat to user id. */
    suspend fun getSeats(pairCode: String): Map<String, String>

    fun observeSeats(pairCode: String): Flow<Map<String, String>>

    suspend fun takeSeat(pairCode: String, seat: String, userId: String)

    suspend fun leaveSeat(pairCode: String, seat: String)

    /** Display names as user id to name. */
    fun observeNames(pairCode: String): Flow<Map<String, String>>

    /** Sets this user's name in the pair, or removes it when [name] is null. */
    suspend fun setName(pairCode: String, userId: String, name: String?)

    /** Presence as user id to presence. */
    fun observePresence(pairCode: String): Flow<Map<String, Presence>>

    /**
     * Marks this user online whenever the phone is connected, and lets the server mark it offline
     * when the connection drops. Runs until cancelled.
     */
    suspend fun trackPresence(pairCode: String, userId: String)

    suspend fun removePresence(pairCode: String, userId: String)

    companion object {
        val SEATS = listOf("a", "b")
    }
}
