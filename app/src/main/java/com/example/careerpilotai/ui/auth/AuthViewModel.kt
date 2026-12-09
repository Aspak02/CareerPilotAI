package com.example.careerpilotai.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.careerpilotai.core.network.AuthGateway
import com.example.careerpilotai.core.network.AuthGatewayResult
import com.example.careerpilotai.core.network.AuthUserSession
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
    val isFirebaseConfigured: Boolean = false,
    val isSubmitting: Boolean = false,
    val validation: AuthValidator.AuthValidationResult = AuthValidator.AuthValidationResult(),
    val authError: String? = null,
    val notConfiguredWarning: Boolean = false,
    val authenticatedUser: AuthUserSession? = null
)

class AuthViewModel(
    private val authGateway: AuthGateway
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        AuthUiState(isFirebaseConfigured = authGateway.isConfigured())
    )
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    fun setMode(mode: AuthMode) {
        _uiState.update {
            it.copy(
                mode = mode,
                validation = AuthValidator.AuthValidationResult(),
                authError = null,
                notConfiguredWarning = false,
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
            _uiState.update {
                it.copy(
                    validation = result,
                    authError = null,
                    notConfiguredWarning = false,
                    isSubmitting = false
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isSubmitting = true,
                    validation = result,
                    authError = null,
                    notConfiguredWarning = false
                )
            }

            val gatewayResult = if (currentMode == AuthMode.SIGN_IN) {
                authGateway.signIn(email, password)
            } else {
                authGateway.register(fullName, email, password)
            }

            when (gatewayResult) {
                is AuthGatewayResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            authenticatedUser = gatewayResult.user
                        )
                    }
                }

                is AuthGatewayResult.NotConfigured -> {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            notConfiguredWarning = true
                        )
                    }
                }

                is AuthGatewayResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            authError = gatewayResult.message
                        )
                    }
                }
            }
        }
    }

    suspend fun sendPasswordReset(email: String): Result<Unit> =
        authGateway.sendPasswordReset(email)

    fun consumeMessages() {
        _uiState.update { it.copy(authError = null, notConfiguredWarning = false) }
    }

    fun consumeNavigation() {
        _uiState.update { it.copy(authenticatedUser = null) }
    }

    class Factory(private val authGateway: AuthGateway) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AuthViewModel(authGateway) as T
        }
    }
}
