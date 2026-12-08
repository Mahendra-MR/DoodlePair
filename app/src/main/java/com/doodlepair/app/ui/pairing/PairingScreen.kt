package com.doodlepair.app.ui.pairing

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.doodlepair.app.R
import com.doodlepair.app.ui.components.PairCodeBoxes
import com.doodlepair.app.ui.components.PairCodeInput
import com.doodlepair.app.ui.theme.DoodlePairTheme

@Composable
fun PairingRoute(viewModel: PairingViewModel = viewModel(factory = PairingViewModel.Factory)) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    // System back returns to the choice screen instead of closing the app.
    BackHandler(enabled = uiState.step != PairingStep.Choose) { viewModel.onBack() }

    PairingScreen(
        uiState = uiState,
        onCreateSelected = viewModel::onCreateSelected,
        onJoinSelected = viewModel::onJoinSelected,
        onBack = viewModel::onBack,
        onCodeChange = viewModel::onCodeChange,
        onNewCode = viewModel::onNewCode,
        onShareCode = {
            sharePairCode(context, uiState.code)
            viewModel.onCodeShared()
        },
        onJoin = viewModel::onJoin,
    )
}

@Composable
fun PairingScreen(
    uiState: PairingUiState,
    onCreateSelected: () -> Unit,
    onJoinSelected: () -> Unit,
    onBack: () -> Unit,
    onCodeChange: (String) -> Unit,
    onNewCode: () -> Unit,
    onShareCode: () -> Unit,
    onJoin: () -> Unit,
) {
    Scaffold { innerPadding ->
        AnimatedContent(
            targetState = uiState.step,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "pairingStep",
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding(),
        ) { step ->
            when (step) {
                PairingStep.Choose -> ChooseStep(onCreateSelected = onCreateSelected, onJoinSelected = onJoinSelected)
                PairingStep.Create -> CreateStep(
                    uiState = uiState,
                    onBack = onBack,
                    onNewCode = onNewCode,
                    onShareCode = onShareCode,
                    onContinue = onJoin,
                )
                PairingStep.Join -> JoinStep(
                    uiState = uiState,
                    onBack = onBack,
                    onCodeChange = onCodeChange,
                    onJoin = onJoin,
                )
            }
        }
    }
}

@Composable
private fun ChooseStep(onCreateSelected: () -> Unit, onJoinSelected: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 32.dp),
    ) {
        Spacer(Modifier.height(24.dp))
        Image(
            painter = painterResource(R.drawable.ic_logo_mark),
            contentDescription = null,
            modifier = Modifier.size(width = 60.dp, height = 40.dp),
        )
        Spacer(Modifier.height(28.dp))
        StepHeader(
            title = stringResource(R.string.pairing_choose_title),
            body = stringResource(R.string.pairing_choose_body),
        )
        Spacer(Modifier.height(32.dp))
        PairingOptionCard(
            icon = Icons.Rounded.Add,
            title = stringResource(R.string.pairing_create_option_title),
            description = stringResource(R.string.pairing_create_option_description),
            onClick = onCreateSelected,
        )
        Spacer(Modifier.height(12.dp))
        PairingOptionCard(
            icon = Icons.Rounded.Edit,
            title = stringResource(R.string.pairing_join_option_title),
            description = stringResource(R.string.pairing_join_option_description),
            onClick = onJoinSelected,
        )
        Spacer(Modifier.height(24.dp))
        Text(
            text = stringResource(R.string.pairing_choose_footer),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun CreateStep(
    uiState: PairingUiState,
    onBack: () -> Unit,
    onNewCode: () -> Unit,
    onShareCode: () -> Unit,
    onContinue: () -> Unit,
) {
    StepLayout(
        onBack = onBack,
        title = stringResource(R.string.pairing_create_title),
        body = stringResource(R.string.pairing_create_body),
        primaryLabel = stringResource(R.string.pairing_create_continue),
        uiState = uiState,
        onPrimary = onContinue,
    ) {
        PairCodeBoxes(code = uiState.code, isError = uiState.errorMessage != null)
        ErrorText(uiState.errorMessage)
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onShareCode, enabled = !uiState.isJoining) {
                ButtonIcon(Icons.Rounded.Share)
                Text(stringResource(R.string.pairing_share_code))
            }
            TextButton(onClick = onNewCode, enabled = !uiState.isJoining) {
                ButtonIcon(Icons.Rounded.Refresh)
                Text(stringResource(R.string.pairing_new_code))
            }
        }
    }
}

