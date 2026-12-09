package com.example.careerpilotai.data.repository

import com.example.careerpilotai.core.network.AuthGateway
import com.example.careerpilotai.data.local.PreviewSampleData
import com.example.careerpilotai.data.local.db.CachedJobEntity
import com.example.careerpilotai.data.local.db.CareerPilotDao
import com.example.careerpilotai.data.local.db.SavedJobEntity
import com.example.careerpilotai.data.remote.JobsApiService
import com.example.careerpilotai.data.remote.dto.JobDto
import com.example.careerpilotai.domain.model.CachedListResult
import com.example.careerpilotai.domain.model.JobItem
import java.io.IOException

class JobsRepository(
    private val apiService: JobsApiService,
    private val dao: CareerPilotDao,
    private val authGateway: AuthGateway
) {

    suspend fun getJobs(
        query: String = "",
        jobType: String? = null,
        remoteOnly: Boolean? = null,
        savedOnly: Boolean = false
    ): RepoResult<CachedListResult<JobItem>> {
        try {
            val response = apiService.getJobs(
                query = query.ifBlank { null },
                jobType = jobType,
                remote = remoteOnly
            )
            if (response.isSuccessful) {
                val remoteItems = response.body()?.data?.items.orEmpty()
                val mapped = remoteItems.map { it.toDomain() }
                if (query.isBlank() && jobType == null && remoteOnly == null) {
                    val now = System.currentTimeMillis()
                    dao.clearJobsCache()
                    dao.upsertJobs(mapped.map { it.toEntity(now) })
                }
                val finalItems = if (savedOnly) mapped.filter { it.isSaved } else mapped
                return RepoResult.Success(
                    CachedListResult(
                        items = finalItems,
                        isFromCache = false,
                        isOfflineFallback = false
                    )
                )
            }
        } catch (_: IOException) {
            // Fall through to Room cache / demo fallback
        } catch (e: Exception) {
            return RepoResult.Failure(e.localizedMessage ?: "Failed to load opportunities.")
        }

        val cached = dao.getAllCachedJobs()
        val sourceList = if (cached.isNotEmpty()) {
            cached.map { it.toDomain() }
        } else {
            seedFallbackDemoJobs()
        }

        val filtered = filterLocally(sourceList, query, jobType, remoteOnly, savedOnly)
        return RepoResult.Success(
            CachedListResult(
                items = filtered,
                isFromCache = true,
                isOfflineFallback = true
            )
        )
    }

    suspend fun toggleSave(job: JobItem): RepoResult<JobItem> {
        val nextSaved = !job.isSaved
        val isAuthenticated = authGateway.currentSession() != null

        if (isAuthenticated) {
            try {
                val response = if (nextSaved) {
                    apiService.saveJob(job.id)
                } else {
                    apiService.unsaveJob(job.id)
                }
                if (!response.isSuccessful) {
                    return RepoResult.Failure("Unable to update saved job (HTTP ${response.code()}).")
                }
            } catch (_: IOException) {
                return RepoResult.Failure(
                    message = "You are offline. Connect to update saved jobs.",
                    isNetworkError = true
                )
            }
        }

        dao.updateJobSavedFlag(job.id, nextSaved)
        if (nextSaved) {
            dao.upsertSavedJob(SavedJobEntity(job.id, System.currentTimeMillis()))
        } else {
            dao.deleteSavedJob(job.id)
        }
        return RepoResult.Success(job.copy(isSaved = nextSaved))
    }

    private suspend fun seedFallbackDemoJobs(): List<JobItem> {
        val now = System.currentTimeMillis()
        val demoItems = PreviewSampleData.sampleJobs.map { p ->
            JobItem(
                id = p.id,
                companyName = p.company,
                title = p.title,
                description = "Sample demo listing cached locally while backend API is unreachable.",
                jobType = p.employmentType,
                location = p.location,
                experienceLevel = p.experienceLevel,
                applyUrl = "https://example.com/careers",
                sourceName = "CareerPilot Demo Catalog",
                isDemo = true,
                isSaved = p.isSaved
            )
        }
        dao.upsertJobs(demoItems.map { it.toEntity(now) })
        return demoItems
    }

    private fun filterLocally(
        items: List<JobItem>,
        query: String,
        jobType: String?,
        remoteOnly: Boolean?,
        savedOnly: Boolean
    ): List<JobItem> {
        val q = query.trim()
        return items.filter { job ->
            val matchesQ = q.isEmpty() ||
                job.title.contains(q, ignoreCase = true) ||
                job.companyName.contains(q, ignoreCase = true) ||
                job.location.contains(q, ignoreCase = true)
            val matchesType = jobType == null || job.jobType.equals(jobType, ignoreCase = true)
            val matchesRemote = remoteOnly == null ||
                job.location.contains("remote", ignoreCase = true) == remoteOnly
            val matchesSaved = !savedOnly || job.isSaved
            matchesQ && matchesType && matchesRemote && matchesSaved
        }
    }

    private fun JobDto.toDomain() = JobItem(
        id = id,
        companyName = companyName,
        title = title,
        description = description,
        jobType = jobType,
        location = location,
        experienceLevel = experienceLevel,
        applyUrl = applyUrl,
        sourceName = sourceName,
        isDemo = isDemo,
        isSaved = isSaved
    )

    private fun CachedJobEntity.toDomain() = JobItem(
        id = id,
        companyName = companyName,
        title = title,
        description = description,
        jobType = jobType,
        location = location,
        experienceLevel = experienceLevel,
        applyUrl = applyUrl,
        sourceName = sourceName,
        isDemo = isDemo,
        isSaved = isSaved
    )

    private fun JobItem.toEntity(timestamp: Long) = CachedJobEntity(
        id = id,
        companyName = companyName,
        title = title,
        description = description,
        jobType = jobType,
        location = location,
        experienceLevel = experienceLevel,
        applyUrl = applyUrl,
        sourceName = sourceName,
        isDemo = isDemo,
        isSaved = isSaved,
        cachedAtEpochMs = timestamp
    )
}

