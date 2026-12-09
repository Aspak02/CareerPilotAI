package com.example.careerpilotai

import android.app.Application
import com.example.careerpilotai.core.network.AuthGateway
import com.example.careerpilotai.core.network.FirebaseAuthManager
import com.example.careerpilotai.core.network.RetrofitClient
import com.example.careerpilotai.data.local.AppPreferences
import com.example.careerpilotai.data.remote.UserApiService
import com.example.careerpilotai.data.repository.UserRepository

class CareerPilotApp : Application() {

    lateinit var appPreferences: AppPreferences
        private set

    lateinit var authGateway: AuthGateway
        private set

    lateinit var userRepository: UserRepository
        private set

    override fun onCreate() {
        super.onCreate()
        appPreferences = AppPreferences(this)
        authGateway = FirebaseAuthManager(this)
        val retrofit = RetrofitClient.create(authGateway)
        val userApiService = retrofit.create(UserApiService::class.java)
        userRepository = UserRepository(userApiService)
    }
}

