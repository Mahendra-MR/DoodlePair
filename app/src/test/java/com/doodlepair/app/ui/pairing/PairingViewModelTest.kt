package com.doodlepair.app.ui.pairing

import com.doodlepair.app.R
import com.doodlepair.app.analytics.AnalyticsEvent
import com.doodlepair.app.analytics.JoinFailureReason
import com.doodlepair.app.analytics.PairMethod
import com.doodlepair.app.data.model.PairCode
import com.doodlepair.app.data.repository.JoinPairResult
import com.doodlepair.app.testing.FakeAnalyticsTracker
import com.doodlepair.app.testing.FakeCrashReporter
import com.doodlepair.app.testing.FakePairingRepository
import com.doodlepair.app.testing.MainDispatcherRule
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.io.IOException

class PairingViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakePairingRepository()
    private val analytics = FakeAnalyticsTracker()
    private val crashReporter = FakeCrashReporter()
    private val viewModel = PairingViewModel(repository, analytics, crashReporter)

    private val state get() = viewModel.uiState.value

    @Test
    fun `starts on the choice screen`() {
        assertEquals(PairingStep.Choose, state.step)
        assertEquals("", state.code)
    }

    @Test
    fun `starting a new pair shows a freshly generated valid code`() {
        viewModel.onCreateSelected()

        assertEquals(PairingStep.Create, state.step)
        assertTrue(PairCode.isValid(state.code))
        assertTrue(state.canJoin)
        assertEquals(AnalyticsEvent.PairingOptionSelected(PairMethod.Create), analytics.events.single())
    }

    @Test
    fun `asking for a new code replaces it`() {
        viewModel.onCreateSelected()
        val firstCode = state.code

        // Random codes can repeat; trying a few times makes a flaky match practically impossible.
        repeat(5) { if (state.code == firstCode) viewModel.onNewCode() }

        assertNotEquals(firstCode, state.code)
        assertTrue(analytics.events.contains(AnalyticsEvent.PairCodeRegenerated))
    }

    @Test
    fun `choosing I have a code shows an empty code to fill in`() {
        viewModel.onJoinSelected()

        assertEquals(PairingStep.Join, state.step)
        assertEquals("", state.code)
        assertFalse(state.canJoin)
        assertEquals(AnalyticsEvent.PairingOptionSelected(PairMethod.Join), analytics.events.single())
    }

    @Test
    fun `typed codes are uppercased and characters codes never use are dropped`() {
        viewModel.onJoinSelected()

        viewModel.onCodeChange("k7q0h1")

        assertEquals("K7QH", state.code)
        assertFalse(state.canJoin)
    }

    @Test
    fun `a complete code enables pairing`() {
        viewModel.onJoinSelected()

        viewModel.onCodeChange("k7qh2m")

        assertTrue(state.canJoin)
    }

    @Test
    fun `pairing with an incomplete code does nothing`() = runTest {
        viewModel.onJoinSelected()
        viewModel.onCodeChange("K7Q")

        viewModel.onJoin()

        assertTrue(repository.joinedCodes.isEmpty())
    }

    @Test
    fun `a successful join sends the code and reports how the pair was made`() = runTest {
        viewModel.onJoinSelected()
        viewModel.onCodeChange("K7QH2M")

        viewModel.onJoin()

        assertEquals(listOf("K7QH2M"), repository.joinedCodes)
        assertNull(state.errorMessage)
        assertFalse(state.isJoining)
        assertEquals(AnalyticsEvent.PairJoined(PairMethod.Join), analytics.events.last())
    }

    @Test
    fun `continuing from a new code starts a pair rather than joining one`() = runTest {
        viewModel.onCreateSelected()
        val code = state.code

        viewModel.onJoin()

        assertEquals(listOf(code), repository.createdCodes)
        assertTrue(repository.joinedCodes.isEmpty())
        assertEquals(AnalyticsEvent.PairJoined(PairMethod.Create), analytics.events.last())
    }

    @Test
    fun `entering a code joins a pair rather than starting one`() = runTest {
        viewModel.onJoinSelected()
        viewModel.onCodeChange("K7QH2M")

        viewModel.onJoin()

        assertEquals(listOf("K7QH2M"), repository.joinedCodes)
        assertTrue(repository.createdCodes.isEmpty())
    }

    @Test
    fun `a code nobody has started shows the not found message`() = runTest {
        repository.joinResult = JoinPairResult.PairNotFound
        viewModel.onJoinSelected()
        viewModel.onCodeChange("K7QH2M")

        viewModel.onJoin()

        assertEquals(R.string.error_pair_not_found, state.errorMessage)
        assertEquals(
            AnalyticsEvent.PairJoinFailed(PairMethod.Join, JoinFailureReason.PairNotFound),
            analytics.events.last(),
        )
    }

    @Test
    fun `a new code that is already in use asks for another`() = runTest {
        repository.createResult = JoinPairResult.CodeTaken
        viewModel.onCreateSelected()

        viewModel.onJoin()

        assertEquals(R.string.error_code_taken, state.errorMessage)
    }

    @Test
    fun `a full pair shows the pair full message`() = runTest {
        repository.joinResult = JoinPairResult.PairFull
        viewModel.onJoinSelected()
        viewModel.onCodeChange("K7QH2M")

        viewModel.onJoin()

        assertEquals(R.string.error_pair_full, state.errorMessage)
        assertEquals(
            AnalyticsEvent.PairJoinFailed(PairMethod.Join, JoinFailureReason.PairFull),
            analytics.events.last(),
        )
        assertTrue(crashReporter.nonFatals.isEmpty())
    }

    @Test
    fun `a network failure shows a retry message and is reported`() = runTest {
        repository.joinResult = JoinPairResult.Failure(IOException("offline"))
        viewModel.onJoinSelected()
        viewModel.onCodeChange("K7QH2M")

        viewModel.onJoin()

        assertEquals(R.string.error_join_failed, state.errorMessage)
        assertEquals(1, crashReporter.nonFatals.size)
    }

    @Test
    fun `editing the code clears the error`() = runTest {
        repository.joinResult = JoinPairResult.PairFull
        viewModel.onJoinSelected()
        viewModel.onCodeChange("K7QH2M")
        viewModel.onJoin()

        viewModel.onCodeChange("K7QH2")

        assertNull(state.errorMessage)
    }

    @Test
    fun `going back returns to the choice screen and forgets the code`() {
        viewModel.onCreateSelected()

        viewModel.onBack()

        assertEquals(PairingUiState(), state)
    }

    @Test
    fun `sharing the code is reported`() {
        viewModel.onCodeShared()

        assertEquals(AnalyticsEvent.PairCodeShared, analytics.events.single())
    }
}
