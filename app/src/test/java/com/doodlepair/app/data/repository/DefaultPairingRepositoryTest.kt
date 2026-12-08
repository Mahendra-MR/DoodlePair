package com.doodlepair.app.data.repository

import com.doodlepair.app.data.local.UserPreferencesRepository
import com.doodlepair.app.data.model.Partner
import com.doodlepair.app.data.model.Presence
import com.doodlepair.app.testing.FakeAuthDataSource
import com.doodlepair.app.testing.FakeAuthDataSource.Companion.ME
import com.doodlepair.app.testing.FakeAuthDataSource.Companion.PARTNER
import com.doodlepair.app.testing.FakeCrashReporter
import com.doodlepair.app.testing.FakePairDataSource
import com.doodlepair.app.testing.createTestPreferences
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceUntilIdle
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

    private val pairDataSource = FakePairDataSource()
    private val crashReporter = FakeCrashReporter()
    private lateinit var preferences: UserPreferencesRepository

    private fun TestScope.createRepository(userId: String = ME): DefaultPairingRepository {
        preferences = createTestPreferences(tmpFolder, backgroundScope)
        return DefaultPairingRepository(FakeAuthDataSource(userId), pairDataSource, preferences, crashReporter)
    }

    // Starting and joining

    @Test
    fun `starting a new pair takes the first seat and saves the code`() = runTest {
        val repository = createRepository()

        val result = repository.createPair(CODE)

        assertEquals(JoinPairResult.Success, result)
        assertEquals(mapOf("a" to ME), pairDataSource.seatsOf(CODE))
        assertEquals(CODE, repository.pairCode.first())
    }

    @Test
    fun `starting a pair with a code someone already uses is refused`() = runTest {
        pairDataSource.seed(CODE, seats = mapOf("a" to PARTNER))
        val repository = createRepository()

        val result = repository.createPair(CODE)

        assertEquals(JoinPairResult.CodeTaken, result)
        assertEquals(mapOf("a" to PARTNER), pairDataSource.seatsOf(CODE))
        assertNull(repository.pairCode.first())
    }

    @Test
    fun `joining a code nobody has started is refused`() = runTest {
        val repository = createRepository()

        val result = repository.joinPair(CODE)

        assertEquals(JoinPairResult.PairNotFound, result)
        assertNull(pairDataSource.seatsOf(CODE))
        assertNull(repository.pairCode.first())
    }

    @Test
    fun `joining a pair with one member takes the second seat`() = runTest {
        pairDataSource.seed(CODE, seats = mapOf("a" to PARTNER))
        val repository = createRepository()

        val result = repository.joinPair(CODE)

        assertEquals(JoinPairResult.Success, result)
        assertEquals(mapOf("a" to PARTNER, "b" to ME), pairDataSource.seatsOf(CODE))
    }

    @Test
    fun `joining a full pair fails without saving the code`() = runTest {
        pairDataSource.seed(CODE, seats = mapOf("a" to PARTNER, "b" to "someone-else"))
        val repository = createRepository()

        val result = repository.joinPair(CODE)

        assertEquals(JoinPairResult.PairFull, result)
        assertNull(repository.pairCode.first())
    }

    @Test
    fun `rejoining a pair you already sit in keeps your seat`() = runTest {
        pairDataSource.seed(CODE, seats = mapOf("a" to PARTNER, "b" to ME))
        val repository = createRepository()

        val result = repository.joinPair(CODE)

        assertEquals(JoinPairResult.Success, result)
        assertEquals(mapOf("a" to PARTNER, "b" to ME), pairDataSource.seatsOf(CODE))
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

    // Names

    @Test
    fun `your saved name is shared when you start a pair`() = runTest {
        val repository = createRepository()
        repository.setDisplayName("  Mahendra ")

        repository.createPair(CODE)

        assertEquals("Mahendra", repository.displayName.first())
        assertEquals(mapOf(ME to "Mahendra"), pairDataSource.namesOf(CODE))
    }

    @Test
    fun `without a name nothing is shared`() = runTest {
        val repository = createRepository()

        repository.createPair(CODE)

        assertTrue(pairDataSource.namesOf(CODE).isEmpty())
    }

    @Test
    fun `changing your name while paired updates it for your partner`() = runTest {
        val repository = createRepository()
        repository.createPair(CODE)

        repository.setDisplayName("Mahi")
        assertEquals(mapOf(ME to "Mahi"), pairDataSource.namesOf(CODE))

        repository.setDisplayName("   ")
        assertTrue(pairDataSource.namesOf(CODE).isEmpty())
    }

    // Partner

    @Test
    fun `while waiting the partner has not joined`() = runTest {
        val repository = createRepository()
        repository.createPair(CODE)

        assertEquals(Partner.NotJoined, repository.observePartner().first())
    }

    @Test
    fun `once the partner joins their name is shown`() = runTest {
        val repository = createRepository()
        repository.createPair(CODE)

        pairDataSource.takeSeat(CODE, "b", PARTNER)
        pairDataSource.setName(CODE, PARTNER, "Priya")

        assertEquals(Partner.Joined("Priya"), repository.observePartner().first())
    }

    @Test
    fun `a partner without a name is still shown as joined`() = runTest {
        pairDataSource.seed(CODE, seats = mapOf("a" to PARTNER))
        val repository = createRepository()
        repository.joinPair(CODE)

        assertEquals(Partner.Joined(name = null), repository.observePartner().first())
    }

    @Test
    fun `while unpaired there is no partner`() = runTest {
        val repository = createRepository()

        assertEquals(Partner.NotJoined, repository.observePartner().first())
    }

    // Presence

    @Test
    fun `the partner carries their presence`() = runTest {
        val seen = Presence(isOnline = false, lastSeenMillis = 1_700_000_000_000)
        pairDataSource.seed(CODE, seats = mapOf("a" to PARTNER, "b" to ME), presence = mapOf(PARTNER to seen))
        val repository = createRepository()
        preferences.savePairCode(CODE)

        assertEquals(Partner.Joined(name = null, presence = seen), repository.observePartner().first())
    }

    @Test
    fun `tracking marks you online in the current pair`() = runTest {
        val repository = createRepository()
        repository.createPair(CODE)

        val tracking = backgroundScope.launch { repository.trackPresence() }
        advanceUntilIdle()

        assertEquals(true, pairDataSource.presenceOf(CODE)[ME]?.isOnline)
        tracking.cancel()
    }

    @Test
    fun `tracking waits while unpaired`() = runTest {
        val repository = createRepository()

        backgroundScope.launch { repository.trackPresence() }
        advanceUntilIdle()

        assertTrue(pairDataSource.presenceOf(CODE).isEmpty())
    }

    // Leaving

    @Test
    fun `leaving frees your seat, removes your name and forgets the code`() = runTest {
        val repository = createRepository()
        repository.setDisplayName("Mahendra")
        repository.createPair(CODE)

        repository.leavePair()

        assertEquals(emptyMap<String, String>(), pairDataSource.seatsOf(CODE))
        assertTrue(pairDataSource.namesOf(CODE).isEmpty())
        assertNull(repository.pairCode.first())
        assertEquals("Mahendra", repository.displayName.first())
    }

    @Test
    fun `leaving removes your presence too`() = runTest {
        val repository = createRepository()
        repository.createPair(CODE)
        pairDataSource.seed(CODE, seats = mapOf("a" to ME), presence = mapOf(ME to Presence(true, null)))

        repository.leavePair()

        assertTrue(pairDataSource.presenceOf(CODE).isEmpty())
    }

    @Test
    fun `leaving still forgets the code when the server can't be reached`() = runTest {
        val repository = createRepository()
        repository.createPair(CODE)
        pairDataSource.error = IOException("offline")

        repository.leavePair()

        assertNull(repository.pairCode.first())
        assertEquals(1, crashReporter.nonFatals.size)
    }

    @Test
    fun `leaving while unpaired does nothing`() = runTest {
        val repository = createRepository()

        repository.leavePair()

        assertTrue(crashReporter.nonFatals.isEmpty())
    }

    private companion object {
        const val CODE = "K7QH2M"
    }
}
