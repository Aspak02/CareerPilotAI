package com.example.careerpilotai.domain.model

data class JobItem(
    val id: String,
    val companyName: String,
    val title: String,
    val description: String,
    val jobType: String,
    val location: String,
    val experienceLevel: String,
    val applyUrl: String?,
    val sourceName: String,
    val isDemo: Boolean,
    val isSaved: Boolean
)

enum class ApplicationStatus(val apiValue: String, val displayLabel: String) {
    SAVED("SAVED", "Saved"),
    APPLIED("APPLIED", "Applied"),
    ASSESSMENT("ASSESSMENT", "Assessment"),
    INTERVIEW("INTERVIEW", "Interview"),
    OFFER("OFFER", "Offer"),
    REJECTED("REJECTED", "Rejected"),
    WITHDRAWN("WITHDRAWN", "Withdrawn");

    companion object {
        fun fromApi(value: String?): ApplicationStatus =
            entries.firstOrNull { it.apiValue.equals(value, ignoreCase = true) } ?: SAVED
    }
}

data class ApplicationItem(
    val id: String,
    val jobId: String?,
    val companyName: String,
    val roleTitle: String,
    val sourceUrl: String?,
    val status: ApplicationStatus,
    val appliedAt: String?,
    val notes: String?,
    val isLocalOnly: Boolean = false
)

data class CachedListResult<T>(
    val items: List<T>,
    val isFromCache: Boolean,
    val isOfflineFallback: Boolean
)

