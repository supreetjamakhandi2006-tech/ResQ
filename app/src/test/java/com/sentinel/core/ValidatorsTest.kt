package com.sentinel.core

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ValidatorsTest {

    @Test
    fun `plain phone number is valid`() {
        assertTrue(Validators.isValidPhoneNumber("1234567"))
    }

    @Test
    fun `formatted phone number is valid`() {
        assertTrue(Validators.isValidPhoneNumber("+1 (234) 567-8901"))
    }

    @Test
    fun `letters in phone number are rejected`() {
        assertFalse(Validators.isValidPhoneNumber("abc1234567xyz"))
    }

    @Test
    fun `phone number with too few digits is rejected`() {
        assertFalse(Validators.isValidPhoneNumber("123-456"))
    }

    @Test
    fun `blank phone number is rejected`() {
        assertFalse(Validators.isValidPhoneNumber("   "))
    }
}
