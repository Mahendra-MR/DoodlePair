package com.doodlepair.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.doodlepair.app.data.repository.PairingRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/** Decides which screen to show based on whether this phone is paired. */
class MainViewModel(pairingRepository: PairingRepository) : ViewModel() {

    val sessionState: StateFlow<SessionState> = pairingRepository.pairCode
        .map { code -> if (code == null) SessionState.Unpaired else SessionState.Paired(code) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STATE_STOP_TIMEOUT_MS),
            initialValue = SessionState.Loading,
        )

    companion object {
        val Factory = viewModelFactory {
            initializer { MainViewModel(appContainer().pairingRepository) }
        }
    }
}

sealed interface SessionState {
    data object Loading : SessionState
    data object Unpaired : SessionState
    data class Paired(val code: String) : SessionState
}
