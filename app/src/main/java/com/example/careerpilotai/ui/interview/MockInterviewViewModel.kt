package com.example.careerpilotai.ui.interview

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.careerpilotai.core.network.AuthGateway
import com.example.careerpilotai.data.remote.dto.InterviewSessionDto
import com.example.careerpilotai.data.repository.InterviewsRepository
import com.example.careerpilotai.data.repository.RepoResult
import com.example.careerpilotai.ui.common.UiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MockInterviewUiState(
    val activeSession: InterviewSessionDto? = null,
    val questionIndex: Int = 0,
    val isBusy: Boolean = false,
    val historyState: UiState<List<InterviewSessionDto>> = UiState.Loading,
    val toastMessage: String? = null
)

class MockInterviewViewModel(
    private val authGateway: AuthGateway,
    private val interviewsRepository: InterviewsRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(MockInterviewUiState())
    val uiState: StateFlow<MockInterviewUiState> = _uiState.asStateFlow()

    val isAuthenticated: Boolean
        get() = authGateway.currentSession() != null

    init {
        loadHistory()
    }

    fun loadHistory() {
        if (!isAuthenticated) {
            _uiState.update {
                it.copy(
                    historyState = UiState.Empty(
                        title = "Sign in required",
                        message = "Sign in with Firebase and connect the backend to save mock interview sessions."
                    )
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(historyState = UiState.Loading) }
            when (val res = interviewsRepository.listHistory()) {
                is RepoResult.Success -> {
                    val state = if (res.data.isEmpty()) {
                        UiState.Empty(
                            title = "No mock interviews yet",
                            message = "Choose a role and difficulty above to start a typed practice session."
                        )
                    } else {
                        UiState.Content(res.data)
                    }
                    _uiState.update { it.copy(historyState = state) }
                }

                is RepoResult.Failure -> {
                    _uiState.update { it.copy(historyState = UiState.Error(res.message)) }
                }
            }
        }
    }

    fun startSession(roleCategory: String, difficulty: String) {
        if (!isAuthenticated) {
            _uiState.update {
                it.copy(
                    toastMessage = "Sign in with Firebase and connect the backend to run and save typed mock interviews."
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            when (val res = interviewsRepository.createSession(roleCategory, difficulty)) {
                is RepoResult.Success -> {
                    _uiState.update {
                        it.copy(
                            activeSession = res.data.session,
                            questionIndex = 0,
                            isBusy = false
                        )
                    }
                    loadHistory()
                }

                is RepoResult.Failure -> {
                    _uiState.update { it.copy(isBusy = false, toastMessage = res.message) }
                }
            }
        }
    }

    fun selectHistorySession(session: InterviewSessionDto) {
        _uiState.update { it.copy(activeSession = session, questionIndex = 0) }
    }

    fun nextQuestion() {
        val session = _uiState.value.activeSession ?: return
        val next = (_uiState.value.questionIndex + 1).coerceAtMost(session.questions.lastIndex)
        _uiState.update { it.copy(questionIndex = next) }
    }

    fun submitCurrentAnswer(rawAnswer: String) {
        val session = _uiState.value.activeSession ?: return
        val question = session.questions.getOrNull(_uiState.value.questionIndex) ?: return
        val trimmed = rawAnswer.trim()
        if (trimmed.isEmpty()) {
            _uiState.update { it.copy(toastMessage = "Please type an answer before saving.") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            when (val res = interviewsRepository.submitAnswer(session.id, question.id, trimmed)) {
                is RepoResult.Success -> {
                    val nextIndex = (_uiState.value.questionIndex + 1)
                        .coerceAtMost(res.data.questions.lastIndex)
                    _uiState.update {
                        it.copy(
                            activeSession = res.data,
                            questionIndex = nextIndex,
                            isBusy = false,
                            toastMessage = "Answer saved."
                        )
                    }
                    loadHistory()
                }

                is RepoResult.Failure -> {
                    _uiState.update { it.copy(isBusy = false, toastMessage = res.message) }
                }
            }
        }
    }

    fun evaluateActiveSession() {
        val session = _uiState.value.activeSession ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            when (val res = interviewsRepository.evaluateSession(session.id)) {
                is RepoResult.Success -> {
                    _uiState.update {
                        it.copy(
                            activeSession = res.data,
                            isBusy = false
                        )
                    }
                    loadHistory()
                }

                is RepoResult.Failure -> {
                    _uiState.update { it.copy(isBusy = false, toastMessage = res.message) }
                }
            }
        }
    }

    fun resetActiveSession() {
        _uiState.update { it.copy(activeSession = null, questionIndex = 0) }
    }

    fun consumeToast() {
        _uiState.update { it.copy(toastMessage = null) }
    }

    class Factory(
        private val authGateway: AuthGateway,
        private val interviewsRepository: InterviewsRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MockInterviewViewModel(authGateway, interviewsRepository) as T
        }
    }
}

