package com.example.careerpilotai.ui.jobs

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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ExploreJobsViewModelTest {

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
    fun setFilterAndQuery_filtersJobsAndReturnsEmptyWhenNoMatch() = runTest {
        val dao = FakeCareerPilotDao()
        val auth = FakeAuthGateway(signedIn = false)
        val vm = ExploreJobsViewModel(
            JobsRepository(FakeJobsApiService(shouldFailWithIo = true), dao, auth),
            ApplicationsRepository(FakeApplicationsApiService(), dao, auth)
        )
        advanceUntilIdle()

        vm.setFilter(JobFilter.REMOTE)
        advanceUntilIdle()
        val remoteState = vm.state.value as UiState.Content
        assertTrue(remoteState.data.all { it.location.contains("remote", ignoreCase = true) })

        vm.setQuery("nonexistent-role-xyz")
        advanceUntilIdle()
        assertTrue(vm.state.value is UiState.Empty)

        vm.resetFilters()
        advanceUntilIdle()
        assertTrue(vm.state.value is UiState.Content)
    }
}
