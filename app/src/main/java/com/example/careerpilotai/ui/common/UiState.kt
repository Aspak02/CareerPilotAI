package com.example.careerpilotai.ui.common

/**
 * Represents standard screen states required across CareerPilot AI data views.
 */
sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>

    data class Content<T>(
        val data: T,
        val isOffline: Boolean = false
    ) : UiState<T>

    data class Empty(
        val title: String? = null,
        val message: String? = null
    ) : UiState<Nothing>

    data class Error(
        val message: String? = null
    ) : UiState<Nothing>
}

