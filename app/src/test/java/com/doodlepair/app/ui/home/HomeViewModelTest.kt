package com.doodlepair.app.ui.home

import com.doodlepair.app.R
import com.doodlepair.app.analytics.AnalyticsEvent
import com.doodlepair.app.analytics.AnalyticsUserProperty
import com.doodlepair.app.data.local.UserPreferencesRepository
import com.doodlepair.app.data.model.Partner
import com.doodlepair.app.data.model.PenStyle
import com.doodlepair.app.data.model.WallpaperBackground
import com.doodlepair.app.testing.FakeAnalyticsTracker
import com.doodlepair.app.testing.FakeCanvasRepository
import com.doodlepair.app.testing.FakeCrashReporter
import com.doodlepair.app.testing.FakeDrawingExporter
import com.doodlepair.app.testing.FakePairingRepository
import com.doodlepair.app.testing.MainDispatcherRule
import com.doodlepair.app.testing.createTestPreferences
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @get:Rule
    val tmpFolder: TemporaryFolder = TemporaryFolder.builder().assureDeletion().build()

    private val pairingRepository = FakePairingRepository(initialCode = CODE)
    private val canvasRepository = FakeCanvasRepository()
    private val analytics = FakeAnalyticsTracker()
    private val crashReporter = FakeCrashReporter()
    private val drawingExporter = FakeDrawingExporter()
    private lateinit var preferences: UserPreferencesRepository

    private fun TestScope.createViewModel(): HomeViewModel {
        preferences = createTestPreferences(tmpFolder, backgroundScope)
        val viewModel = HomeViewModel(pairingRepository, canvasRepository, preferences, analytics, crashReporter, drawingExporter)
        // uiState only updates while someone collects it, as the screen does.
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        return viewModel
    }

    @Test
    fun `shows the pair code and the default pen`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(CODE, state.pairCode)
        assertEquals(PenStyle.defaultColor, state.penColor)
        assertEquals(PenStyle.defaultWidth, state.penWidth)
    }

    @Test
    fun `shows that the partner has not joined yet`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        assertEquals(Partner.NotJoined, viewModel.uiState.value.partner)
    }

    @Test
    fun `shows the partner's name once they join`() = runTest {
        val viewModel = createViewModel()

        pairingRepository.partner.value = Partner.Joined("Priya")
        advanceUntilIdle()

        assertEquals(Partner.Joined("Priya"), viewModel.uiState.value.partner)
    }

    @Test
    fun `choosing a pen colour saves it and reports which one`() = runTest {
        val viewModel = createViewModel()
        val mint = PenStyle.colors[2]

        viewModel.onPenColorSelected(mint)
        advanceUntilIdle()

        assertEquals(mint, preferences.penColor.first())
        assertEquals(mint, viewModel.uiState.value.penColor)
        assertEquals(AnalyticsEvent.PenColorSelected(colorIndex = 2), analytics.events.single())
    }

    @Test
    fun `choosing a line thickness saves it and reports which one`() = runTest {
        val viewModel = createViewModel()
        val bold = PenStyle.widths[2]

        viewModel.onPenWidthSelected(bold)
        advanceUntilIdle()

        assertEquals(bold, preferences.penWidth.first())
        assertEquals(bold, viewModel.uiState.value.penWidth)
        assertEquals(AnalyticsEvent.PenWidthSelected(widthIndex = 2), analytics.events.single())
    }

    @Test
    fun `clearing the canvas confirms it with a message`() = runTest {
        val viewModel = createViewModel()

        viewModel.onClearCanvas()
        advanceUntilIdle()

        assertEquals(1, canvasRepository.clearCount)
        assertEquals(R.string.home_canvas_cleared, viewModel.uiState.value.messageRes)
        assertEquals(AnalyticsEvent.CanvasCleared(succeeded = true), analytics.events.single())
    }

    @Test
    fun `a failed clear shows an error and is reported`() = runTest {
        canvasRepository.error = IOException("offline")
        val viewModel = createViewModel()

        viewModel.onClearCanvas()
        advanceUntilIdle()

        assertEquals(R.string.error_clear_failed, viewModel.uiState.value.messageRes)
        assertEquals(AnalyticsEvent.CanvasCleared(succeeded = false), analytics.events.single())
        assertEquals(1, crashReporter.nonFatals.size)
    }

    @Test
    fun `a shown message is cleared`() = runTest {
        val viewModel = createViewModel()
        viewModel.onClearCanvas()
        advanceUntilIdle()

        viewModel.onMessageShown()
        advanceUntilIdle()

        assertNull(viewModel.uiState.value.messageRes)
    }

    @Test
    fun `unpairing leaves the pair and is reported`() = runTest {
        val viewModel = createViewModel()

        viewModel.onLeavePair()
        advanceUntilIdle()

        assertEquals(1, pairingRepository.leaveCount)
        assertEquals(AnalyticsEvent.PairLeft, analytics.events.single())
    }

    @Test
    fun `setup progress is recorded as user properties`() = runTest {
        val viewModel = createViewModel()

        viewModel.onSetupStatusChanged(SetupStatus(canDrawOverlays = true, isWallpaperActive = false))

        assertEquals(
            mapOf(AnalyticsUserProperty.OverlayAllowed to true, AnalyticsUserProperty.WallpaperActive to false),
            analytics.userProperties,
        )
    }

    @Test
    fun `saving a drawing uses the current canvas and wallpaper background`() = runTest {
        val viewModel = createViewModel()
        preferences.saveWallpaperBackground(WallpaperBackground.Plain)

        viewModel.onSaveDrawing()
        advanceUntilIdle()

        assertEquals(FakeDrawingExporter.Saved(canvasRepository.snapshot.value, WallpaperBackground.Plain), drawingExporter.saved.single())
        assertEquals(R.string.home_drawing_saved, viewModel.uiState.value.messageRes)
        assertEquals(AnalyticsEvent.DrawingSaved(succeeded = true), analytics.events.last())
    }

    @Test
    fun `a failed save shows an error and is reported`() = runTest {
        val viewModel = createViewModel()
        drawingExporter.error = IOException("disk full")

        viewModel.onSaveDrawing()
        advanceUntilIdle()

        assertEquals(R.string.error_save_failed, viewModel.uiState.value.messageRes)
        assertEquals(1, crashReporter.nonFatals.size)
        assertEquals(AnalyticsEvent.DrawingSaved(succeeded = false), analytics.events.last())
    }

    private companion object {
        const val CODE = "K7QH2M"
    }
}
