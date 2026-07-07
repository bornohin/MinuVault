package com.example.minuvault.ui.theme

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// --- BRAND COLORS ---
val SlateBlue = Color(0xFF5C7285)
val SageGreen = Color(0xFF789584)

/**
 * Semantic color palette used across every MinuVault screen.
 * Resolved to a dark or light variant by [com.example.minuvault.ui.theme.MinuVaultTheme].
 */
data class MinuPalette(
    val background: Color,
    val surface: Color,
    val surfaceElevated: Color,
    /** Top color of the hero card's subtle gradient (bottom is [surface]). */
    val heroTop: Color,
    /** Low-profile hairline border drawn around cards. */
    val cardBorder: Color,
    val accent: Color,
    val onAccent: Color,
    val slate: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    /** De-emphasized metadata (dates, captions). */
    val textTertiary: Color,
    /** Faintest text: chart axis labels, timestamps. */
    val textFaint: Color,
    val positive: Color,
    val negative: Color,
    /** "Approaching limit" state between [positive] and [negative]. */
    val warn: Color,
    /** 50/30/20 bucket colors. */
    val needs: Color,
    val wants: Color,
    val savings: Color,
    val outline: Color,
    val navBar: Color,
    val isDark: Boolean,
)

val DarkMinuPalette = MinuPalette(
    background = Color(0xFF0B0D0E),
    surface = Color(0xFF171C1D),
    surfaceElevated = Color(0xFF1E2425),
    heroTop = Color(0xFF1B2122),
    cardBorder = Color(0x0FFFFFFF),
    accent = SageGreen,
    onAccent = Color(0xFF0C1210),
    slate = Color(0xFF7E96AB),
    textPrimary = Color(0xFFECEFEE),
    textSecondary = Color(0xFF9AA5A1),
    textTertiary = Color(0xFF6B7674),
    textFaint = Color(0xFF4E5856),
    positive = Color(0xFF7FA98E),
    negative = Color(0xFFC08585),
    warn = Color(0xFFC2B28F),
    needs = SageGreen,
    wants = Color(0xFF8A87A6),
    savings = Color(0xFFC2B28F),
    outline = Color(0x14FFFFFF),
    navBar = Color(0xFF131718),
    isDark = true,
)

val LightMinuPalette = MinuPalette(
    background = Color(0xFFF3F6F4),
    surface = Color(0xFFFFFFFF),
    surfaceElevated = Color(0xFFEDF1EF),
    heroTop = Color(0xFFFFFFFF),
    cardBorder = Color(0x10000000),
    accent = Color(0xFF5F806D),
    onAccent = Color(0xFFFFFFFF),
    slate = SlateBlue,
    textPrimary = Color(0xFF1A2320),
    textSecondary = Color(0xFF5C6B65),
    textTertiary = Color(0xFF7A8781),
    textFaint = Color(0xFF9AA5A0),
    positive = Color(0xFF3F7354),
    negative = Color(0xFFA85B5B),
    warn = Color(0xFFA08A55),
    needs = Color(0xFF3F7354),
    wants = Color(0xFF6E6B92),
    savings = Color(0xFFA08A55),
    outline = Color(0x14000000),
    navBar = Color(0xFFFBFDFC),
    isDark = false,
)

val LocalMinuPalette = staticCompositionLocalOf { DarkMinuPalette }
