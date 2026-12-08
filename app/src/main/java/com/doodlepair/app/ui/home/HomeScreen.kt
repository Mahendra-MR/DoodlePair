package com.doodlepair.app.ui.home

import android.Manifest
import android.text.format.DateUtils
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ExitToApp
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.doodlepair.app.BuildConfig
import com.doodlepair.app.R
import com.doodlepair.app.data.model.Partner
import com.doodlepair.app.data.model.PenStyle
import com.doodlepair.app.data.model.Presence
import com.doodlepair.app.overlay.OverlayService
import com.doodlepair.app.ui.components.BrandCard
import com.doodlepair.app.ui.components.PairCodeBoxes
import com.doodlepair.app.ui.components.RowDivider
import com.doodlepair.app.ui.components.SectionTitle
import com.doodlepair.app.ui.components.SettingRow
import com.doodlepair.app.ui.pairing.sharePairCode
import com.doodlepair.app.ui.settings.SettingsRoute
import com.doodlepair.app.ui.theme.DoodlePairTheme

// Every pen colour is bright, so a dark check reads on all of them in both themes.
private val SwatchCheckColor = Color(0xFF16181C)

@Composable
fun HomeRoute() {
    // Settings is a sub-screen of Home; a saved flag keeps it open across rotation.
    var showSettings by rememberSaveable { mutableStateOf(false) }
    if (showSettings) {
        SettingsRoute(onBack = { showSettings = false })
    } else {
        HomeContent(onOpenSettings = { showSettings = true })
    }
}

@Composable
private fun HomeContent(
    onOpenSettings: () -> Unit,
    viewModel: HomeViewModel = viewModel(factory = HomeViewModel.Factory),
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val isPenRunning by OverlayService.isRunning.collectAsStateWithLifecycle()
    var setupStatus by remember { mutableStateOf(DeviceSetup.readStatus(context)) }
    val snackbarHostState = remember { SnackbarHostState() }

    // The pen starts either way; the notification only adds a quick "Stop" action.
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { OverlayService.start(context) }
    val storagePermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted -> if (granted) viewModel.onSaveDrawing() else viewModel.onStoragePermissionDenied() }

    // Permissions and wallpaper change in system settings, so re-check on every return.
    LifecycleResumeEffect(Unit) {
        setupStatus = DeviceSetup.readStatus(context)
        viewModel.onSetupStatusChanged(setupStatus)
        onPauseOrDispose { }
    }

    LaunchedEffect(uiState.messageRes) {
        val messageRes = uiState.messageRes ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(context.getString(messageRes))
        viewModel.onMessageShown()
    }

    HomeScreen(
        uiState = uiState,
        setupStatus = setupStatus,
        isPenRunning = isPenRunning,
        snackbarHostState = snackbarHostState,
        onAllowOverlay = { DeviceSetup.openOverlayPermissionSettings(context) },
        onSetWallpaper = { DeviceSetup.openLiveWallpaperPicker(context) },
        onAllowBattery = { DeviceSetup.openBatterySettings(context) },
        onTogglePen = {
            when {
                isPenRunning -> OverlayService.stop(context)
                DeviceSetup.needsNotificationPermission(context) ->
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                else -> OverlayService.start(context)
            }
        },
        onPenColorSelected = viewModel::onPenColorSelected,
        onPenWidthSelected = viewModel::onPenWidthSelected,
        onShareCode = { sharePairCode(context, uiState.pairCode) },
        onOpenSettings = onOpenSettings,
        onClearCanvas = viewModel::onClearCanvas,
        onSaveDrawing = {
            if (viewModel.needsStoragePermission && !DeviceSetup.hasStoragePermission(context)) {
                storagePermissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
            } else {
                viewModel.onSaveDrawing()
            }
        },
        onLeavePair = {
            OverlayService.stop(context)
            viewModel.onLeavePair()
        },
    )
}

