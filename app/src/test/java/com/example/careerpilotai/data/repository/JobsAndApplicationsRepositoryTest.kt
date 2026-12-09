package com.example.careerpilotai.data.repository

import com.example.careerpilotai.core.network.AuthGateway
import com.example.careerpilotai.core.network.AuthGatewayResult
import com.example.careerpilotai.core.network.AuthUserSession
import com.example.careerpilotai.data.local.db.ApplicationEntity
import com.example.careerpilotai.data.local.db.CachedJobEntity
import com.example.careerpilotai.data.local.db.CachedProfileEntity
import com.example.careerpilotai.data.local.db.CareerPilotDao
import com.example.careerpilotai.data.local.db.SavedJobEntity
import com.example.careerpilotai.data.remote.ApplicationsApiService
import com.example.careerpilotai.data.remote.JobsApiService
import com.example.careerpilotai.data.remote.dto.ApiResponseDto
import com.example.careerpilotai.data.remote.dto.ApplicationDto
import com.example.careerpilotai.data.remote.dto.ApplicationSingleResponseDto
import com.example.careerpilotai.data.remote.dto.ApplicationsListResponseDto
import com.example.careerpilotai.data.remote.dto.CreateApplicationRequestDto
import com.example.careerpilotai.data.remote.dto.DeleteAccountResponseDto
import com.example.careerpilotai.data.remote.dto.JobDetailResponseDto
import com.example.careerpilotai.data.remote.dto.JobDto
import com.example.careerpilotai.data.remote.dto.JobSaveResponseDto
import com.example.careerpilotai.data.remote.dto.JobsListResponseDto
import com.example.careerpilotai.data.remote.dto.UpdateApplicationRequestDto
import com.example.careerpilotai.domain.model.ApplicationStatus
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Response
import java.io.IOException

class JobsAndApplicationsRepositoryTest {

    @Test
    fun getJobs_onlineCachesIntoRoom_andOfflineFallsBackToRoom() = runTest {
        val dao = FakeCareerPilotDao()
        val api = FakeJobsApiService(shouldFailWithIo = false)
        val repo = JobsRepository(api, dao, FakeAuthGateway(signedIn = true))

        val online = repo.getJobs() as RepoResult.Success
        assertFalse(online.data.isOfflineFallback)
        assertEquals(1, online.data.items.size)
        assertEquals(1, dao.cachedJobs.size)

        api.shouldFailWithIo = true
        val offline = repo.getJobs() as RepoResult.Success
        assertTrue(offline.data.isOfflineFallback)
        assertTrue(offline.data.isFromCache)
        assertEquals("Android Intern", offline.data.items.first().title)
    }

    @Test
    fun applicationsRepository_authenticatedCreateCachesInRoom() = runTest {
        val dao = FakeCareerPilotDao()
        val api = FakeApplicationsApiService()
        val repo = ApplicationsRepository(api, dao, FakeAuthGateway(signedIn = true))

        val created = repo.createApplication(
            companyName = "Northstar Labs",
            roleTitle = "Android Intern",
            sourceUrl = "https://example.com",
            status = ApplicationStatus.APPLIED,
            appliedAt = "2026-12-09",
            notes = "Submitted manually"
        ) as RepoResult.Success

        assertEquals("app-100", created.data.id)
        assertEquals(1, dao.applications.size)
        assertFalse(dao.applications.first().isLocalOnly)
    }

    class FakeAuthGateway(private val signedIn: Boolean) : AuthGateway {
        override fun isConfigured(): Boolean = signedIn
        override fun currentSession(): AuthUserSession? =
            if (signedIn) AuthUserSession("uid-1", "Aspak", "aspak@example.com") else null

        override suspend fun signIn(email: String, password: String) = AuthGatewayResult.NotConfigured
        override suspend fun register(displayName: String, email: String, password: String) =
            AuthGatewayResult.NotConfigured

        override suspend fun sendPasswordReset(email: String) = Result.success(Unit)
        override suspend fun getIdToken(forceRefresh: Boolean): String? =
            if (signedIn) "token" else null

        override fun signOut() = Unit
    }

    class FakeCareerPilotDao : CareerPilotDao {
        var cachedProfile: CachedProfileEntity? = null
        val cachedJobs = mutableListOf<CachedJobEntity>()
        val savedIds = mutableSetOf<String>()
        val applications = mutableListOf<ApplicationEntity>()

        override suspend fun getCachedProfile(): CachedProfileEntity? = cachedProfile
        override suspend fun upsertProfile(profile: CachedProfileEntity) {
            cachedProfile = profile
        }

        override suspend fun clearProfileCache() {
            cachedProfile = null
        }

