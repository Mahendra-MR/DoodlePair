package com.doodlepair.app.ui.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.doodlepair.app.R
import com.doodlepair.app.data.model.DisplayName
import com.doodlepair.app.data.model.FadeOption
import com.doodlepair.app.data.model.ShortcutOption
import com.doodlepair.app.data.model.ShortcutSettings
import com.doodlepair.app.data.model.WallpaperBackground
import com.doodlepair.app.ui.components.BrandCard
import com.doodlepair.app.ui.components.ChoiceRow
import com.doodlepair.app.ui.components.RowDivider
import com.doodlepair.app.ui.components.SectionTitle
import com.doodlepair.app.ui.components.SettingRow
import com.doodlepair.app.ui.theme.DoodlePairTheme

@Composable
fun SettingsRoute(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = viewModel(factory = SettingsViewModel.Factory),
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    BackHandler(onBack = onBack)

    SettingsScreen(
        uiState = uiState,
        canAddTile = QuickSettingsTile.canRequestAdd,
        onBack = onBack,
        onDisplayNameSaved = viewModel::onDisplayNameSaved,
        onShortcutChange = viewModel::onShortcutChange,
        onWallpaperBackgroundChange = viewModel::onWallpaperBackgroundChange,
        onFadeOptionChange = viewModel::onFadeOptionChange,
        onAddTile = { QuickSettingsTile.requestAdd(context) },
    )
}

@Composable
fun SettingsScreen(
    uiState: SettingsUiState,
    canAddTile: Boolean,
    onBack: () -> Unit,
    onDisplayNameSaved: (String) -> Unit,
    onShortcutChange: (ShortcutOption, Boolean) -> Unit,
    onWallpaperBackgroundChange: (WallpaperBackground) -> Unit,
    onFadeOptionChange: (FadeOption) -> Unit,
    onAddTile: () -> Unit,
) {
    Scaffold { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.offset(x = (-12).dp)) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.pairing_back))
                }
                Text(text = stringResource(R.string.settings_title), style = MaterialTheme.typography.headlineMedium)
            }

            SectionTitle(stringResource(R.string.settings_profile_section))
            DisplayNameCard(displayName = uiState.displayName, onSave = onDisplayNameSaved)

            SectionTitle(stringResource(R.string.settings_wallpaper_section))
            WallpaperCard(
                background = uiState.wallpaperBackground,
                fadeOption = uiState.fadeOption,
                onBackgroundChange = onWallpaperBackgroundChange,
                onFadeOptionChange = onFadeOptionChange,
            )

            SectionTitle(stringResource(R.string.settings_open_section))
            OpenDrawingCard(
                shortcuts = uiState.shortcuts,
                canAddTile = canAddTile,
                onShortcutChange = onShortcutChange,
                onAddTile = onAddTile,
            )

            SectionTitle(stringResource(R.string.settings_finish_section))
            FinishDrawingCard(shortcuts = uiState.shortcuts, onShortcutChange = onShortcutChange)
            Spacer(Modifier.height(32.dp))
        }
    }
}

@Composable
private fun WallpaperCard(
    background: WallpaperBackground,
    fadeOption: FadeOption,
    onBackgroundChange: (WallpaperBackground) -> Unit,
    onFadeOptionChange: (FadeOption) -> Unit,
) {
    BrandCard {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(stringResource(R.string.settings_background_title), style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(12.dp))
            ChoiceRow(
                options = WallpaperBackground.entries,
                selected = background,
                label = { stringResource(it.labelRes()) },
                onSelect = onBackgroundChange,
            )
        }
        RowDivider()
        Column(modifier = Modifier.padding(16.dp)) {
            Text(stringResource(R.string.settings_fade_title), style = MaterialTheme.typography.titleSmall)
            Text(
                text = stringResource(R.string.settings_fade_description),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(12.dp))
            ChoiceRow(
                options = FadeOption.entries,
                selected = fadeOption,
                label = { stringResource(it.labelRes()) },
                onSelect = onFadeOptionChange,
            )
        }
    }
}

private fun WallpaperBackground.labelRes(): Int = when (this) {
    WallpaperBackground.DotGrid -> R.string.background_dot_grid
    WallpaperBackground.GraphPaper -> R.string.background_graph_paper
    WallpaperBackground.Plain -> R.string.background_plain
}

private fun FadeOption.labelRes(): Int = when (this) {
    FadeOption.Never -> R.string.fade_never
    FadeOption.OneDay -> R.string.fade_one_day
    FadeOption.OneWeek -> R.string.fade_one_week
}

