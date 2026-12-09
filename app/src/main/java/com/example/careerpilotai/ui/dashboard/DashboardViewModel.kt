package com.example.careerpilotai.ui.dashboard

import androidx.lifecycle.ViewModel
import com.example.careerpilotai.data.local.PreviewApplication
import com.example.careerpilotai.data.local.PreviewJob
import com.example.careerpilotai.data.local.PreviewSampleData
import com.example.careerpilotai.ui.common.UiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class DashboardPreviewMode {
    CONTENT,
    LOADING,
    EMPTY,
    ERROR,
    OFFLINE
}

data class DashboardContent(
    val profileCompletionPercent: Int = 40,
    val recommendedJobs: List<PreviewJob> = PreviewSampleData.sampleJobs.take(2),
    val recentApplications: List<PreviewApplication> = PreviewSampleData.sampleApplications.take(2)
)

class DashboardViewModel : ViewModel() {

    private var currentJobs: List<PreviewJob> = PreviewSampleData.sampleJobs.take(2)

    private val _state = MutableStateFlow<UiState<DashboardContent>>(
        UiState.Content(
            data = DashboardContent(recommendedJobs = currentJobs),
            isOffline = false
        )
    )
    val state: StateFlow<UiState<DashboardContent>> = _state.asStateFlow()

    fun setPreviewMode(mode: DashboardPreviewMode) {
        _state.value = when (mode) {
            DashboardPreviewMode.CONTENT -> UiState.Content(
                data = DashboardContent(recommendedJobs = currentJobs),
                isOffline = false
            )
            DashboardPreviewMode.LOADING -> UiState.Loading
            DashboardPreviewMode.EMPTY -> UiState.Empty()
            DashboardPreviewMode.ERROR -> UiState.Error()
            DashboardPreviewMode.OFFLINE -> UiState.Content(
                data = DashboardContent(recommendedJobs = currentJobs),
                isOffline = true
            )
        }
    }

    fun toggleSaveJob(jobId: String) {
        currentJobs = currentJobs.map { job ->
            if (job.id == jobId) job.copy(isSaved = !job.isSaved) else job
        }
        _state.update { current ->
            if (current is UiState.Content) {
                current.copy(data = current.data.copy(recommendedJobs = currentJobs))
            } else {
                current
            }
        }
    }
}

