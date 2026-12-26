package com.sentinel.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

/*
 * Sentinel brand palette (fixed, no dynamic color):
 *  - Deep Blue      -> primary: trust, calm, authority
 *  - Emerald Green  -> secondary: "protected" / safe state
 *  - Red            -> error: danger and destructive actions
 *
 * The light-mode emerald is a darker shade so white text on it stays readable.
 */
internal val SentinelLightColorScheme: ColorScheme = lightColorScheme(
    primary = Color(0xFF0D47A1),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD6E3FF),
    onPrimaryContainer = Color(0xFF001B3E),
    secondary = Color(0xFF047857),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFA7F3D0),
    onSecondaryContainer = Color(0xFF002114),
    tertiary = Color(0xFF455A64),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFCFE6F0),
    onTertiaryContainer = Color(0xFF001F29),
    error = Color(0xFFC62828),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    background = Color(0xFFF8F9FC),
    onBackground = Color(0xFF1A1C1E),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF1A1C1E),
    surfaceVariant = Color(0xFFDFE2EB),
    onSurfaceVariant = Color(0xFF43474E),
    outline = Color(0xFF73777F),
    outlineVariant = Color(0xFFC3C6CF)
)