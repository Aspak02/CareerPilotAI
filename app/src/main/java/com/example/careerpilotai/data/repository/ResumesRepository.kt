package com.example.careerpilotai.data.repository

import android.content.ContentResolver
import android.net.Uri
import android.provider.OpenableColumns
import com.example.careerpilotai.data.remote.ResumesApiService
import com.example.careerpilotai.data.remote.dto.AnalyzeResumeRequestDto
import com.example.careerpilotai.data.remote.dto.ApiErrorEnvelopeDto
import com.example.careerpilotai.data.remote.dto.ResumeAnalysisDto
import com.example.careerpilotai.data.remote.dto.ResumeItemDto
import com.example.careerpilotai.ui.resume.PdfFileValidator
import com.google.gson.Gson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException

class ResumesRepository(
    private val apiService: ResumesApiService,
    private val gson: Gson = Gson()
) {

    suspend fun listResumes(): RepoResult<List<ResumeItemDto>> = executeCall {
        val response = apiService.getResumes()
        if (response.isSuccessful) {
            RepoResult.Success(response.body()?.data?.items.orEmpty())
        } else {
            RepoResult.Failure(parseErrorMessage(response.errorBody()?.string(), response.code()))
        }
    }

    suspend fun uploadPdfFromUri(
        contentResolver: ContentResolver,
        uri: Uri
    ): RepoResult<ResumeItemDto> = withContext(Dispatchers.IO) {
        val filename = resolveDisplayName(contentResolver, uri)
        val bytes = try {
            contentResolver.openInputStream(uri)?.use { stream ->
                val buffer = stream.readBytes()
                buffer
            } ?: return@withContext RepoResult.Failure("Unable to open selected file.")
        } catch (e: Exception) {
            return@withContext RepoResult.Failure(e.localizedMessage ?: "Failed to read selected file.")
        }

        val validationError = PdfFileValidator.validateBytes(filename, bytes)
        if (validationError != null) {
            val msg = when (validationError) {
                PdfFileValidator.Error.EMPTY_FILE -> "Selected PDF file is empty."
                PdfFileValidator.Error.TOO_LARGE -> "Resume PDF exceeds the 5 MB limit."
                PdfFileValidator.Error.INVALID_EXTENSION -> "Please select a .pdf file."
                PdfFileValidator.Error.INVALID_SIGNATURE -> "Selected file is not a valid PDF document."
            }
            return@withContext RepoResult.Failure(msg)
        }

        val requestBody = bytes.toRequestBody("application/pdf".toMediaType())
        val part = MultipartBody.Part.createFormData("file", filename, requestBody)

        executeCall {
            val response = apiService.uploadResume(part)
            if (response.isSuccessful) {
                val resume = response.body()?.data?.resume
                    ?: return@executeCall RepoResult.Failure("Server returned an empty resume.")
                RepoResult.Success(resume)
            } else {
                RepoResult.Failure(parseErrorMessage(response.errorBody()?.string(), response.code()))
            }
        }
    }

    suspend fun analyzeResume(
        resumeId: String,
        targetRole: String?
    ): RepoResult<ResumeAnalysisDto> = executeCall {
        val cleanedRole = targetRole?.trim()?.ifEmpty { null }
        val response = apiService.analyzeResume(resumeId, AnalyzeResumeRequestDto(cleanedRole))
        if (response.isSuccessful) {
            val analysis = response.body()?.data?.analysis
                ?: return@executeCall RepoResult.Failure("Server returned empty analysis.")
            RepoResult.Success(analysis)
        } else {
            RepoResult.Failure(parseErrorMessage(response.errorBody()?.string(), response.code()))
        }
    }

    suspend fun getLatestAnalysis(resumeId: String): RepoResult<ResumeAnalysisDto> = executeCall {
        val response = apiService.getAnalysis(resumeId)
        if (response.isSuccessful) {
            val analysis = response.body()?.data?.analysis
                ?: return@executeCall RepoResult.Failure("No analysis found for this resume yet.")
            RepoResult.Success(analysis)
        } else {
            RepoResult.Failure(parseErrorMessage(response.errorBody()?.string(), response.code()))
        }
    }

    suspend fun deleteResume(resumeId: String): RepoResult<Unit> = executeCall {
        val response = apiService.deleteResume(resumeId)
        if (response.isSuccessful) {
            RepoResult.Success(Unit)
        } else {
            RepoResult.Failure(parseErrorMessage(response.errorBody()?.string(), response.code()))
        }
    }

    private fun resolveDisplayName(contentResolver: ContentResolver, uri: Uri): String {
        contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) {
                        val name = cursor.getString(idx)
                        if (!name.isNullOrBlank()) return name
                    }
                }
            }
        return "resume.pdf"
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
                // Fall back to HTTP code
            }
        }
        return "Request failed (HTTP $statusCode)."
    }
}

