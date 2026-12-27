package com.example

import android.app.Application
import com.example.data.AssessmentRepository
import com.example.data.LoanWiseDatabase
import com.example.data.UserPreferencesRepository
import com.example.ml.MlPipelineEngine

class AppContainer(application: Application) {
    val database: LoanWiseDatabase = LoanWiseDatabase.getInstance(application)
    val assessmentRepository: AssessmentRepository = AssessmentRepository(database.assessmentDao())
    val preferencesRepository: UserPreferencesRepository = UserPreferencesRepository(application)
    val mlEngine: MlPipelineEngine = MlPipelineEngine()
}

class LoanWiseApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
