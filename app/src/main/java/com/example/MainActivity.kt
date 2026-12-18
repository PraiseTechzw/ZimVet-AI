package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Vaccines
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Vaccines
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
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
import com.example.ui.components.LiquidGlassBackdrop
import com.example.ui.components.liquidGlassRimBrush
import com.example.ui.screens.DiagnoseScreen
import com.example.ui.screens.DiseaseGuideScreen
import com.example.ui.screens.FieldLogScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.PreventativeCareScreen
import com.example.ui.theme.ForestPrimary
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
    val haptics = LocalHapticFeedback.current

    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val diseases by viewModel.diseases.collectAsStateWithLifecycle()
    val caseLogs by viewModel.caseLogs.collectAsStateWithLifecycle()
    val draft by viewModel.draft.collectAsStateWithLifecycle()
    val diagnoseState by viewModel.diagnoseState.collectAsStateWithLifecycle()
    val carePlanState by viewModel.carePlanState.collectAsStateWithLifecycle()
    val isSyncingPending by viewModel.isSyncingPending.collectAsStateWithLifecycle()
    val pendingSyncCount = remember(caseLogs) { caseLogs.count { it.isPendingSync } }

    LaunchedEffect(viewModel) {
        viewModel.snackbarEvents.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    fun showFeedback(message: String) {
        viewModel.emitFeedback(message)
    }

    fun navigateToTab(route: String) {
        if (route != currentRoute) {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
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
        val bottomDockClearance = if (!useNavigationRail) 96.dp else 20.dp

        LiquidGlassBackdrop {
            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = {
                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier.padding(
                            bottom = if (!useNavigationRail) 86.dp else 8.dp
                        )
                    ) { data ->
                        Snackbar(
                            snackbarData = data,
                            shape = RoundedCornerShape(18.dp),
                            containerColor = MaterialTheme.colorScheme.inverseSurface.copy(alpha = 0.92f),
                            contentColor = MaterialTheme.colorScheme.inverseOnSurface
                        )
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useNavigationRail) {
                        LiquidGlassNavRail(
                            currentRoute = currentRoute,
                            savedCasesCount = caseLogs.size,
                            onSelectRoute = ::navigateToTab
                        )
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
                                bottomClearance = bottomDockClearance,
                                isSyncingPending = isSyncingPending,
                                onSyncPendingCases = viewModel::syncAllPendingCases,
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
                                bottomClearance = bottomDockClearance,
                                cachedGuideCount = diseases.size,
                                pendingSyncCount = pendingSyncCount,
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
                                bottomClearance = bottomDockClearance,
                                onStartTriageForSpecies = { species ->
                                    viewModel.selectSpecies(species)
                                    navigateToTab(ZimVetDestination.DIAGNOSE.route)
                                },
                                onCopySummary = ::showFeedback
                            )
                        }

                        composable(ZimVetDestination.CARE.route) {
                            PreventativeCareScreen(
                                isOnline = isOnline,
                                carePlanState = carePlanState,
                                bottomClearance = bottomDockClearance,
                                cachedGuideCount = diseases.size,
                                pendingSyncCount = pendingSyncCount,
                                onGeneratePlan = viewModel::generateCustomCarePlan,
                                onCopyPlan = ::showFeedback
                            )
                        }

                        composable(ZimVetDestination.CASES.route) {
                            FieldLogScreen(
                                caseLogs = caseLogs,
                                bottomClearance = bottomDockClearance,
                                isOnline = isOnline,
                                cachedDiseaseCount = diseases.size,
                                isSyncingPending = isSyncingPending,
                                onSyncAllPending = viewModel::syncAllPendingCases,
                                onSyncCaseWithAi = viewModel::syncSinglePendingCase,
                                onMarkCaseSynced = viewModel::markCaseSynced,
                                onOpenGuide = { navigateToTab(ZimVetDestination.GUIDE.route) },
                                onUpdateFollowUp = viewModel::updateCaseFollowUp,
                                onDeleteCase = viewModel::deleteCase,
                                onCopyCase = ::showFeedback,
                                onStartNewDiagnosis = { navigateToTab(ZimVetDestination.DIAGNOSE.route) }
                            )
                        }
                    }
                }
            }

            if (!useNavigationRail) {
                LiquidGlassNavBar(
                    currentRoute = currentRoute,
                    savedCasesCount = caseLogs.size,
                    onSelectRoute = ::navigateToTab,
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }
        }
    }
}

