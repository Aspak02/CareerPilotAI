package com.example.careerpilotai.ui.dashboard

import com.example.careerpilotai.data.repository.ApplicationsRepository
import com.example.careerpilotai.data.repository.JobsAndApplicationsRepositoryTest.FakeApplicationsApiService
import com.example.careerpilotai.data.repository.JobsAndApplicationsRepositoryTest.FakeAuthGateway
import com.example.careerpilotai.data.repository.JobsAndApplicationsRepositoryTest.FakeCareerPilotDao
import com.example.careerpilotai.data.repository.JobsAndApplicationsRepositoryTest.FakeJobsApiService
import com.example.careerpilotai.data.repository.JobsRepository
import com.example.careerpilotai.ui.common.UiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DashboardViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun setPreviewMode_transitionsThroughRequiredStates() = runTest {
        val dao = FakeCareerPilotDao()
        val auth = FakeAuthGateway(signedIn = true)
        val vm = DashboardViewModel(
            JobsRepository(FakeJobsApiService(), dao, auth),
            ApplicationsRepository(FakeApplicationsApiService(), dao, auth)
        )
        advanceUntilIdle()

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
}
