package com.doodlepair.app.ui.home

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.doodlepair.app.R
import com.doodlepair.app.analytics.AnalyticsEvent
import com.doodlepair.app.analytics.AnalyticsTracker
import com.doodlepair.app.analytics.AnalyticsUserProperty
import com.doodlepair.app.crash.CrashReporter
import com.doodlepair.app.data.export.DrawingExporter
import com.doodlepair.app.data.local.UserPreferencesRepository
import com.doodlepair.app.data.model.Partner
import com.doodlepair.app.data.model.PenStyle
import com.doodlepair.app.data.repository.CanvasRepository
import com.doodlepair.app.data.repository.PairingRepository
import com.doodlepair.app.ui.STATE_STOP_TIMEOUT_MS
import com.doodlepair.app.ui.appContainer
import com.doodlepair.app.util.runSuspendCatching
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HomeUiState(
    val pairCode: String = "",
    val partner: Partner = Partner.NotJoined,
    val penColor: Int = PenStyle.defaultColor,
    val penWidth: Float = PenStyle.defaultWidth,
    @StringRes val messageRes: Int? = null,
)

class HomeViewModel(
    private val pairingRepository: PairingRepository,
    private val canvasRepository: CanvasRepository,
    private val userPreferencesRepository: UserPreferencesRepository,
    private val analytics: AnalyticsTracker,
    private val crashReporter: CrashReporter,
    private val drawingExporter: DrawingExporter,
) : ViewModel() {

    /** Ask for the storage permission before [onSaveDrawing] on Android 9 and older. */
    val needsStoragePermission: Boolean get() = drawingExporter.needsStoragePermission

    private val messageRes = MutableStateFlow<Int?>(null)

    private val penStyle = combine(userPreferencesRepository.penColor, userPreferencesRepository.penWidth, ::Pair)

    val uiState: StateFlow<HomeUiState> = combine(
        pairingRepository.pairCode.filterNotNull(),
        pairingRepository.observePartner(),
        penStyle,
        messageRes,
    ) { pairCode, partner, (penColor, penWidth), message ->
        HomeUiState(
            pairCode = pairCode,
            partner = partner,
            penColor = penColor,
            penWidth = penWidth,
            messageRes = message,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STATE_STOP_TIMEOUT_MS),
        initialValue = HomeUiState(),
    )

    fun onPenColorSelected(color: Int) {
        analytics.log(AnalyticsEvent.PenColorSelected(PenStyle.colors.indexOf(color)))
        viewModelScope.launch { userPreferencesRepository.savePenColor(color) }
    }

    fun onPenWidthSelected(width: Float) {
        analytics.log(AnalyticsEvent.PenWidthSelected(PenStyle.widths.indexOf(width)))
        viewModelScope.launch { userPreferencesRepository.savePenWidth(width) }
    }

    fun onClearCanvas() {
        viewModelScope.launch {
            val result = runSuspendCatching { canvasRepository.clearCanvas() }
            analytics.log(AnalyticsEvent.CanvasCleared(succeeded = result.isSuccess))
            messageRes.value = result.fold(
                onSuccess = { R.string.home_canvas_cleared },
                onFailure = {
                    crashReporter.recordNonFatal(it, "Clearing canvas failed")
                    R.string.error_clear_failed
                },
            )
        }
    }

    fun onSaveDrawing() {
        viewModelScope.launch {
            val result = runSuspendCatching {
                val snapshot = canvasRepository.observeCanvas().first()
                drawingExporter.saveToGallery(snapshot, userPreferencesRepository.wallpaperBackground.first())
            }
            analytics.log(AnalyticsEvent.DrawingSaved(succeeded = result.isSuccess))
            messageRes.value = result.fold(
                onSuccess = { R.string.home_drawing_saved },
                onFailure = {
                    crashReporter.recordNonFatal(it, "Saving drawing failed")
                    R.string.error_save_failed
                },
            )
        }
    }

    fun onStoragePermissionDenied() {
        messageRes.value = R.string.error_storage_permission
    }

    fun onLeavePair() {
        analytics.log(AnalyticsEvent.PairLeft)
        viewModelScope.launch { pairingRepository.leavePair() }
    }

    fun onSetupStatusChanged(status: SetupStatus) {
        analytics.setUserProperty(AnalyticsUserProperty.OverlayAllowed, status.canDrawOverlays)
        analytics.setUserProperty(AnalyticsUserProperty.WallpaperActive, status.isWallpaperActive)
    }

    fun onMessageShown() {
        messageRes.value = null
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val container = appContainer()
                HomeViewModel(
                    pairingRepository = container.pairingRepository,
                    canvasRepository = container.canvasRepository,
                    userPreferencesRepository = container.userPreferencesRepository,
                    analytics = container.analytics,
                    crashReporter = container.crashReporter,
                    drawingExporter = container.drawingExporter,
                )
            }
        }
    }
}
