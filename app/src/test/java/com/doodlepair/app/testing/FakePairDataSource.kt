package com.doodlepair.app.testing

import com.doodlepair.app.data.remote.PairDataSource

/** In-memory seats per pair code; set [error] to make every call fail. */
class FakePairDataSource : PairDataSource {

    val seatsByCode = mutableMapOf<String, MutableMap<String, String>>()
    var error: Exception? = null

    override suspend fun getSeats(pairCode: String): Map<String, String> {
        error?.let { throw it }
        return seatsByCode[pairCode].orEmpty().toMap()
    }

    override suspend fun takeSeat(pairCode: String, seat: String, userId: String) {
        error?.let { throw it }
        seatsByCode.getOrPut(pairCode) { mutableMapOf() }[seat] = userId
    }

    override suspend fun leaveSeat(pairCode: String, seat: String) {
        error?.let { throw it }
        seatsByCode[pairCode]?.remove(seat)
    }
}
