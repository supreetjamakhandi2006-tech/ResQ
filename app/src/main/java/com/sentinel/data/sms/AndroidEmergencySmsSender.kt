package com.sentinel.data.sms

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.telephony.SmsManager
import androidx.core.content.ContextCompat
import com.sentinel.core.DispatcherProvider
import com.sentinel.core.Resource
import com.sentinel.domain.sms.EmergencySmsSender
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withContext

/**
 * Sends emergency messages through the device's default SMS subscription.
 *
 * The send call is considered successful once Android accepts the message
 * for delivery. It does not wait for a carrier delivery report.
 */
@Singleton
class AndroidEmergencySmsSender @Inject constructor(
    @ApplicationContext private val context: Context,
    private val dispatchers: DispatcherProvider
) : EmergencySmsSender {

    override suspend fun send(phoneNumber: String, message: String): Resource<Unit> =
        withContext(dispatchers.io) {
            if (ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.SEND_SMS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                return@withContext Resource.Error(MESSAGE_PERMISSION_MISSING)
            }

            val smsManager: SmsManager? =
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    context.getSystemService(SmsManager::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    SmsManager.getDefault()
                }
            if (smsManager == null) {
                return@withContext Resource.Error(MESSAGE_UNAVAILABLE)
            }

            try {
                val parts = smsManager.divideMessage(message)
                if (parts.isNullOrEmpty()) {
                    return@withContext Resource.Error(MESSAGE_SEND_FAILED)
                }
                smsManager.sendMultipartTextMessage(phoneNumber, null, parts, null, null)
                Resource.Success(Unit)
            } catch (e: SecurityException) {
                Resource.Error(MESSAGE_PERMISSION_MISSING)
            } catch (e: IllegalArgumentException) {
                Resource.Error(MESSAGE_INVALID_NUMBER)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Resource.Error(MESSAGE_SEND_FAILED)
            }
        }

    private companion object {
        const val MESSAGE_PERMISSION_MISSING = "SMS permission is not granted."
        const val MESSAGE_UNAVAILABLE = "This device cannot send SMS."
        const val MESSAGE_INVALID_NUMBER = "An emergency contact has an invalid phone number."
        const val MESSAGE_SEND_FAILED = "The SMS could not be handed to the carrier."
    }
}
