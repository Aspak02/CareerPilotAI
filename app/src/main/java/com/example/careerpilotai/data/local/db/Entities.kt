package com.example.careerpilotai.data.local.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "cached_profile")
data class CachedProfileEntity(
    @PrimaryKey val id: String,
    val email: String,
    val displayName: String,
    val headline: String?,
    val location: String?,
    val educationLevel: String?,
    val experienceLevel: String?,
    val careerSummary: String?,
    val skillsCsv: String,
    val profileCompletionPercent: Int,
    val cachedAtEpochMs: Long
)

@Entity(tableName = "cached_jobs")
data class CachedJobEntity(
    @PrimaryKey val id: String,
    val companyName: String,
    val title: String,
    val description: String,
    val jobType: String,
    val location: String,
    val experienceLevel: String,
    val applyUrl: String?,
    val sourceName: String,
    val isDemo: Boolean,
    val isSaved: Boolean,
    val cachedAtEpochMs: Long
)

@Entity(tableName = "saved_jobs")
data class SavedJobEntity(
    @PrimaryKey val jobId: String,
    val savedAtEpochMs: Long
)

@Entity(tableName = "applications")
data class ApplicationEntity(
    @PrimaryKey val id: String,
    val jobId: String?,
    val companyName: String,
    val roleTitle: String,
    val sourceUrl: String?,
    val status: String,
    val appliedAt: String?,
    val reminderAt: String?,
    val notes: String?,
    val updatedAtEpochMs: Long,
    val isLocalOnly: Boolean = false
)

