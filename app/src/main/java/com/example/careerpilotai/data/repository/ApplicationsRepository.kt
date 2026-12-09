package com.example.careerpilotai.data.repository

import com.example.careerpilotai.core.network.AuthGateway
import com.example.careerpilotai.data.local.PreviewSampleData
import com.example.careerpilotai.data.local.db.ApplicationEntity
import com.example.careerpilotai.data.local.db.CareerPilotDao
import com.example.careerpilotai.data.remote.ApplicationsApiService
import com.example.careerpilotai.data.remote.dto.ApplicationDto
import com.example.careerpilotai.data.remote.dto.CreateApplicationRequestDto
import com.example.careerpilotai.data.remote.dto.UpdateApplicationRequestDto
import com.example.careerpilotai.domain.model.ApplicationItem
import com.example.careerpilotai.domain.model.ApplicationStatus
import com.example.careerpilotai.domain.model.CachedListResult
import java.io.IOException
import java.util.UUID

class ApplicationsRepository(
    private val apiService: ApplicationsApiService,
    private val dao: CareerPilotDao,
    private val authGateway: AuthGateway
) {

    suspend fun getApplications(
        statusFilter: ApplicationStatus? = null
    ): RepoResult<CachedListResult<ApplicationItem>> {
        val isAuthenticated = authGateway.currentSession() != null
        if (isAuthenticated) {
            try {
                val response = apiService.getApplications(status = null)
                if (response.isSuccessful) {
                    val items = response.body()?.data?.items.orEmpty().map { it.toDomain() }
                    val now = System.currentTimeMillis()
                    dao.clearApplications()
                    dao.upsertApplications(items.map { it.toEntity(now) })
                    val filtered = if (statusFilter == null) {
                        items
                    } else {
                        items.filter { it.status == statusFilter }
                    }
                    return RepoResult.Success(
                        CachedListResult(
                            items = filtered,
                            isFromCache = false,
                            isOfflineFallback = false
                        )
                    )
                }
            } catch (_: IOException) {
                // Fall back to Room cache below
            } catch (e: Exception) {
                return RepoResult.Failure(e.localizedMessage ?: "Failed to load applications.")
            }
        }

        var cached = dao.getAllApplications()
        if (!isAuthenticated && cached.isEmpty()) {
            val now = System.currentTimeMillis()
            val seeded = PreviewSampleData.sampleApplications.mapIndexed { idx, p ->
                ApplicationEntity(
                    id = p.id,
                    jobId = null,
                    companyName = p.companyName,
                    roleTitle = p.roleTitle,
                    sourceUrl = null,
                    status = p.status.name,
                    appliedAt = null,
                    reminderAt = null,
                    notes = p.note,
                    updatedAtEpochMs = now - idx * 1000L,
                    isLocalOnly = true
                )
            }
            dao.upsertApplications(seeded)
            cached = seeded
        }

        val mapped = cached.map { it.toDomain() }
        val filtered = if (statusFilter == null) {
            mapped
        } else {
            mapped.filter { it.status == statusFilter }
        }
        return RepoResult.Success(
            CachedListResult(
                items = filtered,
                isFromCache = true,
                isOfflineFallback = isAuthenticated
            )
        )
    }

    suspend fun createApplication(
        companyName: String,
        roleTitle: String,
        sourceUrl: String?,
        status: ApplicationStatus,
        appliedAt: String?,
        notes: String?,
        jobId: String? = null
    ): RepoResult<ApplicationItem> {
        val isAuthenticated = authGateway.currentSession() != null
        if (isAuthenticated) {
            try {
                val response = apiService.createApplication(
                    CreateApplicationRequestDto(
                        jobId = jobId,
                        companyName = companyName.trim(),
                        roleTitle = roleTitle.trim(),
                        sourceUrl = sourceUrl?.trim()?.ifEmpty { null },
                        status = status.apiValue,
                        appliedAt = appliedAt?.trim()?.ifEmpty { null },
                        notes = notes?.trim()?.ifEmpty { null }
                    )
                )
                if (response.isSuccessful) {
                    val created = response.body()?.data?.application?.toDomain()
                        ?: return RepoResult.Failure("Server returned empty application.")
                    dao.upsertApplication(created.toEntity(System.currentTimeMillis()))
                    return RepoResult.Success(created)
                }
                return RepoResult.Failure("Unable to save application (HTTP ${response.code()}).")
            } catch (_: IOException) {
                return RepoResult.Failure(
                    message = "You are offline. Connect to save to backend.",
                    isNetworkError = true
                )
            }
        }

        val localItem = ApplicationItem(
            id = UUID.randomUUID().toString(),
            jobId = jobId,
            companyName = companyName.trim(),
            roleTitle = roleTitle.trim(),
            sourceUrl = sourceUrl?.trim()?.ifEmpty { null },
            status = status,
            appliedAt = appliedAt?.trim()?.ifEmpty { null },
            notes = notes?.trim()?.ifEmpty { null },
            isLocalOnly = true
        )
        dao.upsertApplication(localItem.toEntity(System.currentTimeMillis()))
        return RepoResult.Success(localItem)
    }

    suspend fun updateApplication(
        existing: ApplicationItem,
        companyName: String,
        roleTitle: String,
        sourceUrl: String?,
        status: ApplicationStatus,
        appliedAt: String?,
        notes: String?
    ): RepoResult<ApplicationItem> {
        val isAuthenticated = authGateway.currentSession() != null
        if (isAuthenticated && !existing.isLocalOnly) {
            try {
                val response = apiService.updateApplication(
                    id = existing.id,
                    request = UpdateApplicationRequestDto(
                        companyName = companyName.trim(),
                        roleTitle = roleTitle.trim(),
                        sourceUrl = sourceUrl?.trim()?.ifEmpty { null },
                        status = status.apiValue,
                        appliedAt = appliedAt?.trim()?.ifEmpty { null },
                        notes = notes?.trim()?.ifEmpty { null }
                    )
                )
                if (response.isSuccessful) {
                    val updated = response.body()?.data?.application?.toDomain()
                        ?: return RepoResult.Failure("Server returned empty application.")
                    dao.upsertApplication(updated.toEntity(System.currentTimeMillis()))
                    return RepoResult.Success(updated)
                }
                return RepoResult.Failure("Unable to update application (HTTP ${response.code()}).")
            } catch (_: IOException) {
                return RepoResult.Failure(
                    message = "You are offline. Connect to sync updates.",
                    isNetworkError = true
                )
            }
        }

        val updatedLocal = existing.copy(
            companyName = companyName.trim(),
            roleTitle = roleTitle.trim(),
            sourceUrl = sourceUrl?.trim()?.ifEmpty { null },
            status = status,
            appliedAt = appliedAt?.trim()?.ifEmpty { null },
            notes = notes?.trim()?.ifEmpty { null }
        )
        dao.upsertApplication(updatedLocal.toEntity(System.currentTimeMillis()))
        return RepoResult.Success(updatedLocal)
    }

    suspend fun deleteApplication(existing: ApplicationItem): RepoResult<Unit> {
        val isAuthenticated = authGateway.currentSession() != null
        if (isAuthenticated && !existing.isLocalOnly) {
            try {
                val response = apiService.deleteApplication(existing.id)
                if (!response.isSuccessful) {
                    return RepoResult.Failure("Unable to delete application (HTTP ${response.code()}).")
                }
            } catch (_: IOException) {
                return RepoResult.Failure(
                    message = "You are offline. Connect to delete from backend.",
                    isNetworkError = true
                )
            }
        }
        dao.deleteApplicationById(existing.id)
        return RepoResult.Success(Unit)
    }

    private fun ApplicationDto.toDomain() = ApplicationItem(
        id = id,
        jobId = jobId,
        companyName = companyName,
        roleTitle = roleTitle,
        sourceUrl = sourceUrl,
        status = ApplicationStatus.fromApi(status),
        appliedAt = appliedAt,
        notes = notes,
        isLocalOnly = false
    )

    private fun ApplicationEntity.toDomain() = ApplicationItem(
        id = id,
        jobId = jobId,
        companyName = companyName,
        roleTitle = roleTitle,
        sourceUrl = sourceUrl,
        status = ApplicationStatus.fromApi(status),
        appliedAt = appliedAt,
        notes = notes,
        isLocalOnly = isLocalOnly
    )

    private fun ApplicationItem.toEntity(timestamp: Long) = ApplicationEntity(
        id = id,
        jobId = jobId,
        companyName = companyName,
        roleTitle = roleTitle,
        sourceUrl = sourceUrl,
        status = status.apiValue,
        appliedAt = appliedAt,
        reminderAt = null,
        notes = notes,
        updatedAtEpochMs = timestamp,
        isLocalOnly = isLocalOnly
    )
}

