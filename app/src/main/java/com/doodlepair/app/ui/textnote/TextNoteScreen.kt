package com.doodlepair.app.ui.textnote

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.doodlepair.app.R
import com.doodlepair.app.data.model.QuickReactions
import com.doodlepair.app.data.model.TextNote
import com.doodlepair.app.ui.theme.DoodlePairTheme

private val ScrimColor = Color(0x66000000)

@Composable
fun TextNoteRoute(
    onClose: () -> Unit,
    viewModel: TextNoteViewModel = viewModel(factory = TextNoteViewModel.Factory),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(uiState.isSent) { if (uiState.isSent) onClose() }

    TextNoteScreen(
        uiState = uiState,
        onTextChange = viewModel::onTextChange,
        onSend = viewModel::onSend,
        onSendQuick = viewModel::onSendQuick,
        onDismiss = onClose,
    )
}

/** A sheet at the bottom over a dimmed backdrop; tapping the backdrop cancels. */
@Composable
fun TextNoteScreen(
    uiState: TextNoteUiState,
    onTextChange: (String) -> Unit,
    onSend: () -> Unit,
    onSendQuick: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ScrimColor)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss,
            ),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(12.dp)
                // Swallow taps on the sheet so they don't reach the backdrop.
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {},
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(text = stringResource(R.string.text_note_title), style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(12.dp))
                QuickReactionChips(enabled = !uiState.isSending, onSendQuick = onSendQuick)
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = uiState.text,
                    onValueChange = onTextChange,
                    placeholder = { Text(stringResource(R.string.text_note_hint)) },
                    enabled = !uiState.isSending,
                    isError = uiState.errorMessage != null,
                    supportingText = { SupportingText(uiState) },
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Send,
                    ),
                    keyboardActions = KeyboardActions(onSend = { onSend() }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester),
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                ) {
                    TextButton(onClick = onDismiss) { Text(stringResource(R.string.dialog_cancel)) }
                    Button(onClick = onSend, enabled = uiState.canSend) {
                        if (uiState.isSending) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary,
                            )
                        } else {
                            Text(stringResource(R.string.text_note_add))
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun QuickReactionChips(enabled: Boolean, onSendQuick: (Int) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        QuickReactions.all.forEachIndexed { index, reaction ->
            SuggestionChip(
                onClick = { onSendQuick(index) },
                label = { Text(reaction) },
                enabled = enabled,
            )
        }
    }
}

@Composable
private fun SupportingText(uiState: TextNoteUiState) {
    val errorMessage = uiState.errorMessage
    if (errorMessage != null) {
        Text(stringResource(errorMessage))
    } else {
        Text("${uiState.text.length} / ${TextNote.MAX_LENGTH}")
    }
}

@Preview
@Composable
private fun TextNoteScreenPreview() {
    DoodlePairTheme {
        TextNoteScreen(
            uiState = TextNoteUiState(text = "Miss you already"),
            onTextChange = {},
            onSend = {},
            onSendQuick = {},
            onDismiss = {},
        )
    }
}
