package com.example.careerpilotai.ui.auth

import com.example.careerpilotai.core.network.AuthGateway
import com.example.careerpilotai.core.network.AuthGatewayResult
import com.example.careerpilotai.core.network.AuthUserSession
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AuthViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun submit_whenGatewayNotConfigured_setsNotConfiguredWarning() = runTest {
        val fakeGateway = FakeAuthGateway(configured = false)
        val vm = AuthViewModel(fakeGateway)

        vm.submit("", "student@example.edu", "Password123", "")
        advanceUntilIdle()

        assertFalse(vm.uiState.value.isFirebaseConfigured)
        assertTrue(vm.uiState.value.notConfiguredWarning)
    }

    @Test
    fun submit_whenGatewaySucceeds_emitsAuthenticatedUser() = runTest {
        val fakeGateway = FakeAuthGateway(
            configured = true,
            signInResult = AuthGatewayResult.Success(
                AuthUserSession("uid-1", "Aspak", "aspak@example.com")
            )
        )
        val vm = AuthViewModel(fakeGateway)

        vm.submit("", "aspak@example.com", "Password123", "")
        advanceUntilIdle()

        assertNotNull(vm.uiState.value.authenticatedUser)
        assertEquals("uid-1", vm.uiState.value.authenticatedUser?.uid)
    }

    private class FakeAuthGateway(
        private val configured: Boolean,
        private val signInResult: AuthGatewayResult = AuthGatewayResult.NotConfigured
    ) : AuthGateway {
        override fun isConfigured(): Boolean = configured
        override fun currentSession(): AuthUserSession? = null
        override suspend fun signIn(email: String, password: String): AuthGatewayResult =
            if (configured) signInResult else AuthGatewayResult.NotConfigured

        override suspend fun register(
            displayName: String,
            email: String,
            password: String
        ): AuthGatewayResult = AuthGatewayResult.NotConfigured

        override suspend fun sendPasswordReset(email: String): Result<Unit> = Result.success(Unit)
        override suspend fun getIdToken(forceRefresh: Boolean): String? = null
        override fun signOut() = Unit
    }
}

