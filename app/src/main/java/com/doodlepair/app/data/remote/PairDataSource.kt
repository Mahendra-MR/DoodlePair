package com.doodlepair.app.data.remote

/** A pair has two seats, each holding the user id of the phone sitting in it. */
interface PairDataSource {

    /** Occupied seats as seat to user id. */
    suspend fun getSeats(pairCode: String): Map<String, String>

    suspend fun takeSeat(pairCode: String, seat: String, userId: String)

    suspend fun leaveSeat(pairCode: String, seat: String)

    companion object {
        val SEATS = listOf("a", "b")
    }
}
