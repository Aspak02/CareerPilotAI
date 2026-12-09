package com.example.careerpilotai.ui.jobs

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.careerpilotai.data.repository.ApplicationsRepository
import com.example.careerpilotai.data.repository.JobsRepository
import com.example.careerpilotai.data.repository.RepoResult
import com.example.careerpilotai.domain.model.ApplicationStatus
import com.example.careerpilotai.domain.model.JobItem
import com.example.careerpilotai.ui.common.UiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class JobFilter {
    ALL,
    SAVED,
    INTERNSHIP,
    FULL_TIME,
    REMOTE
}

class ExploreJobsViewModel(
    private val jobsRepository: JobsRepository,
    private val applicationsRepository: ApplicationsRepository
) : ViewModel() {

    private var query: String = ""
    private var filter: JobFilter = JobFilter.ALL

    private val _state = MutableStateFlow<UiState<List<JobItem>>>(UiState.Loading)
    val state: StateFlow<UiState<List<JobItem>>> = _state.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    init {
        loadJobs()
    }

    fun setQuery(newQuery: String) {
        query = newQuery.trim()
        loadJobs()
    }

    fun setFilter(newFilter: JobFilter) {
        filter = newFilter
        loadJobs()
    }

    fun resetFilters() {
        query = ""
        filter = JobFilter.ALL
        loadJobs()
    }

    fun loadJobs() {
        val jobType = when (filter) {
            JobFilter.INTERNSHIP -> "Internship"
            JobFilter.FULL_TIME -> "Full-time"
            else -> null
        }
        val remoteOnly = if (filter == JobFilter.REMOTE) true else null
        val savedOnly = filter == JobFilter.SAVED

        viewModelScope.launch {
            _state.value = UiState.Loading
            when (
                val result = jobsRepository.getJobs(
                    query = query,
                    jobType = jobType,
                    remoteOnly = remoteOnly,
                    savedOnly = savedOnly
                )
            ) {
                is RepoResult.Success -> {
                    val items = result.data.items
                    _state.value = if (items.isEmpty()) {
                        UiState.Empty()
                    } else {
                        UiState.Content(items, isOffline = result.data.isOfflineFallback)
                    }
                }

                is RepoResult.Failure -> {
                    _state.value = UiState.Error(result.message)
                }
            }
        }
    }

    fun toggleSave(job: JobItem) {
        viewModelScope.launch {
            when (val res = jobsRepository.toggleSave(job)) {
                is RepoResult.Success -> loadJobs()
                is RepoResult.Failure -> _toastMessage.value = res.message
            }
        }
    }

    fun trackJobManually(job: JobItem) {
        viewModelScope.launch {
            when (
                val res = applicationsRepository.createApplication(
                    companyName = job.companyName,
                    roleTitle = job.title,
                    sourceUrl = job.applyUrl,
                    status = ApplicationStatus.SAVED,
                    appliedAt = null,
                    notes = "Added from Explore (${job.sourceName}).",
                    jobId = job.id
                )
            ) {
                is RepoResult.Success -> _toastMessage.value = "Added to My Activity tracker."
                is RepoResult.Failure -> _toastMessage.value = res.message
            }
        }
    }

    fun consumeToast() {
        _toastMessage.value = null
    }

    class Factory(
        private val jobsRepository: JobsRepository,
        private val applicationsRepository: ApplicationsRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ExploreJobsViewModel(jobsRepository, applicationsRepository) as T
        }
    }
}
