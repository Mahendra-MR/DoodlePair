package com.doodlepair.app.ui.settings

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.doodlepair.app.R
import com.doodlepair.app.ui.string
import com.doodlepair.app.ui.theme.DoodlePairTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SettingsScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val calls = mutableListOf<String>()

    private fun setScreen(state: SettingsUiState = SettingsUiState(), canAddTile: Boolean = true) {
        composeRule.setContent {
            DoodlePairTheme {
                SettingsScreen(
                    uiState = state,
                    canAddTile = canAddTile,
                    onBack = { calls += "back" },
                    onDisplayNameSaved = { calls += "name:$it" },
                    onShortcutChange = { option, enabled -> calls += "${option.key}:$enabled" },
                    onAddTile = { calls += "tile" },
                )
            }
        }
    }

    @Test
    fun yourNameCanBeAddedHere() {
        setScreen()

        composeRule.onNodeWithText(string(R.string.home_name_add)).performClick()
        composeRule.onNode(hasSetTextAction()).performTextInput("Mahendra")
        composeRule.onNodeWithText(string(R.string.dialog_save)).performClick()

        assertEquals(listOf("name:Mahendra"), calls)
    }

    @Test
    fun theFloatingPenIsOffAndCanBeTurnedOn() {
        setScreen()

        composeRule.onNodeWithContentDescription(string(R.string.settings_floating_pen_title))
            .performScrollTo().assertIsOff().performClick()

        assertEquals(listOf("floating_pen:true"), calls)
    }

    @Test
    fun doubleTapAndBackAreOnByDefault() {
        setScreen()

        composeRule.onNodeWithContentDescription(string(R.string.settings_double_tap_title)).performScrollTo().assertIsOn()
        composeRule.onNodeWithContentDescription(string(R.string.settings_finish_back_title)).performScrollTo().assertIsOn()
    }

    @Test
    fun twoFingerTapCanBeTurnedOn() {
        setScreen()

        composeRule.onNodeWithContentDescription(string(R.string.settings_finish_two_finger_title))
            .performScrollTo().assertIsOff().performClick()

        assertEquals(listOf("two_finger_tap_to_finish:true"), calls)
    }

    @Test
    fun theTileCanBeAddedWhereTheSystemAllowsIt() {
        setScreen(canAddTile = true)

        composeRule.onNodeWithText(string(R.string.settings_tile_add)).performClick()

        assertEquals(listOf("tile"), calls)
    }

    @Test
    fun explainsHowToFinishDrawing() {
        setScreen()

        composeRule.onNodeWithText(string(R.string.settings_finish_done_description)).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun backArrowGoesBack() {
        setScreen()

        composeRule.onNodeWithContentDescription(string(R.string.pairing_back)).performClick()

        assertEquals(listOf("back"), calls)
    }
}
