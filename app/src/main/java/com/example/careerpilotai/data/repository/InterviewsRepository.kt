package com.example.careerpilotai.data.repository

import com.example.careerpilotai.data.remote.InterviewsApiService
import com.example.careerpilotai.data.remote.dto.ApiErrorEnvelopeDto
import com.example.careerpilotai.data.remote.dto.CreateInterviewRequestDto
import com.example.careerpilotai.data.remote.dto.InterviewSessionDto
import com.example.careerpilotai.data.remote.dto.InterviewSessionResponseDto
import com.example.careerpilotai.data.remote.dto.SubmitInterviewAnswerRequestDto
import com.google.gson.Gson
import java.io.IOException

class InterviewsRepository(
    private val apiService: InterviewsApiService,
    private val gson: Gson = Gson()
) {

    suspend fun listHistory(): RepoResult<List<InterviewSessionDto>> = executeCall {
        val response = apiService.getHistory()
        if (response.isSuccessful) {
            RepoResult.Success(response.body()?.data?.items.orEmpty())
        } else {
            RepoResult.Failure(parseErrorMessage(response.errorBody()?.string(), response.code()))
        }
    }

    suspend fun createSession(
        roleCategory: String,
        difficulty: String
    ): RepoResult<InterviewSessionResponseDto> = executeCall {
        val response = apiService.createSession(
            CreateInterviewRequestDto(roleCategory = roleCategory.trim(), difficulty = difficulty)
        )
        if (response.isSuccessful) {
            val data = response.body()?.data
                ?: return@executeCall RepoResult.Failure("Server returned an empty interview session.")
            RepoResult.Success(data)
        } else {
            RepoResult.Failure(parseErrorMessage(response.errorBody()?.string(), response.code()))
        }
    }

    suspend fun submitAnswer(
        sessionId: String,
        questionId: String,
        answerText: String
    ): RepoResult<InterviewSessionDto> = executeCall {
        val response = apiService.submitAnswer(
            sessionId,
            SubmitInterviewAnswerRequestDto(questionId = questionId, answerText = answerText.trim())
        )
        if (response.isSuccessful) {
            val session = response.body()?.data?.session
                ?: return@executeCall RepoResult.Failure("Server returned empty session.")
            RepoResult.Success(session)
        } else {
            RepoResult.Failure(parseErrorMessage(response.errorBody()?.string(), response.code()))
        }
    }

    suspend fun evaluateSession(sessionId: String): RepoResult<InterviewSessionDto> = executeCall {
        val response = apiService.evaluateSession(sessionId)
        if (response.isSuccessful) {
            val session = response.body()?.data?.session
                ?: return@executeCall RepoResult.Failure("Server returned empty evaluation.")
            RepoResult.Success(session)
        } else {
            RepoResult.Failure(parseErrorMessage(response.errorBody()?.string(), response.code()))
        }
    }

    private inline fun <T> executeCall(block: () -> RepoResult<T>): RepoResult<T> {
        return try {
            block()
        } catch (_: IOException) {
            RepoResult.Failure(
                message = "Could not reach CareerPilot backend. Check network or API URL.",
                isNetworkError = true
            )
        } catch (e: Exception) {
            RepoResult.Failure(e.localizedMessage ?: "Unexpected error.")
        }
    }

    private fun parseErrorMessage(rawBody: String?, statusCode: Int): String {
        if (!rawBody.isNullOrBlank()) {
            try {
                val parsed = gson.fromJson(rawBody, ApiErrorEnvelopeDto::class.java)
                val msg = parsed?.error?.message
                if (!msg.isNullOrBlank()) return msg
            } catch (_: Exception) {
                // Fall back to HTTP code
            }
        }
        return "Request failed (HTTP $statusCode)."
    }
}

