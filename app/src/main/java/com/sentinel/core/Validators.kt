package com.sentinel.core

/**
 * Input validation utilities used across domain use cases.
 */
object Validators {

    private val phoneNumberRegex = Regex("^[+0-9()\\-. ]+$")

    fun isValidFullName(name: String): Boolean {
        return name.isNotBlank() && (name.trim().length >= 2)
    }

    fun isValidEmail(email: String): Boolean {
        if (email.isBlank()) return false
        val emailRegex = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
        return emailRegex.matches(email.trim())
    }

    fun isValidPhoneNumber(phoneNumber: String): Boolean {
        val trimmed = phoneNumber.trim()
        if (!phoneNumberRegex.matches(trimmed)) return false
        return trimmed.count { it.isDigit() } in 7..15
    }

    fun isValidPassword(password: String): Boolean {
        return password.length >= Constants.MIN_PASSWORD_LENGTH &&
                password.any { it.isLetter() } &&
                password.any { it.isDigit() }
    }

    fun doPasswordsMatch(password: String, confirmPassword: String): Boolean {
        return password == confirmPassword
    }

    fun isValidRelationship(relationship: String): Boolean {
        return relationship.isNotBlank()
    }
}
