package com.example.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ListAlt
import androidx.compose.material.icons.automirrored.outlined.ListAlt
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.example.firebase.GoogleCredentialHelper
import com.example.ui.components.LiquidGlassBackground
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.AppContainer
import kotlinx.coroutines.launch
import com.example.domain.model.FeaturedRoutineCatalog
import com.example.domain.model.RoutineVersionType
import com.example.ui.adjustment.AdjustDayScreen
import com.example.ui.adaptivetools.DiscoverDareScreen
import com.example.ui.adaptivetools.MiniGamesScreen
import com.example.ui.adaptivetools.PriorityRescueScreen
import com.example.ui.adaptivetools.QuickSketchPadScreen
import com.example.ui.adaptivetools.WhatToDoScreen
import com.example.ui.auth.LoginScreen
import com.example.ui.auth.SignUpScreen
import com.example.ui.auth.WelcomeScreen
import com.example.ui.home.HomeScreen
import com.example.ui.minimum.MinimumEffortScreen
import com.example.ui.onboarding.OnboardingScreen
import com.example.ui.profile.ProfileScreen
import com.example.ui.progress.ProgressScreen
import com.example.ui.breakwheel.BreakWheelScreen
import com.example.ui.routine.FeaturedRoutineDetailsScreen
import com.example.ui.routine.RoutineDetailScreen
import com.example.ui.routine.RoutinesScreen
import com.example.ui.routinebuilder.RoutineBuilderScreen
import com.example.viewmodel.AdaptiveToolsViewModel
import com.example.viewmodel.AdjustmentViewModel
import com.example.viewmodel.AuthViewModel
import com.example.viewmodel.HomeViewModel
import com.example.viewmodel.ProfileViewModel
import com.example.viewmodel.ProgressViewModel
import com.example.viewmodel.RoutineBuilderViewModel
import com.example.viewmodel.RoutineViewModel

object Routes {
    const val WELCOME = "welcome"
    const val SIGN_UP = "sign_up"
    const val LOGIN = "login"
    const val ONBOARDING = "onboarding"
    const val HOME = "home"
    const val ROUTINES = "routines"
    const val PROGRESS = "progress"
    const val PROFILE = "profile"
    const val ROUTINE_BUILDER = "routine_builder"
    const val ROUTINE_DETAIL = "routine_detail/{routineId}"
    const val FEATURED_DETAILS = "featured_details/{featuredId}"
    const val ADJUST_DAY = "adjust_day"
    const val MINIMUM_EFFORT = "minimum_effort"
    const val BREAK_WHEEL = "break_wheel"
    const val PRIORITY_RESCUE = "priority_rescue"
    const val WHAT_TO_DO = "what_to_do"
    const val MINI_GAMES = "mini_games"
    const val QUICK_SKETCH = "quick_sketch"
    const val DISCOVER_DARE = "discover_dare"

    fun routineDetail(routineId: Long): String = "routine_detail/$routineId"
    fun featuredDetails(featuredId: String): String = "featured_details/$featuredId"
}

private data class TopLevelDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val topLevelDestinations = listOf(
    TopLevelDestination(Routes.HOME, "Home", Icons.Filled.Home, Icons.Outlined.Home),
    TopLevelDestination(Routes.ROUTINES, "Routines", Icons.AutoMirrored.Filled.ListAlt, Icons.AutoMirrored.Outlined.ListAlt),
    TopLevelDestination(Routes.PROGRESS, "Progress", Icons.Filled.Insights, Icons.Outlined.Insights),
    TopLevelDestination(Routes.PROFILE, "Profile", Icons.Filled.Person, Icons.Outlined.Person)
)

