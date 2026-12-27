package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.navigation.LoanWiseApp
import com.example.ui.theme.LoanWiseTheme
import com.example.ui.viewmodel.LoanWiseViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: LoanWiseViewModel by viewModels {
        val container = (application as LoanWiseApplication).container
        LoanWiseViewModel.Factory(
            mlEngine = container.mlEngine,
            assessmentRepository = container.assessmentRepository,
            preferencesRepository = container.preferencesRepository
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val preferences by viewModel.preferences.collectAsStateWithLifecycle()
            LoanWiseTheme(darkTheme = preferences.darkModeEnabled) {
                LoanWiseApp(viewModel = viewModel)
            }
        }
    }
}
