package com.example.careerpilotai.ui.jobs

import com.example.careerpilotai.ui.common.UiState
import org.junit.Assert.assertTrue
import org.junit.Test

class ExploreJobsViewModelTest {

    @Test
    fun setFilterAndQuery_filtersJobsAndReturnsEmptyWhenNoMatch() {
        val vm = ExploreJobsViewModel()

        vm.setFilter(JobFilter.REMOTE)
        val remoteState = vm.state.value as UiState.Content
        assertTrue(remoteState.data.all { it.isRemote })

        vm.setQuery("nonexistent-role-xyz")
        assertTrue(vm.state.value is UiState.Empty)

        vm.resetFilters()
        assertTrue(vm.state.value is UiState.Content)
    }
}

