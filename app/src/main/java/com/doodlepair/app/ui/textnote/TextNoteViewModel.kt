package com.doodlepair.app.ui.textnote

import androidx.annotation.StringRes
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.doodlepair.app.R
import com.doodlepair.app.analytics.AnalyticsEvent
import com.doodlepair.app.analytics.AnalyticsTracker
import com.doodlepair.app.crash.CrashReporter
import com.doodlepair.app.data.local.UserPreferencesRepository
import com.doodlepair.app.data.model.NormalizedPoint
import com.doodlepair.app.data.model.QuickReactions
import com.doodlepair.app.data.model.TextNote
import com.doodlepair.app.data.repository.CanvasRepository
import com.doodlepair.app.ui.appContainer
import com.doodlepair.app.util.runSuspendCatching
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class TextNoteUiState(
    val text: String = "",
    val isSending: Boolean = false,
    val isSent: Boolean = false,
    @StringRes val errorMessage: Int? = null,
) {
    val canSend: Boolean get() = text.isNotBlank() && !isSending
}

class TextNoteViewModel(
    savedStateHandle: SavedStateHandle,
    private val canvasRepository: CanvasRepository,
    private val userPreferencesRepository: UserPreferencesRepository,
    private val analytics: AnalyticsTracker,
    private val crashReporter: CrashReporter,
) : ViewModel() {

    // The tap position arrives as intent extras, which become the SavedStateHandle's defaults.
    private val position = NormalizedPoint(
        x = savedStateHandle[TextNoteActivity.EXTRA_X] ?: DEFAULT_POSITION,
        y = savedStateHandle[TextNoteActivity.EXTRA_Y] ?: DEFAULT_POSITION,
    )

    private val _uiState = MutableStateFlow(TextNoteUiState())
    val uiState: StateFlow<TextNoteUiState> = _uiState.asStateFlow()

    fun onTextChange(text: String) {
        _uiState.update { it.copy(text = text.take(TextNote.MAX_LENGTH), errorMessage = null) }
    }

    fun onSend() {
        if (!_uiState.value.canSend) return
        val text = _uiState.value.text.trim()
        send(text, AnalyticsEvent.TextNoteAdded(text.length))
    }

    fun onSendQuick(reactionIndex: Int) {
        val text = QuickReactions.all.getOrNull(reactionIndex) ?: return
        if (_uiState.value.isSending) return
        send(text, AnalyticsEvent.QuickReactionSent(reactionIndex))
    }

    private fun send(text: String, event: AnalyticsEvent) {
        _uiState.update { it.copy(isSending = true, errorMessage = null) }
        viewModelScope.launch {
            val color = userPreferencesRepository.penColor.first()
            runSuspendCatching { canvasRepository.addTextNote(text, color, position) }
                .onSuccess {
                    analytics.log(event)
                    _uiState.update { it.copy(isSending = false, isSent = true) }
                }
                .onFailure { error ->
                    crashReporter.recordNonFatal(error, "Adding text note failed")
                    _uiState.update { it.copy(isSending = false, errorMessage = R.string.error_text_note_failed) }
                }
        }
    }

    companion object {
        private const val DEFAULT_POSITION = 0.5f

        val Factory = viewModelFactory {
            initializer {
                val container = appContainer()
                TextNoteViewModel(
                    savedStateHandle = createSavedStateHandle(),
                    canvasRepository = container.canvasRepository,
                    userPreferencesRepository = container.userPreferencesRepository,
                    analytics = container.analytics,
                    crashReporter = container.crashReporter,
                )
            }
        }
    }
}
