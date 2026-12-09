package com.example.careerpilotai.data.local.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface CareerPilotDao {

    // Profile cache
    @Query("SELECT * FROM cached_profile LIMIT 1")
    suspend fun getCachedProfile(): CachedProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: CachedProfileEntity)

    @Query("DELETE FROM cached_profile")
    suspend fun clearProfileCache()

    // Jobs cache
    @Query("SELECT * FROM cached_jobs ORDER BY isSaved DESC, title ASC")
    suspend fun getAllCachedJobs(): List<CachedJobEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertJobs(jobs: List<CachedJobEntity>)

    @Query("DELETE FROM cached_jobs")
    suspend fun clearJobsCache()

    @Query("UPDATE cached_jobs SET isSaved = :isSaved WHERE id = :jobId")
    suspend fun updateJobSavedFlag(jobId: String, isSaved: Boolean)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSavedJob(savedJob: SavedJobEntity)

    @Query("DELETE FROM saved_jobs WHERE jobId = :jobId")
    suspend fun deleteSavedJob(jobId: String)

    @Query("SELECT jobId FROM saved_jobs")
    suspend fun getSavedJobIds(): List<String>

    @Query("DELETE FROM saved_jobs")
    suspend fun clearSavedJobs()

    // Applications cache
    @Query("SELECT * FROM applications ORDER BY updatedAtEpochMs DESC")
    suspend fun getAllApplications(): List<ApplicationEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertApplication(application: ApplicationEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertApplications(applications: List<ApplicationEntity>)

    @Query("DELETE FROM applications WHERE id = :id")
    suspend fun deleteApplicationById(id: String)

    @Query("DELETE FROM applications")
    suspend fun clearApplications()
}

