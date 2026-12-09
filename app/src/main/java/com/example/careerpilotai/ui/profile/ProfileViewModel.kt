package com.example.careerpilotai.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.careerpilotai.core.network.AuthGateway
import com.example.careerpilotai.data.local.AppPreferences
import com.example.careerpilotai.data.local.PreviewSampleData
import com.example.careerpilotai.data.remote.dto.UpdateProfileRequestDto
import com.example.careerpilotai.data.remote.dto.UserProfileDto
import com.example.careerpilotai.data.repository.RepoResult
import com.example.careerpilotai.data.repository.UserRepository
import com.example.careerpilotai.ui.common.UiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class ProfileDisplayModel(
    val isLiveSession: Boolean,
    val displayName: String,
    val email: String,
    val headline: String?,
    val location: String?,
    val educationLevel: String?,
    val experienceLevel: String?,
    val careerSummary: String?,
    val skills: List<String>
)

sealed interface ProfileActionEvent {
    data object Updated : ProfileActionEvent
    data object AccountDeleted : ProfileActionEvent
    data class Error(val message: String) : ProfileActionEvent
}

class ProfileViewModel(
    private val authGateway: AuthGateway,
    private val userRepository: UserRepository,
    private val prefs: AppPreferences
) : ViewModel() {

    private val _state = MutableStateFlow<UiState<ProfileDisplayModel>>(UiState.Loading)
    val state: StateFlow<UiState<ProfileDisplayModel>> = _state.asStateFlow()

    private val _actionEvent = MutableStateFlow<ProfileActionEvent?>(null)
    val actionEvent: StateFlow<ProfileActionEvent?> = _actionEvent.asStateFlow()

    init {
        loadProfile()
    }

    fun loadProfile() {
        val session = authGateway.currentSession()
        if (session == null) {
            val name = prefs.previewDisplayName.ifBlank { "Candidate" }
            val email = prefs.previewEmail
            _state.value = UiState.Content(
                data = ProfileDisplayModel(
                    isLiveSession = false,
                    displayName = name,
                    email = email,
                    headline = null,
                    location = null,
                    educationLevel = null,
                    experienceLevel = null,
                    careerSummary = null,
                    skills = PreviewSampleData.sampleSkills
                ),
                isOffline = false
            )
            return
        }

        viewModelScope.launch {
            _state.value = UiState.Loading
            when (val result = userRepository.fetchProfile()) {
                is RepoResult.Success -> {
                    prefs.signInPreview(result.data.displayName, result.data.email)
                    _state.value = UiState.Content(
                        data = result.data.toDisplayModel(),
                        isOffline = false
                    )
                }

                is RepoResult.Failure -> {
                    if (result.isNetworkError) {
                        val cached = userRepository.getCachedProfile()
                        val displayModel = cached?.toDisplayModel() ?: ProfileDisplayModel(
                            isLiveSession = true,
                            displayName = session.displayName.ifBlank {
                                session.email.substringBefore("@")
                            },
                            email = session.email,
                            headline = null,
                            location = null,
                            educationLevel = null,
                            experienceLevel = null,
                            careerSummary = null,
                            skills = emptyList()
                        )
                        _state.value = UiState.Content(
                            data = displayModel,
                            isOffline = true
                        )
                    } else {
                        _state.value = UiState.Error(result.message)
                    }
                }
            }
        }
    }

    fun updateProfile(
        displayName: String,
        headline: String?,
        location: String?,
        educationLevel: String?,
        experienceLevel: String?,
        careerSummary: String?,
        skillsCsv: String
    ) {
        val skills = skillsCsv.split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()

        val request = UpdateProfileRequestDto(
            displayName = displayName.trim(),
            headline = headline?.trim()?.ifEmpty { null },
            location = location?.trim()?.ifEmpty { null },
            educationLevel = educationLevel?.trim()?.ifEmpty { null },
            experienceLevel = experienceLevel?.trim()?.ifEmpty { null },
            careerSummary = careerSummary?.trim()?.ifEmpty { null },
            skills = skills
        )

        viewModelScope.launch {
            when (val result = userRepository.updateProfile(request)) {
                is RepoResult.Success -> {
                    prefs.signInPreview(result.data.displayName, result.data.email)
                    _state.value = UiState.Content(
                        data = result.data.toDisplayModel(),
                        isOffline = false
                    )
                    _actionEvent.value = ProfileActionEvent.Updated
                }

                is RepoResult.Failure -> {
                    _actionEvent.value = ProfileActionEvent.Error(result.message)
                }
            }
        }
    }

    fun deleteAccount() {
        viewModelScope.launch {
            when (val result = userRepository.deleteAccount()) {
                is RepoResult.Success -> {
                    authGateway.signOut()
                    prefs.signOutPreview()
                    _actionEvent.value = ProfileActionEvent.AccountDeleted
                }

                is RepoResult.Failure -> {
                    _actionEvent.value = ProfileActionEvent.Error(result.message)
                }
            }
        }
    }

    fun signOut() {
        authGateway.signOut()
        prefs.signOutPreview()
    }

    fun consumeActionEvent() {
        _actionEvent.value = null
    }

    private fun UserProfileDto.toDisplayModel() = ProfileDisplayModel(
        isLiveSession = true,
        displayName = displayName,
        email = email,
        headline = headline,
        location = location,
        educationLevel = educationLevel,
        experienceLevel = experienceLevel,
        careerSummary = careerSummary,
        skills = skills.orEmpty()
    )

    class Factory(
        private val authGateway: AuthGateway,
        private val userRepository: UserRepository,
        private val prefs: AppPreferences
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ProfileViewModel(authGateway, userRepository, prefs) as T
        }
    }
}

