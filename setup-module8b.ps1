$ErrorActionPreference = 'Stop'
$root = if ($PSScriptRoot) { $PSScriptRoot } else { (Get-Location).Path }
$base = Join-Path $root 'app\src\main\java\com\sentinel'
$utf8NoBom = New-Object System.Text.UTF8Encoding($false)

function Write-SourceFile {
    param([string]$RelativePath, [string]$Content)
    $fullPath = Join-Path $base $RelativePath
    $dir = Split-Path $fullPath -Parent
    if (-not (Test-Path $dir)) { New-Item -ItemType Directory -Path $dir -Force | Out-Null }
    [System.IO.File]::WriteAllText($fullPath, ($Content -replace "`r`n", "`n"), $utf8NoBom)
    Write-Host "  wrote $RelativePath"
}

Write-SourceFile 'theme\Type.kt' @'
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
'@

Write-SourceFile 'theme\Shape.kt' @'
package com.sentinel.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/** Sentinel corner radii: soft and consistent, never sharp. */
internal val SentinelShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)
'@

Write-SourceFile 'theme\Theme.kt' @'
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
'@

Write-Host "Module 8b complete. 3 files written." -ForegroundColor Green