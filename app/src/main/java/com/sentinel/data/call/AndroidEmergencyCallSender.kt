package com.sentinel.data.call

import android.Manifest
import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.core.content.ContextCompat
import com.sentinel.core.DispatcherProvider
import com.sentinel.core.Resource
import com.sentinel.domain.call.EmergencyCallSender
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withContext

@Singleton
class AndroidEmergencyCallSender @Inject constructor(
    @ApplicationContext private val context: Context,
    private val dispatchers: DispatcherProvider,
) : EmergencyCallSender {

    @SuppressLint("MissingPermission")
    override suspend fun call(phoneNumber: String): Resource<Unit> =
        withContext(dispatchers.main) {
            if (phoneNumber.isBlank()) {
                return@withContext Resource.Error(MESSAGE_INVALID_NUMBER)
            }
            if (ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.CALL_PHONE,
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                return@withContext Resource.Error(MESSAGE_PERMISSION_MISSING)
            }
            try {
                val intent = Intent(Intent.ACTION_CALL, Uri.fromParts("tel", phoneNumber, null))
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
                Resource.Success(Unit)
            } catch (e: ActivityNotFoundException) {
                Resource.Error(MESSAGE_UNAVAILABLE)
            } catch (e: SecurityException) {
                Resource.Error(MESSAGE_PERMISSION_MISSING)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Resource.Error(MESSAGE_CALL_FAILED)
            }
        }

    private companion object {
        const val MESSAGE_PERMISSION_MISSING = "Phone permission is not granted."
        const val MESSAGE_INVALID_NUMBER = "An emergency contact has an invalid phone number."
        const val MESSAGE_UNAVAILABLE = "This device cannot place calls."
        const val MESSAGE_CALL_FAILED = "The emergency call could not be started."
    }
}
