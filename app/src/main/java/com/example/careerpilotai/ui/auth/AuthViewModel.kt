package com.example.careerpilotai.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AuthMode {
    SIGN_IN,
    REGISTER
}

data class AuthUiState(
    val mode: AuthMode = AuthMode.SIGN_IN,
    val isSubmitting: Boolean = false,
    val validation: AuthValidator.AuthValidationResult = AuthValidator.AuthValidationResult(),
    val previewSuccessUser: PreviewAuthUser? = null
)

data class PreviewAuthUser(
    val displayName: String,
    val email: String
)

class AuthViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    fun setMode(mode: AuthMode) {
        _uiState.update {
            it.copy(
                mode = mode,
                validation = AuthValidator.AuthValidationResult(),
                isSubmitting = false
            )
        }
    }

    fun submit(
        fullName: String,
        email: String,
        password: String,
        confirmPassword: String
    ) {
        val currentMode = _uiState.value.mode
        val result = if (currentMode == AuthMode.SIGN_IN) {
            AuthValidator.validateSignIn(email, password)
        } else {
            AuthValidator.validateRegister(fullName, email, password, confirmPassword)
        }

        if (!result.isValid) {
            _uiState.update { it.copy(validation = result, isSubmitting = false) }
            return
        }

        val resolvedName = if (currentMode == AuthMode.REGISTER) {
            fullName.trim()
        } else {
            email.trim().substringBefore("@").replaceFirstChar { it.uppercase() }
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, validation = result) }
            delay(250)
            _uiState.update {
                it.copy(
                    isSubmitting = false,
                    previewSuccessUser = PreviewAuthUser(
                        displayName = resolvedName,
                        email = email.trim()
                    )
                )
            }
        }
    }

    fun clearErrors() {
        _uiState.update { it.copy(validation = AuthValidator.AuthValidationResult()) }
    }

    fun consumeNavigation() {
        _uiState.update { it.copy(previewSuccessUser = null) }
    }
}