@Composable
private fun OpenDrawingCard(
    shortcuts: ShortcutSettings,
    canAddTile: Boolean,
    onShortcutChange: (ShortcutOption, Boolean) -> Unit,
    onAddTile: () -> Unit,
) {
    BrandCard {
        ShortcutSwitchRow(
            icon = Icons.Rounded.Home,
            title = stringResource(R.string.settings_double_tap_title),
            description = stringResource(R.string.settings_double_tap_description),
            option = ShortcutOption.DoubleTapHome,
            shortcuts = shortcuts,
            onShortcutChange = onShortcutChange,
        )
        RowDivider()
        ShortcutSwitchRow(
            icon = Icons.Rounded.Notifications,
            title = stringResource(R.string.settings_notification_title),
            description = stringResource(R.string.settings_notification_description),
            option = ShortcutOption.NotificationButton,
            shortcuts = shortcuts,
            onShortcutChange = onShortcutChange,
        )
        RowDivider()
        ShortcutSwitchRow(
            icon = Icons.Rounded.Edit,
            title = stringResource(R.string.settings_floating_pen_title),
            description = stringResource(R.string.settings_floating_pen_description),
            option = ShortcutOption.FloatingPen,
            shortcuts = shortcuts,
            onShortcutChange = onShortcutChange,
        )
        RowDivider()
        SettingRow(
            icon = Icons.Rounded.KeyboardArrowDown,
            title = stringResource(R.string.settings_tile_title),
            description = stringResource(
                if (canAddTile) R.string.settings_tile_description else R.string.settings_tile_description_manual,
            ),
        ) {
            if (canAddTile) {
                TextButton(onClick = onAddTile) { Text(stringResource(R.string.settings_tile_add)) }
            }
        }
    }
}

@Composable
private fun FinishDrawingCard(
    shortcuts: ShortcutSettings,
    onShortcutChange: (ShortcutOption, Boolean) -> Unit,
) {
    BrandCard {
        SettingRow(
            icon = Icons.Rounded.Check,
            title = stringResource(R.string.settings_finish_done_title),
            description = stringResource(R.string.settings_finish_done_description),
        )
        RowDivider()
        ShortcutSwitchRow(
            icon = Icons.AutoMirrored.Rounded.ArrowBack,
            title = stringResource(R.string.settings_finish_back_title),
            description = stringResource(R.string.settings_finish_back_description),
            option = ShortcutOption.BackToFinish,
            shortcuts = shortcuts,
            onShortcutChange = onShortcutChange,
        )
        RowDivider()
        ShortcutSwitchRow(
            icon = Icons.Rounded.Close,
            title = stringResource(R.string.settings_finish_two_finger_title),
            description = stringResource(R.string.settings_finish_two_finger_description),
            option = ShortcutOption.TwoFingerTapToFinish,
            shortcuts = shortcuts,
            onShortcutChange = onShortcutChange,
        )
        RowDivider()
        SettingRow(
            icon = Icons.Rounded.KeyboardArrowDown,
            title = stringResource(R.string.settings_finish_tile_title),
            description = stringResource(R.string.settings_finish_tile_description),
        )
    }
}

@Composable
private fun ShortcutSwitchRow(
    icon: ImageVector,
    title: String,
    description: String,
    option: ShortcutOption,
    shortcuts: ShortcutSettings,
    onShortcutChange: (ShortcutOption, Boolean) -> Unit,
) {
    SettingRow(icon = icon, title = title, description = description) {
        Switch(
            checked = shortcuts.isEnabled(option),
            onCheckedChange = { onShortcutChange(option, it) },
            modifier = Modifier.semantics { contentDescription = title },
        )
    }
}

@Composable
private fun DisplayNameCard(displayName: String, onSave: (String) -> Unit) {
    var showDialog by rememberSaveable { mutableStateOf(false) }
    BrandCard {
        SettingRow(
            icon = Icons.Rounded.Person,
            title = stringResource(R.string.home_name_label),
            description = displayName.ifEmpty { stringResource(R.string.home_name_empty) },
        ) {
            TextButton(onClick = { showDialog = true }) {
                Text(stringResource(if (displayName.isEmpty()) R.string.home_name_add else R.string.home_name_edit))
            }
        }
    }
    if (showDialog) {
        DisplayNameDialog(
            initialName = displayName,
            onSave = {
                showDialog = false
                onSave(it)
            },
            onDismiss = { showDialog = false },
        )
    }
}

@Composable
private fun DisplayNameDialog(initialName: String, onSave: (String) -> Unit, onDismiss: () -> Unit) {
    var name by rememberSaveable { mutableStateOf(initialName) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.home_name_label)) },
        text = {
            Column {
                Text(stringResource(R.string.home_name_dialog_body))
                Spacer(Modifier.height(16.dp))
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(DisplayName.MAX_LENGTH) },
                    placeholder = { Text(stringResource(R.string.home_name_empty)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(onDone = { onSave(name) }),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(name) }) { Text(stringResource(R.string.dialog_save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.dialog_cancel)) }
        },
    )
}

@Preview(showBackground = true)
@Composable
private fun SettingsScreenPreview() {
    DoodlePairTheme {
        SettingsScreen(
            uiState = SettingsUiState(displayName = "Mahendra"),
            canAddTile = true,
            onBack = {},
            onDisplayNameSaved = {},
            onShortcutChange = { _, _ -> },
            onWallpaperBackgroundChange = {},
            onFadeOptionChange = {},
            onAddTile = {},
        )
    }
}
