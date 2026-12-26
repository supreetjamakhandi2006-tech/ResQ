package com.sentinel

import android.app.Application
import com.sentinel.data.remote.AuthTokenManager
import com.sentinel.notification.EmergencyCountdownManager
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class SentinelApplication : Application() {

    @Inject
    lateinit var countdownManager: EmergencyCountdownManager

    @Inject
    lateinit var authTokenManager: AuthTokenManager

    override fun onCreate() {
        super.onCreate()
        authTokenManager.initialize()
        countdownManager.restoreIfNeeded()
    }
}
