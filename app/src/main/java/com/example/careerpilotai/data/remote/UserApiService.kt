package com.example.careerpilotai.data.remote

import com.example.careerpilotai.data.remote.dto.ApiResponseDto
import com.example.careerpilotai.data.remote.dto.DeleteAccountResponseDto
import com.example.careerpilotai.data.remote.dto.UpdateProfileRequestDto
import com.example.careerpilotai.data.remote.dto.UserProfileResponseDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PUT

interface UserApiService {

    @GET("users/me")
    suspend fun getMe(): Response<ApiResponseDto<UserProfileResponseDto>>

    @PUT("users/me")
    suspend fun updateMe(
        @Body request: UpdateProfileRequestDto
    ): Response<ApiResponseDto<UserProfileResponseDto>>

    @DELETE("users/me")
    suspend fun deleteMe(): Response<ApiResponseDto<DeleteAccountResponseDto>>
}

