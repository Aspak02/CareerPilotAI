package com.example.careerpilotai.data.remote.dto

import com.google.gson.annotations.SerializedName

data class ChatHistoryItemDto(
    @SerializedName("role") val role: String,
    @SerializedName("content") val content: String
)

data class ChatRequestDto(
    @SerializedName("message") val message: String,
    @SerializedName("history") val history: List<ChatHistoryItemDto>
)

data class ChatResponseDto(
    @SerializedName("reply") val reply: String,
    @SerializedName("suggestedFollowUps") val suggestedFollowUps: List<String>?,
    @SerializedName("disclaimer") val disclaimer: String?
)

