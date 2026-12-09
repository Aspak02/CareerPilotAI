package com.example.careerpilotai.data.repository

import com.example.careerpilotai.data.remote.AiApiService
import com.example.careerpilotai.data.remote.dto.ApiErrorEnvelopeDto
import com.example.careerpilotai.data.remote.dto.ChatHistoryItemDto
import com.example.careerpilotai.data.remote.dto.ChatRequestDto
import com.example.careerpilotai.data.remote.dto.ChatResponseDto
import com.google.gson.Gson
import java.io.IOException

class AiRepository(
    private val apiService: AiApiService,
    private val gson: Gson = Gson()
) {

    suspend fun sendChatMessage(
        message: String,
        history: List<ChatHistoryItemDto>
    ): RepoResult<ChatResponseDto> {
        return try {
            val response = apiService.chat(
                ChatRequestDto(
                    message = message.trim(),
                    history = history.takeLast(10)
                )
            )
            if (response.isSuccessful) {
                val body = response.body()?.data
                    ?: return RepoResult.Failure("Server returned an empty assistant response.")
                RepoResult.Success(body)
            } else {
                RepoResult.Failure(parseErrorMessage(response.errorBody()?.string(), response.code()))
            }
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

