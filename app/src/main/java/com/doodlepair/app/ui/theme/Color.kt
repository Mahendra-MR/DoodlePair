package com.doodlepair.app.ui.theme

import androidx.compose.ui.graphics.Color

/** Raw brand colours. Screens use MaterialTheme.colorScheme; only the theme reads these. */
internal object Palette {
    // Light
    val Ink = Color(0xFF16181C)
    val InkMuted = Color(0xFF6B665E)
    val Paper = Color(0xFFF7F4EE)
    val Surface = Color(0xFFFFFFFF)
    val SurfaceSunken = Color(0xFFEFEBE4)
    val Line = Color(0xFFDDD7CD)
    val LineStrong = Color(0xFF8F897F)
    val CoralStrong = Color(0xFFC93A27)
    val CoralSoft = Color(0xFFFFE3DE)
    val CoralDeep = Color(0xFF5A1A10)
    val Success = Color(0xFF1F8A5B)
    val SuccessSoft = Color(0xFFD5F2E3)
    val SuccessDeep = Color(0xFF0B3B26)
    val Error = Color(0xFFC62828)

    // Dark
    val Chalk = Color(0xFFF4EFE6)
    val ChalkMuted = Color(0xFFA8A29A)
    val Night = Color(0xFF0F1013)
    val NightSurface = Color(0xFF1A1C20)
    val NightSunken = Color(0xFF24272C)
    val NightLine = Color(0xFF34373D)
    val NightLineStrong = Color(0xFF6F6A63)
    val Coral = Color(0xFFFF7A66)
    val OnCoral = Color(0xFF3A0E07)
    val Mint = Color(0xFF4BD08E)
    val OnMint = Color(0xFF06301C)
    val ErrorNight = Color(0xFFFF8A80)
}
