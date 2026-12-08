package com.doodlepair.app.testing

import com.doodlepair.app.data.model.Partner
import com.doodlepair.app.data.repository.JoinPairResult
import com.doodlepair.app.data.repository.PairingRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

class FakePairingRepository(initialCode: String? = null) : PairingRepository {

    override val pairCode = MutableStateFlow(initialCode)
    override val displayName = MutableStateFlow("")
    val partner = MutableStateFlow<Partner>(Partner.NotJoined)

    var createResult: JoinPairResult = JoinPairResult.Success
    var joinResult: JoinPairResult = JoinPairResult.Success
    val createdCodes = mutableListOf<String>()
    val joinedCodes = mutableListOf<String>()
    var leaveCount = 0

    override fun observePartner(): Flow<Partner> = partner

    override suspend fun createPair(code: String): JoinPairResult {
        createdCodes += code
        return createResult.also { if (it == JoinPairResult.Success) pairCode.value = code }
    }

    override suspend fun joinPair(code: String): JoinPairResult {
        joinedCodes += code
        return joinResult.also { if (it == JoinPairResult.Success) pairCode.value = code }
    }

    override suspend fun setDisplayName(name: String) {
        displayName.value = name.trim()
    }

    override suspend fun trackPresence() = Unit

    override suspend fun leavePair() {
        leaveCount++
        pairCode.value = null
    }
}
