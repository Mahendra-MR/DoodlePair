package com.doodlepair.app.testing

import com.doodlepair.app.data.repository.JoinPairResult
import com.doodlepair.app.data.repository.PairingRepository
import kotlinx.coroutines.flow.MutableStateFlow

class FakePairingRepository(initialCode: String? = null) : PairingRepository {

    override val pairCode = MutableStateFlow(initialCode)

    var joinResult: JoinPairResult = JoinPairResult.Success
    val joinedCodes = mutableListOf<String>()
    var leaveCount = 0

    override suspend fun joinPair(code: String): JoinPairResult {
        joinedCodes += code
        if (joinResult == JoinPairResult.Success) pairCode.value = code
        return joinResult
    }

    override suspend fun leavePair() {
        leaveCount++
        pairCode.value = null
    }
}
