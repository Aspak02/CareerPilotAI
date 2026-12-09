package com.example.careerpilotai.ui.interview

import com.example.careerpilotai.data.remote.InterviewsApiService
import com.example.careerpilotai.data.remote.dto.ApiResponseDto
import com.example.careerpilotai.data.remote.dto.CreateInterviewRequestDto
import com.example.careerpilotai.data.remote.dto.InterviewEvaluationDto
import com.example.careerpilotai.data.remote.dto.InterviewHistoryResponseDto
import com.example.careerpilotai.data.remote.dto.InterviewQuestionDto
import com.example.careerpilotai.data.remote.dto.InterviewSessionDto
import com.example.careerpilotai.data.remote.dto.InterviewSessionResponseDto
import com.example.careerpilotai.data.remote.dto.SubmitInterviewAnswerRequestDto
import com.example.careerpilotai.data.repository.InterviewsRepository
import com.example.careerpilotai.data.repository.JobsAndApplicationsRepositoryTest.FakeAuthGateway
import com.example.careerpilotai.ui.common.UiState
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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Response

@OptIn(ExperimentalCoroutinesApi::class)
class MockInterviewViewModelTest {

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
    fun startSession_submitAnswer_andEvaluate_updatesUiState() = runTest {
        val repo = InterviewsRepository(FakeInterviewsApiService())
        val vm = MockInterviewViewModel(FakeAuthGateway(signedIn = true), repo)
        advanceUntilIdle()

        assertTrue(vm.uiState.value.historyState is UiState.Empty)

        vm.startSession("Android Developer", "Entry")
        advanceUntilIdle()
        assertNotNull(vm.uiState.value.activeSession)

        vm.submitCurrentAnswer("I use Dispatchers.IO and viewModelScope.")
        advanceUntilIdle()
        assertEquals(1, vm.uiState.value.activeSession?.answers?.size)

        vm.evaluateActiveSession()
        advanceUntilIdle()
        assertNotNull(vm.uiState.value.activeSession?.evaluation)
    }

    private class FakeInterviewsApiService : InterviewsApiService {
        private var currentSession: InterviewSessionDto? = null

        override suspend fun getHistory(): Response<ApiResponseDto<InterviewHistoryResponseDto>> {
            val list = listOfNotNull(currentSession)
            return Response.success(ApiResponseDto(true, InterviewHistoryResponseDto(list)))
        }

        override suspend fun createSession(request: CreateInterviewRequestDto): Response<ApiResponseDto<InterviewSessionResponseDto>> {
            val created = InterviewSessionDto(
                id = "sess-1",
                roleCategory = request.roleCategory,
                difficulty = request.difficulty,
                questions = listOf(
                    InterviewQuestionDto("q1", "Explain coroutines.", "Concurrency"),
                    InterviewQuestionDto("q2", "Explain MVVM.", "Architecture")
                ),
                answers = emptyList(),
                evaluation = null,
                createdAt = "2026-12-09T00:00:00Z"
            )
            currentSession = created
            return Response.success(ApiResponseDto(true, InterviewSessionResponseDto(created, "curated_fallback")))
        }

        override suspend fun submitAnswer(
            sessionId: String,
            request: SubmitInterviewAnswerRequestDto
        ): Response<ApiResponseDto<InterviewSessionResponseDto>> {
            val updated = currentSession!!.copy(
                answers = listOf(
                    com.example.careerpilotai.data.remote.dto.InterviewAnswerDto(
                        request.questionId,
                        request.answerText,
                        "2026-12-09T00:00:00Z"
                    )
                )
            )
            currentSession = updated
            return Response.success(ApiResponseDto(true, InterviewSessionResponseDto(updated)))
        }

        override suspend fun evaluateSession(sessionId: String): Response<ApiResponseDto<InterviewSessionResponseDto>> {
            val evaluated = currentSession!!.copy(
                evaluation = InterviewEvaluationDto(
                    overallSummary = "Solid answer on coroutines.",
                    strengths = listOf("Clear explanation"),
                    improvements = listOf("Add cancellation example"),
                    questionFeedback = emptyList(),
                    disclaimer = "Constructive practice feedback only."
                )
            )
            currentSession = evaluated
            return Response.success(ApiResponseDto(true, InterviewSessionResponseDto(evaluated)))
        }
    }
}

