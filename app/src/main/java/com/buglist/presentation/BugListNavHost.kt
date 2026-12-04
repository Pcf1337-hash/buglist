package com.buglist.presentation

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.fragment.app.FragmentActivity
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NamedNavArgument
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.buglist.BugListApplication
import com.buglist.data.remote.UpdateState
import com.buglist.di.DatabaseProvider
import com.buglist.presentation.add_divider.AddDividerSheet
import com.buglist.presentation.add_person.AddPersonSheet
import com.buglist.presentation.auth.AuthScreen
import com.buglist.presentation.dashboard.AddItemChoiceSheet
import com.buglist.presentation.auth.AuthUiState
import com.buglist.presentation.auth.AuthViewModel
import com.buglist.presentation.components.StartupUpdateDialog
import com.buglist.presentation.dashboard.DashboardScreen
import com.buglist.presentation.dashboard.StartupViewModel
import com.buglist.presentation.person_detail.PersonDetailScreen
import com.buglist.presentation.settings.SettingsScreen
import com.buglist.presentation.statistics.StatisticsScreen
import com.buglist.security.BiometricAuthManager
import com.buglist.security.SessionManager
import com.buglist.util.DownloadState

/**
 * Navigation routes used throughout the app.
 */
object Routes {
    const val AUTH = "auth"
    const val DASHBOARD = "dashboard"
    const val PERSON_DETAIL = "person_detail/{personId}"
    const val STATISTICS = "statistics"
    const val SETTINGS = "settings"
    const val APPEARANCE = "appearance"

    /** Builds the concrete PersonDetail route with the given [personId]. */
    fun personDetail(personId: Long) = "person_detail/$personId"
}

/**
 * Root NavHost for BugList.
 *
 * Auth guard: every route except [Routes.AUTH] requires the session to be authenticated.
 * [SessionManager.isAuthenticated] is observed — when it drops to false (auto-lock or
 * manual sign-out), the user is redirected back to [Routes.AUTH].
 *
 * ## Cold-start optimisation (L-075)
 *
 * On authentication success, [DatabaseProvider.initializeAsync] is called BEFORE navigating
 * to the Dashboard. This starts the SQLCipher DB construction on the IO dispatcher while the
 * navigation transition animation plays (~300 ms). By the time DashboardViewModel requests its
 * first DAO injection, the database is ready and no blocking occurs.
 *
 * Bottom sheets (AddPersonSheet, AddDebtSheet, AddPaymentSheet) are shown as overlay within
 * each destination composable using [remember] state — this avoids navigation nesting
 * and keeps sheet state scoped to the owning screen's lifecycle.
 *
 * @param activity          The hosting [FragmentActivity] passed down for BiometricPrompt.
 * @param biometricManager  [BiometricAuthManager] injected by MainActivity.
 * @param sessionManager    [SessionManager] for auth-state guard and session tracking.
 * @param databaseProvider  [DatabaseProvider] whose async init is triggered after auth success.
 */