@Composable
private fun LiquidGlassNavRail(
    currentRoute: String,
    savedCasesCount: Int,
    onSelectRoute: (String) -> Unit
) {
    val darkTheme = isSystemInDarkTheme()
    val shape = RoundedCornerShape(28.dp)
    val dockFill = if (darkTheme) {
        Brush.verticalGradient(
            listOf(Color(0xFF1D2C26).copy(alpha = 0.84f), Color(0xFF101915).copy(alpha = 0.72f))
        )
    } else {
        Brush.verticalGradient(
            listOf(Color.White.copy(alpha = 0.86f), Color(0xFFF2F7F4).copy(alpha = 0.72f))
        )
    }

    Surface(
        modifier = Modifier
            .padding(start = 12.dp, top = 12.dp, bottom = 12.dp)
            .fillMaxHeight()
            .shadow(
                elevation = 14.dp,
                shape = shape,
                ambientColor = ForestPrimary.copy(alpha = 0.14f),
                spotColor = ForestPrimary.copy(alpha = 0.20f)
            ),
        shape = shape,
        color = Color.Transparent,
        border = BorderStroke(1.2.dp, liquidGlassRimBrush(darkTheme = darkTheme))
    ) {
        NavigationRail(
            containerColor = Color.Transparent,
            modifier = Modifier.background(dockFill)
        ) {
            Spacer(Modifier.height(14.dp))
            ZimVetDestination.entries.forEach { dest ->
                val selected = currentRoute == dest.route
                val label = stringResource(dest.labelRes)
                NavigationRailItem(
                    selected = selected,
                    onClick = { onSelectRoute(dest.route) },
                    icon = {
                        DestinationIconWithBadge(
                            dest = dest,
                            selected = selected,
                            label = label,
                            badgeCount = if (dest == ZimVetDestination.CASES) savedCasesCount else 0
                        )
                    },
                    label = { Text(label) },
                    colors = NavigationRailItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        selectedTextColor = MaterialTheme.colorScheme.primary,
                        indicatorColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.82f)
                    ),
                    modifier = Modifier.testTag("rail_${dest.route}")
                )
            }
        }
    }
}

