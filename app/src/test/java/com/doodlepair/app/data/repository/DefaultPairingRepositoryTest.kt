package com.doodlepair.app.data.repository

import com.doodlepair.app.testing.FakeAuthDataSource
import com.doodlepair.app.testing.FakeAuthDataSource.Companion.ME
import com.doodlepair.app.testing.FakeAuthDataSource.Companion.PARTNER
import com.doodlepair.app.testing.FakeCrashReporter
import com.doodlepair.app.testing.FakePairDataSource
import com.doodlepair.app.testing.createTestPreferences
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.IOException

class DefaultPairingRepositoryTest {

    @get:Rule
    val tmpFolder: TemporaryFolder = TemporaryFolder.builder().assureDeletion().build()

    private val auth = FakeAuthDataSource()
    private val pairDataSource = FakePairDataSource()
    private val crashReporter = FakeCrashReporter()

    private fun TestScope.createRepository() = DefaultPairingRepository(
        authDataSource = auth,
        pairDataSource = pairDataSource,
        userPreferencesRepository = createTestPreferences(tmpFolder, backgroundScope),
        crashReporter = crashReporter,
    )

    @Test
    fun `joining an empty pair takes the first seat and saves the code`() = runTest {
        val repository = createRepository()

        val result = repository.joinPair(CODE)

        assertEquals(JoinPairResult.Success, result)
        assertEquals(mapOf("a" to ME), pairDataSource.seatsByCode[CODE])
        assertEquals(CODE, repository.pairCode.first())
    }

    @Test
    fun `joining a pair with one member takes the second seat`() = runTest {
        pairDataSource.seatsByCode[CODE] = mutableMapOf("a" to PARTNER)
        val repository = createRepository()

        val result = repository.joinPair(CODE)

        assertEquals(JoinPairResult.Success, result)
        assertEquals(mapOf("a" to PARTNER, "b" to ME), pairDataSource.seatsByCode[CODE])
    }

    @Test
    fun `joining a full pair fails without saving the code`() = runTest {
        pairDataSource.seatsByCode[CODE] = mutableMapOf("a" to PARTNER, "b" to "someone-else")
        val repository = createRepository()

        val result = repository.joinPair(CODE)

        assertEquals(JoinPairResult.PairFull, result)
        assertNull(repository.pairCode.first())
    }

    @Test
    fun `rejoining a pair you already sit in keeps your seat`() = runTest {
        pairDataSource.seatsByCode[CODE] = mutableMapOf("a" to PARTNER, "b" to ME)
        val repository = createRepository()

        val result = repository.joinPair(CODE)

        assertEquals(JoinPairResult.Success, result)
        assertEquals(mapOf("a" to PARTNER, "b" to ME), pairDataSource.seatsByCode[CODE])
        assertEquals(CODE, repository.pairCode.first())
    }

    @Test
    fun `a network error is returned as a failure without saving the code`() = runTest {
        val networkError = IOException("offline")
        pairDataSource.error = networkError
        val repository = createRepository()

        val result = repository.joinPair(CODE)

        assertEquals(JoinPairResult.Failure(networkError), result)
        assertNull(repository.pairCode.first())
    }

    @Test
    fun `leaving frees your seat and forgets the code`() = runTest {
        val repository = createRepository()
        repository.joinPair(CODE)

        repository.leavePair()

        assertEquals(emptyMap<String, String>(), pairDataSource.seatsByCode[CODE])
        assertNull(repository.pairCode.first())
    }

    @Test
    fun `leaving still forgets the code when the server can't be reached`() = runTest {
        val repository = createRepository()
        repository.joinPair(CODE)
        pairDataSource.error = IOException("offline")

        repository.leavePair()

        assertNull(repository.pairCode.first())
        assertEquals(1, crashReporter.nonFatals.size)
    }

    @Test
    fun `leaving while unpaired does nothing`() = runTest {
        val repository = createRepository()

        repository.leavePair()

        assertTrue(pairDataSource.seatsByCode.isEmpty())
        assertTrue(crashReporter.nonFatals.isEmpty())
    }

    private companion object {
        const val CODE = "K7QH2M"
    }
}
