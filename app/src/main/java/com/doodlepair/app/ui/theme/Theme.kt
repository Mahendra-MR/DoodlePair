package com.doodlepair.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

// Every slot is set so no Material baseline (purple) colour leaks into the UI.
// Dynamic colour is off on purpose: the brand palette stays the same on every phone.
private val LightColors = lightColorScheme(
    primary = Palette.Ink,
    onPrimary = Palette.Paper,
    primaryContainer = Palette.SurfaceSunken,
    onPrimaryContainer = Palette.Ink,
    secondary = Palette.CoralStrong,
    onSecondary = Palette.Surface,
    secondaryContainer = Palette.CoralSoft,
    onSecondaryContainer = Palette.CoralDeep,
    tertiary = Palette.Success,
    onTertiary = Palette.Surface,
    tertiaryContainer = Palette.SuccessSoft,
    onTertiaryContainer = Palette.SuccessDeep,
    background = Palette.Paper,
    onBackground = Palette.Ink,
    surface = Palette.Paper,
    onSurface = Palette.Ink,
    surfaceVariant = Palette.SurfaceSunken,
    onSurfaceVariant = Palette.InkMuted,
    surfaceTint = Palette.Paper,
    inverseSurface = Palette.Ink,
    inverseOnSurface = Palette.Paper,
    inversePrimary = Palette.Coral,
    error = Palette.Error,
    onError = Palette.Surface,
    outline = Palette.LineStrong,
    outlineVariant = Palette.Line,
    surfaceBright = Palette.Surface,
    surfaceDim = Palette.SurfaceSunken,
    surfaceContainerLowest = Palette.Surface,
    surfaceContainerLow = Palette.Surface,
    surfaceContainer = Palette.Surface,
    surfaceContainerHigh = Palette.Surface,
    surfaceContainerHighest = Palette.Surface,
)

private val DarkColors = darkColorScheme(
    primary = Palette.Chalk,
    onPrimary = Palette.Ink,
    primaryContainer = Palette.NightSunken,
    onPrimaryContainer = Palette.Chalk,
    secondary = Palette.Coral,
    onSecondary = Palette.OnCoral,
    secondaryContainer = Palette.CoralDeep,
    onSecondaryContainer = Palette.CoralSoft,
    tertiary = Palette.Mint,
    onTertiary = Palette.OnMint,
    tertiaryContainer = Palette.SuccessDeep,
    onTertiaryContainer = Palette.SuccessSoft,
    background = Palette.Night,
    onBackground = Palette.Chalk,
    surface = Palette.Night,
    onSurface = Palette.Chalk,
    surfaceVariant = Palette.NightSunken,
    onSurfaceVariant = Palette.ChalkMuted,
    surfaceTint = Palette.Night,
    inverseSurface = Palette.Chalk,
    inverseOnSurface = Palette.Ink,
    inversePrimary = Palette.CoralStrong,
    error = Palette.ErrorNight,
    onError = Palette.Ink,
    outline = Palette.NightLineStrong,
    outlineVariant = Palette.NightLine,
    surfaceBright = Palette.NightSunken,
    surfaceDim = Palette.Night,
    surfaceContainerLowest = Palette.NightSurface,
    surfaceContainerLow = Palette.NightSurface,
    surfaceContainer = Palette.NightSurface,
    surfaceContainerHigh = Palette.NightSurface,
    surfaceContainerHighest = Palette.NightSurface,
)

private val DoodleShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun DoodlePairTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = DoodleTypography,
        shapes = DoodleShapes,
        content = content,
    )
}
