package com.doodlepair.app.data.repository

import com.doodlepair.app.crash.CrashReporter
import com.doodlepair.app.data.local.UserPreferencesRepository
import com.doodlepair.app.data.model.DisplayName
import com.doodlepair.app.data.model.Partner
import com.doodlepair.app.data.remote.AuthDataSource
import com.doodlepair.app.data.remote.PairDataSource
import com.doodlepair.app.util.runSuspendCatching
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.retryWhen
import kotlinx.coroutines.withTimeoutOrNull

class DefaultPairingRepository(
    private val authDataSource: AuthDataSource,
    private val pairDataSource: PairDataSource,
    private val userPreferencesRepository: UserPreferencesRepository,
    private val crashReporter: CrashReporter,
) : PairingRepository {

    override val pairCode: Flow<String?> = userPreferencesRepository.pairCode

    override val displayName: Flow<String> = userPreferencesRepository.displayName

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observePartner(): Flow<Partner> =
        pairCode.flatMapLatest { code ->
            if (code == null) flowOf(Partner.NotJoined) else observePairPartner(code)
        }.distinctUntilChanged()

    override suspend fun createPair(code: String): JoinPairResult =
        runSuspendCatching { takeSeat(code, isCreating = true) }
            .getOrElse { JoinPairResult.Failure(it) }

    override suspend fun joinPair(code: String): JoinPairResult =
        runSuspendCatching { takeSeat(code, isCreating = false) }
            .getOrElse { JoinPairResult.Failure(it) }

    override suspend fun setDisplayName(name: String) {
        val normalized = DisplayName.normalize(name)
        userPreferencesRepository.saveDisplayName(normalized)
        val code = pairCode.first() ?: return
        // The name is saved locally either way; sharing it can wait for the next pairing.
        runSuspendCatching { shareName(code, authDataSource.requireUserId(), normalized) }
            .onFailure { crashReporter.recordNonFatal(it, "Could not share display name") }
    }

    override suspend fun leavePair() {
        val code = pairCode.first() ?: return
        runSuspendCatching {
            // Firebase only confirms a write once online, so don't let leaving hang offline.
            // The removal stays queued and syncs when the connection returns.
            withTimeoutOrNull(LEAVE_TIMEOUT_MS) {
                val userId = authDataSource.requireUserId()
                val seat = pairDataSource.getSeats(code).entries.firstOrNull { it.value == userId }?.key
                if (seat != null) {
                    // Remove name and presence first: the rules only let current members write them.
                    pairDataSource.setName(code, userId, null)
                    pairDataSource.removePresence(code, userId)
                    pairDataSource.leaveSeat(code, seat)
                }
            }
        }.onFailure { crashReporter.recordNonFatal(it, "Could not remove membership from the pair") }
        userPreferencesRepository.clearPairCode()
    }

    private suspend fun takeSeat(code: String, isCreating: Boolean): JoinPairResult {
        val userId = authDataSource.requireUserId()
        val seats = pairDataSource.getSeats(code)
        // Rejoining (e.g. after reinstalling with the same account) keeps the existing seat.
        if (userId !in seats.values) {
            val refusal = refusalFor(seats, isCreating)
            if (refusal != null) return refusal
            val freeSeat = PairDataSource.SEATS.first { it !in seats }
            pairDataSource.takeSeat(code, freeSeat, userId)
        }
        shareName(code, userId, displayName.first())
        userPreferencesRepository.savePairCode(code)
        return JoinPairResult.Success
    }

    /** A new pair needs an unused code; joining needs a pair someone started that still has room. */
    private fun refusalFor(seats: Map<String, String>, isCreating: Boolean): JoinPairResult? = when {
        isCreating && seats.isNotEmpty() -> JoinPairResult.CodeTaken
        !isCreating && seats.isEmpty() -> JoinPairResult.PairNotFound
        seats.size >= PairDataSource.SEATS.size -> JoinPairResult.PairFull
        else -> null
    }

    private suspend fun shareName(code: String, userId: String, name: String) {
        pairDataSource.setName(code, userId, name.ifBlank { null })
    }

    override suspend fun trackPresence() {
        pairCode.collectLatest { code ->
            if (code == null) return@collectLatest
            flow<Unit> { pairDataSource.trackPresence(code, authDataSource.requireUserId()) }
                .retryWithBackoff("Presence tracking")
                .collect()
        }
    }

    private fun observePairPartner(code: String): Flow<Partner> = flow {
        val userId = authDataSource.requireUserId()
        val partner = combine(
            pairDataSource.observeSeats(code),
            pairDataSource.observeNames(code),
            pairDataSource.observePresence(code),
        ) { seats, names, presence ->
            val partnerId = seats.values.firstOrNull { it != userId }
            if (partnerId == null) {
                Partner.NotJoined
            } else {
                Partner.Joined(names[partnerId]?.takeIf { it.isNotBlank() }, presence[partnerId])
            }
        }
        emitAll(partner)
    }.retryWithBackoff("Partner listener")

    private fun <T> Flow<T>.retryWithBackoff(what: String): Flow<T> = retryWhen { cause, attempt ->
        crashReporter.log("$what failed, retrying: ${cause.message}")
        delay(minOf(BASE_RETRY_DELAY_MS * (attempt + 1), MAX_RETRY_DELAY_MS))
        true
    }

    private companion object {
        const val LEAVE_TIMEOUT_MS = 3_000L
        const val BASE_RETRY_DELAY_MS = 2_000L
        const val MAX_RETRY_DELAY_MS = 30_000L
    }
}