@Composable
fun HomeScreen(
    uiState: HomeUiState,
    setupStatus: SetupStatus,
    isPenRunning: Boolean,
    snackbarHostState: SnackbarHostState,
    onAllowOverlay: () -> Unit,
    onSetWallpaper: () -> Unit,
    onAllowBattery: () -> Unit,
    onTogglePen: () -> Unit,
    onPenColorSelected: (Int) -> Unit,
    onPenWidthSelected: (Float) -> Unit,
    onShareCode: () -> Unit,
    onOpenSettings: () -> Unit,
    onClearCanvas: () -> Unit,
    onSaveDrawing: () -> Unit,
    onLeavePair: () -> Unit,
) {
    var showClearDialog by rememberSaveable { mutableStateOf(false) }

    Scaffold(snackbarHost = { SnackbarHost(snackbarHostState) }) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 32.dp),
        ) {
            HomeHeader(partner = uiState.partner, onOpenSettings = onOpenSettings)
            Spacer(Modifier.height(24.dp))
            when (val partner = uiState.partner) {
                Partner.NotJoined -> WaitingForPartnerCard(pairCode = uiState.pairCode, onShareCode = onShareCode)
                is Partner.Joined -> PartnerCard(partner = partner)
            }

            SectionTitle(stringResource(R.string.home_setup_title))
            SetupCard(
                setupStatus = setupStatus,
                isPenRunning = isPenRunning,
                onAllowOverlay = onAllowOverlay,
                onSetWallpaper = onSetWallpaper,
                onAllowBattery = onAllowBattery,
                onTogglePen = onTogglePen,
            )

            SectionTitle(stringResource(R.string.home_pen_color_title))
            PenColorPicker(
                colors = PenStyle.colors,
                selectedColor = uiState.penColor,
                onColorSelected = onPenColorSelected,
            )

            SectionTitle(stringResource(R.string.home_pen_width_title))
            PenWidthPicker(
                selectedWidth = uiState.penWidth,
                penColor = Color(uiState.penColor),
                onWidthSelected = onPenWidthSelected,
            )

            Spacer(Modifier.height(32.dp))
            CanvasActions(
                onSaveDrawing = onSaveDrawing,
                onClearCanvas = { showClearDialog = true },
                onLeavePair = onLeavePair,
            )
            if (BuildConfig.DEBUG) TestCrashButton()
        }
    }

    if (showClearDialog) {
        ClearCanvasDialog(
            onConfirm = {
                showClearDialog = false
                onClearCanvas()
            },
            onDismiss = { showClearDialog = false },
        )
    }
}

@Composable
private fun partnerName(partner: Partner.Joined): String =
    partner.name ?: stringResource(R.string.home_partner_fallback)

