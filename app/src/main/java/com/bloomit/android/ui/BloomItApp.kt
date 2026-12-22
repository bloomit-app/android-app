package com.bloomit.android.ui

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.bloomit.android.R
import com.bloomit.android.data.AppContainer
import com.bloomit.android.data.model.AppState
import com.bloomit.android.data.model.Habit
import com.bloomit.android.data.repository.BloomItActions
import com.bloomit.android.ui.components.BottomNavBar
import com.bloomit.android.ui.components.LocalSnackbarHostState
import com.bloomit.android.ui.components.StatusBarIcons
import com.bloomit.android.ui.navigation.MainTab
import com.bloomit.android.ui.navigation.Routes
import com.bloomit.android.ui.navigation.accentColorFor
import com.bloomit.android.ui.navigation.bottomNavItems
import com.bloomit.android.ui.screen.auth.AuthScreen
import com.bloomit.android.ui.screen.habits.HabitsScreen
import com.bloomit.android.ui.screen.history.HistoryScreen
import com.bloomit.android.ui.screen.home.HomeScreen
import com.bloomit.android.ui.screen.onboarding.OnboardingScreen
import com.bloomit.android.ui.screen.premium.PremiumTabPage
import com.bloomit.android.ui.screen.premium.PremiumWelcomeOverlay
import com.bloomit.android.ui.screen.profile.AccountHandlers
import com.bloomit.android.ui.screen.profile.ProfileEditScreen
import com.bloomit.android.ui.screen.profile.ProfileScreen
import com.bloomit.android.ui.screen.stats.HabitStatsScreen
import com.bloomit.android.ui.screen.stats.HydrationStatsScreen
import com.bloomit.android.ui.screen.stats.StatsScreen
import com.bloomit.android.ui.screen.stats.StepsStatsScreen
import com.bloomit.android.ui.screen.wellness.BreathingScreen
import com.bloomit.android.ui.screen.wellness.DuoHandlers
import com.bloomit.android.ui.theme.AppTheme
import com.bloomit.android.ui.theme.BloomItTheme
import com.bloomit.android.ui.tree.rememberDayPeriod
import com.bloomit.android.ui.tree.sky
import kotlinx.coroutines.launch

/** Root of the interface: first setup, sign in, then the tabs and the screens above them */

// Actions of the app icon shortcuts and of the widgets
object LaunchActions {
    const val ADD_WATER = "com.bloomit.android.action.ADD_WATER"
    const val OPEN_STATS = "com.bloomit.android.action.OPEN_STATS"
}

private enum class RootScreen { SETUP, SETUP_SIGN_IN, MAIN }

