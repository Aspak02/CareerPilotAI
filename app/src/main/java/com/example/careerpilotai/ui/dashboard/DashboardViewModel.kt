package com.example.careerpilotai.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.careerpilotai.data.repository.ApplicationsRepository
import com.example.careerpilotai.data.repository.JobsRepository
import com.example.careerpilotai.data.repository.RepoResult
import com.example.careerpilotai.domain.model.ApplicationItem
import com.example.careerpilotai.domain.model.JobItem
import com.example.careerpilotai.ui.common.UiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class DashboardPreviewMode {
    CONTENT,
    LOADING,
    EMPTY,
    ERROR,
    OFFLINE
}

data class DashboardContent(
    val profileCompletionPercent: Int = 40,
    val recommendedJobs: List<JobItem> = emptyList(),
    val recentApplications: List<ApplicationItem> = emptyList()
)

class DashboardViewModel(
    private val jobsRepository: JobsRepository,
    private val applicationsRepository: ApplicationsRepository
) : ViewModel() {

    private var cachedContent: DashboardContent = DashboardContent()
    private var cachedOffline: Boolean = false

    private val _state = MutableStateFlow<UiState<DashboardContent>>(UiState.Loading)
    val state: StateFlow<UiState<DashboardContent>> = _state.asStateFlow()

    init {
        loadDashboard()
    }

    fun loadDashboard() {
        viewModelScope.launch {
            _state.value = UiState.Loading
            val jobsResult = jobsRepository.getJobs()
            val appsResult = applicationsRepository.getApplications()

            if (jobsResult is RepoResult.Success && appsResult is RepoResult.Success) {
                cachedContent = DashboardContent(
                    profileCompletionPercent = 40,
                    recommendedJobs = jobsResult.data.items.take(2),
                    recentApplications = appsResult.data.items.take(2)
                )
                cachedOffline = jobsResult.data.isOfflineFallback || appsResult.data.isOfflineFallback
                _state.value = UiState.Content(cachedContent, isOffline = cachedOffline)
            } else {
                val errorMsg = (jobsResult as? RepoResult.Failure)?.message
                    ?: (appsResult as? RepoResult.Failure)?.message
                _state.value = UiState.Error(errorMsg)
            }
        }
    }

    fun setPreviewMode(mode: DashboardPreviewMode) {
        _state.value = when (mode) {
            DashboardPreviewMode.CONTENT -> UiState.Content(
                data = cachedContent,
                isOffline = cachedOffline
            )
            DashboardPreviewMode.LOADING -> UiState.Loading
            DashboardPreviewMode.EMPTY -> UiState.Empty()
            DashboardPreviewMode.ERROR -> UiState.Error()
            DashboardPreviewMode.OFFLINE -> UiState.Content(
                data = cachedContent,
                isOffline = true
            )
        }
    }

    fun toggleSaveJob(job: JobItem) {
        viewModelScope.launch {
            if (jobsRepository.toggleSave(job) is RepoResult.Success) {
                loadDashboard()
            }
        }
    }

    class Factory(
        private val jobsRepository: JobsRepository,
        private val applicationsRepository: ApplicationsRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return DashboardViewModel(jobsRepository, applicationsRepository) as T
        }
    }
}