@Composable
private fun HomeHeader(partner: Partner, onOpenSettings: () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Image(
            painter = painterResource(R.drawable.ic_logo_mark),
            contentDescription = null,
            modifier = Modifier.size(width = 48.dp, height = 32.dp),
        )
        Spacer(Modifier.weight(1f))
        IconButton(onClick = onOpenSettings, modifier = Modifier.offset(x = 12.dp)) {
            Icon(Icons.Rounded.Settings, contentDescription = stringResource(R.string.settings_title))
        }
    }
    Spacer(Modifier.height(20.dp))
    val title = when (partner) {
        Partner.NotJoined -> stringResource(R.string.home_title_waiting)
        is Partner.Joined -> stringResource(R.string.home_title_paired_with, partnerName(partner))
    }
    val subtitle = when (partner) {
        Partner.NotJoined -> stringResource(R.string.home_subtitle_waiting)
        is Partner.Joined -> stringResource(R.string.home_subtitle)
    }
    Text(text = title, style = MaterialTheme.typography.headlineMedium)
    Spacer(Modifier.height(4.dp))
    Text(
        text = subtitle,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/** Shown until the partner joins: the code is still needed so it can be sent to them. */
@Composable
private fun WaitingForPartnerCard(pairCode: String, onShareCode: () -> Unit) {
    BrandCard {
        Column(modifier = Modifier.padding(20.dp)) {
            Text(
                text = stringResource(R.string.pairing_code_label),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(12.dp))
            PairCodeBoxes(code = pairCode)
            Spacer(Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.home_pair_code_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(12.dp))
            OutlinedButton(onClick = onShareCode) {
                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
                Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                Text(stringResource(R.string.pairing_share_code))
            }
        }
    }
}

/** Once the partner has joined, the code is no longer useful, so show who they are instead. */
@Composable
private fun PartnerCard(partner: Partner.Joined) {
    val name = partner.name ?: stringResource(R.string.home_partner_card_fallback)
    BrandCard {
        Row(
            modifier = Modifier.padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(MaterialTheme.colorScheme.secondaryContainer, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                if (partner.name != null) {
                    Text(
                        text = partner.name.first().uppercase(),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Favorite,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(text = name, style = MaterialTheme.typography.titleMedium)
                PresenceLabel(presence = partner.presence)
            }
        }
    }
}

@Composable
private fun PresenceLabel(presence: Presence?) {
    val isOnline = presence?.isOnline ?: true
    val lastSeen = presence?.lastSeenMillis
    val text = when {
        presence == null -> stringResource(R.string.home_partner_connected)
        isOnline -> stringResource(R.string.home_partner_online)
        lastSeen != null -> stringResource(
            R.string.home_partner_last_seen,
            DateUtils.getRelativeTimeSpanString(lastSeen, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS),
        )
        else -> stringResource(R.string.home_partner_offline)
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .background(
                    if (isOnline) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.outline,
                    CircleShape,
                ),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun SetupCard(
    setupStatus: SetupStatus,
    isPenRunning: Boolean,
    onAllowOverlay: () -> Unit,
    onSetWallpaper: () -> Unit,
    onAllowBattery: () -> Unit,
    onTogglePen: () -> Unit,
) {
    BrandCard {
        SettingRow(
            icon = Icons.Rounded.Settings,
            title = stringResource(R.string.setup_overlay_title),
            description = stringResource(R.string.setup_overlay_description),
        ) {
            if (setupStatus.canDrawOverlays) {
                DoneLabel()
            } else {
                SetupActionButton(text = stringResource(R.string.setup_overlay_action), onClick = onAllowOverlay)
            }
        }
        RowDivider()
        SettingRow(
            icon = Icons.Rounded.Home,
            title = stringResource(R.string.setup_wallpaper_title),
            description = stringResource(R.string.setup_wallpaper_description),
        ) {
            if (setupStatus.isWallpaperActive) {
                DoneLabel()
            } else {
                SetupActionButton(text = stringResource(R.string.setup_wallpaper_action), onClick = onSetWallpaper)
            }
        }
        RowDivider()
        BatteryRow(setupStatus = setupStatus, onAllowBattery = onAllowBattery)
        RowDivider()
        SettingRow(
            icon = Icons.Rounded.Edit,
            title = stringResource(R.string.setup_pen_title),
            description = stringResource(R.string.setup_pen_description),
        ) {
            if (isPenRunning) {
                OutlinedButton(onClick = onTogglePen) {
                    Text(stringResource(R.string.setup_pen_stop))
                }
            } else {
                SetupActionButton(
                    text = stringResource(R.string.setup_pen_start),
                    onClick = onTogglePen,
                    enabled = setupStatus.canDrawOverlays,
                )
            }
        }
    }
}

@Composable
private fun BatteryRow(setupStatus: SetupStatus, onAllowBattery: () -> Unit) {
    val description = buildString {
        append(stringResource(R.string.setup_battery_description))
        if (setupStatus.needsAutostartHint) append(' ').append(stringResource(R.string.setup_battery_autostart_hint))
    }
    SettingRow(
        icon = ImageVector.vectorResource(R.drawable.ic_battery),
        title = stringResource(R.string.setup_battery_title),
        description = description,
    ) {
        if (setupStatus.isBatteryUnrestricted) {
            DoneLabel()
        } else {
            SetupActionButton(text = stringResource(R.string.setup_battery_action), onClick = onAllowBattery)
        }
    }
}

@Composable
private fun SetupActionButton(text: String, onClick: () -> Unit, enabled: Boolean = true) {
    Button(onClick = onClick, enabled = enabled) {
        Text(text)
    }
}

@Composable
private fun DoneLabel() {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = Icons.Rounded.CheckCircle,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.tertiary,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = stringResource(R.string.setup_done),
            color = MaterialTheme.colorScheme.tertiary,
            style = MaterialTheme.typography.labelLarge,
        )
    }
}

@Composable
private fun PenColorPicker(
    colors: List<Int>,
    selectedColor: Int,
    onColorSelected: (Int) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        colors.forEach { color ->
            ColorSwatch(
                color = Color(color),
                isSelected = color == selectedColor,
                onClick = { onColorSelected(color) },
            )
        }
    }
}

@Composable
private fun ColorSwatch(color: Color, isSelected: Boolean, onClick: () -> Unit) {
    val ringColor = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .border(2.dp, ringColor, CircleShape)
            .selectable(selected = isSelected, role = Role.RadioButton, onClick = onClick)
            .padding(5.dp)
            .background(color, CircleShape)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (isSelected) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                tint = SwatchCheckColor,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

private val PenWidthLabels = listOf(R.string.pen_width_thin, R.string.pen_width_medium, R.string.pen_width_bold)
private val PenWidthDotSizes = listOf(6.dp, 10.dp, 16.dp)

@Composable
private fun PenWidthPicker(
    selectedWidth: Float,
    penColor: Color,
    onWidthSelected: (Float) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        PenStyle.widths.forEachIndexed { index, width ->
            PenWidthOption(
                label = stringResource(PenWidthLabels[index]),
                dotSize = PenWidthDotSizes[index],
                dotColor = penColor,
                isSelected = width == selectedWidth,
                onClick = { onWidthSelected(width) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun PenWidthOption(
    label: String,
    dotSize: Dp,
    dotColor: Color,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = modifier
            .height(48.dp)
            .clip(CircleShape)
            .background(if (isSelected) colors.primary else colors.surfaceContainerLowest)
            .border(1.dp, if (isSelected) colors.primary else colors.outlineVariant, CircleShape)
            .selectable(selected = isSelected, role = Role.RadioButton, onClick = onClick),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(dotSize)
                // A thin ring keeps light pen colours visible on the light chip.
                .border(1.dp, colors.outlineVariant, CircleShape)
                .background(dotColor, CircleShape),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (isSelected) colors.onPrimary else colors.onSurface,
        )
    }
}

@Composable
private fun CanvasActions(onSaveDrawing: () -> Unit, onClearCanvas: () -> Unit, onLeavePair: () -> Unit) {
    OutlinedButton(
        onClick = onSaveDrawing,
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp),
    ) {
        Icon(painterResource(R.drawable.ic_save), contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
        Spacer(Modifier.width(ButtonDefaults.IconSpacing))
        Text(stringResource(R.string.home_save_drawing))
    }
    Spacer(Modifier.height(8.dp))
    OutlinedButton(
        onClick = onClearCanvas,
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp),
    ) {
        Icon(Icons.Rounded.Delete, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
        Spacer(Modifier.width(ButtonDefaults.IconSpacing))
        Text(stringResource(R.string.home_clear_canvas))
    }
    Spacer(Modifier.height(8.dp))
    TextButton(
        onClick = onLeavePair,
        modifier = Modifier.fillMaxWidth(),
        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
    ) {
        Icon(
            Icons.AutoMirrored.Rounded.ExitToApp,
            contentDescription = null,
            modifier = Modifier.size(ButtonDefaults.IconSize),
        )
        Spacer(Modifier.width(ButtonDefaults.IconSpacing))
        Text(stringResource(R.string.home_unpair))
    }
}

/** Debug builds only: crashes on purpose so you can confirm reports reach Crashlytics. */
@Composable
private fun TestCrashButton() {
    TextButton(
        onClick = { throw RuntimeException("Test crash from the debug button") },
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(stringResource(R.string.debug_test_crash))
    }
}

@Composable
private fun ClearCanvasDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.Delete, contentDescription = null) },
        title = { Text(stringResource(R.string.clear_dialog_title)) },
        text = { Text(stringResource(R.string.clear_dialog_body)) },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
            ) {
                Text(stringResource(R.string.clear_dialog_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.dialog_cancel)) }
        },
    )
}

@Preview(showBackground = true)
@Composable
private fun HomeScreenPreview() {
    DoodlePairTheme {
        HomeScreen(
            uiState = HomeUiState(pairCode = "K7QH2M", partner = Partner.Joined("Priya")),
            setupStatus = SetupStatus(canDrawOverlays = true),
            isPenRunning = false,
            snackbarHostState = remember { SnackbarHostState() },
            onAllowOverlay = {},
            onSetWallpaper = {},
            onAllowBattery = {},
            onTogglePen = {},
            onPenColorSelected = {},
            onPenWidthSelected = {},
            onShareCode = {},
            onOpenSettings = {},
            onClearCanvas = {},
            onSaveDrawing = {},
            onLeavePair = {},
        )
    }
}