        override suspend fun getAllCachedJobs(): List<CachedJobEntity> = cachedJobs.toList()
        override suspend fun upsertJobs(jobs: List<CachedJobEntity>) {
            jobs.forEach { job ->
                cachedJobs.removeAll { it.id == job.id }
                cachedJobs.add(job)
            }
        }

        override suspend fun clearJobsCache() {
            cachedJobs.clear()
        }

        override suspend fun updateJobSavedFlag(jobId: String, isSaved: Boolean) {
            val idx = cachedJobs.indexOfFirst { it.id == jobId }
            if (idx >= 0) {
                cachedJobs[idx] = cachedJobs[idx].copy(isSaved = isSaved)
            }
        }

        override suspend fun upsertSavedJob(savedJob: SavedJobEntity) {
            savedIds.add(savedJob.jobId)
        }

        override suspend fun deleteSavedJob(jobId: String) {
            savedIds.remove(jobId)
        }

        override suspend fun getSavedJobIds(): List<String> = savedIds.toList()
        override suspend fun clearSavedJobs() {
            savedIds.clear()
        }

        override suspend fun getAllApplications(): List<ApplicationEntity> = applications.toList()
        override suspend fun upsertApplication(application: ApplicationEntity) {
            applications.removeAll { it.id == application.id }
            applications.add(application)
        }

        override suspend fun upsertApplications(applications: List<ApplicationEntity>) {
            applications.forEach { upsertApplication(it) }
        }

        override suspend fun deleteApplicationById(id: String) {
            applications.removeAll { it.id == id }
        }

        override suspend fun clearApplications() {
            applications.clear()
        }
    }

    class FakeJobsApiService(var shouldFailWithIo: Boolean = false) : JobsApiService {
        override suspend fun getJobs(
            query: String?,
            jobType: String?,
            remote: Boolean?,
            page: Int,
            limit: Int
        ): Response<ApiResponseDto<JobsListResponseDto>> {
            if (shouldFailWithIo) throw IOException("Offline")
            return Response.success(
                ApiResponseDto(
                    success = true,
                    data = JobsListResponseDto(
                        items = listOf(
                            JobDto(
                                id = "job-1",
                                companyName = "Northstar Labs",
                                title = "Android Intern",
                                description = "Kotlin & XML",
                                jobType = "Internship",
                                location = "Remote",
                                experienceLevel = "Fresher",
                                applyUrl = "https://example.com",
                                sourceName = "Demo",
                                isDemo = true,
                                isSaved = false
                            )
                        )
                    )
                )
            )
        }

        override suspend fun getSavedJobs(): Response<ApiResponseDto<JobsListResponseDto>> =
            Response.success(ApiResponseDto(true, JobsListResponseDto(emptyList())))

        override suspend fun getJobById(jobId: String): Response<ApiResponseDto<JobDetailResponseDto>> =
            throw UnsupportedOperationException()

        override suspend fun saveJob(jobId: String): Response<ApiResponseDto<JobSaveResponseDto>> =
            Response.success(ApiResponseDto(true, JobSaveResponseDto(jobId, true)))

        override suspend fun unsaveJob(jobId: String): Response<ApiResponseDto<JobSaveResponseDto>> =
            Response.success(ApiResponseDto(true, JobSaveResponseDto(jobId, false)))
    }

    class FakeApplicationsApiService : ApplicationsApiService {
        override suspend fun getApplications(status: String?): Response<ApiResponseDto<ApplicationsListResponseDto>> =
            Response.success(ApiResponseDto(true, ApplicationsListResponseDto(emptyList())))

        override suspend fun createApplication(request: CreateApplicationRequestDto): Response<ApiResponseDto<ApplicationSingleResponseDto>> =
            Response.success(
                ApiResponseDto(
                    true,
                    ApplicationSingleResponseDto(
                        ApplicationDto(
                            id = "app-100",
                            jobId = request.jobId,
                            companyName = request.companyName,
                            roleTitle = request.roleTitle,
                            sourceUrl = request.sourceUrl,
                            status = request.status,
                            appliedAt = request.appliedAt,
                            reminderAt = null,
                            notes = request.notes,
                            updatedAt = "2026-12-09T00:00:00Z"
                        )
                    )
                )
            )

        override suspend fun updateApplication(
            id: String,
            request: UpdateApplicationRequestDto
        ): Response<ApiResponseDto<ApplicationSingleResponseDto>> =
            throw UnsupportedOperationException()

        override suspend fun deleteApplication(id: String): Response<ApiResponseDto<DeleteAccountResponseDto>> =
            Response.success(ApiResponseDto(true, DeleteAccountResponseDto(true, "Deleted")))
    }
}

