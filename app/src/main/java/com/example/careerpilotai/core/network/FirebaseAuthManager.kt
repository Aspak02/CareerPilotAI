package com.example.careerpilotai.core.network

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.UserProfileChangeRequest
import kotlinx.coroutines.tasks.await

data class AuthUserSession(
    val uid: String,
    val displayName: String,
    val email: String
)

sealed interface AuthGatewayResult {
    data class Success(val user: AuthUserSession) : AuthGatewayResult
    data object NotConfigured : AuthGatewayResult
    data class Error(val message: String) : AuthGatewayResult
}

interface AuthGateway {
    fun isConfigured(): Boolean
    fun currentSession(): AuthUserSession?
    suspend fun signIn(email: String, password: String): AuthGatewayResult
    suspend fun register(displayName: String, email: String, password: String): AuthGatewayResult
    suspend fun sendPasswordReset(email: String): Result<Unit>
    suspend fun getIdToken(forceRefresh: Boolean = false): String?
    fun signOut()
}

/**
 * Wraps Firebase Authentication safely. If google-services.json has not been added yet,
 * isConfigured() returns false instead of crashing on FirebaseApp initialization.
 */
class FirebaseAuthManager(context: Context) : AuthGateway {

    private val appContext = context.applicationContext

    private fun authOrNull(): FirebaseAuth? {
        if (FirebaseApp.getApps(appContext).isEmpty()) {
            FirebaseApp.initializeApp(appContext)
        }
        return if (FirebaseApp.getApps(appContext).isNotEmpty()) {
            FirebaseAuth.getInstance()
        } else {
            null
        }
    }

    override fun isConfigured(): Boolean = authOrNull() != null

    override fun currentSession(): AuthUserSession? {
        val user = authOrNull()?.currentUser ?: return null
        return AuthUserSession(
            uid = user.uid,
            displayName = user.displayName.orEmpty(),
            email = user.email.orEmpty()
        )
    }

    override suspend fun signIn(email: String, password: String): AuthGatewayResult {
        val auth = authOrNull() ?: return AuthGatewayResult.NotConfigured
        return try {
            val result = auth.signInWithEmailAndPassword(email.trim(), password).await()
            val user = result.user
                ?: return AuthGatewayResult.Error("Sign-in succeeded without a user session.")
            AuthGatewayResult.Success(
                AuthUserSession(
                    uid = user.uid,
                    displayName = user.displayName.orEmpty(),
                    email = user.email.orEmpty()
                )
            )
        } catch (e: Exception) {
            AuthGatewayResult.Error(e.localizedMessage ?: "Unable to sign in.")
        }
    }

    override suspend fun register(
        displayName: String,
        email: String,
        password: String
    ): AuthGatewayResult {
        val auth = authOrNull() ?: return AuthGatewayResult.NotConfigured
        return try {
            val result = auth.createUserWithEmailAndPassword(email.trim(), password).await()
            val user = result.user
                ?: return AuthGatewayResult.Error("Registration succeeded without a user session.")
            val trimmedName = displayName.trim()
            if (trimmedName.isNotEmpty()) {
                val request = UserProfileChangeRequest.Builder()
                    .setDisplayName(trimmedName)
                    .build()
                user.updateProfile(request).await()
            }
            AuthGatewayResult.Success(
                AuthUserSession(
                    uid = user.uid,
                    displayName = trimmedName,
                    email = user.email.orEmpty()
                )
            )
        } catch (e: Exception) {
            AuthGatewayResult.Error(e.localizedMessage ?: "Unable to create account.")
        }
    }

    override suspend fun sendPasswordReset(email: String): Result<Unit> {
        val auth = authOrNull()
            ?: return Result.failure(IllegalStateException("Firebase is not configured."))
        return try {
            auth.sendPasswordResetEmail(email.trim()).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getIdToken(forceRefresh: Boolean): String? {
        val user = authOrNull()?.currentUser ?: return null
        return try {
            user.getIdToken(forceRefresh).await().token
        } catch (_: Exception) {
            null
        }
    }

    override fun signOut() {
        authOrNull()?.signOut()
    }
}

