package com.sentinel.notification

import android.Manifest
import android.annotation.SuppressLint
import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.sentinel.MainActivity
import com.sentinel.R
import com.sentinel.domain.model.AlertDispatchResult
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Owns the "possible crash" confirmation and delivery-result notifications.
 *
 * The countdown can be cancelled or fast-forwarded from the notification.
 * Once it ends, the notification switches to a non-cancellable "sending"
 * state and then reports whether the SMS alert reached any emergency contacts.
 */
@Singleton
class EmergencyNotificationManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val channelManager: NotificationChannelManager,
) {
    private val notificationManager = NotificationManagerCompat.from(context)

    fun showCountdown(totalSeconds: Int, remainingSeconds: Int, actionToken: String) {
        post(COUNTDOWN_ID, buildCountdown(totalSeconds, remainingSeconds, actionToken))
    }

    fun showAlertSending() {
        post(RESULT_ID, buildSending())
        notificationManager.cancel(COUNTDOWN_ID)
    }

    fun showAlertOutcome(result: AlertDispatchResult) {
        post(RESULT_ID, buildOutcome(result))
        notificationManager.cancel(COUNTDOWN_ID)
    }

    fun cancelAll() {
        notificationManager.cancel(COUNTDOWN_ID)
        notificationManager.cancel(RESULT_ID)
    }

    private fun buildCountdown(
        totalSeconds: Int,
        remainingSeconds: Int,
        actionToken: String,
    ): Notification {
        val text = "Possible crash detected. Alert in ${remainingSeconds}s. " +
            "Tap \"I'm OK\" to cancel or \"Send Help\" to alert now."
        return baseBuilder()
            .setContentTitle("Are you OK?")
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setProgress(totalSeconds.coerceAtLeast(1), remainingSeconds, false)
            .addAction(
                R.drawable.ic_sentinel_shield,
                "Send Help",
                sendHelpPendingIntent(actionToken),
            )
            .addAction(
                R.drawable.ic_sentinel_shield,
                "I'm OK",
                cancelPendingIntent(actionToken),
            )
            .build()
    }

    private fun buildSending(): Notification {
        val text = "The confirmation countdown ended. Contacting your emergency contacts..."
        return baseBuilder()
            .setContentTitle("Sending emergency alert")
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .build()
    }

    private fun buildOutcome(result: AlertDispatchResult): Notification {
        val title: String
        val text: String
        if (result.wasSent) {
            title = "Emergency alert sent"
            text = buildString {
                append("Sent to ${result.sentCount} of ${result.totalCount} emergency contact(s).")
                result.failureMessage?.let { append(' ').append(it) }
            }
        } else {
            title = "Emergency alert not sent"
            text = result.failureMessage ?: "No emergency messages could be sent."
        }
        return baseBuilder()
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setAutoCancel(true)
            .build()
    }

    private fun baseBuilder(): NotificationCompat.Builder =
        NotificationCompat.Builder(context, NotificationChannelManager.CHANNEL_EMERGENCY)
            .setSmallIcon(R.drawable.ic_sentinel_shield)
            .setColor(ContextCompat.getColor(context, R.color.sentinel_deep_blue))
            .setContentIntent(openAppPendingIntent())
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setLocalOnly(true)
            .setShowWhen(false)
            .setDefaults(NotificationCompat.DEFAULT_ALL)

    private fun openAppPendingIntent(): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        return PendingIntent.getActivity(
            context,
            REQUEST_OPEN_APP,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }

    private fun actionRequestCode(seed: Int, actionToken: String): Int =
        ("$seed:$actionToken".hashCode() and 0x7fffffff)

    private fun sendHelpPendingIntent(actionToken: String): PendingIntent {
        val intent = Intent(context, EmergencyActionReceiver::class.java)
            .setAction(EmergencyActionReceiver.ACTION_SEND_HELP)
            .putExtra(EmergencyActionReceiver.EXTRA_ACTION_TOKEN, actionToken)
        return PendingIntent.getBroadcast(
            context,
            actionRequestCode(REQUEST_SEND_HELP, actionToken),
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }

    private fun cancelPendingIntent(actionToken: String): PendingIntent {
        val intent = Intent(context, EmergencyActionReceiver::class.java)
            .setAction(EmergencyActionReceiver.ACTION_CANCEL_COUNTDOWN)
            .putExtra(EmergencyActionReceiver.EXTRA_ACTION_TOKEN, actionToken)
        return PendingIntent.getBroadcast(
            context,
            actionRequestCode(REQUEST_CANCEL, actionToken),
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }

    @SuppressLint("MissingPermission")
    private fun post(id: Int, notification: Notification) {
        channelManager.createChannels()
        if (!canPostNotifications()) {
            Log.w(TAG, "Notifications unavailable; emergency notification $id was not shown")
            return
        }
        try {
            notificationManager.notify(id, notification)
        } catch (e: SecurityException) {
            Log.w(TAG, "Notification permission missing; emergency notification $id was not shown", e)
        }
    }

    private fun canPostNotifications(): Boolean {
        val permissionGranted =
            (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) ||
                (ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS,
                ) == PackageManager.PERMISSION_GRANTED)
        return permissionGranted && notificationManager.areNotificationsEnabled()
    }

    private companion object {
        const val COUNTDOWN_ID = 3001
        const val RESULT_ID = 3002
        const val REQUEST_OPEN_APP = 3001
        const val REQUEST_CANCEL = 3002
        const val REQUEST_SEND_HELP = 3003
        const val TAG = "EmergencyNotification"
    }
}
