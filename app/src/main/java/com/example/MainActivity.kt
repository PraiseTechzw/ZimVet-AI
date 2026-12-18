package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Vaccines
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Vaccines
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.core.configureAppCheck
import com.example.ui.ZimVetViewModel
import com.example.ui.screens.DiagnoseScreen
import com.example.ui.screens.DiseaseGuideScreen
import com.example.ui.screens.FieldLogScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.PreventativeCareScreen
import com.example.ui.theme.ZimVetTheme

private enum class ZimVetDestination(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector?,
    val unselectedIcon: ImageVector?,
    val customDrawableRes: Int? = null
) {
    HOME("home", R.string.nav_home, Icons.Rounded.Home, Icons.Outlined.Home),
    DIAGNOSE("diagnose", R.string.nav_diagnose, null, null, R.drawable.ic_vet_stethoscope),
    GUIDE("guide", R.string.nav_guide, Icons.Rounded.MenuBook, Icons.Outlined.MenuBook),
    CARE("care", R.string.nav_care, Icons.Rounded.Vaccines, Icons.Outlined.Vaccines),
    CASES("cases", R.string.nav_cases, Icons.Rounded.History, Icons.Outlined.History)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure App Check with launch intent before any UI or Firebase operations
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            ZimVetTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    ZimVetApp()
                }
            }
        }
    }
}

@Composable
fun ZimVetApp(
    viewModel: ZimVetViewModel = viewModel()
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ZimVetDestination.HOME.route
    val snackbarHostState = remember { SnackbarHostState() }

    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val diseases by viewModel.diseases.collectAsStateWithLifecycle()
    val caseLogs by viewModel.caseLogs.collectAsStateWithLifecycle()
    val draft by viewModel.draft.collectAsStateWithLifecycle()
    val diagnoseState by viewModel.diagnoseState.collectAsStateWithLifecycle()
    val carePlanState by viewModel.carePlanState.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel) {
        viewModel.snackbarEvents.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    fun showFeedback(message: String) {
        viewModel.emitFeedback(message)
    }

    fun navigateToTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useNavigationRail) {
                    NavigationBar {
                        ZimVetDestination.entries.forEach { dest ->
                            val selected = currentRoute == dest.route
                            val label = stringResource(dest.labelRes)
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTab(dest.route) },
                                icon = {
                                    if (dest.customDrawableRes != null) {
                                        Icon(
                                            painter = painterResource(id = dest.customDrawableRes),
                                            contentDescription = label
                                        )
                                    } else {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon!! else dest.unselectedIcon!!,
                                            contentDescription = label
                                        )
                                    }
                                },
                                label = {
                                    Text(
                                        text = label,
                                        maxLines = 1
                                    )
                                },
                                modifier = Modifier.testTag("nav_${dest.route}")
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
                if (useNavigationRail) {
                    NavigationRail {
                        ZimVetDestination.entries.forEach { dest ->
                            val selected = currentRoute == dest.route
                            val label = stringResource(dest.labelRes)
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTab(dest.route) },
                                icon = {
                                    if (dest.customDrawableRes != null) {
                                        Icon(
                                            painter = painterResource(id = dest.customDrawableRes),
                                            contentDescription = label
                                        )
                                    } else {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon!! else dest.unselectedIcon!!,
                                            contentDescription = label
                                        )
                                    }
                                },
                                label = { Text(label) },
                                modifier = Modifier.testTag("rail_${dest.route}")
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = ZimVetDestination.HOME.route,
                    enterTransition = { fadeIn(animationSpec = tween(220)) },
                    exitTransition = { fadeOut(animationSpec = tween(180)) },
                    modifier = Modifier.weight(1f)
                ) {
                    composable(ZimVetDestination.HOME.route) {
                        HomeScreen(
                            isOnline = isOnline,
                            recentCases = caseLogs,
                            diseaseCount = diseases.size,
                            onStartDiagnosis = { species ->
                                if (species != null) {
                                    viewModel.selectSpecies(species)
                                }
                                navigateToTab(ZimVetDestination.DIAGNOSE.route)
                            },
                            onOpenGuide = { navigateToTab(ZimVetDestination.GUIDE.route) },
                            onOpenCare = { navigateToTab(ZimVetDestination.CARE.route) },
                            onOpenCases = { navigateToTab(ZimVetDestination.CASES.route) }
                        )
                    }

                    composable(ZimVetDestination.DIAGNOSE.route) {
                        DiagnoseScreen(
                            isOnline = isOnline,
                            draft = draft,
                            uiState = diagnoseState,
                            onSelectSpecies = viewModel::selectSpecies,
                            onUpdateAnimalLabel = viewModel::updateAnimalLabel,
                            onUpdateProvince = viewModel::updateProvince,
                            onToggleSymptom = viewModel::toggleSymptom,
                            onUpdateNotes = viewModel::updateClinicalNotes,
                            onPhotoSelected = viewModel::setPhotoUri,
                            onRunAiDiagnosis = viewModel::runAiDiagnosis,
                            onRunOfflineDiagnosis = viewModel::runOfflineDiagnosis,
                            onSaveCase = viewModel::saveCurrentDiagnosisToLog,
                            onCopySummary = ::showFeedback,
                            onClearForm = viewModel::clearDiagnosisForm,
                            onResetResult = viewModel::clearDiagnosisResult
                        )
                    }

                    composable(ZimVetDestination.GUIDE.route) {
                        DiseaseGuideScreen(
                            diseases = diseases,
                            onStartTriageForSpecies = { species ->
                                viewModel.selectSpecies(species)
                                navigateToTab(ZimVetDestination.DIAGNOSE.route)
                            }
                        )
                    }

                    composable(ZimVetDestination.CARE.route) {
                        PreventativeCareScreen(
                            isOnline = isOnline,
                            carePlanState = carePlanState,
                            onGeneratePlan = viewModel::generateCustomCarePlan
                        )
                    }

                    composable(ZimVetDestination.CASES.route) {
                        FieldLogScreen(
                            caseLogs = caseLogs,
                            onUpdateFollowUp = viewModel::updateCaseFollowUp,
                            onDeleteCase = viewModel::deleteCase,
                            onStartNewDiagnosis = { navigateToTab(ZimVetDestination.DIAGNOSE.route) }
                        )
                    }
                }
            }
        }
    }
}
