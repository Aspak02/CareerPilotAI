package com.example.careerpilotai.data.remote.dto

import com.google.gson.annotations.SerializedName

data class ResumesListResponseDto(
    @SerializedName("items") val items: List<ResumeItemDto>
)

data class ResumeSingleResponseDto(
    @SerializedName("resume") val resume: ResumeItemDto
)

data class ResumeItemDto(
    @SerializedName("id") val id: String,
    @SerializedName("originalFilename") val originalFilename: String,
    @SerializedName("mimeType") val mimeType: String,
    @SerializedName("fileSizeBytes") val fileSizeBytes: Long,
    @SerializedName("createdAt") val createdAt: String?,
    @SerializedName("hasAnalysis") val hasAnalysis: Boolean
)

data class AnalyzeResumeRequestDto(
    @SerializedName("targetRole") val targetRole: String?
)

data class ResumeAnalysisResponseDto(
    @SerializedName("analysis") val analysis: ResumeAnalysisDto
)

data class ResumeAnalysisDto(
    @SerializedName("id") val id: String,
    @SerializedName("resumeId") val resumeId: String,
    @SerializedName("rubricVersion") val rubricVersion: String,
    @SerializedName("score") val score: Int?,
    @SerializedName("scoreLabel") val scoreLabel: String,
    @SerializedName("result") val result: ResumeAnalysisResultDto,
    @SerializedName("createdAt") val createdAt: String?
)

data class ResumeAnalysisResultDto(
    @SerializedName("summary") val summary: String,
    @SerializedName("strengths") val strengths: List<String>,
    @SerializedName("improvements") val improvements: List<String>,
    @SerializedName("skillsFound") val skillsFound: List<String>,
    @SerializedName("missingOrUnclear") val missingOrUnclear: List<String>,
    @SerializedName("suggestedEdits") val suggestedEdits: List<SuggestedEditDto>,
    @SerializedName("rubricBreakdown") val rubricBreakdown: RubricBreakdownDto?,
    @SerializedName("disclaimer") val disclaimer: String
)

data class SuggestedEditDto(
    @SerializedName("section") val section: String,
    @SerializedName("originalIssue") val originalIssue: String,
    @SerializedName("suggestion") val suggestion: String,
    @SerializedName("factCheckRequired") val factCheckRequired: Boolean
)

data class RubricBreakdownDto(
    @SerializedName("contactClarity") val contactClarity: Int,
    @SerializedName("educationClarity") val educationClarity: Int,
    @SerializedName("skillsRelevance") val skillsRelevance: Int,
    @SerializedName("projectExperience") val projectExperience: Int,
    @SerializedName("achievementEvidence") val achievementEvidence: Int,
    @SerializedName("readabilityStructure") val readabilityStructure: Int,
    @SerializedName("linksCompleteness") val linksCompleteness: Int
)

