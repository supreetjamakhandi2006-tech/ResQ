package com.sentinel.data.datastore

import org.junit.Assert.assertEquals
import org.junit.Test

class CountdownRecoveryStoreTest {

    @Test
    fun `normal countdown is restored`() {
        val state = PersistedCountdown(startedAtMillis = 1_000L)

        assertEquals(CountdownRecoveryAction.RESTORE, state.recoveryAction())
    }

    @Test
    fun `cancelled countdown is ignored before other flags`() {
        val state = PersistedCountdown(
            startedAtMillis = 1_000L,
            dispatching = true,
            sendHelpRequested = true,
            cancelled = true,
        )

        assertEquals(CountdownRecoveryAction.IGNORE_CANCELLED, state.recoveryAction())
    }

    @Test
    fun `interrupted dispatch is ignored before send help`() {
        val state = PersistedCountdown(
            startedAtMillis = 1_000L,
            dispatching = true,
            sendHelpRequested = true,
        )

        assertEquals(CountdownRecoveryAction.IGNORE_INTERRUPTED_DISPATCH, state.recoveryAction())
    }

    @Test
    fun `send help request dispatches immediately after restore`() {
        val state = PersistedCountdown(
            startedAtMillis = 1_000L,
            sendHelpRequested = true,
        )

        assertEquals(CountdownRecoveryAction.DISPATCH_NOW, state.recoveryAction())
    }
}
