package com.doodlepair.app.data.repository

import com.doodlepair.app.data.local.UserPreferencesRepository
import com.doodlepair.app.crash.CrashReporter
import com.doodlepair.app.data.remote.AuthDataSource
import com.doodlepair.app.data.remote.PairDataSource
import com.doodlepair.app.util.runSuspendCatching
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull

class DefaultPairingRepository(
    private val authDataSource: AuthDataSource,
    private val pairDataSource: PairDataSource,
    private val userPreferencesRepository: UserPreferencesRepository,
    private val crashReporter: CrashReporter,
) : PairingRepository {

    override val pairCode: Flow<String?> = userPreferencesRepository.pairCode

    override suspend fun joinPair(code: String): JoinPairResult =
        runSuspendCatching { addCurrentUserToPair(code) }
            .getOrElse { JoinPairResult.Failure(it) }

    override suspend fun leavePair() {
        val code = pairCode.first() ?: return
        runSuspendCatching {
            // Firebase only confirms a write once online, so don't let leaving hang offline.
            // The removal stays queued and syncs when the connection returns.
            withTimeoutOrNull(LEAVE_TIMEOUT_MS) {
                val userId = authDataSource.requireUserId()
                val seat = pairDataSource.getSeats(code).entries.firstOrNull { it.value == userId }?.key
                if (seat != null) pairDataSource.leaveSeat(code, seat)
            }
        }.onFailure { crashReporter.recordNonFatal(it, "Could not remove membership from the pair") }
        userPreferencesRepository.clearPairCode()
    }

    private suspend fun addCurrentUserToPair(code: String): JoinPairResult {
        val userId = authDataSource.requireUserId()
        val seats = pairDataSource.getSeats(code)
        // Rejoining (e.g. after reinstalling with the same account) keeps the existing seat.
        if (userId !in seats.values) {
            val freeSeat = PairDataSource.SEATS.firstOrNull { it !in seats }
                ?: return JoinPairResult.PairFull
            pairDataSource.takeSeat(code, freeSeat, userId)
        }
        userPreferencesRepository.savePairCode(code)
        return JoinPairResult.Success
    }

    private companion object {
        const val LEAVE_TIMEOUT_MS = 3_000L
    }
}
