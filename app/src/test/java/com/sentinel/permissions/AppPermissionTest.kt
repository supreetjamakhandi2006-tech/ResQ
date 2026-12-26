package com.sentinel.permissions

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class AppPermissionTest {

    @Test
    fun `sms requires the SEND_SMS runtime permission`() {
        assertArrayEquals(
            arrayOf("android.permission.SEND_SMS"),
            AppPermission.SMS.runtimePermissions,
        )
        assertFalse(AppPermission.SMS.isSatisfiedBy(emptyMap()))
    }

    @Test
    fun `call requires the CALL_PHONE runtime permission`() {
        assertArrayEquals(
            arrayOf("android.permission.CALL_PHONE"),
            AppPermission.CALL_PHONE.runtimePermissions,
        )
        assertFalse(AppPermission.CALL_PHONE.isSatisfiedBy(emptyMap()))
    }
}