@Composable
private fun LiquidGlassNavBar(
    currentRoute: String,
    savedCasesCount: Int,
    onSelectRoute: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val darkTheme = isSystemInDarkTheme()
    val destinations = ZimVetDestination.entries
    val selectedIndex = destinations.indexOfFirst { it.route == currentRoute }.coerceAtLeast(0)
    val dockShape = RoundedCornerShape(34.dp)

    val dockBrush = if (darkTheme) {
        Brush.linearGradient(
            colors = listOf(
                Color(0xFF1E2D27).copy(alpha = 0.86f),
                Color(0xFF111B17).copy(alpha = 0.74f)
            ),
            start = Offset(0f, 0f),
            end = Offset(900f, 200f)
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.84f),
                Color(0xFFF1F7F4).copy(alpha = 0.70f)
            ),
            start = Offset(0f, 0f),
            end = Offset(900f, 200f)
        )
    }

    val bubbleBrush = if (darkTheme) {
        Brush.linearGradient(
            colors = listOf(
                Color(0xFF28694D).copy(alpha = 0.85f),
                Color(0xFF184432).copy(alpha = 0.72f)
            )
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                Color(0xFFD9F3E4).copy(alpha = 0.94f),
                Color(0xFFBCE7D0).copy(alpha = 0.82f)
            )
        )
    }

    val bubbleBorder = if (darkTheme) {
        Color.White.copy(alpha = 0.28f)
    } else {
        Color.White.copy(alpha = 0.96f)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .shadow(
                    elevation = 18.dp,
                    shape = dockShape,
                    clip = false,
                    ambientColor = ForestPrimary.copy(alpha = if (darkTheme) 0.40f else 0.16f),
                    spotColor = ForestPrimary.copy(alpha = if (darkTheme) 0.48f else 0.24f)
                ),
            shape = dockShape,
            color = Color.Transparent,
            border = BorderStroke(
                width = 1.2.dp,
                brush = liquidGlassRimBrush(darkTheme = darkTheme)
            )
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(dockBrush, dockShape)
                    .padding(6.dp)
            ) {
                val tabWidth = maxWidth / destinations.size
                val indicatorOffset by animateDpAsState(
                    targetValue = tabWidth * selectedIndex,
                    animationSpec = spring(
                        dampingRatio = 0.78f,
                        stiffness = Spring.StiffnessMediumLow
                    ),
                    label = "liquid_pill_offset"
                )

                // Sliding liquid glass capsule behind active tab
                Box(
                    modifier = Modifier
                        .offset(x = indicatorOffset)
                        .width(tabWidth)
                        .height(56.dp)
                        .clip(RoundedCornerShape(28.dp))
                        .background(bubbleBrush)
                        .border(
                            width = 1.dp,
                            color = bubbleBorder,
                            shape = RoundedCornerShape(28.dp)
                        )
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    destinations.forEach { dest ->
                        val selected = currentRoute == dest.route
                        val label = stringResource(dest.labelRes)
                        val badgeCount = if (dest == ZimVetDestination.CASES) savedCasesCount else 0

                        val contentColor by animateColorAsState(
                            targetValue = if (selected) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            animationSpec = tween(200),
                            label = "nav_content_color"
                        )
                        val iconScale by animateFloatAsState(
                            targetValue = if (selected) 1.12f else 1f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMedium
                            ),
                            label = "nav_icon_scale"
                        )

                        val interaction = remember { MutableInteractionSource() }

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 56.dp)
                                .clip(RoundedCornerShape(28.dp))
                                .clickable(
                                    interactionSource = interaction,
                                    indication = null,
                                    onClick = { onSelectRoute(dest.route) }
                                )
                                .padding(horizontal = 4.dp, vertical = 7.dp)
                                .testTag("nav_${dest.route}"),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Box(modifier = Modifier.scale(iconScale)) {
                                DestinationIconWithBadge(
                                    dest = dest,
                                    selected = selected,
                                    label = label,
                                    tint = contentColor,
                                    badgeCount = badgeCount
                                )
                            }
                            Text(
                                text = label,
                                color = contentColor,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DestinationIconWithBadge(
    dest: ZimVetDestination,
    selected: Boolean,
    label: String,
    badgeCount: Int,
    tint: Color = Color.Unspecified
) {
    val iconContent: @Composable () -> Unit = {
        if (dest.customDrawableRes != null) {
            Icon(
                painter = painterResource(id = dest.customDrawableRes),
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(22.dp)
            )
        } else {
            Icon(
                imageVector = if (selected) dest.selectedIcon!! else dest.unselectedIcon!!,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(22.dp)
            )
        }
    }

    if (badgeCount > 0) {
        BadgedBox(
            badge = {
                Badge(
                    containerColor = MaterialTheme.colorScheme.secondary,
                    contentColor = MaterialTheme.colorScheme.onSecondary,
                    modifier = Modifier.clip(CircleShape)
                ) {
                    Text(
                        text = if (badgeCount > 9) "9+" else "$badgeCount",
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
        ) {
            iconContent()
        }
    } else {
        iconContent()
    }
}