@Composable
fun BloomItApp(
    launchAction: String? = null,
    onLaunchActionHandled: () -> Unit = {},
) {
    BloomItTheme {
        val viewModel: MainViewModel = viewModel()
        val state by viewModel.state.collectAsStateWithLifecycle()
        var signInFromSetup by rememberSaveable { mutableStateOf(false) }
        val screen = when {
            state.onboardingDone -> RootScreen.MAIN
            signInFromSetup -> RootScreen.SETUP_SIGN_IN
            else -> RootScreen.SETUP
        }

        Crossfade(targetState = screen, animationSpec = tween(500), label = "root") { target ->
            when (target) {
                RootScreen.MAIN -> MainScaffold(
                    state = state,
                    viewModel = viewModel,
                    launchAction = launchAction,
                    onLaunchActionHandled = onLaunchActionHandled,
                )
                RootScreen.SETUP_SIGN_IN -> AuthScreen(
                    onClose = { signInFromSetup = false },
                    skipLabel = stringResource(R.string.auth_skip),
                )
                RootScreen.SETUP -> OnboardingScreen(
                    onSignIn = { signInFromSetup = true },
                    knownName = if (state.isSignedIn) state.userName else "",
                )
            }
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
private fun MainScaffold(
    state: AppState,
    viewModel: MainViewModel,
    launchAction: String?,
    onLaunchActionHandled: () -> Unit,
) {
    val actions: BloomItActions = viewModel
    val context = LocalContext.current
    val syncStatus by viewModel.syncStatus.collectAsStateWithLifecycle()
    val busy by viewModel.busy.collectAsStateWithLifecycle()
    val offers by viewModel.offers.collectAsStateWithLifecycle()
    val prices = offers.mapValues { it.value.price }
    val period = rememberDayPeriod()
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val route = backStackEntry?.destination?.route ?: Routes.TABS
    val routeHabit = backStackEntry?.arguments?.getString(Routes.HABIT_ARG)?.let { name ->
        Habit.entries.firstOrNull { it.name == name }
    }
    val pagerState = rememberPagerState(pageCount = { MainTab.entries.size })
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val currentTab = if (route == Routes.TABS) MainTab.entries[pagerState.currentPage] else Routes.tabFor(route)

    fun openTab(tab: MainTab) {
        if (route != Routes.TABS) navController.popBackStack(Routes.TABS, inclusive = false)
        scope.launch { pagerState.animateScrollToPage(tab.ordinal) }
    }

    fun openHabit(habit: Habit) {
        if (state.isAvailable(habit)) navController.navigate(Routes.habitStats(habit)) else openTab(MainTab.PREMIUM)
    }

    // Party when Premium starts: the offer page goes away and the Premium space appears
    var wasPremium by remember { mutableStateOf(state.isPremium) }
    var welcomeTrigger by remember { mutableIntStateOf(0) }
    LaunchedEffect(state.isPremium) {
        if (state.isPremium && !wasPremium) welcomeTrigger++
        wasPremium = state.isPremium
    }

    val waterAddedMessage = stringResource(R.string.message_water_added)
    LaunchedEffect(launchAction) {
        when (launchAction) {
            LaunchActions.ADD_WATER -> {
                actions.addToHabit(Habit.WATER, 0.25f)
                snackbarHostState.showSnackbar(waterAddedMessage)
            }
            LaunchActions.OPEN_STATS -> openTab(MainTab.STATS)
        }
        if (launchAction != null) onLaunchActionHandled()
    }

    // Back from another tab goes to home before leaving the app
    BackHandler(enabled = route == Routes.TABS && pagerState.currentPage != MainTab.HOME.ordinal) {
        scope.launch { pagerState.animateScrollToPage(MainTab.HOME.ordinal) }
    }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { message -> snackbarHostState.showSnackbar(context.getString(message)) }
    }

    // Steps: the permission is asked once on the first visit, then a card on home offers it again
    var stepsGranted by remember { mutableStateOf(AppContainer.stepCounter.hasPermission()) }
    var stepsAsked by rememberSaveable { mutableStateOf(false) }
    val stepsPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        stepsGranted = granted
        if (granted) AppContainer.stepCounter.startLive()
    }
    fun askSteps() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) stepsPermission.launch(Manifest.permission.ACTIVITY_RECOGNITION)
    }
    LaunchedEffect(Unit) {
        if (!stepsGranted && !stepsAsked && AppContainer.stepCounter.isAvailable) {
            stepsAsked = true
            askSteps()
        }
    }

    val healthPermission = rememberLauncherForActivityResult(AppContainer.healthConnect.permissionContract()) { granted ->
        val allowed = granted.containsAll(AppContainer.healthConnect.permissions)
        actions.setHealthConnectEnabled(allowed)
        if (allowed) scope.launch { AppContainer.healthConnect.importToday() }
    }

    val openAuth = { navController.navigate(Routes.AUTH) }
    val duoHandlers = remember(viewModel) {
        DuoHandlers(
            onCreateInvite = viewModel::createInvite,
            onCancelInvite = viewModel::cancelInvite,
            onJoin = viewModel::joinDuo,
            onLeave = viewModel::leaveDuo,
            onSignIn = { navController.navigate(Routes.AUTH) },
        )
    }
    val accountHandlers = remember(viewModel) {
        AccountHandlers(
            onSignIn = { navController.navigate(Routes.AUTH) },
            onSignOut = viewModel::signOut,
            onDeleteAccount = viewModel::deleteAccount,
            onSyncNow = viewModel::syncNow,
            onEnableHealthConnect = { healthPermission.launch(AppContainer.healthConnect.permissions) },
            onDisableHealthConnect = { actions.setHealthConnectEnabled(false) },
        )
    }

    val homeVisible = route == Routes.TABS && currentTab == MainTab.HOME
    StatusBarIcons(
        darkIcons = route == Routes.BREATHING || (homeVisible && !period.sky().isDark),
    )

    CompositionLocalProvider(LocalSnackbarHostState provides snackbarHostState) {
        Box(modifier = Modifier.fillMaxSize()) {
            Scaffold(
                containerColor = AppTheme.colors.background,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                snackbarHost = { SnackbarHost(snackbarHostState) },
                bottomBar = {
                    AnimatedVisibility(
                        visible = Routes.showsBottomBar(route),
                        enter = slideInVertically { it },
                        exit = slideOutVertically { it },
                    ) {
                        BottomNavBar(
                            items = bottomNavItems(state.isPremium),
                            selectedIndex = currentTab.ordinal,
                            onItemClick = { index -> openTab(MainTab.entries[index]) },
                            accentColor = accentColorFor(route, routeHabit),
                        )
                    }
                },
            ) { innerPadding ->
                NavHost(
                    navController = navController,
                    startDestination = Routes.TABS,
                    modifier = Modifier.padding(innerPadding),
                    enterTransition = { fadeIn(tween(220)) + slideInHorizontally(tween(260)) { it / 6 } },
                    exitTransition = { fadeOut(tween(160)) },
                    popEnterTransition = { fadeIn(tween(220)) },
                    popExitTransition = { fadeOut(tween(160)) + slideOutHorizontally(tween(220)) { it / 6 } },
                ) {
                    composable(Routes.TABS) {
                        HorizontalPager(
                            state = pagerState,
                            beyondViewportPageCount = 1,
                            key = { page -> MainTab.entries[page].name },
                        ) { page ->
                            when (MainTab.entries[page]) {
                                MainTab.HOME -> HomeScreen(
                                    state = state,
                                    actions = actions,
                                    onOpenHabit = ::openHabit,
                                    onManageHabits = { navController.navigate(Routes.HABITS) },
                                    stepsPermissionMissing = !stepsGranted && AppContainer.stepCounter.isAvailable,
                                    onAllowSteps = ::askSteps,
                                )
                                MainTab.STATS -> StatsScreen(
                                    state = state,
                                    onOpenHabit = ::openHabit,
                                    onOpenHistory = { navController.navigate(Routes.HISTORY) },
                                )
                                MainTab.PREMIUM -> PremiumTabPage(
                                    state = state,
                                    actions = actions,
                                    duo = duoHandlers,
                                    prices = prices,
                                    busy = busy,
                                    onPurchase = { plan ->
                                        val activity = context.findActivity()
                                        if (!state.isSignedIn) {
                                            openAuth()
                                        } else if (activity != null) {
                                            viewModel.purchase(activity, plan)
                                        }
                                    },
                                    onRestore = viewModel::restorePurchases,
                                    onOpenHabit = ::openHabit,
                                    onStartBreathing = { navController.navigate(Routes.BREATHING) },
                                )
                                MainTab.PROFILE -> ProfileScreen(
                                    state = state,
                                    syncStatus = syncStatus,
                                    busy = busy,
                                    account = accountHandlers,
                                    duo = duoHandlers,
                                    healthConnectAvailable = AppContainer.healthConnect.isAvailable,
                                    onEditProfile = { navController.navigate(Routes.PROFILE_EDIT) },
                                    onManageHabits = { navController.navigate(Routes.HABITS) },
                                    onOpenPremium = { openTab(MainTab.PREMIUM) },
                                )
                            }
                        }
                    }
                    composable(Routes.STEPS) {
                        StepsStatsScreen(
                            state = state,
                            actions = actions,
                            onBack = { navController.popBackStack() },
                            onOpenPremium = { openTab(MainTab.PREMIUM) },
                        )
                    }
                    composable(Routes.WATER) {
                        HydrationStatsScreen(
                            state = state,
                            actions = actions,
                            onBack = { navController.popBackStack() },
                            onOpenHistory = { navController.navigate(Routes.HISTORY) },
                            onOpenPremium = { openTab(MainTab.PREMIUM) },
                        )
                    }
                    composable(
                        route = Routes.HABIT_STATS,
                        arguments = listOf(navArgument(Routes.HABIT_ARG) { type = NavType.StringType }),
                    ) { entry ->
                        val habitName = entry.arguments?.getString(Routes.HABIT_ARG)
                        val habit = Habit.entries.firstOrNull { it.name == habitName } ?: Habit.NUTRITION
                        HabitStatsScreen(
                            habit = habit,
                            state = state,
                            actions = actions,
                            onBack = { navController.popBackStack() },
                            onStartBreathing = { navController.navigate(Routes.BREATHING) },
                        )
                    }
                    composable(Routes.HISTORY) {
                        HistoryScreen(
                            state = state,
                            onBack = { navController.popBackStack() },
                            onOpenPremium = { openTab(MainTab.PREMIUM) },
                        )
                    }
                    composable(Routes.HABITS) {
                        HabitsScreen(
                            state = state,
                            actions = actions,
                            onBack = { navController.popBackStack() },
                            onOpenPremium = { openTab(MainTab.PREMIUM) },
                        )
                    }
                    composable(Routes.PROFILE_EDIT) {
                        ProfileEditScreen(onDone = { navController.popBackStack() })
                    }
                    composable(Routes.AUTH) {
                        AuthScreen(onClose = { navController.popBackStack() })
                    }
                    composable(Routes.BREATHING) {
                        BreathingScreen(
                            onSessionComplete = { minutes -> actions.addToHabit(Habit.BREATHING, minutes.toFloat()) },
                            onClose = { navController.popBackStack() },
                        )
                    }
                }
            }

            PremiumWelcomeOverlay(trigger = welcomeTrigger, modifier = Modifier.fillMaxSize())
        }
    }
}
