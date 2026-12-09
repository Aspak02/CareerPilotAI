package com.example.careerpilotai.ui.auth

/**
 * Pure Kotlin validation rules for Sign In, Register, and Password Reset forms.
 */
object AuthValidator {

    private val EMAIL_REGEX = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
    const val MIN_PASSWORD_LENGTH = 8

    enum class ValidationError {
        NAME_REQUIRED,
        EMAIL_REQUIRED,
        EMAIL_INVALID,
        PASSWORD_REQUIRED,
        PASSWORD_TOO_SHORT,
        PASSWORDS_DO_NOT_MATCH
    }

    data class AuthValidationResult(
        val nameError: ValidationError? = null,
        val emailError: ValidationError? = null,
        val passwordError: ValidationError? = null,
        val confirmPasswordError: ValidationError? = null
    ) {
        val isValid: Boolean
            get() = nameError == null &&
                emailError == null &&
                passwordError == null &&
                confirmPasswordError == null
    }

    fun validateEmail(email: String): ValidationError? {
        val trimmed = email.trim()
        return when {
            trimmed.isEmpty() -> ValidationError.EMAIL_REQUIRED
            !EMAIL_REGEX.matches(trimmed) -> ValidationError.EMAIL_INVALID
            else -> null
        }
    }

    fun validateSignIn(email: String, password: String): AuthValidationResult {
        val emailError = validateEmail(email)
        val passwordError = when {
            password.isEmpty() -> ValidationError.PASSWORD_REQUIRED
            password.length < MIN_PASSWORD_LENGTH -> ValidationError.PASSWORD_TOO_SHORT
            else -> null
        }
        return AuthValidationResult(
            emailError = emailError,
            passwordError = passwordError
        )
    }

    fun validateRegister(
        fullName: String,
        email: String,
        password: String,
        confirmPassword: String
    ): AuthValidationResult {
        val nameError = if (fullName.trim().isEmpty()) ValidationError.NAME_REQUIRED else null
        val signInCheck = validateSignIn(email, password)
        val confirmError = if (confirmPassword != password) {
            ValidationError.PASSWORDS_DO_NOT_MATCH
        } else {
            null
        }
        return AuthValidationResult(
            nameError = nameError,
            emailError = signInCheck.emailError,
            passwordError = signInCheck.passwordError,
            confirmPasswordError = confirmError
        )
    }
}

