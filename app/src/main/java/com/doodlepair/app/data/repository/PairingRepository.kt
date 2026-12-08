package com.doodlepair.app.data.repository

import com.doodlepair.app.data.model.Partner
import kotlinx.coroutines.flow.Flow

interface PairingRepository {

    /** The code this phone is paired with, or null when unpaired. */
    val pairCode: Flow<String?>

    /** This user's optional display name; "" when none is set. */
    val displayName: Flow<String>

    /** The other phone in the pair; [Partner.NotJoined] while unpaired or waiting. */
    fun observePartner(): Flow<Partner>

    /** Starts a new pair with [code]; fails with [JoinPairResult.CodeTaken] if it's in use. */
    suspend fun createPair(code: String): JoinPairResult

    /** Joins a pair someone else started; fails with [JoinPairResult.PairNotFound] if nobody has. */
    suspend fun joinPair(code: String): JoinPairResult

    /** Saves the name on this phone and, when paired, shares it with the partner. Blank removes it. */
    suspend fun setDisplayName(name: String)

    suspend fun leavePair()

    /** Keeps this phone's presence up to date in the current pair. Runs until cancelled. */
    suspend fun trackPresence()
}

sealed interface JoinPairResult {
    data object Success : JoinPairResult
    data object PairFull : JoinPairResult
    data object PairNotFound : JoinPairResult
    data object CodeTaken : JoinPairResult
    data class Failure(val cause: Throwable) : JoinPairResult
}
