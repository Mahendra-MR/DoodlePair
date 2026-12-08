package com.doodlepair.app.ui.home

import androidx.compose.material3.SnackbarHostState
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.doodlepair.app.R
import com.doodlepair.app.data.model.PenStyle
import com.doodlepair.app.ui.string
import com.doodlepair.app.ui.theme.DoodlePairTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class HomeScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val calls = mutableListOf<String>()
    private var selectedWidth: Float? = null

    private fun setScreen(setupStatus: SetupStatus, isPenRunning: Boolean = false) {
        composeRule.setContent {
            DoodlePairTheme {
                HomeScreen(
                    uiState = HomeUiState(pairCode = "K7QH2M"),
                    setupStatus = setupStatus,
                    isPenRunning = isPenRunning,
                    snackbarHostState = SnackbarHostState(),
                    onAllowOverlay = { calls += "allow" },
                    onSetWallpaper = { calls += "wallpaper" },
                    onTogglePen = { calls += "pen" },
                    onPenColorSelected = { calls += "color" },
                    onPenWidthSelected = { selectedWidth = it },
                    onClearCanvas = { calls += "clear" },
                    onLeavePair = { calls += "unpair" },
                )
            }
        }
    }

    @Test
    fun theFloatingPenCantStartBeforeDrawingOverAppsIsAllowed() {
        setScreen(SetupStatus(canDrawOverlays = false, isWallpaperActive = false))

        composeRule.onNodeWithText(string(R.string.setup_pen_start)).assertIsNotEnabled()
        composeRule.onNodeWithText(string(R.string.setup_overlay_action)).performClick()

        assertEquals(listOf("allow"), calls)
    }

    @Test
    fun finishedStepsShowDone() {
        setScreen(SetupStatus(canDrawOverlays = true, isWallpaperActive = true))

        assertEquals(2, composeRule.onAllNodesWithText(string(R.string.setup_done)).fetchSemanticsNodes().size)
    }

    @Test
    fun aRunningPenCanBeStopped() {
        setScreen(SetupStatus(canDrawOverlays = true, isWallpaperActive = true), isPenRunning = true)

        composeRule.onNodeWithText(string(R.string.setup_pen_stop)).performClick()

        assertEquals(listOf("pen"), calls)
    }

    @Test
    fun choosingBoldSelectsTheBoldWidth() {
        setScreen(SetupStatus(canDrawOverlays = true, isWallpaperActive = true))

        composeRule.onNodeWithText(string(R.string.pen_width_bold)).performScrollTo().performClick()

        assertEquals(PenStyle.widths[2], selectedWidth)
    }

    @Test
    fun clearingAsksForConfirmationFirst() {
        setScreen(SetupStatus(canDrawOverlays = true, isWallpaperActive = true))

        composeRule.onNodeWithText(string(R.string.home_clear_canvas)).performScrollTo().performClick()
        composeRule.onNodeWithText(string(R.string.clear_dialog_title)).assertIsDisplayed()
        assertEquals(emptyList<String>(), calls)

        composeRule.onNodeWithText(string(R.string.clear_dialog_confirm)).performClick()

        assertEquals(listOf("clear"), calls)
    }
}
