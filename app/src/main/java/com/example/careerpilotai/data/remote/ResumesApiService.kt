package com.example.careerpilotai.data.remote

import com.example.careerpilotai.data.remote.dto.AnalyzeResumeRequestDto
import com.example.careerpilotai.data.remote.dto.ApiResponseDto
import com.example.careerpilotai.data.remote.dto.DeleteAccountResponseDto
import com.example.careerpilotai.data.remote.dto.ResumeAnalysisResponseDto
import com.example.careerpilotai.data.remote.dto.ResumeSingleResponseDto
import com.example.careerpilotai.data.remote.dto.ResumesListResponseDto
import okhttp3.MultipartBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Path

interface ResumesApiService {

    @GET("resumes")
    suspend fun getResumes(): Response<ApiResponseDto<ResumesListResponseDto>>

    @Multipart
    @POST("resumes")
    suspend fun uploadResume(
        @Part file: MultipartBody.Part
    ): Response<ApiResponseDto<ResumeSingleResponseDto>>

    @POST("resumes/{id}/analyze")
    suspend fun analyzeResume(
        @Path("id") id: String,
        @Body request: AnalyzeResumeRequestDto
    ): Response<ApiResponseDto<ResumeAnalysisResponseDto>>

    @GET("resumes/{id}/analysis")
    suspend fun getAnalysis(
        @Path("id") id: String
    ): Response<ApiResponseDto<ResumeAnalysisResponseDto>>

    @DELETE("resumes/{id}")
    suspend fun deleteResume(
        @Path("id") id: String
    ): Response<ApiResponseDto<DeleteAccountResponseDto>>
}

