package com.example.careerpilotai.data.remote

import com.example.careerpilotai.data.remote.dto.ApiResponseDto
import com.example.careerpilotai.data.remote.dto.CreateInterviewRequestDto
import com.example.careerpilotai.data.remote.dto.InterviewHistoryResponseDto
import com.example.careerpilotai.data.remote.dto.InterviewSessionResponseDto
import com.example.careerpilotai.data.remote.dto.SubmitInterviewAnswerRequestDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path

interface InterviewsApiService {

    @GET("interviews")
    suspend fun getHistory(): Response<ApiResponseDto<InterviewHistoryResponseDto>>

    @POST("interviews")
    suspend fun createSession(
        @Body request: CreateInterviewRequestDto
    ): Response<ApiResponseDto<InterviewSessionResponseDto>>

    @POST("interviews/{id}/answers")
    suspend fun submitAnswer(
        @Path("id") sessionId: String,
        @Body request: SubmitInterviewAnswerRequestDto
    ): Response<ApiResponseDto<InterviewSessionResponseDto>>

    @POST("interviews/{id}/evaluate")
    suspend fun evaluateSession(
        @Path("id") sessionId: String
    ): Response<ApiResponseDto<InterviewSessionResponseDto>>
}

