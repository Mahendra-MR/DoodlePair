package com.doodlepair.app.ui.textnote

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.doodlepair.app.R
import com.doodlepair.app.data.model.TextNote
import com.doodlepair.app.ui.string
import com.doodlepair.app.ui.theme.DoodlePairTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TextNoteScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val calls = mutableListOf<String>()

    private fun setScreen(state: TextNoteUiState) {
        composeRule.setContent {
            DoodlePairTheme {
                TextNoteScreen(
                    uiState = state,
                    onTextChange = {},
                    onSend = { calls += "send" },
                    onSendQuick = { calls += "quick$it" },
                    onDismiss = { calls += "dismiss" },
                )
            }
        }
    }

    @Test
    fun addIsDisabledWhileEmpty() {
        setScreen(TextNoteUiState())

        composeRule.onNodeWithText(string(R.string.text_note_add)).assertIsNotEnabled()
    }

    @Test
    fun addSendsTheText() {
        setScreen(TextNoteUiState(text = "Miss you"))

        composeRule.onNodeWithText(string(R.string.text_note_add)).assertIsEnabled().performClick()

        assertEquals(listOf("send"), calls)
    }

    @Test
    fun showsHowManyCharactersAreLeft() {
        setScreen(TextNoteUiState(text = "Miss you"))

        composeRule.onNodeWithText("8 / ${TextNote.MAX_LENGTH}").assertIsDisplayed()
    }

    @Test
    fun showsAnErrorWhenSendingFailed() {
        setScreen(TextNoteUiState(text = "Hi", errorMessage = R.string.error_text_note_failed))

        composeRule.onNodeWithText(string(R.string.error_text_note_failed)).assertIsDisplayed()
    }

    @Test
    fun cancelCloses() {
        setScreen(TextNoteUiState(text = "Hi"))

        composeRule.onNodeWithText(string(R.string.dialog_cancel)).performClick()

        assertEquals(listOf("dismiss"), calls)
    }
}
