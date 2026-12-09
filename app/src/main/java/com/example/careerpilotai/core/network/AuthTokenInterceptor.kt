package com.example.careerpilotai.core.network

import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.Response

/**
 * Attaches the Firebase ID token as a Bearer header on outgoing API requests.
 * Runs on OkHttp's background dispatcher thread, never on the main thread.
 */
class AuthTokenInterceptor(
    private val authGateway: AuthGateway
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val original = chain.request()
        val token = runBlocking { authGateway.getIdToken(forceRefresh = false) }
        if (token.isNullOrBlank()) {
            return chain.proceed(original)
        }

        val authorized = original.newBuilder()
            .header("Authorization", "Bearer $token")
            .build()
        return chain.proceed(authorized)
    }
}

