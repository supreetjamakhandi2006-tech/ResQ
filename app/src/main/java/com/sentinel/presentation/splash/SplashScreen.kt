package com.sentinel.presentation.splash

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.hilt.navigation.compose.hiltViewModel
import com.sentinel.R

/**
 * Entry screen. Navigates away once [SplashViewModel] knows the session.
 * This Compose splash behaves identically on every API level, unlike the
 * OS splash which barely renders below API 31.
 */
@Composable
fun SplashScreen(
    onNavigate: (SplashDestination) -> Unit,
    viewModel: SplashViewModel = hiltViewModel()
) {
    val destination by viewModel.destination.collectAsState()
    val currentOnNavigate by rememberUpdatedState(onNavigate)

    LaunchedEffect(destination) {
        destination?.let { currentOnNavigate(it) }
    }

    SplashContent()
}

@Composable
private fun SplashContent() {
    Box(modifier = Modifier.fillMaxSize()) {
        Image(
            painter = painterResource(R.drawable.resq_splash_screen),
            contentDescription = "ResQ splash screen",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Fit
        )
    }
}