package com.example.careerpilotai.data.remote.dto

import com.google.gson.annotations.SerializedName

data class CreateInterviewRequestDto(
    @SerializedName("roleCategory") val roleCategory: String,
    @SerializedName("difficulty") val difficulty: String,
    @SerializedName("questionCount") val questionCount: Int = 3
)

data class SubmitInterviewAnswerRequestDto(
    @SerializedName("questionId") val questionId: String,
    @SerializedName("answerText") val answerText: String
)

data class InterviewSessionResponseDto(
    @SerializedName("session") val session: InterviewSessionDto,
    @SerializedName("questionSource") val questionSource: String? = null
)

data class InterviewHistoryResponseDto(
    @SerializedName("items") val items: List<InterviewSessionDto>
)

data class InterviewSessionDto(
    @SerializedName("id") val id: String,
    @SerializedName("roleCategory") val roleCategory: String,
    @SerializedName("difficulty") val difficulty: String,
    @SerializedName("questions") val questions: List<InterviewQuestionDto>,
    @SerializedName("answers") val answers: List<InterviewAnswerDto>,
    @SerializedName("evaluation") val evaluation: InterviewEvaluationDto?,
    @SerializedName("createdAt") val createdAt: String?
)

data class InterviewQuestionDto(
    @SerializedName("id") val id: String,
    @SerializedName("prompt") val prompt: String,
    @SerializedName("focusArea") val focusArea: String
)

data class InterviewAnswerDto(
    @SerializedName("questionId") val questionId: String,
    @SerializedName("answerText") val answerText: String,
    @SerializedName("submittedAt") val submittedAt: String?
)

data class InterviewEvaluationDto(
    @SerializedName("overallSummary") val overallSummary: String,
    @SerializedName("strengths") val strengths: List<String>,
    @SerializedName("improvements") val improvements: List<String>,
    @SerializedName("questionFeedback") val questionFeedback: List<InterviewQuestionFeedbackDto>,
    @SerializedName("disclaimer") val disclaimer: String?
)

data class InterviewQuestionFeedbackDto(
    @SerializedName("questionId") val questionId: String,
    @SerializedName("feedback") val feedback: String,
    @SerializedName("tip") val tip: String
)

