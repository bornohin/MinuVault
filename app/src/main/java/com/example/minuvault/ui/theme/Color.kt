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
    val accent: Color,
    val onAccent: Color,
    val slate: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val positive: Color,
    val negative: Color,
    val savings: Color,
    val outline: Color,
    val navBar: Color,
    val isDark: Boolean,
)

val DarkMinuPalette = MinuPalette(
    background = Color(0xFF101314),
    surface = Color(0xFF171C1D),
    surfaceElevated = Color(0xFF1E2425),
    accent = SageGreen,
    onAccent = Color(0xFF0C1210),
    slate = Color(0xFF7E96AB),
    textPrimary = Color(0xFFECEFEE),
    textSecondary = Color(0xFF9AA5A1),
    positive = Color(0xFF7FA98E),
    negative = Color(0xFFC08585),
    savings = Color(0xFF7E96AB),
    outline = Color(0x14FFFFFF),
    navBar = Color(0xFF131718),
    isDark = true,
)

val LightMinuPalette = MinuPalette(
    background = Color(0xFFF3F6F4),
    surface = Color(0xFFFFFFFF),
    surfaceElevated = Color(0xFFEDF1EF),
    accent = Color(0xFF5F806D),
    onAccent = Color(0xFFFFFFFF),
    slate = SlateBlue,
    textPrimary = Color(0xFF1A2320),
    textSecondary = Color(0xFF5C6B65),
    positive = Color(0xFF3F7354),
    negative = Color(0xFFA85B5B),
    savings = SlateBlue,
    outline = Color(0x14000000),
    navBar = Color(0xFFFBFDFC),
    isDark = false,
)

val LocalMinuPalette = staticCompositionLocalOf { DarkMinuPalette }
