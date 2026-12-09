package com.example.careerpilotai

import android.app.Application
import com.example.careerpilotai.core.network.AuthGateway
import com.example.careerpilotai.core.network.FirebaseAuthManager
import com.example.careerpilotai.core.network.RetrofitClient
import com.example.careerpilotai.data.local.AppPreferences
import com.example.careerpilotai.data.local.db.CareerPilotDatabase
import com.example.careerpilotai.data.remote.AiApiService
import com.example.careerpilotai.data.remote.ApplicationsApiService
import com.example.careerpilotai.data.remote.InterviewsApiService
import com.example.careerpilotai.data.remote.JobsApiService
import com.example.careerpilotai.data.remote.ResumesApiService
import com.example.careerpilotai.data.remote.UserApiService
import com.example.careerpilotai.data.repository.AiRepository
import com.example.careerpilotai.data.repository.ApplicationsRepository
import com.example.careerpilotai.data.repository.InterviewsRepository
import com.example.careerpilotai.data.repository.JobsRepository
import com.example.careerpilotai.data.repository.ResumesRepository
import com.example.careerpilotai.data.repository.UserRepository

class CareerPilotApp : Application() {

    lateinit var appPreferences: AppPreferences
        private set

    lateinit var authGateway: AuthGateway
        private set

    lateinit var database: CareerPilotDatabase
        private set

    lateinit var userRepository: UserRepository
        private set

    lateinit var jobsRepository: JobsRepository
        private set

    lateinit var applicationsRepository: ApplicationsRepository
        private set

    lateinit var resumesRepository: ResumesRepository
        private set

    lateinit var aiRepository: AiRepository
        private set

    lateinit var interviewsRepository: InterviewsRepository
        private set

    override fun onCreate() {
        super.onCreate()
        appPreferences = AppPreferences(this)
        authGateway = FirebaseAuthManager(this)
        database = CareerPilotDatabase.getInstance(this)
        val dao = database.careerPilotDao()

        val retrofit = RetrofitClient.create(authGateway)
        val userApiService = retrofit.create(UserApiService::class.java)
        val jobsApiService = retrofit.create(JobsApiService::class.java)
        val applicationsApiService = retrofit.create(ApplicationsApiService::class.java)
        val resumesApiService = retrofit.create(ResumesApiService::class.java)
        val aiApiService = retrofit.create(AiApiService::class.java)
        val interviewsApiService = retrofit.create(InterviewsApiService::class.java)

        userRepository = UserRepository(userApiService, dao)
        jobsRepository = JobsRepository(jobsApiService, dao, authGateway)
        applicationsRepository = ApplicationsRepository(applicationsApiService, dao, authGateway)
        resumesRepository = ResumesRepository(resumesApiService)
        aiRepository = AiRepository(aiApiService)
        interviewsRepository = InterviewsRepository(interviewsApiService)
    }
}
