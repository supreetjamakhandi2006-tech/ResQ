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

# Back up the existing MainActivity before replacing it.
$mainPath = Join-Path $base 'MainActivity.kt'
if (Test-Path $mainPath) {
    $backupDir = Join-Path $root 'backup'
    if (-not (Test-Path $backupDir)) { New-Item -ItemType Directory -Path $backupDir | Out-Null }
    Copy-Item $mainPath (Join-Path $backupDir 'MainActivity.kt.bak') -Force
    Write-Host "  backed up MainActivity.kt -> backup\MainActivity.kt.bak"
}

Write-SourceFile 'navigation\PlaceholderScreen.kt' @'
package com.sentinel.navigation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

/**
 * TEMPORARY stand-in for screens that are built in later modules.
 * Delete this file once Login and Home are implemented.
 */
@Composable
internal fun PlaceholderScreen(
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: () -> Unit = {}
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center
        )
        if (actionLabel != null) {
            Spacer(Modifier.height(24.dp))
            Button(onClick = onAction) { Text(actionLabel) }
        }
    }
}
'@

Write-SourceFile 'navigation\SentinelNavHost.kt' @'
package com.sentinel.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.sentinel.presentation.splash.SplashDestination
import com.sentinel.presentation.splash.SplashScreen

/**
 * The app's navigation graph. Each module adds its destinations here.
 *
 * TODO(Module 10): replace the Login placeholder, add Register.
 * TODO(Module 11): replace the Home placeholder.
 * TODO(Modules 12-13): add Contacts, ContactForm and Settings.
 */
@Composable
fun SentinelNavHost(
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController()
) {
    NavHost(
        navController = navController,
        startDestination = Screen.Splash.route,
        modifier = modifier
    ) {
        composable(Screen.Splash.route) {
            SplashScreen(
                onNavigate = { destination ->
                    val target = when (destination) {
                        SplashDestination.LOGIN -> Screen.Login.route
                        SplashDestination.HOME -> Screen.Home.route
                    }
                    navController.navigate(target) {
                        // Remove the splash so Back never returns to it.
                        popUpTo(Screen.Splash.route) { inclusive = true }
                    }
                }
            )
        }

        composable(Screen.Login.route) {
            PlaceholderScreen(
                title = "Login",
                subtitle = "The real Login screen arrives in Module 10.",
                actionLabel = "Continue to Home (temporary)",
                onAction = {
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.Login.route) { inclusive = true }
                    }
                }
            )
        }

        composable(Screen.Home.route) {
            PlaceholderScreen(
                title = "Home",
                subtitle = "The real Home screen arrives in Module 11."
            )
        }
    }
}
'@

Write-SourceFile 'MainActivity.kt' @'
package com.sentinel

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.sentinel.navigation.SentinelNavHost
import com.sentinel.theme.SentinelTheme
import dagger.hilt.android.AndroidEntryPoint

/**
 * Single activity hosting the whole Compose UI.
 *
 * The OS splash is only a brief bridge into the app; the real splash is the
 * Compose SplashScreen, which behaves the same on every API level.
 */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        // Must run before super.onCreate() to switch from the starting theme.
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            SentinelTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    SentinelNavHost()
                }
            }
        }
    }
}
'@

Write-Host "Module 9b complete. 3 files written." -ForegroundColor Green