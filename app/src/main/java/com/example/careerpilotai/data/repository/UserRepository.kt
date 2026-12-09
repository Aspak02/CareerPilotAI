package com.example.careerpilotai.data.repository

import com.example.careerpilotai.data.local.db.CachedProfileEntity
import com.example.careerpilotai.data.local.db.CareerPilotDao
import com.example.careerpilotai.data.remote.UserApiService
import com.example.careerpilotai.data.remote.dto.ApiErrorEnvelopeDto
import com.example.careerpilotai.data.remote.dto.UpdateProfileRequestDto
import com.example.careerpilotai.data.remote.dto.UserProfileDto
import com.google.gson.Gson
import java.io.IOException

sealed interface RepoResult<out T> {
    data class Success<T>(val data: T) : RepoResult<T>
    data class Failure(
        val message: String,
        val isNetworkError: Boolean = false
    ) : RepoResult<Nothing>
}

class UserRepository(
    private val apiService: UserApiService,
    private val dao: CareerPilotDao? = null,
    private val gson: Gson = Gson()
) {

    suspend fun fetchProfile(): RepoResult<UserProfileDto> {
        val result = executeCall {
            val response = apiService.getMe()
            if (response.isSuccessful) {
                val profile = response.body()?.data?.profile
                    ?: return@executeCall RepoResult.Failure("Server returned an empty profile.")
                dao?.upsertProfile(profile.toEntity())
                RepoResult.Success(profile)
            } else {
                RepoResult.Failure(parseErrorMessage(response.errorBody()?.string(), response.code()))
            }
        }
        return result
    }

    suspend fun getCachedProfile(): UserProfileDto? =
        dao?.getCachedProfile()?.toDto()

    suspend fun updateProfile(request: UpdateProfileRequestDto): RepoResult<UserProfileDto> =
        executeCall {
            val response = apiService.updateMe(request)
            if (response.isSuccessful) {
                val profile = response.body()?.data?.profile
                    ?: return@executeCall RepoResult.Failure("Server returned an empty profile.")
                dao?.upsertProfile(profile.toEntity())
                RepoResult.Success(profile)
            } else {
                RepoResult.Failure(parseErrorMessage(response.errorBody()?.string(), response.code()))
            }
        }

    suspend fun deleteAccount(): RepoResult<Unit> = executeCall {
        val response = apiService.deleteMe()
        if (response.isSuccessful) {
            dao?.clearProfileCache()
            dao?.clearSavedJobs()
            dao?.clearApplications()
            RepoResult.Success(Unit)
        } else {
            RepoResult.Failure(parseErrorMessage(response.errorBody()?.string(), response.code()))
        }
    }

    private inline fun <T> executeCall(block: () -> RepoResult<T>): RepoResult<T> {
        return try {
            block()
        } catch (_: IOException) {
            RepoResult.Failure(
                message = "Could not reach CareerPilot backend. Check network or API URL.",
                isNetworkError = true
            )
        } catch (e: Exception) {
            RepoResult.Failure(e.localizedMessage ?: "Unexpected error.")
        }
    }

    private fun parseErrorMessage(rawBody: String?, statusCode: Int): String {
        if (!rawBody.isNullOrBlank()) {
            try {
                val parsed = gson.fromJson(rawBody, ApiErrorEnvelopeDto::class.java)
                val msg = parsed?.error?.message
                if (!msg.isNullOrBlank()) {
                    return msg
                }
            } catch (_: Exception) {
                // Fall back to HTTP code message below
            }
        }
        return "Request failed (HTTP $statusCode)."
    }

    private fun UserProfileDto.toEntity() = CachedProfileEntity(
        id = id,
        email = email,
        displayName = displayName,
        headline = headline,
        location = location,
        educationLevel = educationLevel,
        experienceLevel = experienceLevel,
        careerSummary = careerSummary,
        skillsCsv = skills.orEmpty().joinToString(","),
        profileCompletionPercent = profileCompletionPercent ?: 0,
        cachedAtEpochMs = System.currentTimeMillis()
    )

    private fun CachedProfileEntity.toDto() = UserProfileDto(
        id = id,
        email = email,
        displayName = displayName,
        headline = headline,
        location = location,
        educationLevel = educationLevel,
        experienceLevel = experienceLevel,
        careerSummary = careerSummary,
        skills = skillsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() },
        profileCompletionPercent = profileCompletionPercent
    )
}
