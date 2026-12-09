package com.example.careerpilotai.data.remote.dto

import com.google.gson.annotations.SerializedName

data class ApiResponseDto<T>(
    @SerializedName("success") val success: Boolean,
    @SerializedName("data") val data: T?,
    @SerializedName("error") val error: ApiErrorDetailDto? = null
)

data class ApiErrorEnvelopeDto(
    @SerializedName("success") val success: Boolean,
    @SerializedName("error") val error: ApiErrorDetailDto?
)

data class ApiErrorDetailDto(
    @SerializedName("code") val code: String?,
    @SerializedName("message") val message: String?,
    @SerializedName("fields") val fields: Map<String, String>? = null
)

data class UserProfileResponseDto(
    @SerializedName("profile") val profile: UserProfileDto
)

data class UserProfileDto(
    @SerializedName("id") val id: String,
    @SerializedName("email") val email: String,
    @SerializedName("displayName") val displayName: String,
    @SerializedName("headline") val headline: String?,
    @SerializedName("location") val location: String?,
    @SerializedName("educationLevel") val educationLevel: String?,
    @SerializedName("experienceLevel") val experienceLevel: String?,
    @SerializedName("careerSummary") val careerSummary: String?,
    @SerializedName("skills") val skills: List<String>?,
    @SerializedName("profileCompletionPercent") val profileCompletionPercent: Int?
)

data class UpdateProfileRequestDto(
    @SerializedName("displayName") val displayName: String,
    @SerializedName("headline") val headline: String?,
    @SerializedName("location") val location: String?,
    @SerializedName("educationLevel") val educationLevel: String?,
    @SerializedName("experienceLevel") val experienceLevel: String?,
    @SerializedName("careerSummary") val careerSummary: String?,
    @SerializedName("skills") val skills: List<String>
)

data class DeleteAccountResponseDto(
    @SerializedName("deleted") val deleted: Boolean,
    @SerializedName("message") val message: String?
)

