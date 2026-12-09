package com.example.careerpilotai.data.remote.dto

import com.google.gson.annotations.SerializedName

data class JobsListResponseDto(
    @SerializedName("items") val items: List<JobDto>
)

data class JobDetailResponseDto(
    @SerializedName("job") val job: JobDto
)

data class JobSaveResponseDto(
    @SerializedName("jobId") val jobId: String,
    @SerializedName("saved") val saved: Boolean
)

data class JobDto(
    @SerializedName("id") val id: String,
    @SerializedName("companyName") val companyName: String,
    @SerializedName("title") val title: String,
    @SerializedName("description") val description: String,
    @SerializedName("jobType") val jobType: String,
    @SerializedName("location") val location: String,
    @SerializedName("experienceLevel") val experienceLevel: String,
    @SerializedName("applyUrl") val applyUrl: String?,
    @SerializedName("sourceName") val sourceName: String,
    @SerializedName("isDemo") val isDemo: Boolean,
    @SerializedName("isSaved") val isSaved: Boolean
)

data class ApplicationsListResponseDto(
    @SerializedName("items") val items: List<ApplicationDto>
)

data class ApplicationSingleResponseDto(
    @SerializedName("application") val application: ApplicationDto
)

data class ApplicationDto(
    @SerializedName("id") val id: String,
    @SerializedName("jobId") val jobId: String?,
    @SerializedName("companyName") val companyName: String,
    @SerializedName("roleTitle") val roleTitle: String,
    @SerializedName("sourceUrl") val sourceUrl: String?,
    @SerializedName("status") val status: String,
    @SerializedName("appliedAt") val appliedAt: String?,
    @SerializedName("reminderAt") val reminderAt: String?,
    @SerializedName("notes") val notes: String?,
    @SerializedName("updatedAt") val updatedAt: String?
)

data class CreateApplicationRequestDto(
    @SerializedName("jobId") val jobId: String? = null,
    @SerializedName("companyName") val companyName: String,
    @SerializedName("roleTitle") val roleTitle: String,
    @SerializedName("sourceUrl") val sourceUrl: String? = null,
    @SerializedName("status") val status: String,
    @SerializedName("appliedAt") val appliedAt: String? = null,
    @SerializedName("notes") val notes: String? = null
)

data class UpdateApplicationRequestDto(
    @SerializedName("companyName") val companyName: String? = null,
    @SerializedName("roleTitle") val roleTitle: String? = null,
    @SerializedName("sourceUrl") val sourceUrl: String? = null,
    @SerializedName("status") val status: String? = null,
    @SerializedName("appliedAt") val appliedAt: String? = null,
    @SerializedName("notes") val notes: String? = null
)

