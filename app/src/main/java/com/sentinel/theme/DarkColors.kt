package com.sentinel.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.graphics.Color

/**
 * Dark counterpart of the Sentinel palette. Primary becomes a lighter blue
 * for contrast on dark surfaces; the brand #0D47A1 is kept as the container.
 */
internal val SentinelDarkColorScheme: ColorScheme = darkColorScheme(
    primary = Color(0xFFA9C7FF),
    onPrimary = Color(0xFF002F65),
    primaryContainer = Color(0xFF0D47A1),
    onPrimaryContainer = Color(0xFFD6E3FF),
    secondary = Color(0xFF6EE7B7),
    onSecondary = Color(0xFF003824),
    secondaryContainer = Color(0xFF005234),
    onSecondaryContainer = Color(0xFFA7F3D0),
    tertiary = Color(0xFFB0BEC5),
    onTertiary = Color(0xFF1C313A),
    tertiaryContainer = Color(0xFF334A53),
    onTertiaryContainer = Color(0xFFCFE6F0),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF111318),
    onBackground = Color(0xFFE2E2E9),
    surface = Color(0xFF111318),
    onSurface = Color(0xFFE2E2E9),
    surfaceVariant = Color(0xFF43474E),
    onSurfaceVariant = Color(0xFFC3C6CF),
    outline = Color(0xFF8D9199),
    outlineVariant = Color(0xFF43474E)
)