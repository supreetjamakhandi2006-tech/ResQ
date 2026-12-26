$base = $PSScriptRoot

$files = @(
    "settings.gradle.kts",
    "gradle\libs.versions.toml",
    "build.gradle.kts",
    "gradle.properties",
    "app\build.gradle.kts",
    "app\proguard-rules.pro",
    "app\src\main\AndroidManifest.xml",
    "app\src\main\res\values\strings.xml",
    "app\src\main\res\values\colors.xml",
    "app\src\main\res\values\themes.xml",
    "app\src\main\res\values-night\themes.xml",
    "app\src\main\res\drawable\ic_sentinel_shield.xml",
    "app\src\main\res\xml\backup_rules.xml",
    "app\src\main\res\xml\data_extraction_rules.xml",
    "app\src\main\java\com\sentinel\SentinelApplication.kt",
    "app\src\main\java\com\sentinel\MainActivity.kt"
)

$utf8NoBom = New-Object System.Text.UTF8Encoding($false)

foreach ($relPath in $files) {
    $fullPath = Join-Path $base $relPath
    if (Test-Path $fullPath) {
        $content = Get-Content -Path $fullPath -Raw
        [System.IO.File]::WriteAllText($fullPath, $content, $utf8NoBom)
        Write-Host "Fixed BOM: $relPath" -ForegroundColor Green
    } else {
        Write-Host "NOT FOUND (skipped): $relPath" -ForegroundColor Yellow
    }
}

Write-Host ""
Write-Host "Done. All files re-saved without BOM." -ForegroundColor Cyan