package com.doodlepair.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.doodlepair.app.data.model.PairCode

private val BoxShape = RoundedCornerShape(14.dp)

private val CodeCharStyle = TextStyle(
    fontFamily = FontFamily.Monospace,
    fontWeight = FontWeight.SemiBold,
    fontSize = 24.sp,
)

/** Shows a pair code as one box per character; used for display and as the input's face. */
@Composable
fun PairCodeBoxes(
    code: String,
    modifier: Modifier = Modifier,
    isError: Boolean = false,
    focusedIndex: Int? = null,
) {
    Row(modifier = modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        repeat(PairCode.LENGTH) { index ->
            CodeBox(
                char = code.getOrNull(index),
                isFocused = index == focusedIndex,
                isError = isError,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

/** Text field for a pair code, drawn as [PairCodeBoxes] with the next empty box highlighted. */
@Composable
fun PairCodeInput(
    code: String,
    onCodeChange: (String) -> Unit,
    onDone: () -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    isError: Boolean = false,
    enabled: Boolean = true,
) {
    var isFocused by remember { mutableStateOf(false) }
    BasicTextField(
        value = code,
        onValueChange = onCodeChange,
        enabled = enabled,
        singleLine = true,
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Characters,
            autoCorrectEnabled = false,
            imeAction = ImeAction.Done,
        ),
        keyboardActions = KeyboardActions(onDone = { onDone() }),
        // The boxes draw the text, so the field's own cursor stays hidden.
        cursorBrush = SolidColor(Color.Transparent),
        modifier = modifier
            .fillMaxWidth()
            .semantics { contentDescription = label }
            .onFocusChanged { isFocused = it.isFocused },
        decorationBox = {
            PairCodeBoxes(
                code = code,
                isError = isError,
                focusedIndex = if (isFocused) code.length.coerceAtMost(PairCode.LENGTH - 1) else null,
            )
        },
    )
}

@Composable
private fun CodeBox(
    char: Char?,
    isFocused: Boolean,
    isError: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val borderColor = when {
        isError -> colors.error
        isFocused -> colors.primary
        else -> colors.outlineVariant
    }
    Box(
        modifier = modifier
            .aspectRatio(CODE_BOX_ASPECT_RATIO)
            .background(colors.surfaceContainerLowest, BoxShape)
            .border(if (isFocused || isError) 2.dp else 1.dp, borderColor, BoxShape),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = char?.toString().orEmpty(), style = CodeCharStyle, color = colors.onSurface)
    }
}

private const val CODE_BOX_ASPECT_RATIO = 0.82f
