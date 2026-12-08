package com.doodlepair.app.testing

import com.doodlepair.app.data.model.Presence
import com.doodlepair.app.data.remote.PairDataSource
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/** In-memory seats, names and presence per pair code; set [error] to make every call fail. */
class FakePairDataSource : PairDataSource {

    private val seats = MutableStateFlow<Map<String, Map<String, String>>>(emptyMap())
    private val names = MutableStateFlow<Map<String, Map<String, String>>>(emptyMap())
    private val presence = MutableStateFlow<Map<String, Map<String, Presence>>>(emptyMap())
    var error: Exception? = null

    /** Seats per code; null when nobody ever sat in that pair. */
    fun seatsOf(code: String): Map<String, String>? = seats.value[code]

    fun namesOf(code: String): Map<String, String> = names.value[code].orEmpty()

    fun presenceOf(code: String): Map<String, Presence> = presence.value[code].orEmpty()

    fun seed(
        code: String,
        seats: Map<String, String>,
        names: Map<String, String> = emptyMap(),
        presence: Map<String, Presence> = emptyMap(),
    ) {
        this.seats.value += code to seats
        this.names.value += code to names
        this.presence.value += code to presence
    }

    override suspend fun getSeats(pairCode: String): Map<String, String> {
        error?.let { throw it }
        return seats.value[pairCode].orEmpty()
    }

    override fun observeSeats(pairCode: String): Flow<Map<String, String>> = seats.map { it[pairCode].orEmpty() }

    override suspend fun takeSeat(pairCode: String, seat: String, userId: String) {
        error?.let { throw it }
        seats.value += pairCode to (seats.value[pairCode].orEmpty() + (seat to userId))
    }

    override suspend fun leaveSeat(pairCode: String, seat: String) {
        error?.let { throw it }
        seats.value += pairCode to (seats.value[pairCode].orEmpty() - seat)
    }

    override fun observeNames(pairCode: String): Flow<Map<String, String>> = names.map { it[pairCode].orEmpty() }

    override suspend fun setName(pairCode: String, userId: String, name: String?) {
        error?.let { throw it }
        val current = names.value[pairCode].orEmpty()
        names.value += pairCode to (if (name == null) current - userId else current + (userId to name))
    }

    override fun observePresence(pairCode: String): Flow<Map<String, Presence>> =
        presence.map { it[pairCode].orEmpty() }

    /** Goes online and stays so until cancelled, like a phone that keeps its connection. */
    override suspend fun trackPresence(pairCode: String, userId: String) {
        error?.let { throw it }
        setPresence(pairCode, userId, Presence(isOnline = true, lastSeenMillis = null))
        awaitCancellation()
    }

    override suspend fun removePresence(pairCode: String, userId: String) {
        error?.let { throw it }
        presence.value += pairCode to (presence.value[pairCode].orEmpty() - userId)
    }

    private fun setPresence(pairCode: String, userId: String, value: Presence) {
        presence.value += pairCode to (presence.value[pairCode].orEmpty() + (userId to value))
    }
}
