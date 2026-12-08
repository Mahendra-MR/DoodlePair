package com.doodlepair.app.ui.pairing

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.doodlepair.app.R
import com.doodlepair.app.data.model.PairCode
import com.doodlepair.app.ui.string
import com.doodlepair.app.ui.theme.DoodlePairTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PairingScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val calls = mutableListOf<String>()

    private fun setScreen(initialState: PairingUiState) {
        composeRule.setContent {
            // Holds state like the ViewModel would, so typing and buttons behave as in the app.
            var state by remember { mutableStateOf(initialState) }
            DoodlePairTheme {
                PairingScreen(
                    uiState = state,
                    onCreateSelected = { calls += "create" },
                    onJoinSelected = { calls += "join" },
                    onBack = { calls += "back" },
                    onCodeChange = { state = state.copy(code = PairCode.normalize(it)) },
                    onNewCode = { calls += "newCode" },
                    onShareCode = { calls += "share" },
                    onJoin = { calls += "pair" },
                )
            }
        }
    }

    @Test
    fun choiceScreen_offersBothWaysToPair() {
        setScreen(PairingUiState())

        composeRule.onNodeWithText(string(R.string.pairing_choose_title)).assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.pairing_create_option_title)).performClick()
        composeRule.onNodeWithText(string(R.string.pairing_join_option_title)).performClick()

        assertEquals(listOf("create", "join"), calls)
    }

    @Test
    fun createStep_showsTheCodeAndLetsYouShareAndContinue() {
        setScreen(PairingUiState(step = PairingStep.Create, code = "K7QH2M"))

        "K7QH2M".forEach { composeRule.onNodeWithText(it.toString()).assertIsDisplayed() }
        composeRule.onNodeWithText(string(R.string.pairing_share_code)).performClick()
        composeRule.onNodeWithText(string(R.string.pairing_new_code)).performClick()
        composeRule.onNodeWithText(string(R.string.pairing_create_continue)).assertIsEnabled().performClick()

        assertEquals(listOf("share", "newCode", "pair"), calls)
    }

    @Test
    fun joinStep_pairIsDisabledUntilTheCodeIsComplete() {
        setScreen(PairingUiState(step = PairingStep.Join))
        val pairButton = composeRule.onNodeWithText(string(R.string.pairing_join))

        pairButton.assertIsNotEnabled()
        composeRule.onNode(hasSetTextAction()).performTextInput("k7qh2m")

        pairButton.assertIsEnabled()
    }

    @Test
    fun joinStep_charactersCodesNeverUseAreIgnored() {
        setScreen(PairingUiState(step = PairingStep.Join))

        composeRule.onNode(hasSetTextAction()).performTextInput("K7Q0H1")

        composeRule.onNodeWithText(string(R.string.pairing_join)).assertIsNotEnabled()
        composeRule.onNodeWithText(string(R.string.pairing_join_hint)).assertIsDisplayed()
    }

    @Test
    fun joinStep_showsTheErrorInsteadOfTheHint() {
        setScreen(PairingUiState(step = PairingStep.Join, code = "K7QH2M", errorMessage = R.string.error_pair_full))

        composeRule.onNodeWithText(string(R.string.error_pair_full)).assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.pairing_join_hint)).assertDoesNotExist()
    }

    @Test
    fun backArrow_returnsToTheChoice() {
        setScreen(PairingUiState(step = PairingStep.Join))

        composeRule.onNodeWithContentDescription(string(R.string.pairing_back)).performClick()

        assertEquals(listOf("back"), calls)
    }
}
