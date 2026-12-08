package com.doodlepair.app.ui.home

import androidx.compose.material3.SnackbarHostState
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.doodlepair.app.R
import com.doodlepair.app.data.model.Partner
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

    private fun setScreen(
        setupStatus: SetupStatus,
        isPenRunning: Boolean = false,
        partner: Partner = Partner.Joined("Priya"),
    ) {
        composeRule.setContent {
            DoodlePairTheme {
                HomeScreen(
                    uiState = HomeUiState(pairCode = "K7QH2M", partner = partner),
                    setupStatus = setupStatus,
                    isPenRunning = isPenRunning,
                    snackbarHostState = SnackbarHostState(),
                    onAllowOverlay = { calls += "allow" },
                    onAllowBattery = { calls += "battery" },
                    onSetWallpaper = { calls += "wallpaper" },
                    onTogglePen = { calls += "pen" },
                    onPenColorSelected = { calls += "color" },
                    onPenWidthSelected = { selectedWidth = it },
                    onShareCode = { calls += "share" },
                    onOpenSettings = { calls += "settings" },
                    onClearCanvas = { calls += "clear" },
                    onSaveDrawing = { calls += "save" },
                    onLeavePair = { calls += "unpair" },
                )
            }
        }
    }

    @Test
    fun whileWaiting_showsTheCodeToShare() {
        setScreen(SetupStatus(canDrawOverlays = true, isWallpaperActive = true), partner = Partner.NotJoined)

        composeRule.onNodeWithText(string(R.string.home_title_waiting)).assertIsDisplayed()
        "K7QH2M".forEach { composeRule.onNodeWithText(it.toString()).assertIsDisplayed() }
        composeRule.onNodeWithText(string(R.string.pairing_share_code)).performClick()

        assertEquals(listOf("share"), calls)
    }

    @Test
    fun oncePaired_showsThePartnerInsteadOfTheCode() {
        setScreen(SetupStatus(canDrawOverlays = true, isWallpaperActive = true), partner = Partner.Joined("Priya"))

        composeRule.onNodeWithText(string(R.string.home_title_paired_with, "Priya")).assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.pairing_code_label)).assertDoesNotExist()
    }

    @Test
    fun aPartnerWithoutANameIsCalledYourPartner() {
        setScreen(SetupStatus(canDrawOverlays = true, isWallpaperActive = true), partner = Partner.Joined(null))

        composeRule.onNodeWithText(string(R.string.home_partner_card_fallback)).assertIsDisplayed()
    }

    @Test
    fun theGearOpensSettings() {
        setScreen(SetupStatus(canDrawOverlays = true, isWallpaperActive = true))

        composeRule.onNodeWithContentDescription(string(R.string.settings_title)).performClick()

        assertEquals(listOf("settings"), calls)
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
