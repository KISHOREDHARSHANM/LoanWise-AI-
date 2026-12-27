package com.example.ui.navigation

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.ModelTraining
import androidx.compose.material.icons.filled.NoteAdd
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.ModelTraining
import androidx.compose.material.icons.outlined.NoteAdd
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.ui.screens.AnalyticsScreen
import com.example.ui.screens.ApplicantFormScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.ModelComparisonScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.RiskResultScreen
import com.example.ui.screens.SettingsAboutScreen
import com.example.ui.theme.LoanWiseTokens
import com.example.ui.viewmodel.LoanWiseViewModel

object LoanWiseRoutes {
    const val DASHBOARD = "dashboard"
    const val APPLICANT_FORM = "applicant_form"
    const val RISK_RESULT = "risk_result"
    const val MODELS = "models"
    const val ANALYTICS = "analytics"
    const val HISTORY = "history"
    const val REPORTS = "reports"
    const val SETTINGS = "settings"
}

private data class PrimaryNavItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val primaryDestinations = listOf(
    PrimaryNavItem(LoanWiseRoutes.DASHBOARD, "Overview", Icons.Filled.Dashboard, Icons.Outlined.Dashboard, "nav_dashboard"),
    PrimaryNavItem(LoanWiseRoutes.APPLICANT_FORM, "Assess", Icons.Filled.NoteAdd, Icons.Outlined.NoteAdd, "nav_assess"),
    PrimaryNavItem(LoanWiseRoutes.MODELS, "Models", Icons.Filled.ModelTraining, Icons.Outlined.ModelTraining, "nav_models"),
    PrimaryNavItem(LoanWiseRoutes.ANALYTICS, "Analytics", Icons.Filled.Analytics, Icons.Outlined.Analytics, "nav_analytics"),
    PrimaryNavItem(LoanWiseRoutes.HISTORY, "History", Icons.Filled.History, Icons.Outlined.History, "nav_history")
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoanWiseApp(
    viewModel: LoanWiseViewModel,
    modifier: Modifier = Modifier
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: LoanWiseRoutes.DASHBOARD

    val pipelineState by viewModel.pipelineState.collectAsStateWithLifecycle()
    val formState by viewModel.formState.collectAsStateWithLifecycle()
    val activeAssessment by viewModel.activeAssessment.collectAsStateWithLifecycle()
    val assessments by viewModel.assessments.collectAsStateWithLifecycle()
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val isRetraining by viewModel.isRetraining.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(Unit) {
        viewModel.snackbarEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val isSecondaryScreen = currentRoute in setOf(
        LoanWiseRoutes.RISK_RESULT,
        LoanWiseRoutes.REPORTS,
        LoanWiseRoutes.SETTINGS
    )

    val topTitle = when (currentRoute) {
        LoanWiseRoutes.DASHBOARD -> "LoanWise AI"
        LoanWiseRoutes.APPLICANT_FORM -> "New Assessment"
        LoanWiseRoutes.RISK_RESULT -> "Risk Analysis Result"
        LoanWiseRoutes.MODELS -> "ML Model Comparison"
        LoanWiseRoutes.ANALYTICS -> "Analytics"
        LoanWiseRoutes.HISTORY -> "History"
        LoanWiseRoutes.REPORTS -> "Reports & Export"
        LoanWiseRoutes.SETTINGS -> "Settings & About"
        else -> "LoanWise AI"
    }

    fun navigateTopLevel(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val useRail = maxWidth >= 720.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        titleContentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    navigationIcon = {
                        if (isSecondaryScreen) {
                            IconButton(
                                onClick = { navController.popBackStack() },
                                modifier = Modifier.testTag("topbar_back_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = stringResource(R.string.cd_navigate_back)
                                )
                            }
                        } else if (!useRail) {
                            Box(
                                modifier = Modifier.padding(start = 14.dp, end = 4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Image(
                                    painter = painterResource(R.drawable.ic_loanwise_icon_clean),
                                    contentDescription = stringResource(R.string.cd_brand_mark),
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                )
                            }
                        }
                    },
                    title = {
                        Text(
                            text = topTitle,
                            style = MaterialTheme.typography.titleLarge
                        )
                    },
                    actions = {
                        if (currentRoute != LoanWiseRoutes.REPORTS) {
                            IconButton(
                                onClick = { navController.navigate(LoanWiseRoutes.REPORTS) },
                                modifier = Modifier.testTag("topbar_reports_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Description,
                                    contentDescription = stringResource(R.string.cd_open_reports),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        if (currentRoute != LoanWiseRoutes.SETTINGS) {
                            IconButton(
                                onClick = { navController.navigate(LoanWiseRoutes.SETTINGS) },
                                modifier = Modifier.testTag("topbar_settings_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Settings,
                                    contentDescription = stringResource(R.string.cd_open_settings),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                )
            },
            bottomBar = {
                if (!useRail && !isSecondaryScreen) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        windowInsets = WindowInsets.navigationBars,
                        tonalElevation = 0.dp
                    ) {
                        val currentDestination = backStackEntry?.destination
                        primaryDestinations.forEach { item ->
                            val selected = currentDestination?.hierarchy?.any { it.route == item.route } == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTopLevel(item.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = { Text(item.label, maxLines = 1) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.secondaryContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        header = {
                            Image(
                                painter = painterResource(R.drawable.ic_loanwise_icon_clean),
                                contentDescription = stringResource(R.string.cd_brand_mark),
                                modifier = Modifier
                                    .padding(vertical = 8.dp)
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(10.dp))
                            )
                        },
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        Spacer(modifier = Modifier.weight(0.15f))
                        primaryDestinations.forEach { item ->
                            val selected = currentRoute == item.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTopLevel(item.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = { Text(item.label) },
                                modifier = Modifier.testTag("rail_${item.testTag}")
                            )
                        }
                        Spacer(modifier = Modifier.weight(1f))
                    }
                    VerticalDivider(color = LoanWiseTokens.fintechColors.hairlineBorder)
                }

                NavHost(
                    navController = navController,
                    startDestination = LoanWiseRoutes.DASHBOARD,
                    modifier = Modifier.weight(1f)
                ) {
                    composable(LoanWiseRoutes.DASHBOARD) {
                        DashboardScreen(
                            pipelineState = pipelineState,
                            assessments = assessments,
                            onStartAssessment = { navigateTopLevel(LoanWiseRoutes.APPLICANT_FORM) },
                            onOpenModels = { navigateTopLevel(LoanWiseRoutes.MODELS) },
                            onOpenAnalytics = { navigateTopLevel(LoanWiseRoutes.ANALYTICS) },
                            onOpenHistory = { navigateTopLevel(LoanWiseRoutes.HISTORY) },
                            onOpenReports = { navController.navigate(LoanWiseRoutes.REPORTS) },
                            onSelectAssessment = { entity ->
                                viewModel.openSavedAssessment(entity)
                                navController.navigate(LoanWiseRoutes.RISK_RESULT)
                            }
                        )
                    }

                    composable(LoanWiseRoutes.APPLICANT_FORM) {
                        ApplicantFormScreen(
                            state = formState,
                            onLabelChange = viewModel::updateApplicantLabel,
                            onIncomeChange = viewModel::updateAnnualIncome,
                            onLoanAmountChange = viewModel::updateLoanAmount,
                            onLoanTermChange = viewModel::updateLoanTerm,
                            onCreditScoreChange = viewModel::updateCreditScore,
                            onMonthlyDebtChange = viewModel::updateMonthlyDebt,
                            onEmploymentChange = viewModel::updateEmploymentType,
                            onPropertyChange = viewModel::updatePropertyOwnership,
                            onModelChange = viewModel::updateSelectedModel,
                            onApplyPreset = viewModel::applyPreset,
                            onClear = viewModel::clearForm,
                            onSubmit = {
                                viewModel.submitAssessment {
                                    navController.navigate(LoanWiseRoutes.RISK_RESULT)
                                }
                            }
                        )
                    }

                    composable(LoanWiseRoutes.RISK_RESULT) {
                        RiskResultScreen(
                            detail = activeAssessment,
                            onSwitchModel = viewModel::switchResultModel,
                            onNewAssessment = {
                                navController.popBackStack()
                                navigateTopLevel(LoanWiseRoutes.APPLICANT_FORM)
                            },
                            onOpenReports = { navController.navigate(LoanWiseRoutes.REPORTS) },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(LoanWiseRoutes.MODELS) {
                        ModelComparisonScreen(
                            pipelineState = pipelineState,
                            isRetraining = isRetraining,
                            onRetrain = viewModel::retrainModels
                        )
                    }

                    composable(LoanWiseRoutes.ANALYTICS) {
                        AnalyticsScreen(
                            pipelineState = pipelineState,
                            assessments = assessments
                        )
                    }

                    composable(LoanWiseRoutes.HISTORY) {
                        HistoryScreen(
                            assessments = assessments,
                            onSelectAssessment = { entity ->
                                viewModel.openSavedAssessment(entity)
                                navController.navigate(LoanWiseRoutes.RISK_RESULT)
                            },
                            onDeleteAssessment = viewModel::deleteAssessment,
                            onClearAll = viewModel::clearAllHistory,
                            onStartAssessment = { navigateTopLevel(LoanWiseRoutes.APPLICANT_FORM) }
                        )
                    }

                    composable(LoanWiseRoutes.REPORTS) {
                        ReportsScreen(
                            assessments = assessments,
                            pipelineState = pipelineState,
                            buildAssessmentsCsv = viewModel::buildAssessmentsCsv,
                            buildDatasetCsv = viewModel::buildDatasetCsv,
                            onNotify = viewModel::notifyMessage,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(LoanWiseRoutes.SETTINGS) {
                        SettingsAboutScreen(
                            preferences = preferences,
                            savedCount = assessments.size,
                            onSetDefaultModel = viewModel::setDefaultModel,
                            onToggleDarkMode = viewModel::setDarkMode,
                            onResetAndRetrain = viewModel::resetSettingsAndRetrain,
                            onClearHistory = viewModel::clearAllHistory,
                            onBack = { navController.popBackStack() }
                        )
                    }
                }
            }
        }
    }
}