@Composable
fun AppNavigation(
    container: AppContainer,
    initialRoute: String,
    onVerifyBiometricNow: ((Boolean, String) -> Unit) -> Unit = { cb ->
        cb(false, "Biometric verification requires an active screen host.")
    }
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current

    val startDestination = remember { initialRoute }

    val showTopLevelChrome = currentRoute in topLevelDestinations.map { it.route }

    val authViewModel: AuthViewModel = viewModel(
        factory = AuthViewModel.Factory(container.authRepository)
    )
    val authUiState by authViewModel.uiState.collectAsStateWithLifecycle()

    val launchGoogleSignIn: () -> Unit = {
        if (authUiState.session.backendStatus.isGoogleSignInConfigured) {
            coroutineScope.launch {
                authViewModel.setGoogleSignInStarting()
                val attempt = GoogleCredentialHelper.signInInteractive(context)
                authViewModel.handleGoogleSignInAttempt(
                    attempt = attempt,
                    rememberMe = true
                ) {
                    navController.navigate(Routes.ONBOARDING) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            }
        } else {
            authViewModel.showGoogleConfigurationNotice()
        }
    }

    val homeViewModel: HomeViewModel = viewModel(
        factory = HomeViewModel.Factory(
            container.routineRepository,
            container.preferencesRepository,
            container.authRepository,
            container.routineTimerManager
        )
    )
    val routineViewModel: RoutineViewModel = viewModel(
        factory = RoutineViewModel.Factory(
            container.routineRepository,
            container.preferencesRepository,
            container.aiRepository,
            container.balanceChecker,
            container.routineTimerManager
        )
    )
    val builderViewModel: RoutineBuilderViewModel = viewModel(
        factory = RoutineBuilderViewModel.Factory(
            container.aiRepository,
            container.routineRepository,
            container.preferencesRepository
        )
    )
    val adjustmentViewModel: AdjustmentViewModel = viewModel(
        factory = AdjustmentViewModel.Factory(
            container.routineRepository,
            container.preferencesRepository,
            container.aiRepository,
            container.routineTimerManager
        )
    )
    val progressViewModel: ProgressViewModel = viewModel(
        factory = ProgressViewModel.Factory(
            container.routineRepository,
            container.dnaAnalyzer,
            container.aiRepository
        )
    )
    val profileViewModel: ProfileViewModel = viewModel(
        factory = ProfileViewModel.Factory(
            container.routineRepository,
            container.preferencesRepository,
            container.reminderScheduler,
            container.authRepository,
            container.aiRepository.isLiveGeminiEnabled
        )
    )
    val adaptiveToolsViewModel: AdaptiveToolsViewModel = viewModel(
        factory = AdaptiveToolsViewModel.Factory(
            container.routineRepository,
            container.preferencesRepository,
            container.aiRepository
        )
    )

    val navigateToTopLevel: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    LaunchedEffect(authUiState.infoMessage, currentRoute) {
        val msg = authUiState.infoMessage
        if (msg != null && currentRoute in setOf(Routes.ONBOARDING, Routes.HOME, Routes.PROFILE, Routes.WELCOME)) {
            snackbarHostState.showSnackbar(msg)
            authViewModel.clearMessages()
        }
    }

    var previouslyAuthenticated by remember {
        androidx.compose.runtime.mutableStateOf(authUiState.session.isAuthenticated)
    }
    LaunchedEffect(authUiState.session.isAuthenticated, authUiState.session.authMode) {
        if (previouslyAuthenticated && authUiState.session.authMode == com.example.auth.AuthMode.UNDECIDED) {
            if (currentRoute !in setOf(Routes.WELCOME, Routes.LOGIN, Routes.SIGN_UP)) {
                navController.navigate(Routes.WELCOME) {
                    popUpTo(0) { inclusive = true }
                }
            }
            val msg = authUiState.session.lastSyncMessage
            if (!msg.isNullOrBlank()) {
                snackbarHostState.showSnackbar(msg)
            }
        }
        previouslyAuthenticated = authUiState.session.isAuthenticated
    }

    val fullScreenRoutes = setOf(Routes.WELCOME, Routes.SIGN_UP, Routes.LOGIN, Routes.ONBOARDING)
    val isFullScreenEdgeToEdge = currentRoute in fullScreenRoutes ||
        (currentRoute == null && startDestination in fullScreenRoutes)

    LiquidGlassBackground {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 700.dp
            val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

            Scaffold(
                containerColor = Color.Transparent,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                contentWindowInsets = if (isFullScreenEdgeToEdge) WindowInsets(0, 0, 0, 0) else WindowInsets.safeDrawing,
                bottomBar = {
                    if (showTopLevelChrome && !useRail) {
                        androidx.compose.material3.NavigationBar(
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(
                                    width = 1.dp,
                                    color = if (isDark) Color(0xFF063B6A) else com.example.ui.theme.BorderIceBlue,
                                    shape = androidx.compose.ui.graphics.RectangleShape
                                ),
                            containerColor = if (isDark) Color(0xFF001D45) else com.example.ui.theme.SurfaceFrostedWhite,
                            tonalElevation = 0.dp
                        ) {
                            topLevelDestinations.forEach { dest ->
                                val selected = backStackEntry?.destination?.hierarchy?.any { it.route == dest.route } == true
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateToTopLevel(dest.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = dest.label
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = dest.label,
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    },
                                    colors = androidx.compose.material3.NavigationBarItemDefaults.colors(
                                        selectedIconColor = if (isDark) Color.White else com.example.ui.theme.OceanBluePrimary,
                                        selectedTextColor = if (isDark) Color(0xFFB5CDDA) else com.example.ui.theme.OceanBluePrimary,
                                        indicatorColor = if (isDark) Color(0xFF005E96) else Color(0xFFE3EFFA),
                                        unselectedIconColor = if (isDark) Color(0xFF6495AE) else com.example.ui.theme.IconMutedBlue,
                                        unselectedTextColor = if (isDark) Color(0xFF6495AE) else com.example.ui.theme.IconMutedBlue
                                    ),
                                    modifier = Modifier.testTag("nav_tab_${dest.route}")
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
                    if (showTopLevelChrome && useRail) {
                        NavigationRail(
                            containerColor = if (isDark) Color(0xDD001D45) else com.example.ui.theme.SurfaceFrostedWhite,
                            modifier = Modifier
                                .padding(12.dp)
                                .clip(RoundedCornerShape(24.dp))
                                .border(
                                    1.dp,
                                    if (isDark) Color(0xFF063B6A) else com.example.ui.theme.BorderIceBlue,
                                    RoundedCornerShape(24.dp)
                                )
                        ) {
                            topLevelDestinations.forEach { dest ->
                                val selected = backStackEntry?.destination?.hierarchy?.any { it.route == dest.route } == true
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateToTopLevel(dest.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = dest.label
                                        )
                                    },
                                    label = { Text(dest.label) },
                                    colors = androidx.compose.material3.NavigationRailItemDefaults.colors(
                                        selectedIconColor = if (isDark) Color.White else com.example.ui.theme.OceanBluePrimary,
                                        selectedTextColor = if (isDark) Color(0xFFB5CDDA) else com.example.ui.theme.OceanBluePrimary,
                                        indicatorColor = if (isDark) Color(0xFF005E96) else Color(0xFFE3EFFA),
                                        unselectedIconColor = if (isDark) Color(0xFF6495AE) else com.example.ui.theme.IconMutedBlue,
                                        unselectedTextColor = if (isDark) Color(0xFF6495AE) else com.example.ui.theme.IconMutedBlue
                                    )
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f)) {
                    NavHost(
                        navController = navController,
                        startDestination = startDestination,
                        enterTransition = { fadeIn(animationSpec = tween(300)) + slideInHorizontally(animationSpec = tween(300)) { it / 6 } },
                        exitTransition = { fadeOut(animationSpec = tween(250)) },
                        popEnterTransition = { fadeIn(animationSpec = tween(300)) },
                        popExitTransition = { fadeOut(animationSpec = tween(250)) + slideOutHorizontally(animationSpec = tween(250)) { it / 6 } }
                    ) {
                        composable(Routes.WELCOME) {
                            WelcomeScreen(
                                isLoading = authUiState.isLoading,
                                onGetStarted = {
                                    authViewModel.clearMessages()
                                    navController.navigate(Routes.SIGN_UP)
                                },
                                onExploreAsGuest = {
                                    authViewModel.exploreAsGuest {
                                        navController.navigate(Routes.HOME) {
                                            popUpTo(Routes.WELCOME) { inclusive = true }
                                        }
                                    }
                                },
                                onLogInClick = {
                                    authViewModel.clearMessages()
                                    navController.navigate(Routes.LOGIN)
                                }
                            )
                        }

                        composable(Routes.SIGN_UP) {
                            SignUpScreen(
                                uiState = authUiState,
                                onBack = {
                                    authViewModel.cancelRegistrationVerification()
                                    authViewModel.clearMessages()
                                    if (!navController.popBackStack()) {
                                        navController.navigate(Routes.WELCOME) {
                                            popUpTo(0) { inclusive = true }
                                        }
                                    }
                                },
                                onSignUp = { fullName, email, password, confirmPassword, rememberMe ->
                                    authViewModel.startEmailVerificationRegistration(
                                        fullName = fullName,
                                        email = email,
                                        password = password,
                                        confirmPassword = confirmPassword,
                                        rememberMe = rememberMe
                                    )
                                },
                                onConfirmRegistrationCode = { code ->
                                    authViewModel.confirmRegistrationEmailCode(code) {
                                        navController.navigate(Routes.ONBOARDING) {
                                            popUpTo(0) { inclusive = true }
                                        }
                                    }
                                },
                                onResendRegistrationCode = authViewModel::resendRegistrationEmailCode,
                                onCancelRegistrationVerification = authViewModel::cancelRegistrationVerification,
                                onContinueWithGoogle = launchGoogleSignIn,
                                onDismissGoogleDialog = authViewModel::dismissGoogleConfigurationNotice,
                                onGoToLogin = {
                                    authViewModel.cancelRegistrationVerification()
                                    authViewModel.clearMessages()
                                    navController.navigate(Routes.LOGIN) {
                                        popUpTo(Routes.SIGN_UP) { inclusive = true }
                                    }
                                }
                            )
                        }

                        composable(Routes.LOGIN) {
                            LoginScreen(
                                uiState = authUiState,
                                onBack = {
                                    authViewModel.clearMessages()
                                    if (!navController.popBackStack()) {
                                        navController.navigate(Routes.WELCOME) {
                                            popUpTo(0) { inclusive = true }
                                        }
                                    }
                                },
                                onLogin = { email, password, rememberMe ->
                                    authViewModel.login(email, password, rememberMe) {
                                        navController.navigate(Routes.ONBOARDING) {
                                            popUpTo(0) { inclusive = true }
                                        }
                                    }
                                },
                                onContinueWithGoogle = launchGoogleSignIn,
                                onDismissGoogleDialog = authViewModel::dismissGoogleConfigurationNotice,
                                onVerifyForgotEmail = authViewModel::startForgotPasswordCheck,
                                onCompleteForgotPasswordReset = authViewModel::completePasswordReset,
                                onClearForgotPasswordState = authViewModel::clearForgotPasswordState,
                                onGoToSignUp = {
                                    authViewModel.clearMessages()
                                    navController.navigate(Routes.SIGN_UP) {
                                        popUpTo(Routes.LOGIN) { inclusive = true }
                                    }
                                },
                                onContinueAsGuest = {
                                    authViewModel.exploreAsGuest {
                                        navController.navigate(Routes.HOME) {
                                            popUpTo(0) { inclusive = true }
                                        }
                                    }
                                }
                            )
                        }

                        composable(Routes.ONBOARDING) {
                            val profileState by profileViewModel.uiState.collectAsStateWithLifecycle()
                            OnboardingScreen(
                                initialPrefs = profileState.preferences,
                                initialName = profileState.profile?.displayName?.ifBlank { null }
                                    ?: authUiState.session.currentUser?.fullName.orEmpty(),
                                initialGoal = profileState.profile?.primaryGoal.orEmpty(),
                                onGetStarted = { name, currentFocus, quickGoalFocus, goal, startTime, endTime, energy, minutes ->
                                    profileViewModel.saveOnboarding(
                                        displayName = name,
                                        primaryGoal = goal,
                                        energyLevel = energy,
                                        availableMinutes = minutes,
                                        currentFocus = currentFocus,
                                        quickGoalFocus = quickGoalFocus,
                                        usualStartTime = startTime,
                                        usualEndTime = endTime
                                    )
                                    navController.navigate(Routes.HOME) {
                                        popUpTo(Routes.ONBOARDING) { inclusive = true }
                                    }
                                }
                            )
                        }

                        composable(Routes.HOME) {
                            val homeState by homeViewModel.uiState.collectAsStateWithLifecycle()
                            HomeScreen(
                                uiState = homeState,
                                onAdjustMyDay = { navController.navigate(Routes.ADJUST_DAY) },
                                onOpenPriorityRescue = { navController.navigate(Routes.PRIORITY_RESCUE) },
                                onOpenWhatToDo = { navController.navigate(Routes.WHAT_TO_DO) },
                                onOpenBreakWheel = { navController.navigate(Routes.BREAK_WHEEL) },
                                onOpenDiscoverDare = { navController.navigate(Routes.DISCOVER_DARE) },
                                onOpenMinimumMode = { navController.navigate(Routes.MINIMUM_EFFORT) },
                                onOpenProgress = { navigateToTopLevel(Routes.PROGRESS) },
                                onOpenProfile = { navigateToTopLevel(Routes.PROFILE) },
                                onOpenRoutinesTab = { navigateToTopLevel(Routes.ROUTINES) },
                                onOpenBuilder = { navController.navigate(Routes.ROUTINE_BUILDER) },
                                onOpenRoutineDetail = { id -> navController.navigate(Routes.routineDetail(id)) },
                                onOpenFeaturedDetails = { featuredId ->
                                    routineViewModel.selectFeaturedRoutine(featuredId)
                                    navController.navigate(Routes.featuredDetails(featuredId))
                                },
                                onToggleComplete = homeViewModel::toggleActivityCompleted,
                                onSkipActivity = homeViewModel::skipActivity,
                                onStartGuidedRoutine = homeViewModel::startGuidedRoutineSession,
                                onToggleGuidedTimerPause = homeViewModel::toggleGuidedTimerPause,
                                onCompleteGuidedStep = homeViewModel::completeGuidedStep,
                                onCheckTimerExpired = homeViewModel::checkTimerExpired,
                                onChangeEnergy = homeViewModel::setEnergyLevel,
                                onChangeAvailableMinutes = homeViewModel::setAvailableMinutes,
                                onSwitchVersion = homeViewModel::switchActiveVersion,
                                onResetToday = homeViewModel::resetTodayRoutine,
                                onSaveRealityCheck = homeViewModel::saveRealityCheck,
                                onSelectTheme = profileViewModel::setThemeMode,
                                onToggleReminders = profileViewModel::setRemindersEnabled,
                                onSelectReminderTime = profileViewModel::setReminderTime,
                                onToggleActivityReminders = profileViewModel::setActivityRemindersEnabled,
                                onSendTestNotification = profileViewModel::sendTestNotification,
                                onCreateAccountClick = {
                                    authViewModel.clearMessages()
                                    navController.navigate(Routes.SIGN_UP)
                                },
                                onDismissAccountReminder = homeViewModel::dismissAccountReminder
                            )
                        }

                        composable(Routes.ROUTINES) {
                            val libraryState by routineViewModel.libraryUiState.collectAsStateWithLifecycle()
                            RoutinesScreen(
                                uiState = libraryState,
                                onSelectFilter = routineViewModel::selectRoutinesFilter,
                                onSelectFeatured = routineViewModel::selectFeaturedRoutine,
                                onOpenFeaturedDetails = { featuredId ->
                                    routineViewModel.selectFeaturedRoutine(featuredId)
                                    navController.navigate(Routes.featuredDetails(featuredId))
                                },
                                onAddFeaturedTemplate = { template ->
                                    routineViewModel.addOrStartFeaturedTemplate(template, startImmediately = false)
                                },
                                onStartFeaturedTemplate = { template ->
                                    routineViewModel.addOrStartFeaturedTemplate(template, startImmediately = true) { newId ->
                                        navController.navigate(Routes.routineDetail(newId))
                                    }
                                },
                                onAddSuggestedRoutine = { suggestion ->
                                    routineViewModel.addOrStartSuggestedRoutine(suggestion, startImmediately = false)
                                },
                                onStartSuggestedRoutine = { suggestion ->
                                    routineViewModel.addOrStartSuggestedRoutine(suggestion, startImmediately = true) { newId ->
                                        navController.navigate(Routes.routineDetail(newId))
                                    }
                                },
                                onOpenRoutine = { id -> navController.navigate(Routes.routineDetail(id)) },
                                onSetActiveToday = routineViewModel::setActiveToday,
                                onDeleteRoutine = routineViewModel::deleteRoutine,
                                onOpenAiBuilder = { navController.navigate(Routes.ROUTINE_BUILDER) },
                                onDismissFeedback = routineViewModel::dismissActionFeedback
                            )
                        }

                        composable(
                            route = Routes.FEATURED_DETAILS,
                            arguments = listOf(navArgument("featuredId") { type = NavType.StringType })
                        ) { entry ->
                            val featuredId = entry.arguments?.getString("featuredId")
                                ?: FeaturedRoutineCatalog.featuredRoutines.first().id
                            val libraryState by routineViewModel.libraryUiState.collectAsStateWithLifecycle()
                            val featured = remember(featuredId) {
                                FeaturedRoutineCatalog.findById(featuredId)
                            }
                            FeaturedRoutineDetailsScreen(
                                featured = featured,
                                existingTitlesLower = libraryState.existingRoutineTitlesLower,
                                actionFeedback = libraryState.actionFeedback,
                                onBack = { navController.popBackStack() },
                                onAddFeaturedRoutine = { template ->
                                    routineViewModel.addOrStartFeaturedTemplate(template, startImmediately = false)
                                },
                                onStartFeaturedRoutine = { template ->
                                    routineViewModel.addOrStartFeaturedTemplate(template, startImmediately = true) { newId ->
                                        navController.navigate(Routes.routineDetail(newId))
                                    }
                                },
                                onAddSuggestedRoutine = { suggestion ->
                                    routineViewModel.addOrStartSuggestedRoutine(suggestion, startImmediately = false)
                                },
                                onStartSuggestedRoutine = { suggestion ->
                                    routineViewModel.addOrStartSuggestedRoutine(suggestion, startImmediately = true) { newId ->
                                        navController.navigate(Routes.routineDetail(newId))
                                    }
                                },
                                onOpenRoutineById = { id ->
                                    navController.navigate(Routes.routineDetail(id))
                                },
                                onDismissFeedback = routineViewModel::dismissActionFeedback
                            )
                        }

                        composable(Routes.ROUTINE_BUILDER) {
                            val builderState by builderViewModel.uiState.collectAsStateWithLifecycle()
                            RoutineBuilderScreen(
                                uiState = builderState,
                                onBack = { navController.popBackStack() },
                                onRoutineNameChange = builderViewModel::updateRoutineName,
                                onGoalsChange = builderViewModel::updateGoals,
                                onStartTimeChange = builderViewModel::updateStartTime,
                                onEndTimeChange = builderViewModel::updateEndTime,
                                onTargetDurationChange = builderViewModel::updateTargetDuration,
                                onPreferredActivitiesChange = builderViewModel::updatePreferredActivities,
                                onCommitmentsChange = builderViewModel::updateCommitments,
                                onToggleCategory = builderViewModel::toggleCategory,
                                onToggleDay = builderViewModel::toggleDay,
                                onSelectEnergy = builderViewModel::updateEnergyLevel,
                                onGenerate = builderViewModel::generateRoutine,
                                onUpdateActivity = builderViewModel::updateReviewActivity,
                                onRemoveActivity = builderViewModel::removeReviewActivity,
                                onSaveRoutine = { builderViewModel.saveReviewedRoutine(setAsActiveToday = true) },
                                onRoutineSavedNavigate = { newId ->
                                    builderViewModel.clearSavedNavigationFlag()
                                    navController.navigate(Routes.routineDetail(newId)) {
                                        popUpTo(Routes.ROUTINE_BUILDER) { inclusive = true }
                                    }
                                }
                            )
                        }

                        composable(
                            route = Routes.ROUTINE_DETAIL,
                            arguments = listOf(navArgument("routineId") { type = NavType.LongType })
                        ) { entry ->
                            val routineId = entry.arguments?.getLong("routineId") ?: return@composable
                            val detailFlow = remember(routineId) {
                                routineViewModel.observeRoutineDetail(routineId)
                            }
                            val detailState by detailFlow.collectAsStateWithLifecycle()
                            RoutineDetailScreen(
                                uiState = detailState,
                                onBack = { navController.popBackStack() },
                                onStartRoutine = { routineViewModel.startRoutineSession(routineId) },
                                onToggleTimerPause = routineViewModel::toggleRoutineTimerPause,
                                onCompleteStep = routineViewModel::completeStepAndAdvance,
                                onCheckTimerExpired = routineViewModel::checkTimerExpired,
                                onEditRoutineMeta = { name, goal, start, end ->
                                    routineViewModel.updateRoutineMeta(routineId, name, goal, start, end)
                                },
                                onSelectVersion = { ver ->
                                    routineViewModel.selectVersionTab(routineId, ver, makeActive = true)
                                },
                                onToggleComplete = routineViewModel::toggleComplete,
                                onSkip = routineViewModel::skipActivity,
                                onMoveActivity = { actId, up ->
                                    routineViewModel.moveActivity(routineId, detailState.selectedVersion, actId, up)
                                },
                                onEditActivity = routineViewModel::updateActivityDetails,
                                onAddActivity = { title, cat, pri, dur, instr ->
                                    routineViewModel.addActivityToVersion(
                                        routineId = routineId,
                                        version = detailState.selectedVersion,
                                        title = title,
                                        category = cat,
                                        priority = pri,
                                        durationMinutes = dur,
                                        instructions = instr,
                                        existingActivities = detailState.activities
                                    )
                                },
                                onDeleteActivity = routineViewModel::deleteActivity,
                                onRequestSmartSwap = { act ->
                                    routineViewModel.requestSmartSwap(act, detailState.energyLevel)
                                },
                                onApplySmartSwap = routineViewModel::applySmartSwap,
                                onDismissSwap = { routineViewModel.dismissSwap(routineId) },
                                onRunWhatIf = { mins ->
                                    routineViewModel.runWhatIfSimulation(
                                        routineId = routineId,
                                        routineName = detailState.routineDetails?.routine?.name ?: "Routine",
                                        availableMinutes = mins,
                                        energy = detailState.energyLevel,
                                        activities = detailState.activities
                                    )
                                },
                                onApplySimulation = {
                                    routineViewModel.applySimulationToRoutine(routineId, RoutineVersionType.SHORTER)
                                },
                                onDismissSimulation = { routineViewModel.dismissSimulation(routineId) }
                            )
                        }

                        composable(Routes.ADJUST_DAY) {
                            val adjState by adjustmentViewModel.uiState.collectAsStateWithLifecycle()
                            AdjustDayScreen(
                                uiState = adjState,
                                onBack = {
                                    adjustmentViewModel.rejectAdjustedRoutine()
                                    navController.popBackStack()
                                },
                                onSelectReason = adjustmentViewModel::selectReason,
                                onSituationDescriptionChange = adjustmentViewModel::updateSituationDescription,
                                onRemainingMinutesChange = adjustmentViewModel::setRemainingMinutes,
                                onSelectEnergy = adjustmentViewModel::selectEnergy,
                                onGenerateAdjustment = adjustmentViewModel::generateAdjustment,
                                onAcceptAdjustment = adjustmentViewModel::acceptAdjustedRoutine,
                                onRejectAdjustment = {
                                    adjustmentViewModel.rejectAdjustedRoutine()
                                    navController.popBackStack()
                                }
                            )
                        }

                        composable(Routes.MINIMUM_EFFORT) {
                            val minState by adjustmentViewModel.uiState.collectAsStateWithLifecycle()
                            MinimumEffortScreen(
                                uiState = minState,
                                onBack = { navController.popBackStack() },
                                onPrepareMinimumPlan = { forceRefresh ->
                                    adjustmentViewModel.prepareMinimumEffortPlan(forceRefresh)
                                },
                                onStartMinimumRoutine = adjustmentViewModel::startMinimumRoutine,
                                onStartOrResumeStep = adjustmentViewModel::startOrResumeActiveMinimumStep,
                                onToggleTimerPause = adjustmentViewModel::toggleMinimumTimerPause,
                                onCompleteStep = adjustmentViewModel::completeMinimumStepAndAdvance,
                                onCheckTimerExpired = adjustmentViewModel::checkMinimumTimerExpired,
                                onToggleMinimumComplete = adjustmentViewModel::completeMinimumActivity,
                                onOpenRoutineDetails = { routineId ->
                                    routineViewModel.clearVersionOverride(routineId)
                                    navController.navigate(Routes.routineDetail(routineId))
                                },
                                onGoHome = {
                                    navigateToTopLevel(Routes.HOME)
                                }
                            )
                        }

                        composable(Routes.BREAK_WHEEL) {
                            val toolsState by adaptiveToolsViewModel.uiState.collectAsStateWithLifecycle()
                            BreakWheelScreen(
                                uiState = toolsState,
                                onBack = { navController.popBackStack() },
                                onLoadCategory = adaptiveToolsViewModel::loadBreakCategory,
                                onOpenQuickSketchPad = { navController.navigate(Routes.QUICK_SKETCH) },
                                onOpenMiniGames = { navController.navigate(Routes.MINI_GAMES) }
                            )
                        }

                        composable(Routes.PRIORITY_RESCUE) {
                            val toolsState by adaptiveToolsViewModel.uiState.collectAsStateWithLifecycle()
                            PriorityRescueScreen(
                                uiState = toolsState,
                                onBack = { navController.popBackStack() },
                                onMinutesChange = adaptiveToolsViewModel::updateRescueMinutes,
                                onMinutesPreset = adaptiveToolsViewModel::setRescueMinutesPreset,
                                onCustomTasksChange = adaptiveToolsViewModel::updateRescueCustomTasks,
                                onRescueClick = adaptiveToolsViewModel::runPriorityRescue,
                                onStartTask = adaptiveToolsViewModel::startRescueTask,
                                onMarkCompleted = adaptiveToolsViewModel::markRescueTaskCompleted,
                                onToggleTimerPause = adaptiveToolsViewModel::toggleRescueTimerPause,
                                onStopTimer = adaptiveToolsViewModel::stopRescueTimer
                            )
                        }

                        composable(Routes.WHAT_TO_DO) {
                            val toolsState by adaptiveToolsViewModel.uiState.collectAsStateWithLifecycle()
                            WhatToDoScreen(
                                uiState = toolsState,
                                onBack = { navController.popBackStack() },
                                onMinutesChange = adaptiveToolsViewModel::updateWhatToDoMinutes,
                                onMinutesPreset = adaptiveToolsViewModel::setWhatToDoMinutesPreset,
                                onSelectPreference = adaptiveToolsViewModel::selectWhatToDoPreference,
                                onSuggestClick = { adaptiveToolsViewModel.generateWhatToDoSuggestions(tryAnother = false) },
                                onTryAnotherClick = { adaptiveToolsViewModel.generateWhatToDoSuggestions(tryAnother = true) },
                                onStartActivity = adaptiveToolsViewModel::startWhatToDoActivity,
                                onToggleTimerPause = adaptiveToolsViewModel::toggleWhatToDoTimerPause,
                                onStopTimer = adaptiveToolsViewModel::stopWhatToDoTimer
                            )
                        }

                        composable(Routes.MINI_GAMES) {
                            val toolsState by adaptiveToolsViewModel.uiState.collectAsStateWithLifecycle()
                            MiniGamesScreen(
                                uiState = toolsState,
                                onBack = { navController.popBackStack() },
                                onRecordCalmTapScore = adaptiveToolsViewModel::recordCalmTapScore,
                                onRecordMemoryEchoLevel = adaptiveToolsViewModel::recordMemoryEchoLevel
                            )
                        }

                        composable(Routes.QUICK_SKETCH) {
                            val toolsState by adaptiveToolsViewModel.uiState.collectAsStateWithLifecycle()
                            QuickSketchPadScreen(
                                uiState = toolsState,
                                onBack = { navController.popBackStack() },
                                onEnsurePromptLoaded = adaptiveToolsViewModel::ensureSketchPromptLoaded,
                                onNewPrompt = adaptiveToolsViewModel::generateNewSketchPrompt
                            )
                        }

                        composable(Routes.DISCOVER_DARE) {
                            val toolsState by adaptiveToolsViewModel.uiState.collectAsStateWithLifecycle()
                            DiscoverDareScreen(
                                uiState = toolsState,
                                onBack = { navController.popBackStack() },
                                onEnsureLoaded = adaptiveToolsViewModel::ensureDiscoverDareLoaded,
                                onSelectMode = adaptiveToolsViewModel::selectDiscoverDareMode,
                                onGenerateDiscover = adaptiveToolsViewModel::generateDiscover,
                                onGenerateDare = adaptiveToolsViewModel::generateDare,
                                onCompleteDare = adaptiveToolsViewModel::markDareCompleted
                            )
                        }

                        composable(Routes.PROGRESS) {
                            val progState by progressViewModel.uiState.collectAsStateWithLifecycle()
                            ProgressScreen(
                                uiState = progState,
                                onRefreshDnaAi = progressViewModel::refreshAiDnaRecommendations,
                                onCreateExperiment = progressViewModel::createExperiment,
                                onUpdateExperimentStatus = progressViewModel::updateExperimentStatus,
                                onSwitchExperimentVersion = progressViewModel::switchExperimentVersion,
                                onLogExperimentDay = progressViewModel::logExperimentDay
                            )
                        }

                        composable(Routes.PROFILE) {
                            val profState by profileViewModel.uiState.collectAsStateWithLifecycle()
                            ProfileScreen(
                                uiState = profState,
                                onSaveProfile = profileViewModel::updateProfile,
                                onSelectTheme = profileViewModel::setThemeMode,
                                onSelectEnergy = profileViewModel::setEnergyLevel,
                                onToggleReminders = profileViewModel::setRemindersEnabled,
                                onSelectReminderTime = profileViewModel::setReminderTime,
                                onToggleActivityReminders = profileViewModel::setActivityRemindersEnabled,
                                onToggleAutoMinimum = profileViewModel::setAutoSuggestMinimumMode,
                                onSendTestNotification = profileViewModel::sendTestNotification,
                                onAddLifeRule = profileViewModel::addLifeRule,
                                onToggleLifeRule = profileViewModel::toggleLifeRule,
                                onDeleteLifeRule = profileViewModel::deleteLifeRule,
                                onCreateAccountClick = {
                                    authViewModel.clearMessages()
                                    navController.navigate(Routes.SIGN_UP)
                                },
                                onLoginClick = {
                                    authViewModel.clearMessages()
                                    navController.navigate(Routes.LOGIN)
                                },
                                onLogoutClick = {
                                    authViewModel.logout {
                                        navController.navigate(Routes.WELCOME) {
                                            popUpTo(0) { inclusive = true }
                                        }
                                    }
                                },
                                onSyncNowClick = profileViewModel::syncAccountNow,
                                onUpdateRememberMe = profileViewModel::updateRememberMe,
                                onChangePassword = profileViewModel::changePassword,
                                onClearAccountFeedback = profileViewModel::clearAccountFeedback,
                                onSetAppLockEnabled = profileViewModel::setAppLockEnabled,
                                onSetAppLockTimeout = profileViewModel::setAppLockTimeout,
                                onSetBiometricPreferred = profileViewModel::setBiometricPreferred,
                                onVerifyBiometricNow = onVerifyBiometricNow,
                                onSetSecurityAlertsEnabled = profileViewModel::setSecurityAlertsEnabled,
                                onSetAnalyticsSharingEnabled = profileViewModel::setAnalyticsSharingEnabled,
                                onRevokeSession = { sessionId ->
                                    profileViewModel.revokeSession(sessionId) {
                                        navController.navigate(Routes.WELCOME) {
                                            popUpTo(0) { inclusive = true }
                                        }
                                    }
                                },
                                onLogoutAllDevices = {
                                    profileViewModel.logoutAllDevices {
                                        navController.navigate(Routes.WELCOME) {
                                            popUpTo(0) { inclusive = true }
                                        }
                                    }
                                },
                                onPreparePersonalDataExport = profileViewModel::preparePersonalDataExport,
                                onClearLocalData = { profileViewModel.clearLocalGuestData() },
                                onDeleteAccount = { password ->
                                    profileViewModel.deleteActiveAccount(password) {
                                        navController.navigate(Routes.WELCOME) {
                                            popUpTo(0) { inclusive = true }
                                        }
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
}
