package com.example.careerpilotai.ui.tracker

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.careerpilotai.data.repository.ApplicationsRepository
import com.example.careerpilotai.data.repository.RepoResult
import com.example.careerpilotai.domain.model.ApplicationItem
import com.example.careerpilotai.domain.model.ApplicationStatus
import com.example.careerpilotai.ui.common.UiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class ActivityTrackerViewModel(
    private val applicationsRepository: ApplicationsRepository
) : ViewModel() {

    private var currentFilter: ApplicationStatus? = null

    private val _state = MutableStateFlow<UiState<List<ApplicationItem>>>(UiState.Loading)
    val state: StateFlow<UiState<List<ApplicationItem>>> = _state.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    init {
        loadApplications()
    }

    fun setFilter(status: ApplicationStatus?) {
        currentFilter = status
        loadApplications()
    }

    fun loadApplications() {
        viewModelScope.launch {
            _state.value = UiState.Loading
            when (val res = applicationsRepository.getApplications(currentFilter)) {
                is RepoResult.Success -> {
                    val items = res.data.items
                    _state.value = if (items.isEmpty()) {
                        UiState.Empty()
                    } else {
                        UiState.Content(items, isOffline = res.data.isOfflineFallback)
                    }
                }

                is RepoResult.Failure -> {
                    _state.value = UiState.Error(res.message)
                }
            }
        }
    }

    fun createApplication(
        companyName: String,
        roleTitle: String,
        sourceUrl: String?,
        status: ApplicationStatus,
        appliedAt: String?,
        notes: String?
    ) {
        viewModelScope.launch {
            when (
                val res = applicationsRepository.createApplication(
                    companyName = companyName,
                    roleTitle = roleTitle,
                    sourceUrl = sourceUrl,
                    status = status,
                    appliedAt = appliedAt,
                    notes = notes
                )
            ) {
                is RepoResult.Success -> {
                    _toastMessage.value = "Application saved."
                    loadApplications()
                }

                is RepoResult.Failure -> _toastMessage.value = res.message
            }
        }
    }

    fun updateApplication(
        existing: ApplicationItem,
        companyName: String,
        roleTitle: String,
        sourceUrl: String?,
        status: ApplicationStatus,
        appliedAt: String?,
        notes: String?
    ) {
        viewModelScope.launch {
            when (
                val res = applicationsRepository.updateApplication(
                    existing = existing,
                    companyName = companyName,
                    roleTitle = roleTitle,
                    sourceUrl = sourceUrl,
                    status = status,
                    appliedAt = appliedAt,
                    notes = notes
                )
            ) {
                is RepoResult.Success -> {
                    _toastMessage.value = "Application saved."
                    loadApplications()
                }

                is RepoResult.Failure -> _toastMessage.value = res.message
            }
        }
    }

    fun deleteApplication(existing: ApplicationItem) {
        viewModelScope.launch {
            when (val res = applicationsRepository.deleteApplication(existing)) {
                is RepoResult.Success -> {
                    _toastMessage.value = "Application deleted."
                    loadApplications()
                }

                is RepoResult.Failure -> _toastMessage.value = res.message
            }
        }
    }

    fun consumeToast() {
        _toastMessage.value = null
    }

    class Factory(
        private val applicationsRepository: ApplicationsRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ActivityTrackerViewModel(applicationsRepository) as T
        }
    }
}

