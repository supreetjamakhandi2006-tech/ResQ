package com.sentinel.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/**
 * Handles actions from the emergency confirmation notification.
 *
 * "I'm OK" cancels the countdown; "Send Help" dispatches the alert without
 * waiting for the rest of the countdown. A receiver is used instead of the
 * service so the actions still work if the service process was restarted.
 */
@AndroidEntryPoint
class EmergencyActionReceiver : BroadcastReceiver() {

    @Inject
    lateinit var countdownManager: EmergencyCountdownManager

    override fun onReceive(context: Context, intent: Intent) {
        val actionToken = intent.getStringExtra(EXTRA_ACTION_TOKEN)
        when (intent.action) {
            ACTION_CANCEL_COUNTDOWN -> countdownManager.cancel(actionToken)
            ACTION_SEND_HELP -> countdownManager.sendHelpNow(actionToken)
        }
    }

    companion object {
        const val ACTION_CANCEL_COUNTDOWN = "com.sentinel.action.CANCEL_EMERGENCY_COUNTDOWN"
        const val ACTION_SEND_HELP = "com.sentinel.action.SEND_HELP_NOW"
        const val EXTRA_ACTION_TOKEN = "com.sentinel.extra.COUNTDOWN_ACTION_TOKEN"

        fun isValidActionToken(expected: String?, received: String?): Boolean =
            !expected.isNullOrBlank() && expected == received
    }
}
