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
                    color = MaterialTheme.colorScheme.background,
                ) {
                    SentinelNavHost()
                }
            }
        }
    }
}
