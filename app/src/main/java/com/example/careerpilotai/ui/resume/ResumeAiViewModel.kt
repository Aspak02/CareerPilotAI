package com.example.careerpilotai.ui.resume

import android.content.ContentResolver
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.careerpilotai.core.network.AuthGateway
import com.example.careerpilotai.data.remote.dto.ResumeAnalysisDto
import com.example.careerpilotai.data.remote.dto.ResumeItemDto
import com.example.careerpilotai.data.repository.RepoResult
import com.example.careerpilotai.data.repository.ResumesRepository
import com.example.careerpilotai.ui.common.UiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class ResumeScreenContent(
    val resumes: List<ResumeItemDto>,
    val selectedAnalysis: ResumeAnalysisDto?
)

class ResumeAiViewModel(
    private val authGateway: AuthGateway,
    private val resumesRepository: ResumesRepository
) : ViewModel() {

    private val _state = MutableStateFlow<UiState<ResumeScreenContent>>(UiState.Loading)
    val state: StateFlow<UiState<ResumeScreenContent>> = _state.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private var currentAnalysis: ResumeAnalysisDto? = null

    val isAuthenticated: Boolean
        get() = authGateway.currentSession() != null

    init {
        loadResumes()
    }

    fun loadResumes() {
        if (!isAuthenticated) {
            _state.value = UiState.Empty(
                title = "Sign in required",
                message = "Sign in with Firebase and connect the backend to upload and analyze PDF resumes."
            )
            return
        }

        viewModelScope.launch {
            _state.value = UiState.Loading
            when (val res = resumesRepository.listResumes()) {
                is RepoResult.Success -> {
                    if (res.data.isEmpty()) {
                        currentAnalysis = null
                        _state.value = UiState.Empty()
                    } else {
                        _state.value = UiState.Content(
                            ResumeScreenContent(res.data, currentAnalysis)
                        )
                    }
                }

                is RepoResult.Failure -> {
                    _state.value = UiState.Error(res.message)
                }
            }
        }
    }

    fun uploadResume(contentResolver: ContentResolver, uri: Uri) {
        if (!isAuthenticated) {
            _toastMessage.value = "Sign in with Firebase to upload a PDF resume."
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            when (val res = resumesRepository.uploadPdfFromUri(contentResolver, uri)) {
                is RepoResult.Success -> {
                    _toastMessage.value = "Resume PDF uploaded privately."
                    loadResumes()
                }

                is RepoResult.Failure -> _toastMessage.value = res.message
            }
            _isBusy.value = false
        }
    }

    fun analyzeResume(resume: ResumeItemDto, targetRole: String?) {
        viewModelScope.launch {
            _isBusy.value = true
            when (val res = resumesRepository.analyzeResume(resume.id, targetRole)) {
                is RepoResult.Success -> {
                    currentAnalysis = res.data
                    loadResumes()
                }

                is RepoResult.Failure -> _toastMessage.value = res.message
            }
            _isBusy.value = false
        }
    }

    fun viewFeedback(resume: ResumeItemDto) {
        viewModelScope.launch {
            _isBusy.value = true
            when (val res = resumesRepository.getLatestAnalysis(resume.id)) {
                is RepoResult.Success -> {
                    currentAnalysis = res.data
                    val current = (_state.value as? UiState.Content)?.data
                    if (current != null) {
                        _state.value = UiState.Content(current.copy(selectedAnalysis = res.data))
                    } else {
                        loadResumes()
                    }
                }

                is RepoResult.Failure -> _toastMessage.value = res.message
            }
            _isBusy.value = false
        }
    }

    fun deleteResume(resume: ResumeItemDto) {
        viewModelScope.launch {
            _isBusy.value = true
            when (val res = resumesRepository.deleteResume(resume.id)) {
                is RepoResult.Success -> {
                    if (currentAnalysis?.resumeId == resume.id) {
                        currentAnalysis = null
                    }
                    _toastMessage.value = "Resume deleted."
                    loadResumes()
                }

                is RepoResult.Failure -> _toastMessage.value = res.message
            }
            _isBusy.value = false
        }
    }

    fun consumeToast() {
        _toastMessage.value = null
    }

    class Factory(
        private val authGateway: AuthGateway,
        private val resumesRepository: ResumesRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ResumeAiViewModel(authGateway, resumesRepository) as T
        }
    }
}

