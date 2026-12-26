package com.sentinel.notification

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ActionTokenTest {

    @Test
    fun `matching token is accepted`() {
        assertTrue(EmergencyActionReceiver.isValidActionToken("token-123", "token-123"))
    }

    @Test
    fun `missing blank or mismatched token is rejected`() {
        assertFalse(EmergencyActionReceiver.isValidActionToken("token-123", null))
        assertFalse(EmergencyActionReceiver.isValidActionToken("token-123", "old-token"))
        assertFalse(EmergencyActionReceiver.isValidActionToken(null, "token-123"))
        assertFalse(EmergencyActionReceiver.isValidActionToken("   ", "   "))
    }
}
