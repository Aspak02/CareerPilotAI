package com.example.careerpilotai.ui.auth

import com.example.careerpilotai.ui.auth.AuthValidator.ValidationError
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AuthValidatorTest {

    @Test
    fun validateSignIn_validInputs_returnsValid() {
        val result = AuthValidator.validateSignIn("student@example.edu", "Password123")
        assertTrue(result.isValid)
        assertNull(result.emailError)
        assertNull(result.passwordError)
    }

    @Test
    fun validateSignIn_invalidEmailAndShortPassword_returnsErrors() {
        val result = AuthValidator.validateSignIn("bad-email", "1234")
        assertFalse(result.isValid)
        assertEquals(ValidationError.EMAIL_INVALID, result.emailError)
        assertEquals(ValidationError.PASSWORD_TOO_SHORT, result.passwordError)
    }

    @Test
    fun validateRegister_blankNameAndMismatchedPasswords_returnsErrors() {
        val result = AuthValidator.validateRegister(
            fullName = "   ",
            email = "candidate@example.com",
            password = "StrongPassword1",
            confirmPassword = "DifferentPassword"
        )
        assertFalse(result.isValid)
        assertEquals(ValidationError.NAME_REQUIRED, result.nameError)
        assertNull(result.emailError)
        assertNull(result.passwordError)
        assertEquals(ValidationError.PASSWORDS_DO_NOT_MATCH, result.confirmPasswordError)
    }
}

