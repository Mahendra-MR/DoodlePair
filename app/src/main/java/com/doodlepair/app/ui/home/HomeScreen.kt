package com.doodlepair.app.ui.home

import android.Manifest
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
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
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
import com.doodlepair.app.data.model.PenStyle
import com.doodlepair.app.overlay.OverlayService
import com.doodlepair.app.ui.components.PairCodeBoxes
import com.doodlepair.app.ui.theme.DoodlePairTheme

// Every pen colour is bright, so a dark check reads on all of them in both themes.
private val SwatchCheckColor = Color(0xFF16181C)

@Composable
fun HomeRoute(viewModel: HomeViewModel = viewModel(factory = HomeViewModel.Factory)) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val isPenRunning by OverlayService.isRunning.collectAsStateWithLifecycle()
    var setupStatus by remember { mutableStateOf(DeviceSetup.readStatus(context)) }
    val snackbarHostState = remember { SnackbarHostState() }

    // The pen starts either way; the notification only adds a quick "Stop" action.
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { OverlayService.start(context) }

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
        onClearCanvas = viewModel::onClearCanvas,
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
    onTogglePen: () -> Unit,
    onPenColorSelected: (Int) -> Unit,
    onPenWidthSelected: (Float) -> Unit,
    onClearCanvas: () -> Unit,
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
            HomeHeader()
            Spacer(Modifier.height(24.dp))
            PairCodeCard(pairCode = uiState.pairCode)

            SectionTitle(stringResource(R.string.home_setup_title))
            SetupCard(
                setupStatus = setupStatus,
                isPenRunning = isPenRunning,
                onAllowOverlay = onAllowOverlay,
                onSetWallpaper = onSetWallpaper,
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
            CanvasActions(onClearCanvas = { showClearDialog = true }, onLeavePair = onLeavePair)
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
private fun HomeHeader() {
    Image(
        painter = painterResource(R.drawable.ic_logo_mark),
        contentDescription = null,
        modifier = Modifier.size(width = 48.dp, height = 32.dp),
    )
    Spacer(Modifier.height(20.dp))
    Text(text = stringResource(R.string.home_title), style = MaterialTheme.typography.headlineMedium)
    Spacer(Modifier.height(4.dp))
    Text(
        text = stringResource(R.string.home_subtitle),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun BrandCard(content: @Composable () -> Unit) {
    OutlinedCard(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.outlinedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        ),
    ) {
        content()
    }
}

@Composable
private fun PairCodeCard(pairCode: String) {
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
        }
    }
}

@Composable
private fun SetupCard(
    setupStatus: SetupStatus,
    isPenRunning: Boolean,
    onAllowOverlay: () -> Unit,
    onSetWallpaper: () -> Unit,
    onTogglePen: () -> Unit,
) {
    BrandCard {
        SetupRow(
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
        SetupDivider()
        SetupRow(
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
        SetupDivider()
        SetupRow(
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
private fun SetupRow(
    icon: ImageVector,
    title: String,
    description: String,
    action: @Composable () -> Unit,
) {
    Row(
        modifier = Modifier.padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .background(MaterialTheme.colorScheme.surfaceVariant, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(20.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall)
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        action()
    }
}

@Composable
private fun SetupDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(start = 70.dp),
        color = MaterialTheme.colorScheme.outlineVariant,
    )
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
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.padding(top = 32.dp, bottom = 12.dp),
    )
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
private fun CanvasActions(onClearCanvas: () -> Unit, onLeavePair: () -> Unit) {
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
            uiState = HomeUiState(pairCode = "K7QH2M"),
            setupStatus = SetupStatus(canDrawOverlays = true),
            isPenRunning = false,
            snackbarHostState = remember { SnackbarHostState() },
            onAllowOverlay = {},
            onSetWallpaper = {},
            onTogglePen = {},
            onPenColorSelected = {},
            onPenWidthSelected = {},
            onClearCanvas = {},
            onLeavePair = {},
        )
    }
}
