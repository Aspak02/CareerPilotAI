package com.example.careerpilotai.ui.tracker

import com.example.careerpilotai.domain.model.ApplicationStatus

object ApplicationValidator {

    private val DATE_REGEX = Regex("^\\d{4}-\\d{2}-\\d{2}$")

    enum class ValidationError {
        COMPANY_REQUIRED,
        ROLE_REQUIRED,
        INVALID_URL,
        INVALID_DATE
    }

    data class Result(
        val companyError: ValidationError? = null,
        val roleError: ValidationError? = null,
        val urlError: ValidationError? = null,
        val dateError: ValidationError? = null
    ) {
        val isValid: Boolean
            get() = companyError == null && roleError == null && urlError == null && dateError == null
    }

    fun isValidHttpUrl(url: String): Boolean {
        val trimmed = url.trim()
        if (!trimmed.startsWith("https://") && !trimmed.startsWith("http://")) {
            return false
        }
        val hostPart = trimmed.substringAfter("://").substringBefore("/")
        return hostPart.isNotBlank() && !hostPart.contains(" ")
    }

    fun validate(
        companyName: String,
        roleTitle: String,
        sourceUrl: String?,
        appliedAt: String?,
        @Suppress("UNUSED_PARAMETER") status: ApplicationStatus
    ): Result {
        val companyErr = if (companyName.trim().isEmpty()) ValidationError.COMPANY_REQUIRED else null
        val roleErr = if (roleTitle.trim().isEmpty()) ValidationError.ROLE_REQUIRED else null

        val trimmedUrl = sourceUrl?.trim().orEmpty()
        val urlErr = if (trimmedUrl.isNotEmpty() && !isValidHttpUrl(trimmedUrl)) {
            ValidationError.INVALID_URL
        } else {
            null
        }

        val trimmedDate = appliedAt?.trim().orEmpty()
        val dateErr = if (trimmedDate.isNotEmpty() && !DATE_REGEX.matches(trimmedDate)) {
            ValidationError.INVALID_DATE
        } else {
            null
        }

        return Result(
            companyError = companyErr,
            roleError = roleErr,
            urlError = urlErr,
            dateError = dateErr
        )
    }
}

