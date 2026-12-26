package com.sentinel.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight

/**
 * Sentinel typography. Starts from the Material 3 defaults and adjusts only
 * the styles the app relies on. Uses the system font; to bundle a custom
 * font later, change [SentinelFontFamily] only.
 */
private val SentinelFontFamily = FontFamily.Default

private val Defaults = Typography()

internal val SentinelTypography = Typography(
    displaySmall = Defaults.displaySmall.copy(
        fontFamily = SentinelFontFamily,
        fontWeight = FontWeight.Bold
    ),
    headlineMedium = Defaults.headlineMedium.copy(
        fontFamily = SentinelFontFamily,
        fontWeight = FontWeight.Bold
    ),
    headlineSmall = Defaults.headlineSmall.copy(
        fontFamily = SentinelFontFamily,
        fontWeight = FontWeight.SemiBold
    ),
    titleLarge = Defaults.titleLarge.copy(
        fontFamily = SentinelFontFamily,
        fontWeight = FontWeight.SemiBold
    ),
    titleMedium = Defaults.titleMedium.copy(
        fontFamily = SentinelFontFamily,
        fontWeight = FontWeight.SemiBold
    ),
    bodyLarge = Defaults.bodyLarge.copy(fontFamily = SentinelFontFamily),
    bodyMedium = Defaults.bodyMedium.copy(fontFamily = SentinelFontFamily),
    labelLarge = Defaults.labelLarge.copy(
        fontFamily = SentinelFontFamily,
        fontWeight = FontWeight.SemiBold
    )
)