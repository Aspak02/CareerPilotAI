package com.example.careerpilotai.ui.jobs

import androidx.lifecycle.ViewModel
import com.example.careerpilotai.data.local.PreviewJob
import com.example.careerpilotai.data.local.PreviewSampleData
import com.example.careerpilotai.ui.common.UiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class JobFilter {
    ALL,
    INTERNSHIP,
    FULL_TIME,
    REMOTE
}

class ExploreJobsViewModel : ViewModel() {

    private var allJobs: List<PreviewJob> = PreviewSampleData.sampleJobs
    private var query: String = ""
    private var filter: JobFilter = JobFilter.ALL

    private val _state = MutableStateFlow<UiState<List<PreviewJob>>>(
        UiState.Content(allJobs)
    )
    val state: StateFlow<UiState<List<PreviewJob>>> = _state.asStateFlow()

    fun setQuery(newQuery: String) {
        query = newQuery.trim()
        applyFilters()
    }

    fun setFilter(newFilter: JobFilter) {
        filter = newFilter
        applyFilters()
    }

    fun resetFilters() {
        query = ""
        filter = JobFilter.ALL
        applyFilters()
    }

    fun toggleSave(jobId: String) {
        allJobs = allJobs.map { job ->
            if (job.id == jobId) job.copy(isSaved = !job.isSaved) else job
        }
        applyFilters()
    }

    private fun applyFilters() {
        val filtered = allJobs.filter { job ->
            val matchesFilter = when (filter) {
                JobFilter.ALL -> true
                JobFilter.INTERNSHIP -> job.employmentType.equals("Internship", ignoreCase = true)
                JobFilter.FULL_TIME -> job.employmentType.equals("Full-time", ignoreCase = true)
                JobFilter.REMOTE -> job.isRemote
            }
            val matchesQuery = query.isEmpty() ||
                job.title.contains(query, ignoreCase = true) ||
                job.company.contains(query, ignoreCase = true) ||
                job.location.contains(query, ignoreCase = true)
            matchesFilter && matchesQuery
        }

        _state.value = if (filtered.isEmpty()) {
            UiState.Empty()
        } else {
            UiState.Content(filtered)
        }
    }
}

