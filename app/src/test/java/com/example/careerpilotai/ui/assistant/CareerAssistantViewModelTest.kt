package com.example.careerpilotai.ui.assistant

import com.example.careerpilotai.data.remote.AiApiService
import com.example.careerpilotai.data.remote.dto.ApiResponseDto
import com.example.careerpilotai.data.remote.dto.ChatRequestDto
import com.example.careerpilotai.data.remote.dto.ChatResponseDto
import com.example.careerpilotai.data.repository.AiRepository
import com.example.careerpilotai.data.repository.JobsAndApplicationsRepositoryTest.FakeAuthGateway
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import retrofit2.Response

@OptIn(ExperimentalCoroutinesApi::class)
class CareerAssistantViewModelTest {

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
    fun sendMessage_emptyMessageSetsError_andValidMessageAppendsReply() = runTest {
        val repo = AiRepository(FakeAiApiService())
        val vm = CareerAssistantViewModel(FakeAuthGateway(signedIn = true), repo)

        vm.sendMessage("   ")
        assertNotNull(vm.uiState.value.errorMessage)

        vm.sendMessage("How should I showcase MVVM in my portfolio?")
        advanceUntilIdle()

        assertNull(vm.uiState.value.errorMessage)
        assertEquals(2, vm.uiState.value.messages.size)
        assertEquals(1, vm.uiState.value.followUps.size)
    }

    private class FakeAiApiService : AiApiService {
        override suspend fun chat(request: ChatRequestDto): Response<ApiResponseDto<ChatResponseDto>> {
            return Response.success(
                ApiResponseDto(
                    success = true,
                    data = ChatResponseDto(
                        reply = "Highlight state handling and unit tests for your ViewModels.",
                        suggestedFollowUps = listOf("What should go in my README?"),
                        disclaimer = "Advisory only."
                    )
                )
            )
        }
    }
}

