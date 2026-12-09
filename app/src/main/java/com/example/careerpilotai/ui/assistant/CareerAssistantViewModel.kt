package com.example.careerpilotai.ui.assistant

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.careerpilotai.core.network.AuthGateway
import com.example.careerpilotai.data.remote.dto.ChatHistoryItemDto
import com.example.careerpilotai.data.repository.AiRepository
import com.example.careerpilotai.data.repository.RepoResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class CareerAssistantUiState(
    val messages: List<ChatUiMessage> = emptyList(),
    val followUps: List<String> = emptyList(),
    val isSending: Boolean = false,
    val errorMessage: String? = null
)

class CareerAssistantViewModel(
    private val authGateway: AuthGateway,
    private val aiRepository: AiRepository
) : ViewModel() {

    companion object {
        const val MAX_MESSAGE_CHARS = 1500
    }

    private val _uiState = MutableStateFlow(CareerAssistantUiState())
    val uiState: StateFlow<CareerAssistantUiState> = _uiState.asStateFlow()

    val isAuthenticated: Boolean
        get() = authGateway.currentSession() != null

    fun sendMessage(rawMessage: String) {
        val trimmed = rawMessage.trim()
        if (trimmed.isEmpty()) {
            _uiState.update { it.copy(errorMessage = "Please enter a question before sending.") }
            return
        }
        if (trimmed.length > MAX_MESSAGE_CHARS) {
            _uiState.update { it.copy(errorMessage = "Keep your question under $MAX_MESSAGE_CHARS characters.") }
            return
        }
        if (!isAuthenticated) {
            _uiState.update {
                it.copy(errorMessage = "Sign in with Firebase and connect the backend to chat with Career Assistant.")
            }
            return
        }

        val previousHistory = _uiState.value.messages.takeLast(10).map { msg ->
            ChatHistoryItemDto(
                role = if (msg.isUser) "user" else "assistant",
                content = msg.content
            )
        }

        val userMsg = ChatUiMessage(
            id = UUID.randomUUID().toString(),
            isUser = true,
            content = trimmed
        )

        _uiState.update {
            it.copy(
                messages = it.messages + userMsg,
                isSending = true,
                errorMessage = null
            )
        }

        viewModelScope.launch {
            when (val res = aiRepository.sendChatMessage(trimmed, previousHistory)) {
                is RepoResult.Success -> {
                    val replyText = buildString {
                        append(res.data.reply)
                        val disclaimer = res.data.disclaimer
                        if (!disclaimer.isNullOrBlank()) {
                            append("\n\n— ")
                            append(disclaimer)
                        }
                    }
                    val assistantMsg = ChatUiMessage(
                        id = UUID.randomUUID().toString(),
                        isUser = false,
                        content = replyText
                    )
                    _uiState.update {
                        it.copy(
                            messages = it.messages + assistantMsg,
                            followUps = res.data.suggestedFollowUps.orEmpty(),
                            isSending = false
                        )
                    }
                }

                is RepoResult.Failure -> {
                    _uiState.update {
                        it.copy(
                            isSending = false,
                            errorMessage = res.message
                        )
                    }
                }
            }
        }
    }

    fun clearChat() {
        _uiState.value = CareerAssistantUiState()
    }

    fun consumeError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    class Factory(
        private val authGateway: AuthGateway,
        private val aiRepository: AiRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return CareerAssistantViewModel(authGateway, aiRepository) as T
        }
    }
}

