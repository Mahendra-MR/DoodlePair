package com.doodlepair.app.data.repository

import kotlinx.coroutines.flow.Flow

interface PairingRepository {

    /** The code this phone is paired with, or null when unpaired. */
    val pairCode: Flow<String?>

    suspend fun joinPair(code: String): JoinPairResult

    suspend fun leavePair()
}

sealed interface JoinPairResult {
    data object Success : JoinPairResult
    data object PairFull : JoinPairResult
    data class Failure(val cause: Throwable) : JoinPairResult
}
