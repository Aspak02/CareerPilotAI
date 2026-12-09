package com.example.careerpilotai.ui.dashboard

import com.example.careerpilotai.ui.common.UiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DashboardViewModelTest {

    @Test
    fun setPreviewMode_transitionsThroughRequiredStates() {
        val vm = DashboardViewModel()

        assertTrue(vm.state.value is UiState.Content)

        vm.setPreviewMode(DashboardPreviewMode.LOADING)
        assertTrue(vm.state.value is UiState.Loading)

        vm.setPreviewMode(DashboardPreviewMode.EMPTY)
        assertTrue(vm.state.value is UiState.Empty)

        vm.setPreviewMode(DashboardPreviewMode.ERROR)
        assertTrue(vm.state.value is UiState.Error)

        vm.setPreviewMode(DashboardPreviewMode.OFFLINE)
        val offlineState = vm.state.value as UiState.Content
        assertTrue(offlineState.isOffline)

        vm.setPreviewMode(DashboardPreviewMode.CONTENT)
        val contentState = vm.state.value as UiState.Content
        assertFalse(contentState.isOffline)
    }

    @Test
    fun toggleSaveJob_updatesSavedFlagOnMatchingJob() {
        val vm = DashboardViewModel()
        val initial = (vm.state.value as UiState.Content).data.recommendedJobs.first()

        vm.toggleSaveJob(initial.id)

        val updated = (vm.state.value as UiState.Content).data.recommendedJobs.first()
        assertEquals(!initial.isSaved, updated.isSaved)
    }
}

