package com.example.careerpilotai.data.remote

import com.example.careerpilotai.data.remote.dto.ApiResponseDto
import com.example.careerpilotai.data.remote.dto.JobDetailResponseDto
import com.example.careerpilotai.data.remote.dto.JobSaveResponseDto
import com.example.careerpilotai.data.remote.dto.JobsListResponseDto
import retrofit2.Response
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface JobsApiService {

    @GET("jobs")
    suspend fun getJobs(
        @Query("q") query: String? = null,
        @Query("jobType") jobType: String? = null,
        @Query("remote") remote: Boolean? = null,
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 20
    ): Response<ApiResponseDto<JobsListResponseDto>>

    @GET("jobs/saved")
    suspend fun getSavedJobs(): Response<ApiResponseDto<JobsListResponseDto>>

    @GET("jobs/{jobId}")
    suspend fun getJobById(
        @Path("jobId") jobId: String
    ): Response<ApiResponseDto<JobDetailResponseDto>>

    @POST("jobs/{jobId}/save")
    suspend fun saveJob(
        @Path("jobId") jobId: String
    ): Response<ApiResponseDto<JobSaveResponseDto>>

    @DELETE("jobs/{jobId}/save")
    suspend fun unsaveJob(
        @Path("jobId") jobId: String
    ): Response<ApiResponseDto<JobSaveResponseDto>>
}

