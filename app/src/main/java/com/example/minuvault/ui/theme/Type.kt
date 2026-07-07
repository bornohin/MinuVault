package com.example.minuvault.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// Set of Material typography styles to start with
val Typography = Typography(
    bodyLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.5.sp
    )
)

/**
 * MinuVault type roles from the design spec: card headers carry heavy
 * geometric tracking, numeric displays are semi-bold with tabular figures,
 * and ledger currency columns align in monospace.
 */
object MinuType {
    /** Card headers: heavy weight, tight tracking. */
    val cardHeader = TextStyle(
        fontSize = 13.5.sp,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = (-0.2).sp,
    )

    /** Small all-caps section labels with wide tracking. */
    val sectionLabel = TextStyle(
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.sp,
    )

    /** Large numeric displays: semi-bold, tabular figures. */
    val numberDisplay = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontFeatureSettings = "tnum",
    )

    /** Currency cells inside tabular lists: monospace keeps columns aligned. */
    val currencyCell = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontSize = 13.5.sp,
        fontWeight = FontWeight.Bold,
        fontFeatureSettings = "tnum",
    )
}
