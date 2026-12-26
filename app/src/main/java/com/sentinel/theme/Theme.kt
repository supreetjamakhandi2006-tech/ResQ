package com.sentinel.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable

/**
 * Root theme for every Sentinel screen. Wrap the app content in this once,
 * at the top of the composition.
 *
 * Follows the system light/dark setting by default. Dynamic color is
 * intentionally NOT used: the brand palette must stay fixed on all devices.
 *
 * @param darkTheme Override to force a mode (for example in previews).
 */
@Composable
fun SentinelTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) SentinelDarkColorScheme else SentinelLightColorScheme,
        typography = SentinelTypography,
        shapes = SentinelShapes,
        content = content
    )
}