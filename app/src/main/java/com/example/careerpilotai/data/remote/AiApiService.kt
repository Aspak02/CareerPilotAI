package com.example.careerpilotai.data.remote

import com.example.careerpilotai.data.remote.dto.ApiResponseDto
import com.example.careerpilotai.data.remote.dto.ChatRequestDto
import com.example.careerpilotai.data.remote.dto.ChatResponseDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST

interface AiApiService {

    @POST("ai/chat")
    suspend fun chat(
        @Body request: ChatRequestDto
    ): Response<ApiResponseDto<ChatResponseDto>>
}

