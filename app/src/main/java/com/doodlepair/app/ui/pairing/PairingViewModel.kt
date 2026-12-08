package com.doodlepair.app.ui.pairing

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.doodlepair.app.R
import com.doodlepair.app.analytics.AnalyticsEvent
import com.doodlepair.app.analytics.AnalyticsTracker
import com.doodlepair.app.analytics.JoinFailureReason
import com.doodlepair.app.analytics.PairMethod
import com.doodlepair.app.crash.CrashReporter
import com.doodlepair.app.data.model.PairCode
import com.doodlepair.app.data.repository.JoinPairResult
import com.doodlepair.app.data.repository.PairingRepository
import com.doodlepair.app.ui.appContainer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** The three steps of pairing: pick a path, then either show a new code or enter one. */
enum class PairingStep { Choose, Create, Join }

data class PairingUiState(
    val step: PairingStep = PairingStep.Choose,
    val code: String = "",
    val isJoining: Boolean = false,
    @StringRes val errorMessage: Int? = null,
) {
    val canJoin: Boolean get() = PairCode.isValid(code) && !isJoining
}

class PairingViewModel(
    private val pairingRepository: PairingRepository,
    private val analytics: AnalyticsTracker,
    private val crashReporter: CrashReporter,
) : ViewModel() {

    private val _uiState = MutableStateFlow(PairingUiState())
    val uiState: StateFlow<PairingUiState> = _uiState.asStateFlow()

    fun onCreateSelected() {
        analytics.log(AnalyticsEvent.PairingOptionSelected(PairMethod.Create))
        _uiState.update {
            it.copy(step = PairingStep.Create, code = PairCode.generate(), errorMessage = null)
        }
    }

    fun onJoinSelected() {
        analytics.log(AnalyticsEvent.PairingOptionSelected(PairMethod.Join))
        _uiState.update { it.copy(step = PairingStep.Join, code = "", errorMessage = null) }
    }

    fun onBack() {
        if (_uiState.value.isJoining) return
        _uiState.update { PairingUiState() }
    }

    fun onCodeChange(input: String) {
        _uiState.update { it.copy(code = PairCode.normalize(input), errorMessage = null) }
    }

    fun onNewCode() {
        analytics.log(AnalyticsEvent.PairCodeRegenerated)
        _uiState.update { it.copy(code = PairCode.generate(), errorMessage = null) }
    }

    fun onCodeShared() {
        analytics.log(AnalyticsEvent.PairCodeShared)
    }

    fun onJoin() {
        val state = _uiState.value
        if (!state.canJoin) return

        _uiState.update { it.copy(isJoining = true, errorMessage = null) }
        viewModelScope.launch {
            val method = state.step.toPairMethod()
            val result = when (method) {
                PairMethod.Create -> pairingRepository.createPair(state.code)
                PairMethod.Join -> pairingRepository.joinPair(state.code)
            }
            logJoinResult(result, method)
            // On success the app switches to the home screen, driven by the saved pair code.
            _uiState.update { it.copy(isJoining = false, errorMessage = errorMessageFor(result)) }
        }
    }

    private fun logJoinResult(result: JoinPairResult, method: PairMethod) {
        val event = when (result) {
            JoinPairResult.Success -> AnalyticsEvent.PairJoined(method)
            JoinPairResult.PairFull -> AnalyticsEvent.PairJoinFailed(method, JoinFailureReason.PairFull)
            JoinPairResult.PairNotFound -> AnalyticsEvent.PairJoinFailed(method, JoinFailureReason.PairNotFound)
            JoinPairResult.CodeTaken -> AnalyticsEvent.PairJoinFailed(method, JoinFailureReason.CodeTaken)
            is JoinPairResult.Failure -> AnalyticsEvent.PairJoinFailed(method, JoinFailureReason.Error)
        }
        analytics.log(event)
    }

    private fun PairingStep.toPairMethod(): PairMethod =
        if (this == PairingStep.Create) PairMethod.Create else PairMethod.Join

    @StringRes
    private fun errorMessageFor(result: JoinPairResult): Int? = when (result) {
        JoinPairResult.Success -> null
        JoinPairResult.PairFull -> R.string.error_pair_full
        JoinPairResult.PairNotFound -> R.string.error_pair_not_found
        JoinPairResult.CodeTaken -> R.string.error_code_taken
        is JoinPairResult.Failure -> {
            crashReporter.recordNonFatal(result.cause, "Joining pair failed")
            R.string.error_join_failed
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val container = appContainer()
                PairingViewModel(container.pairingRepository, container.analytics, container.crashReporter)
            }
        }
    }
}
