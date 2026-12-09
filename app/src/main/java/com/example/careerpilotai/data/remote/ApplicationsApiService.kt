package com.example.careerpilotai.data.remote

import com.example.careerpilotai.data.remote.dto.ApiResponseDto
import com.example.careerpilotai.data.remote.dto.ApplicationSingleResponseDto
import com.example.careerpilotai.data.remote.dto.ApplicationsListResponseDto
import com.example.careerpilotai.data.remote.dto.CreateApplicationRequestDto
import com.example.careerpilotai.data.remote.dto.DeleteAccountResponseDto
import com.example.careerpilotai.data.remote.dto.UpdateApplicationRequestDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface ApplicationsApiService {

    @GET("applications")
    suspend fun getApplications(
        @Query("status") status: String? = null
    ): Response<ApiResponseDto<ApplicationsListResponseDto>>

    @POST("applications")
    suspend fun createApplication(
        @Body request: CreateApplicationRequestDto
    ): Response<ApiResponseDto<ApplicationSingleResponseDto>>

    @PATCH("applications/{id}")
    suspend fun updateApplication(
        @Path("id") id: String,
        @Body request: UpdateApplicationRequestDto
    ): Response<ApiResponseDto<ApplicationSingleResponseDto>>

    @DELETE("applications/{id}")
    suspend fun deleteApplication(
        @Path("id") id: String
    ): Response<ApiResponseDto<DeleteAccountResponseDto>>
}

