package com.sentinel.domain.repository

import com.sentinel.core.Resource
import com.sentinel.domain.model.EmergencyAlert

/** Best-effort upload of a finished incident to the backend. */
interface AlertSyncRepository {
    suspend fun syncAlert(alert: EmergencyAlert): Resource<Unit>
}