@Composable
private fun JoinStep(
    uiState: PairingUiState,
    onBack: () -> Unit,
    onCodeChange: (String) -> Unit,
    onJoin: () -> Unit,
) {
    val focusRequester = remember { FocusRequester() }
    // Opening the keyboard straight away saves a tap: typing is the only thing to do here.
    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    StepLayout(
        onBack = onBack,
        title = stringResource(R.string.pairing_join_title),
        body = stringResource(R.string.pairing_join_body),
        primaryLabel = stringResource(R.string.pairing_join),
        uiState = uiState,
        onPrimary = onJoin,
    ) {
        PairCodeInput(
            code = uiState.code,
            onCodeChange = onCodeChange,
            onDone = onJoin,
            label = stringResource(R.string.pairing_code_label),
            isError = uiState.errorMessage != null,
            enabled = !uiState.isJoining,
            modifier = Modifier.focusRequester(focusRequester),
        )
        if (uiState.errorMessage != null) {
            ErrorText(uiState.errorMessage)
        } else {
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.pairing_join_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Shared frame for the Create and Join steps: back, heading, content, and one main button. */
@Composable
private fun StepLayout(
    onBack: () -> Unit,
    title: String,
    body: String,
    primaryLabel: String,
    uiState: PairingUiState,
    onPrimary: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 16.dp),
    ) {
        IconButton(onClick = onBack, enabled = !uiState.isJoining, modifier = Modifier.offset(x = (-12).dp)) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.pairing_back))
        }
        Spacer(Modifier.height(24.dp))
        StepHeader(title = title, body = body)
        Spacer(Modifier.height(32.dp))
        content()
        Spacer(Modifier.weight(1f))
        PrimaryButton(
            label = primaryLabel,
            enabled = uiState.canJoin,
            isLoading = uiState.isJoining,
            onClick = onPrimary,
        )
    }
}

@Composable
private fun StepHeader(title: String, body: String) {
    Text(text = title, style = MaterialTheme.typography.headlineMedium)
    Spacer(Modifier.height(8.dp))
    Text(
        text = body,
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun PairingOptionCard(
    icon: ImageVector,
    title: String,
    description: String,
    onClick: () -> Unit,
) {
    OutlinedCard(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(MaterialTheme.colorScheme.surfaceVariant, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(imageVector = icon, contentDescription = null)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ErrorText(messageRes: Int?) {
    if (messageRes == null) return
    Spacer(Modifier.height(8.dp))
    Text(
        text = stringResource(messageRes),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.error,
    )
}

@Composable
private fun ButtonIcon(icon: ImageVector) {
    Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
    Spacer(Modifier.width(ButtonDefaults.IconSpacing))
}

@Composable
private fun PrimaryButton(
    label: String,
    enabled: Boolean,
    isLoading: Boolean,
    onClick: () -> Unit,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp),
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.onPrimary,
            )
        } else {
            Text(label, style = MaterialTheme.typography.titleSmall)
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun ChooseStepPreview() {
    DoodlePairTheme { PairingPreview(PairingUiState()) }
}

@Preview(showBackground = true)
@Composable
private fun CreateStepPreview() {
    DoodlePairTheme { PairingPreview(PairingUiState(step = PairingStep.Create, code = "K7QH2M")) }
}

@Preview(showBackground = true)
@Composable
private fun JoinStepPreview() {
    DoodlePairTheme { PairingPreview(PairingUiState(step = PairingStep.Join, code = "K7Q")) }
}

@Composable
private fun PairingPreview(uiState: PairingUiState) {
    PairingScreen(
        uiState = uiState,
        onCreateSelected = {},
        onJoinSelected = {},
        onBack = {},
        onCodeChange = {},
        onNewCode = {},
        onShareCode = {},
        onJoin = {},
    )
}
