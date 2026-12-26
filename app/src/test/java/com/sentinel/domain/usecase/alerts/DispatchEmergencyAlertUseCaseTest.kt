package com.sentinel.domain.usecase.alerts

import com.sentinel.core.Resource
import com.sentinel.domain.call.EmergencyCallSender
import com.sentinel.domain.model.AlertDispatchResult
import com.sentinel.domain.model.AlertStatus
import com.sentinel.domain.model.EmergencyAlert
import com.sentinel.domain.model.EmergencyContact
import com.sentinel.domain.repository.AlertSyncRepository
import com.sentinel.domain.repository.AutoCallSettingsRepository
import com.sentinel.domain.repository.ContactRepository
import com.sentinel.domain.repository.EmergencyAlertRepository
import com.sentinel.domain.sms.EmergencySmsSender
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DispatchEmergencyAlertUseCaseTest {

    private val contacts = listOf(
        EmergencyContact(id = 1, name = "Alex", phoneNumber = "111", relationship = "Friend"),
        EmergencyContact(id = 2, name = "Sam", phoneNumber = "222", relationship = "Parent"),
    )

    @Test
    fun `sends to every contact and marks the incident sent`() = runBlocking {
        val sender = FakeSmsSender()
        val alerts = FakeAlertRepository()
        val useCase = DispatchEmergencyAlertUseCase(
            contactRepository = FakeContactRepository(contacts),
            smsSender = sender,
            autoCallSettings = FakeAutoCallSettingsRepository(),
            callSender = FakeCallSender(),
            alertRepository = alerts,
            syncAlert = SyncEmergencyAlertUseCase(FakeAlertSyncRepository()),
        )

        val result = useCase(alertId = 7L)

        assertEquals(AlertDispatchResult(sentCount = 2, totalCount = 2), result)
        assertEquals(2, sender.attempts.size)
        assertTrue(sender.attempts.all { it.second.contains("SENTINEL") })
        assertEquals(AlertStatus.SENT, alerts.updates.single().status)
    }

    @Test
    fun `message includes a map link when coordinates are available`() = runBlocking {
        val sender = FakeSmsSender()
        val syncRepository = FakeAlertSyncRepository()
        val useCase = DispatchEmergencyAlertUseCase(
            contactRepository = FakeContactRepository(contacts),
            smsSender = sender,
            autoCallSettings = FakeAutoCallSettingsRepository(),
            callSender = FakeCallSender(),
            alertRepository = FakeAlertRepository(),
            syncAlert = SyncEmergencyAlertUseCase(syncRepository),
        )

        useCase(alertId = 7L, latitude = 14.5995, longitude = 120.9842)

        assertTrue(
            sender.attempts.all {
                it.second.contains("maps.google.com/?q=14.599500,120.984200")
            }
        )
        assertEquals(14.5995, syncRepository.synced.single().latitude!!, 0.00001)
    }

    @Test
    fun `malformed coordinates do not produce a map link`() = runBlocking {
        val sender = FakeSmsSender()
        val useCase = DispatchEmergencyAlertUseCase(
            contactRepository = FakeContactRepository(contacts),
            smsSender = sender,
            autoCallSettings = FakeAutoCallSettingsRepository(),
            callSender = FakeCallSender(),
            alertRepository = FakeAlertRepository(),
            syncAlert = SyncEmergencyAlertUseCase(FakeAlertSyncRepository()),
        )

        useCase(alertId = 7L, latitude = Double.NaN, longitude = 120.9842)

        assertTrue(sender.attempts.all { !it.second.contains("maps.google.com") })
    }

    @Test
    fun `one failed contact does not block the others`() = runBlocking {
        val sender = FakeSmsSender(failingNumbers = setOf("222"))
        val alerts = FakeAlertRepository()
        val useCase = DispatchEmergencyAlertUseCase(
            contactRepository = FakeContactRepository(contacts),
            smsSender = sender,
            autoCallSettings = FakeAutoCallSettingsRepository(),
            callSender = FakeCallSender(),
            alertRepository = alerts,
            syncAlert = SyncEmergencyAlertUseCase(FakeAlertSyncRepository()),
        )

        val result = useCase(alertId = 7L)

        assertEquals(1, result.sentCount)
        assertEquals(2, result.totalCount)
        assertEquals("1 contact(s) could not be reached.", result.failureMessage)
        assertEquals(AlertStatus.SENT, alerts.updates.single().status)
    }

    @Test
    fun `marks the incident failed when no contact can be reached`() = runBlocking {
        val sender = FakeSmsSender(failingNumbers = setOf("111", "222"))
        val alerts = FakeAlertRepository()
        val useCase = DispatchEmergencyAlertUseCase(
            contactRepository = FakeContactRepository(contacts),
            smsSender = sender,
            autoCallSettings = FakeAutoCallSettingsRepository(),
            callSender = FakeCallSender(),
            alertRepository = alerts,
            syncAlert = SyncEmergencyAlertUseCase(FakeAlertSyncRepository()),
        )

        val result = useCase(alertId = 7L)

        assertEquals(0, result.sentCount)
        assertEquals(2, result.totalCount)
        assertEquals("Could not reach contact.", result.failureMessage)
        assertEquals(AlertStatus.FAILED, alerts.updates.single().status)
    }

    @Test
    fun `marks the incident failed when there are no contacts`() = runBlocking {
        val sender = FakeSmsSender()
        val alerts = FakeAlertRepository()
        val useCase = DispatchEmergencyAlertUseCase(
            contactRepository = FakeContactRepository(emptyList()),
            smsSender = sender,
            autoCallSettings = FakeAutoCallSettingsRepository(),
            callSender = FakeCallSender(),
            alertRepository = alerts,
            syncAlert = SyncEmergencyAlertUseCase(FakeAlertSyncRepository()),
        )

        val result = useCase(alertId = 7L)

        assertEquals(0, result.sentCount)
        assertEquals(0, result.totalCount)
        assertTrue(sender.attempts.isEmpty())
        assertEquals(AlertStatus.FAILED, alerts.updates.single().status)
    }

    @Test
    fun `does not call contacts when automatic calls are off`() = runBlocking {
        val callSender = FakeCallSender()
        val useCase = DispatchEmergencyAlertUseCase(
            contactRepository = FakeContactRepository(contacts),
            smsSender = FakeSmsSender(),
            autoCallSettings = FakeAutoCallSettingsRepository(enabled = false),
            callSender = callSender,
            alertRepository = FakeAlertRepository(),
            syncAlert = SyncEmergencyAlertUseCase(FakeAlertSyncRepository()),
        )

        useCase(alertId = 7L)

        assertTrue(callSender.attempts.isEmpty())
    }

    @Test
    fun `calls every contact when automatic calls are on`() = runBlocking {
        val callSender = FakeCallSender()
        val useCase = DispatchEmergencyAlertUseCase(
            contactRepository = FakeContactRepository(contacts),
            smsSender = FakeSmsSender(),
            autoCallSettings = FakeAutoCallSettingsRepository(enabled = true),
            callSender = callSender,
            alertRepository = FakeAlertRepository(),
            syncAlert = SyncEmergencyAlertUseCase(FakeAlertSyncRepository()),
        )

        val result = useCase(alertId = 7L)

        assertEquals(listOf("111", "222"), callSender.attempts)
        assertEquals(2, result.sentCount)
    }

    @Test
    fun `failed call does not change the SMS result`() = runBlocking {
        val callSender = FakeCallSender(failingNumbers = setOf("111"))
        val useCase = DispatchEmergencyAlertUseCase(
            contactRepository = FakeContactRepository(contacts),
            smsSender = FakeSmsSender(),
            autoCallSettings = FakeAutoCallSettingsRepository(enabled = true),
            callSender = callSender,
            alertRepository = FakeAlertRepository(),
            syncAlert = SyncEmergencyAlertUseCase(FakeAlertSyncRepository()),
        )

        val result = useCase(alertId = 7L)

        assertEquals(2, result.sentCount)
        assertEquals(null, result.failureMessage)
        assertEquals(listOf("111", "222"), callSender.attempts)
    }

    private class FakeContactRepository(
        private val contacts: List<EmergencyContact>,
    ) : ContactRepository {
        override fun observeContacts(): Flow<List<EmergencyContact>> = flowOf(contacts)

        override suspend fun getContactById(id: Long): EmergencyContact? =
            contacts.firstOrNull { it.id == id }

        override suspend fun addContact(contact: EmergencyContact): Resource<Long> =
            Resource.Success(0L)

        override suspend fun updateContact(contact: EmergencyContact): Resource<Unit> =
            Resource.Success(Unit)

        override suspend fun deleteContact(contactId: Long): Resource<Unit> =
            Resource.Success(Unit)
    }

    private class FakeSmsSender(
        private val failingNumbers: Set<String> = emptySet(),
    ) : EmergencySmsSender {
        val attempts = mutableListOf<Pair<String, String>>()

        override suspend fun send(phoneNumber: String, message: String): Resource<Unit> {
            attempts += phoneNumber to message
            return if (phoneNumber in failingNumbers) {
                Resource.Error("Could not reach contact.")
            } else {
                Resource.Success(Unit)
            }
        }
    }

    private class FakeAlertRepository : EmergencyAlertRepository {
        data class Update(val alertId: Long, val status: AlertStatus, val note: String?)
        val updates = mutableListOf<Update>()

        override fun observeAlerts(): Flow<List<EmergencyAlert>> = flowOf(emptyList())

        override suspend fun createPendingAlert(
            note: String?,
            latitude: Double?,
            longitude: Double?,
        ): Resource<Long> = Resource.Success(1L)

        override suspend fun updateStatus(
            alertId: Long,
            status: AlertStatus,
            note: String?,
        ): Resource<Unit> {
            updates += Update(alertId, status, note)
            return Resource.Success(Unit)
        }

        override suspend fun clearHistory(): Resource<Unit> = Resource.Success(Unit)
    }

    private class FakeAlertSyncRepository : AlertSyncRepository {
        val synced = mutableListOf<EmergencyAlert>()

        override suspend fun syncAlert(alert: EmergencyAlert): Resource<Unit> {
            synced += alert
            return Resource.Success(Unit)
        }
    }

    private class FakeAutoCallSettingsRepository(
        private val enabled: Boolean = false,
    ) : AutoCallSettingsRepository {
        override fun observeAutoCallStatus(): Flow<Boolean> = flowOf(enabled)

        override suspend fun setAutoCallStatus(enabled: Boolean) = Unit
    }

    private class FakeCallSender(
        private val failingNumbers: Set<String> = emptySet(),
    ) : EmergencyCallSender {
        val attempts = mutableListOf<String>()

        override suspend fun call(phoneNumber: String): Resource<Unit> {
            attempts += phoneNumber
            return if (phoneNumber in failingNumbers) {
                Resource.Error("Could not start call.")
            } else {
                Resource.Success(Unit)
            }
        }
    }
}