@Composable
fun BugListNavHost(
    activity: FragmentActivity,
    biometricManager: BiometricAuthManager,
    sessionManager: SessionManager,
    databaseProvider: DatabaseProvider
) {
    val navController = rememberNavController()
    val isAuthenticated by sessionManager.isAuthenticated.collectAsStateWithLifecycle()

    // Auth guard: if session expires while on an inner screen, redirect to auth.
    LaunchedEffect(isAuthenticated) {
        if (!isAuthenticated) {
            val currentRoute = navController.currentDestination?.route
            if (currentRoute != null && currentRoute != Routes.AUTH) {
                navController.navigate(Routes.AUTH) {
                    popUpTo(0) { inclusive = true }
                }
            }
        }
    }

    val motionEnabled = com.buglist.presentation.theme.LocalMotionEnabled.current
    NavHost(
        navController = navController,
        startDestination = Routes.AUTH
    ) {
        // ── Auth ─────────────────────────────────────────────────────────────
        bugListScreen(motionEnabled, Routes.AUTH) {
            val viewModel: AuthViewModel = hiltViewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            // Once authenticated: start DB construction in background, then navigate.
            // The DB init runs while the navigation transition animation plays (~300 ms),
            // so by the time DashboardViewModel is created the database is ready.
            LaunchedEffect(uiState) {
                if (uiState is AuthUiState.Authenticated) {
                    sessionManager.onAuthenticated()

                    // L-075: kick off async DB construction now — runs on IO dispatcher.
                    // initializeAsync() is idempotent so safe to call multiple times.
                    val application = activity.application as BugListApplication
                    databaseProvider.initializeAsync(application)

                    navController.navigate(Routes.DASHBOARD) {
                        popUpTo(Routes.AUTH) { inclusive = true }
                    }
                }
            }

            AuthScreen(
                viewModel = viewModel,
                activity = activity,
                biometricManager = biometricManager,
                onAuthenticated = {
                    // Handled via LaunchedEffect above.
                }
            )
        }

        // ── Dashboard ────────────────────────────────────────────────────────
        bugListScreen(motionEnabled, Routes.DASHBOARD) {
            var showAddItemChoice by remember { mutableStateOf(false) }
            var showAddPerson    by remember { mutableStateOf(false) }
            var showAddDivider   by remember { mutableStateOf(false) }

            // Startup update check — runs once per session after auth.
            val startupViewModel: StartupViewModel = hiltViewModel()
            val updateState by startupViewModel.updateState.collectAsStateWithLifecycle()
            val downloadState by startupViewModel.downloadState.collectAsStateWithLifecycle()

            LaunchedEffect(Unit) {
                startupViewModel.checkOnStartup()
            }

            DashboardScreen(
                onPersonClick = { personId ->
                    navController.navigate(Routes.personDetail(personId))
                },
                onAddItem  = { showAddItemChoice = true },
                onStatistics = { navController.navigate(Routes.STATISTICS) },
                onSettings = { navController.navigate(Routes.SETTINGS) }
            )

            // ── Item-type choice sheet ────────────────────────────────────────
            if (showAddItemChoice) {
                AddItemChoiceSheet(
                    onAddPerson  = { showAddPerson = true },
                    onAddDivider = { showAddDivider = true },
                    onDismiss    = { showAddItemChoice = false }
                )
            }

            // ── Add person sheet ─────────────────────────────────────────────
            if (showAddPerson) {
                AddPersonSheet(
                    onDismiss = { showAddPerson = false },
                    onSaved = { _ -> showAddPerson = false }
                )
            }

            // ── Add divider sheet ────────────────────────────────────────────
            if (showAddDivider) {
                AddDividerSheet(
                    onDismiss = { showAddDivider = false },
                    onSaved = { _ -> showAddDivider = false }
                )
            }

            // Update dialog — shown when a newer version is detected on startup
            val currentUpdateState = updateState
            if (currentUpdateState is UpdateState.UpdateAvailable) {
                StartupUpdateDialog(
                    updateState = currentUpdateState,
                    downloadState = downloadState,
                    onUpdate = {
                        startupViewModel.startDownload(currentUpdateState.downloadUrl)
                    },
                    onInstall = {
                        val intent = startupViewModel.buildInstallIntent()
                        if (intent != null) {
                            activity.startActivity(intent)
                        }
                        startupViewModel.dismissUpdate()
                    },
                    onRetry = {
                        startupViewModel.resetDownload()
                    },
                    onSkip = {
                        startupViewModel.skipUpdate(currentUpdateState.newVersion)
                    },
                    onDismiss = {
                        startupViewModel.dismissUpdate()
                    }
                )
            }
        }

        // ── Person Detail ────────────────────────────────────────────────────
        bugListScreen(
            motionEnabled = motionEnabled,
            route = Routes.PERSON_DETAIL,
            arguments = listOf(navArgument("personId") { type = NavType.LongType })
        ) {
            PersonDetailScreen(
                onBack = { navController.popBackStack() }
            )
        }

        // ── Statistics ───────────────────────────────────────────────────────
        bugListScreen(motionEnabled, Routes.STATISTICS) {
            StatisticsScreen(
                onBack = { navController.popBackStack() },
                onNavigateToPerson = { personId ->
                    navController.navigate(Routes.personDetail(personId))
                }
            )
        }

        bugListScreen(motionEnabled, Routes.APPEARANCE) {
            com.buglist.presentation.settings.AppearanceScreen(onBack = { navController.popBackStack() })
        }

        // ── Settings ─────────────────────────────────────────────────────────
        bugListScreen(motionEnabled, Routes.SETTINGS) {
            SettingsScreen(
                onAppearance = { navController.navigate(Routes.APPEARANCE) },
                onBack = { navController.popBackStack() },
                onDeleteAll = {
                    // Pop everything off the back-stack up to (and including) the dashboard,
                    // then navigate fresh to dashboard so it shows an empty state.
                    navController.navigate(Routes.DASHBOARD) {
                        popUpTo(Routes.AUTH) { inclusive = false }
                        launchSingleTop = true
                    }
                }
            )
        }
    }
}

private fun NavGraphBuilder.bugListScreen(
    motionEnabled: Boolean,
    route: String,
    arguments: List<NamedNavArgument> = emptyList(),
    content: @Composable androidx.compose.animation.AnimatedContentScope.(NavBackStackEntry) -> Unit
) {
    composable(
        route = route,
        arguments = arguments,
        enterTransition = {
            if (!motionEnabled) androidx.compose.animation.EnterTransition.None else fadeIn(tween(240, easing = FastOutSlowInEasing)) +
                slideInHorizontally(tween(280, easing = FastOutSlowInEasing)) { it / 10 }
        },
        exitTransition = { if (!motionEnabled) androidx.compose.animation.ExitTransition.None else fadeOut(tween(160)) },
        popEnterTransition = { if (!motionEnabled) androidx.compose.animation.EnterTransition.None else fadeIn(tween(220, easing = FastOutSlowInEasing)) },
        popExitTransition = {
            if (!motionEnabled) androidx.compose.animation.ExitTransition.None else fadeOut(tween(180)) +
                slideOutHorizontally(tween(220, easing = FastOutSlowInEasing)) { it / 10 }
        },
        content = content
    )
}
